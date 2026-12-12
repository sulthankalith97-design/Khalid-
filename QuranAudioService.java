package com.deendaily.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ServiceInfo;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkInfo;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

/**
 * Streams a full-surah mp3 and keeps playing in the background (foreground service +
 * notification). The UI talks to it with intents and reads its state through the static getters.
 */
public class QuranAudioService extends Service
        implements MediaPlayer.OnPreparedListener, MediaPlayer.OnCompletionListener,
        MediaPlayer.OnErrorListener, AudioManager.OnAudioFocusChangeListener {

    static final int IDLE = 0, LOADING = 1, PLAYING = 2, PAUSED = 3, ERROR = 4;

    private static final String ACTION_PLAY = "com.deendaily.app.audio.PLAY";
    static final String ACTION_TOGGLE = "com.deendaily.app.audio.TOGGLE";
    static final String ACTION_NEXT = "com.deendaily.app.audio.NEXT";
    static final String ACTION_PREV = "com.deendaily.app.audio.PREV";
    static final String ACTION_STOP = "com.deendaily.app.audio.STOP";
    private static final String EXTRA_MODE = "mode";
    private static final String EXTRA_INDEX = "index";
    private static final String EXTRA_START_MS = "start_ms";

    private static final String CHANNEL_ID = "quran_audio";
    private static final int NOTIF_ID = 2301;

    /** Called on the main thread whenever state / surah changes. */
    interface Listener {
        void onAudioChanged();
    }

    private static volatile Listener listener;
    private static volatile QuranAudioService instance;
    private static volatile int state = IDLE;
    static final int MODE_SURAH = 0, MODE_DUA = 1;
    /** What is loaded: MODE_SURAH (index 1..114) or MODE_DUA (index 0..n-1). index -1 = nothing. */
    private static volatile int mode = MODE_SURAH;
    private static volatile int index = -1;
    private static volatile int errorRes = 0;

    // ---------- API for the UI ----------

    static void setListener(Listener l) {
        listener = l;
    }

    static int state() {
        return state;
    }

    static int mode() {
        return mode;
    }

    static int index() {
        return index;
    }

    static String title(Context c) {
        if (index < 0) return c.getString(R.string.listen_title);
        if (mode == MODE_DUA) return DuaAudioRepository.get(index).title;
        return index + ". " + QuranRepository.surahName(index);
    }

    /** Second line: reciter for a surah, quran reference for a dua. */
    static String subtitle(Context c) {
        if (mode == MODE_DUA && index >= 0) {
            return DuaAudioRepository.get(index).reference + " \u00B7 " + DuaAudioRepository.RECITER_NAME;
        }
        return AudioRepository.reciter(c).name;
    }

    static int errorRes() {
        return errorRes;
    }

    static int positionMs() {
        QuranAudioService s = instance;
        if (s == null || s.player == null || !s.prepared) return 0;
        try {
            return s.player.getCurrentPosition();
        } catch (IllegalStateException e) {
            return 0;
        }
    }

    static int durationMs() {
        QuranAudioService s = instance;
        if (s == null || s.player == null || !s.prepared) return 0;
        try {
            return Math.max(0, s.player.getDuration());
        } catch (IllegalStateException e) {
            return 0;
        }
    }

    static void seekTo(int ms) {
        QuranAudioService s = instance;
        if (s == null || s.player == null || !s.prepared) return;
        try {
            s.player.seekTo(Math.max(0, ms));
        } catch (IllegalStateException ignored) {
        }
    }

    /** Starts (or restarts) a surah or dua. Call from a visible activity. */
    static void play(Context c, int playMode, int trackIndex, int startMs) {
        Intent i = new Intent(c, QuranAudioService.class).setAction(ACTION_PLAY)
                .putExtra(EXTRA_MODE, playMode)
                .putExtra(EXTRA_INDEX, trackIndex)
                .putExtra(EXTRA_START_MS, startMs);
        ContextCompat.startForegroundService(c, i);
    }

    /** TOGGLE / NEXT / PREV / STOP for an already running service. */
    static void command(Context c, String action) {
        if (instance == null && !ACTION_TOGGLE.equals(action)) return;
        c.startService(new Intent(c, QuranAudioService.class).setAction(action));
    }

    // ---------- service ----------

    private MediaPlayer player;
    private boolean prepared;
    private boolean inForeground;
    private boolean resumeOnFocusGain;
    private int pendingStartMs;
    private AudioFocusRequest focusRequest;
    private WifiManager.WifiLock wifiLock;
    private boolean noisyRegistered;

    private final BroadcastReceiver noisyReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (state == PLAYING) pauseInternal();
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        ensureChannel();
        IntentFilter f = new IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY);
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(noisyReceiver, f, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(noisyReceiver, f);
        }
        noisyRegistered = true;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent != null ? intent.getAction() : null;
        if (action == null) {
            if (!inForeground) stopSelf();
            return START_NOT_STICKY;
        }

        if (ACTION_PLAY.equals(action)) {
            // Must show the notification right away after startForegroundService().
            goForeground();
            int m = intent.getIntExtra(EXTRA_MODE, MODE_SURAH);
            int idx = intent.getIntExtra(EXTRA_INDEX, m == MODE_SURAH ? 1 : 0);
            int start = intent.getIntExtra(EXTRA_START_MS, 0);
            playTrack(m, idx, start);
            return START_NOT_STICKY;
        }

        if (!inForeground && index < 0) {
            stopSelf();
            return START_NOT_STICKY;
        }

        switch (action) {
            case ACTION_TOGGLE:
                toggle();
                break;
            case ACTION_NEXT:
                if (hasNext()) playTrack(mode, index + 1, 0);
                break;
            case ACTION_PREV:
                if (positionMs() > 3000 || !hasPrev()) playTrack(mode, index, 0);
                else playTrack(mode, index - 1, 0);
                break;
            case ACTION_STOP:
                stopPlayback();
                break;
            default:
                break;
        }
        return START_NOT_STICKY;
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onDestroy() {
        releasePlayer();
        abandonFocus();
        releaseWifiLock();
        if (noisyRegistered) {
            try {
                unregisterReceiver(noisyReceiver);
            } catch (IllegalArgumentException ignored) {
            }
            noisyRegistered = false;
        }
        state = IDLE;
        index = -1;
        errorRes = 0;
        instance = null;
        notifyChanged();
        super.onDestroy();
    }

    // ---------- playback ----------

    private static int firstIndex(int m) {
        return m == MODE_SURAH ? 1 : 0;
    }

    private static int lastIndex(int m) {
        return m == MODE_SURAH ? 114 : DuaAudioRepository.count() - 1;
    }

    private boolean hasNext() {
        return index >= 0 && index < lastIndex(mode);
    }

    private boolean hasPrev() {
        return index > firstIndex(mode);
    }

    private String urlFor(int m, int i) {
        if (m == MODE_DUA) return DuaAudioRepository.get(i).url;
        return AudioRepository.url(this, i);
    }

    private void playTrack(int m, int i, int startMs) {
        mode = m == MODE_DUA ? MODE_DUA : MODE_SURAH;
        index = Math.max(firstIndex(mode), Math.min(lastIndex(mode), i));
        releasePlayer();
        errorRes = 0;

        if (!isOnline()) {
            fail(R.string.audio_no_internet);
            return;
        }

        state = LOADING;
        pendingStartMs = startMs;
        notifyChanged();
        updateNotification();
        requestFocus();
        acquireWifiLock();

        try {
            MediaPlayer mp = new MediaPlayer();
            player = mp;
            prepared = false;
            mp.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build());
            mp.setWakeMode(getApplicationContext(), PowerManager.PARTIAL_WAKE_LOCK);
            mp.setOnPreparedListener(this);
            mp.setOnCompletionListener(this);
            mp.setOnErrorListener(this);
            mp.setDataSource(urlFor(mode, index));
            mp.prepareAsync();
        } catch (Exception e) {
            fail(R.string.audio_error);
        }
    }

    @Override
    public void onPrepared(MediaPlayer mp) {
        if (mp != player) return;
        prepared = true;
        try {
            if (pendingStartMs > 0) mp.seekTo(pendingStartMs);
            pendingStartMs = 0;
            mp.start();
        } catch (IllegalStateException e) {
            fail(R.string.audio_error);
            return;
        }
        state = PLAYING;
        notifyChanged();
        updateNotification();
    }

    @Override
    public void onCompletion(MediaPlayer mp) {
        if (mp != player) return;
        if (hasNext()) {
            playTrack(mode, index + 1, 0);
        } else {
            stopPlayback();
        }
    }

    @Override
    public boolean onError(MediaPlayer mp, int what, int extra) {
        if (mp != player) return true;
        fail(isOnline() ? R.string.audio_error : R.string.audio_no_internet);
        return true;
    }

    private void toggle() {
        if (state == PLAYING) {
            pauseInternal();
            resumeOnFocusGain = false;
        } else if (state == PAUSED && player != null && prepared) {
            requestFocus();
            acquireWifiLock();
            try {
                player.start();
            } catch (IllegalStateException e) {
                fail(R.string.audio_error);
                return;
            }
            state = PLAYING;
            notifyChanged();
            updateNotification();
        } else if (index >= 0) {
            // ERROR or LOADING-stuck: try again from the start.
            goForeground();
            playTrack(mode, index, 0);
        }
    }

    private void pauseInternal() {
        if (player == null || !prepared) return;
        try {
            player.pause();
        } catch (IllegalStateException e) {
            return;
        }
        state = PAUSED;
        releaseWifiLock();
        notifyChanged();
        updateNotification();
    }

    private void fail(int messageRes) {
        releasePlayer();
        releaseWifiLock();
        abandonFocus();
        errorRes = messageRes;
        state = ERROR;
        notifyChanged();
        updateNotification();
    }

    private void stopPlayback() {
        releasePlayer();
        abandonFocus();
        releaseWifiLock();
        state = IDLE;
        errorRes = 0;
        notifyChanged();
        if (Build.VERSION.SDK_INT >= 24) {
            stopForeground(Service.STOP_FOREGROUND_REMOVE);
        } else {
            stopForeground(true);
        }
        inForeground = false;
        stopSelf();
    }

    private void releasePlayer() {
        MediaPlayer mp = player;
        player = null;
        prepared = false;
        if (mp != null) {
            try {
                mp.setOnPreparedListener(null);
                mp.setOnCompletionListener(null);
                mp.setOnErrorListener(null);
                mp.reset();
            } catch (Exception ignored) {
            }
            mp.release();
        }
    }

    // ---------- audio focus ----------

    private boolean requestFocus() {
        AudioManager am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        if (am == null) return false;
        if (Build.VERSION.SDK_INT >= 26) {
            if (focusRequest == null) {
                focusRequest = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                        .setAudioAttributes(new AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                .build())
                        .setOnAudioFocusChangeListener(this)
                        .build();
            }
            return am.requestAudioFocus(focusRequest) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
        }
        return am.requestAudioFocus(this, AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
    }

    private void abandonFocus() {
        AudioManager am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        if (am == null) return;
        if (Build.VERSION.SDK_INT >= 26) {
            if (focusRequest != null) am.abandonAudioFocusRequest(focusRequest);
        } else {
            am.abandonAudioFocus(this);
        }
    }

    @Override
    public void onAudioFocusChange(int change) {
        switch (change) {
            case AudioManager.AUDIOFOCUS_LOSS:
                resumeOnFocusGain = false;
                if (state == PLAYING) pauseInternal();
                break;
            case AudioManager.AUDIOFOCUS_LOSS_TRANSIENT:
                if (state == PLAYING) {
                    resumeOnFocusGain = true;
                    pauseInternal();
                }
                break;
            case AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK:
                if (player != null) {
                    try {
                        player.setVolume(0.2f, 0.2f);
                    } catch (IllegalStateException ignored) {
                    }
                }
                break;
            case AudioManager.AUDIOFOCUS_GAIN:
                if (player != null) {
                    try {
                        player.setVolume(1f, 1f);
                    } catch (IllegalStateException ignored) {
                    }
                }
                if (resumeOnFocusGain && state == PAUSED) {
                    resumeOnFocusGain = false;
                    toggle();
                }
                break;
            default:
                break;
        }
    }

    // ---------- network / wifi ----------

    private boolean isOnline() {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) return true; // can't tell, let the player try
        try {
            if (Build.VERSION.SDK_INT >= 23) {
                Network n = cm.getActiveNetwork();
                if (n == null) return false;
                NetworkCapabilities caps = cm.getNetworkCapabilities(n);
                return caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
            }
            NetworkInfo info = cm.getActiveNetworkInfo();
            return info != null && info.isConnected();
        } catch (Exception e) {
            return true;
        }
    }

    private void acquireWifiLock() {
        try {
            if (wifiLock == null) {
                WifiManager wm = (WifiManager) getApplicationContext()
                        .getSystemService(Context.WIFI_SERVICE);
                if (wm == null) return;
                wifiLock = wm.createWifiLock(WifiManager.WIFI_MODE_FULL_HIGH_PERF, "deendaily:audio");
                wifiLock.setReferenceCounted(false);
            }
            if (!wifiLock.isHeld()) wifiLock.acquire();
        } catch (Exception ignored) {
        }
    }

    private void releaseWifiLock() {
        try {
            if (wifiLock != null && wifiLock.isHeld()) wifiLock.release();
        } catch (Exception ignored) {
        }
    }

    // ---------- notification ----------

    private void ensureChannel() {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (nm == null) return;
        NotificationChannel ch = new NotificationChannel(CHANNEL_ID,
                getString(R.string.audio_channel_name), NotificationManager.IMPORTANCE_LOW);
        ch.setDescription(getString(R.string.audio_channel_desc));
        ch.setSound(null, null);
        nm.createNotificationChannel(ch);
    }

    private void goForeground() {
        Notification n = buildNotification();
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
            } else {
                startForeground(NOTIF_ID, n);
            }
            inForeground = true;
        } catch (Exception e) {
            inForeground = false;
        }
    }

    private void updateNotification() {
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) nm.notify(NOTIF_ID, buildNotification());
    }

    private PendingIntent servicePi(String action, int req) {
        Intent i = new Intent(this, QuranAudioService.class).setAction(action);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT
                | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
        return PendingIntent.getService(this, req, i, flags);
    }

    private Notification buildNotification() {
        Intent open = new Intent(this, AudioActivity.class)
                .setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT
                | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
        PendingIntent content = PendingIntent.getActivity(this, 0, open, flags);

        String title = title(this);
        String text;
        if (state == LOADING) text = getString(R.string.audio_loading);
        else if (state == ERROR && errorRes != 0) text = getString(errorRes);
        else text = subtitle(this);

        boolean playing = state == PLAYING || state == LOADING;
        NotificationCompat.Builder b = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_headphones)
                .setContentTitle(title)
                .setContentText(text)
                .setContentIntent(content)
                .setOngoing(playing)
                .setOnlyAlertOnce(true)
                .setShowWhen(false)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .addAction(playing ? R.drawable.ic_pause : R.drawable.ic_play,
                        getString(playing ? R.string.cd_pause : R.string.cd_play),
                        servicePi(ACTION_TOGGLE, 1))
                .addAction(R.drawable.ic_skip_next, getString(R.string.cd_next),
                        servicePi(ACTION_NEXT, 2))
                .addAction(R.drawable.ic_close, getString(R.string.cd_stop),
                        servicePi(ACTION_STOP, 3));
        return b.build();
    }

    private void notifyChanged() {
        Listener l = listener;
        if (l != null) l.onAudioChanged();
    }
}
