package com.deendaily.app;

import android.Manifest;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.widget.ImageViewCompat;

import java.util.Locale;

/** Listen online: Surahs and Duas tabs, reciter picker (surahs) and a bottom player. */
public class AudioActivity extends AppCompatActivity {

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ActivityResultLauncher<String> notifPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> { });

    private TextView txtReciter;
    private TextView tabSurah;
    private TextView tabDua;
    private int tab = QuranAudioService.MODE_SURAH;
    private ListView list;
    private SurahAdapter adapter;

    private LinearLayout playerCard;
    private TextView txtNow;
    private TextView txtSub;
    private SeekBar seek;
    private TextView txtElapsed;
    private TextView txtTotal;
    private ImageButton btnPlay;

    private boolean userSeeking;
    private int shownState = -1;
    private int shownIndex = -2;
    private int shownMode = -1;

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            updateProgress();
            handler.postDelayed(this, 500);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (QuranAudioService.state() != QuranAudioService.IDLE && QuranAudioService.index() >= 0) {
            tab = QuranAudioService.mode();
        }

        int pad = getResources().getDimensionPixelSize(R.dimen.screen_padding);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(ContextCompat.getColor(this, R.color.bg));
        root.setPadding(pad, pad, pad, pad);

        // header: back, title, reciter pill
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.addView(QuranUi.backButton(this));
        header.addView(QuranUi.title(this, getString(R.string.listen_title)),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        txtReciter = QuranUi.pill(this, "");
        txtReciter.setSingleLine(true);
        txtReciter.setEllipsize(android.text.TextUtils.TruncateAt.END);
        txtReciter.setMaxWidth(Ui.dp(this, 170));
        txtReciter.setOnClickListener(v -> {
            if (tab == QuranAudioService.MODE_SURAH) pickReciter();
            else QuranRepository.pickEdition(this, this::loadQuranText);
        });
        header.addView(txtReciter);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.bottomMargin = Ui.dp(this, 12);
        root.addView(header, hlp);

        // tabs: Surahs | Duas
        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        tabSurah = QuranUi.pill(this, getString(R.string.audio_tab_surahs));
        tabDua = QuranUi.pill(this, getString(R.string.audio_tab_duas));
        tabSurah.setOnClickListener(v -> selectTab(QuranAudioService.MODE_SURAH));
        tabDua.setOnClickListener(v -> selectTab(QuranAudioService.MODE_DUA));
        LinearLayout.LayoutParams t1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        t1.rightMargin = Ui.dp(this, 6);
        LinearLayout.LayoutParams t2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        t2.leftMargin = Ui.dp(this, 6);
        tabs.addView(tabSurah, t1);
        tabs.addView(tabDua, t2);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.bottomMargin = Ui.dp(this, 12);
        root.addView(tabs, tlp);

        // list
        list = new ListView(this);
        list.setDivider(null);
        list.setDividerHeight(Ui.dp(this, 8));
        list.setVerticalScrollBarEnabled(false);
        adapter = new SurahAdapter();
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent, view, position, id) -> onItemClicked(position));
        root.addView(list, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // bottom player
        playerCard = buildPlayer();
        playerCard.setVisibility(View.GONE);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        plp.topMargin = Ui.dp(this, 10);
        root.addView(playerCard, plp);

        setContentView(root);
        Ui.applySystemBarInsets(root);
        styleTabs();
            Ui.animateImportantControls(getWindow().getDecorView());
    }

    private void selectTab(int newTab) {
        if (tab == newTab) return;
        tab = newTab;
        styleTabs();
        adapter.notifyDataSetChanged();
        list.setSelection(0);
        if (tab == QuranAudioService.MODE_DUA) loadQuranText();
    }

    /** Header pill: reciter on the Surahs tab, translation language on the Duas tab. */
    private void updateHeaderPill() {
        if (tab == QuranAudioService.MODE_SURAH) {
            txtReciter.setText(AudioRepository.reciter(this).name);
        } else {
            txtReciter.setText(QuranRepository.pillLabel(this, QuranRepository.getLang(this)));
        }
    }

    /** Loads the Quran text (Arabic + chosen translation) so duas can show it. */
    private void loadQuranText() {
        updateHeaderPill();
        if (!QuranRepository.hasArabic(this)) return;
        QuranRepository.load(this, QuranRepository.getLang(this), () -> adapter.notifyDataSetChanged());
    }

    /** Selected tab is filled, the other one is outlined. */
    private void styleTabs() {
        boolean surahs = tab == QuranAudioService.MODE_SURAH;
        stylePill(tabSurah, surahs);
        stylePill(tabDua, !surahs);
        updateHeaderPill();
    }

    private void stylePill(TextView t, boolean selected) {
        int primary = ContextCompat.getColor(this, R.color.primary);
        if (selected) {
            t.setBackground(Ui.round(this, primary, 0, 0, 50));
            t.setTextColor(ContextCompat.getColor(this, R.color.on_primary));
        } else {
            t.setBackground(Ui.round(this, ContextCompat.getColor(this, R.color.surface),
                    ContextCompat.getColor(this, R.color.divider), 1, 50));
            t.setTextColor(primary);
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        updateHeaderPill();
        if (tab == QuranAudioService.MODE_DUA) loadQuranText();
        QuranAudioService.setListener(() -> refreshPlayer());
        refreshPlayer();
        handler.post(ticker);
    }

    @Override
    protected void onStop() {
        super.onStop();
        QuranAudioService.setListener(null);
        handler.removeCallbacks(ticker);
    }

    // ---------- actions ----------

    private void onItemClicked(int position) {
        int idx = tab == QuranAudioService.MODE_SURAH ? position + 1 : position;
        int st = QuranAudioService.state();
        boolean isCurrent = tab == QuranAudioService.mode() && idx == QuranAudioService.index();
        if (isCurrent && (st == QuranAudioService.PLAYING || st == QuranAudioService.PAUSED
                || st == QuranAudioService.LOADING)) {
            QuranAudioService.command(this, QuranAudioService.ACTION_TOGGLE);
            return;
        }
        askNotificationPermissionOnce();
        QuranAudioService.play(this, tab, idx, 0);
    }

    private void askNotificationPermissionOnce() {
        if (Build.VERSION.SDK_INT < 33) return;
        if (AudioRepository.askedNotificationPermission(this)) return;
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED) return;
        AudioRepository.setAskedNotificationPermission(this);
        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
    }

    private void pickReciter() {
        String[] names = new String[AudioRepository.RECITERS.length];
        for (int i = 0; i < names.length; i++) names[i] = AudioRepository.RECITERS[i].name;
        new AlertDialog.Builder(this)
                .setTitle(R.string.audio_reciter)
                .setSingleChoiceItems(names, AudioRepository.reciterIndex(this), (dialog, which) -> {
                    int before = AudioRepository.reciterIndex(this);
                    AudioRepository.setReciter(this, which);
                    txtReciter.setText(AudioRepository.reciter(this).name);
                    dialog.dismiss();
                    int st = QuranAudioService.state();
                    int s = QuranAudioService.index();
                    // Switch reciter on the fly, keeping the position in the surah.
                    if (which != before && s > 0 && st != QuranAudioService.IDLE
                            && QuranAudioService.mode() == QuranAudioService.MODE_SURAH) {
                        QuranAudioService.play(this, QuranAudioService.MODE_SURAH, s,
                                QuranAudioService.positionMs());
                    }
                })
                .show();
    }

    // ---------- player UI ----------

    private LinearLayout buildPlayer() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(Ui.round(this, ContextCompat.getColor(this, R.color.gold_soft),
                ContextCompat.getColor(this, R.color.gold_light), 1, 24));
        card.setElevation(Ui.dp(this, 2));
        card.setPadding(Ui.dp(this, 18), Ui.dp(this, 16), Ui.dp(this, 18), Ui.dp(this, 12));

        txtNow = new TextView(this);
        txtNow.setTextSize(17);
        txtNow.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        txtNow.setTextColor(ContextCompat.getColor(this, R.color.on_surface));
        txtNow.setSingleLine(true);
        txtNow.setEllipsize(android.text.TextUtils.TruncateAt.END);
        card.addView(txtNow);

        txtSub = new TextView(this);
        txtSub.setTextSize(13);
        txtSub.setTextColor(ContextCompat.getColor(this, R.color.text_muted));
        txtSub.setSingleLine(true);
        txtSub.setEllipsize(android.text.TextUtils.TruncateAt.END);
        card.addView(txtSub);

        seek = new SeekBar(this);
        int gold = ContextCompat.getColor(this, R.color.gold);
        seek.setProgressTintList(ColorStateList.valueOf(gold));
        seek.setThumbTintList(ColorStateList.valueOf(gold));
        seek.setSecondaryProgressTintList(ColorStateList.valueOf(
                ContextCompat.getColor(this, R.color.divider)));
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar s, int progress, boolean fromUser) {
                if (fromUser) txtElapsed.setText(formatTime(progress));
            }

            @Override
            public void onStartTrackingTouch(SeekBar s) {
                userSeeking = true;
            }

            @Override
            public void onStopTrackingTouch(SeekBar s) {
                userSeeking = false;
                QuranAudioService.seekTo(s.getProgress());
            }
        });
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = Ui.dp(this, 8);
        card.addView(seek, slp);

        LinearLayout times = new LinearLayout(this);
        times.setOrientation(LinearLayout.HORIZONTAL);
        txtElapsed = smallText("0:00");
        txtTotal = smallText("0:00");
        txtTotal.setGravity(Gravity.END);
        times.addView(txtElapsed, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        times.addView(txtTotal, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(times);

        LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.HORIZONTAL);
        controls.setGravity(Gravity.CENTER);

        ImageButton prev = iconButton(R.drawable.ic_skip_prev, R.string.cd_previous,
                R.color.primary, 0);
        prev.setOnClickListener(v -> QuranAudioService.command(this, QuranAudioService.ACTION_PREV));
        btnPlay = iconButton(R.drawable.ic_play, R.string.cd_play, R.color.on_primary, R.color.primary);
        btnPlay.setOnClickListener(v -> QuranAudioService.command(this, QuranAudioService.ACTION_TOGGLE));
        ImageButton next = iconButton(R.drawable.ic_skip_next, R.string.cd_next,
                R.color.primary, 0);
        next.setOnClickListener(v -> QuranAudioService.command(this, QuranAudioService.ACTION_NEXT));

        controls.addView(prev, new LinearLayout.LayoutParams(Ui.dp(this, 52), Ui.dp(this, 52)));
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(Ui.dp(this, 60), Ui.dp(this, 60));
        plp.leftMargin = Ui.dp(this, 20);
        plp.rightMargin = Ui.dp(this, 20);
        controls.addView(btnPlay, plp);
        controls.addView(next, new LinearLayout.LayoutParams(Ui.dp(this, 52), Ui.dp(this, 52)));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.topMargin = Ui.dp(this, 4);
        card.addView(controls, clp);
        return card;
    }

    private TextView smallText(String t) {
        TextView v = new TextView(this);
        v.setText(t);
        v.setTextSize(12);
        v.setTextColor(ContextCompat.getColor(this, R.color.text_muted));
        return v;
    }

    private ImageButton iconButton(int icon, int desc, int tintColor, int bgColor) {
        ImageButton b = new ImageButton(this);
        b.setImageResource(icon);
        b.setContentDescription(getString(desc));
        ImageViewCompat.setImageTintList(b,
                ColorStateList.valueOf(ContextCompat.getColor(this, tintColor)));
        if (bgColor != 0) {
            b.setBackground(Ui.ripple(this, Ui.round(this,
                    ContextCompat.getColor(this, bgColor), 0, 0, 30)));
        } else {
            b.setBackgroundResource(QuranUi.selectableBorderless(this));
        }
        b.setScaleType(ImageView.ScaleType.CENTER);
        return b;
    }

    /** Called when the service state or surah changes. */
    private void refreshPlayer() {
        int st = QuranAudioService.state();
        int s = QuranAudioService.index();
        int m = QuranAudioService.mode();

        if (st == QuranAudioService.IDLE || s < 0) {
            playerCard.setVisibility(View.GONE);
        } else {
            playerCard.setVisibility(View.VISIBLE);
            txtNow.setText(QuranAudioService.title(this));
            if (st == QuranAudioService.LOADING) {
                txtSub.setText(R.string.audio_loading);
            } else if (st == QuranAudioService.ERROR && QuranAudioService.errorRes() != 0) {
                txtSub.setText(QuranAudioService.errorRes());
            } else {
                txtSub.setText(QuranAudioService.subtitle(this));
            }
            boolean showPause = st == QuranAudioService.PLAYING || st == QuranAudioService.LOADING;
            btnPlay.setImageResource(showPause ? R.drawable.ic_pause : R.drawable.ic_play);
            btnPlay.setContentDescription(getString(showPause ? R.string.cd_pause : R.string.cd_play));
        }

        if (st != shownState || s != shownIndex || m != shownMode) {
            shownState = st;
            shownIndex = s;
            shownMode = m;
            adapter.notifyDataSetChanged();
        }
        updateProgress();
    }

    private void updateProgress() {
        int st = QuranAudioService.state();
        if (st == QuranAudioService.IDLE) return;
        int dur = QuranAudioService.durationMs();
        seek.setEnabled(dur > 0);
        seek.setMax(Math.max(dur, 1));
        txtTotal.setText(dur > 0 ? formatTime(dur) : "--:--");
        if (!userSeeking) {
            int pos = QuranAudioService.positionMs();
            seek.setProgress(pos);
            txtElapsed.setText(formatTime(pos));
        }
    }

    private static String formatTime(int ms) {
        int total = Math.max(0, ms / 1000);
        int h = total / 3600;
        int m = (total % 3600) / 60;
        int s = total % 60;
        if (h > 0) return String.format(Locale.US, "%d:%02d:%02d", h, m, s);
        return String.format(Locale.US, "%d:%02d", m, s);
    }

    // ---------- list ----------

    private final class SurahAdapter extends BaseAdapter {

        private final class Holder {
            TextView num;
            TextView name;
            TextView sub;
            TextView ar;
            TextView tr;
            ImageView icon;
        }

        @Override
        public int getCount() {
            return tab == QuranAudioService.MODE_SURAH ? 114 : DuaAudioRepository.count();
        }

        @Override
        public Object getItem(int position) {
            return position + 1;
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            Holder h;
            View row = convertView;
            if (row == null) {
                AudioActivity c = AudioActivity.this;
                LinearLayout card = new LinearLayout(c);
                card.setOrientation(LinearLayout.HORIZONTAL);
                card.setGravity(Gravity.CENTER_VERTICAL);
                card.setPadding(Ui.dp(c, 14), Ui.dp(c, 12), Ui.dp(c, 14), Ui.dp(c, 12));

                h = new Holder();
                h.num = new TextView(c);
                h.num.setGravity(Gravity.CENTER);
                h.num.setTextSize(14);
                h.num.setTypeface(Typeface.DEFAULT_BOLD);
                h.num.setTextColor(ContextCompat.getColor(c, R.color.primary));
                h.num.setBackgroundResource(R.drawable.bg_ayah_badge);
                LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(Ui.dp(c, 44), Ui.dp(c, 44));
                nlp.rightMargin = Ui.dp(c, 14);
                card.addView(h.num, nlp);

                LinearLayout col = new LinearLayout(c);
                col.setOrientation(LinearLayout.VERTICAL);
                h.name = new TextView(c);
                h.name.setTextSize(17);
                h.name.setTextColor(ContextCompat.getColor(c, R.color.on_surface));
                col.addView(h.name);
                h.sub = new TextView(c);
                h.sub.setTextSize(13);
                h.sub.setTextColor(ContextCompat.getColor(c, R.color.gold));
                col.addView(h.sub);
                h.ar = new TextView(c);
                h.ar.setTextColor(ContextCompat.getColor(c, R.color.on_surface));
                h.ar.setLineSpacing(0, 1.2f);
                LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                alp.topMargin = Ui.dp(c, 8);
                col.addView(h.ar, alp);
                h.tr = new TextView(c);
                h.tr.setTextSize(14);
                h.tr.setTextColor(ContextCompat.getColor(c, R.color.text_secondary));
                LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                tlp.topMargin = Ui.dp(c, 6);
                col.addView(h.tr, tlp);
                card.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                h.icon = new ImageView(c);
                ImageViewCompat.setImageTintList(h.icon,
                        ColorStateList.valueOf(ContextCompat.getColor(c, R.color.gold)));
                card.addView(h.icon, new LinearLayout.LayoutParams(Ui.dp(c, 28), Ui.dp(c, 28)));

                card.setTag(h);
                row = card;
            } else {
                h = (Holder) row.getTag();
            }

            AudioActivity c = AudioActivity.this;
            boolean surahTab = tab == QuranAudioService.MODE_SURAH;
            int idx = surahTab ? position + 1 : position;
            int st = QuranAudioService.state();
            boolean current = tab == QuranAudioService.mode() && idx == QuranAudioService.index()
                    && st != QuranAudioService.IDLE;

            h.num.setText(String.valueOf(position + 1));
            h.name.setText(surahTab ? QuranRepository.surahName(idx)
                    : DuaAudioRepository.get(idx).title);

            boolean active = current && (st == QuranAudioService.PLAYING || st == QuranAudioService.LOADING);
            h.sub.setTextColor(ContextCompat.getColor(c, current ? R.color.gold : R.color.text_muted));
            if (current) {
                h.sub.setVisibility(View.VISIBLE);
                h.sub.setText(st == QuranAudioService.LOADING ? R.string.audio_loading
                        : st == QuranAudioService.PLAYING ? R.string.audio_playing
                        : st == QuranAudioService.PAUSED ? R.string.audio_paused
                        : R.string.audio_error);
            } else if (!surahTab) {
                h.sub.setVisibility(View.VISIBLE);
                h.sub.setText(DuaAudioRepository.get(idx).reference);
            } else {
                h.sub.setVisibility(View.GONE);
            }
            DuaAudioRepository.Dua dua = surahTab ? null : DuaAudioRepository.get(idx);
            if (dua != null && dua.surah > 0 && QuranRepository.arabicReady()) {
                h.ar.setVisibility(View.VISIBLE);
                h.ar.setText(QuranRepository.arabicVerse(dua.surah, dua.ayah));
                h.ar.setTextSize(Math.min(QuranRepository.getArabicSp(c), 24));
                String tr = QuranRepository.translationVerse(dua.surah, dua.ayah);
                if (tr != null) {
                    h.tr.setVisibility(View.VISIBLE);
                    h.tr.setText(tr);
                } else {
                    h.tr.setVisibility(View.GONE);
                }
            } else {
                h.ar.setVisibility(View.GONE);
                h.tr.setVisibility(View.GONE);
            }
            h.icon.setImageResource(active ? R.drawable.ic_pause : R.drawable.ic_play);

            int stroke = ContextCompat.getColor(c, current ? R.color.gold : R.color.divider);
            row.setBackground(Ui.ripple(c, Ui.round(c,
                    ContextCompat.getColor(c, R.color.surface), stroke, current ? 2 : 1, 20)));
            return row;
        }
    }
}
