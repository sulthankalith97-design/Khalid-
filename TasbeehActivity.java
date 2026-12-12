package com.deendaily.app;

import android.os.Bundle;
import android.view.HapticFeedbackConstants;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.deendaily.app.databinding.ActivityTasbeehBinding;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

/** Simple dhikr counter. Count per dhikr, target and last dhikr are remembered. */
public class TasbeehActivity extends AppCompatActivity {

    /** 0 = no target. */
    private static final int[] TARGETS = {0, 33, 99, 100, 1000};

    private ActivityTasbeehBinding binding;
    private String[] arabic;
    private String[] translit;
    private String[] meaning;

    /** After-prayer mode: SubhanAllah 33, Alhamdulillah 33, Allahu Akbar 34 (dhikr indexes 0, 1, 2). */
    private static final int[] SEQ_DHIKR = {0, 1, 2};
    private static final int[] SEQ_TARGET = {33, 33, 34};

    private String[] meaningTa;
    private int dhikr;
    private int count;
    private int target;
    private boolean seq;
    private int seqStage;
    private int seqCount;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityTasbeehBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Ui.applySystemBarInsets(binding.tasbeehRoot);

        arabic = getResources().getStringArray(R.array.dhikr_arabic);
        translit = getResources().getStringArray(R.array.dhikr_translit);
        meaning = getResources().getStringArray(R.array.dhikr_meaning);
        meaningTa = getResources().getStringArray(R.array.dhikr_meaning_ta);

        dhikr = Prefs.getTasbeehDhikr(this);
        if (dhikr < 0 || dhikr >= translit.length) dhikr = 0;
        count = Prefs.getTasbeehCount(this, dhikr);
        target = Prefs.getTasbeehTarget(this);
        seq = Prefs.isTasbeehSequence(this);
        seqStage = Math.min(Prefs.getSeqStage(this), SEQ_DHIKR.length - 1);
        seqCount = Prefs.getSeqCount(this);

        binding.btnBack.setOnClickListener(v -> finish());
        binding.btnCount.setOnClickListener(v -> onTap());
        binding.cardDhikr.setOnClickListener(v -> chooseDhikr());
        binding.btnTarget.setOnClickListener(v -> chooseTarget());
        binding.btnReset.setOnClickListener(v -> confirmReset());
        binding.btnVibrate.setOnClickListener(v -> {
            Prefs.setTasbeehVibrate(this, !Prefs.isTasbeehVibrate(this));
            render();
        });
        binding.btnSequence.setOnClickListener(v -> {
            seq = !seq;
            Prefs.setTasbeehSequence(this, seq);
            if (seq) {
                seqStage = 0;
                seqCount = 0;
                Prefs.setSeqProgress(this, 0, 0);
            }
            render();
        });
        binding.btnHistory.setOnClickListener(v -> showHistory());

        Ui.animateImportantControls(binding.getRoot());
        render();
    }

    private void onTap() {
        boolean roundDone;
        if (seq) {
            seqCount++;
            roundDone = seqCount >= SEQ_TARGET[seqStage];
            if (roundDone) {
                seqStage++;
                seqCount = 0;
                if (seqStage >= SEQ_DHIKR.length) {
                    seqStage = 0;
                    Toast.makeText(this, R.string.tasbeeh_seq_complete, Toast.LENGTH_LONG).show();
                }
            }
            Prefs.setSeqProgress(this, seqStage, seqCount);
        } else {
            count++;
            Prefs.setTasbeehCount(this, dhikr, count);
            roundDone = target > 0 && count % target == 0;
        }
        Prefs.addTasbeehToday(this, 1);

        if (Prefs.isTasbeehVibrate(this)) {
            binding.btnCount.performHapticFeedback(roundDone
                    ? HapticFeedbackConstants.LONG_PRESS
                    : HapticFeedbackConstants.VIRTUAL_KEY);
        }

        // Tiny "press" animation
        binding.btnCount.animate().cancel();
        binding.btnCount.setScaleX(0.94f);
        binding.btnCount.setScaleY(0.94f);
        binding.btnCount.animate().scaleX(1f).scaleY(1f).setDuration(120).start();

        render();
    }

    private void render() {
        int shown = seq ? SEQ_DHIKR[seqStage] : dhikr;
        binding.txtArabic.setText(arabic[shown]);
        binding.txtTranslit.setText(translit[shown]);
        binding.txtMeaning.setText(Lang.pick(this, meaning[shown], meaningTa[shown]));

        if (seq) {
            binding.txtCount.setText(String.valueOf(seqCount));
            binding.txtProgress.setText(getString(R.string.tasbeeh_seq_progress,
                    seqCount, SEQ_TARGET[seqStage], seqStage + 1, SEQ_DHIKR.length));
            binding.btnTarget.setText(getString(R.string.tasbeeh_set_target) + ": " + SEQ_TARGET[seqStage]);
        } else {
            binding.txtCount.setText(String.valueOf(count));
            if (target > 0) {
                int inRound = count % target;
                if (inRound == 0 && count > 0) inRound = target;
                binding.txtProgress.setText(getString(R.string.tasbeeh_progress,
                        inRound, target, count / target));
                binding.btnTarget.setText(getString(R.string.tasbeeh_set_target) + ": " + target);
            } else {
                binding.txtProgress.setText(R.string.tasbeeh_free);
                binding.btnTarget.setText(getString(R.string.tasbeeh_set_target) + ": -");
            }
        }

        binding.btnVibrate.setText(Prefs.isTasbeehVibrate(this)
                ? R.string.tasbeeh_vibrate_on : R.string.tasbeeh_vibrate_off);
        binding.btnSequence.setText(seq ? R.string.tasbeeh_seq_off : R.string.tasbeeh_seq_on);
        binding.txtToday.setText(getString(R.string.tasbeeh_today,
                Prefs.getTasbeehDayTotal(this, Prefs.dayKey(Calendar.getInstance()))));
    }

    private void showHistory() {
        StringBuilder sb = new StringBuilder();
        SimpleDateFormat fmt = new SimpleDateFormat("EEE, d MMM", Locale.getDefault());
        int sum = 0;
        for (int back = 0; back < 7; back++) {
            Calendar d = Calendar.getInstance();
            d.add(Calendar.DAY_OF_YEAR, -back);
            int n = Prefs.getTasbeehDayTotal(this, Prefs.dayKey(d));
            sum += n;
            sb.append(fmt.format(d.getTime())).append(":  ").append(n).append('\n');
        }
        sb.append('\n').append(getString(R.string.tasbeeh_history_total, sum));
        new AlertDialog.Builder(this)
                .setTitle(R.string.tasbeeh_history)
                .setMessage(sb.toString())
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    private void leaveSequence() {
        if (seq) {
            seq = false;
            Prefs.setTasbeehSequence(this, false);
        }
    }

    private void chooseDhikr() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.tasbeeh_choose_dhikr)
                .setItems(translit, (dialog, which) -> {
                    leaveSequence();
                    dhikr = which;
                    Prefs.setTasbeehDhikr(this, dhikr);
                    count = Prefs.getTasbeehCount(this, dhikr);
                    render();
                })
                .show();
    }

    private void chooseTarget() {
        String[] labels = new String[TARGETS.length];
        for (int i = 0; i < TARGETS.length; i++) {
            labels[i] = TARGETS[i] == 0 ? getString(R.string.tasbeeh_no_target)
                    : String.valueOf(TARGETS[i]);
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.tasbeeh_set_target)
                .setItems(labels, (dialog, which) -> {
                    leaveSequence();
                    target = TARGETS[which];
                    Prefs.setTasbeehTarget(this, target);
                    render();
                })
                .show();
    }

    private void confirmReset() {
        new AlertDialog.Builder(this)
                .setMessage(R.string.tasbeeh_reset_confirm)
                .setPositiveButton(R.string.tasbeeh_reset, (dialog, which) -> {
                    if (seq) {
                        seqStage = 0;
                        seqCount = 0;
                        Prefs.setSeqProgress(this, 0, 0);
                    } else {
                        count = 0;
                        Prefs.setTasbeehCount(this, dhikr, 0);
                    }
                    render();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }
}
