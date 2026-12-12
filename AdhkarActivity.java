package com.deendaily.app;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.appcompat.app.AppCompatActivity;

import com.deendaily.app.databinding.ActivityAdhkarBinding;
import com.deendaily.app.databinding.ItemAdhkarBinding;
import com.google.android.material.button.MaterialButton;

import java.util.Calendar;
import java.util.List;

/** Daily adhkar by category. Tap a card's counter to count down the repeats. */
public class AdhkarActivity extends AppCompatActivity {

    static final String EXTRA_CATEGORY = "adhkar_category";

    private ActivityAdhkarBinding binding;
    private MaterialButton[] tabs;
    private int category;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdhkarBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Ui.applySystemBarInsets(binding.adhkarRoot);
        binding.btnBack.setOnClickListener(v -> finish());

        int fallback = AdhkarRepository.defaultCategory(Calendar.getInstance().get(Calendar.HOUR_OF_DAY));
        category = getIntent().getIntExtra(EXTRA_CATEGORY, fallback);
        if (savedInstanceState != null) category = savedInstanceState.getInt(EXTRA_CATEGORY, category);
        if (category < 0 || category >= AdhkarRepository.CATEGORY_EN.length) category = fallback;

        buildTabs();
        showCategory();
        Ui.animateImportantControls(binding.getRoot());
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(EXTRA_CATEGORY, category);
    }

    private void buildTabs() {
        int n = AdhkarRepository.CATEGORY_EN.length;
        tabs = new MaterialButton[n];
        for (int i = 0; i < n; i++) {
            final int index = i;
            MaterialButton b = new MaterialButton(this, null,
                    com.google.android.material.R.attr.materialButtonOutlinedStyle);
            b.setText(Lang.pick(this, AdhkarRepository.CATEGORY_EN[i], AdhkarRepository.CATEGORY_TA[i], " · "));
            b.setAllCaps(false);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd((int) (8 * getResources().getDisplayMetrics().density));
            b.setLayoutParams(lp);
            b.setOnClickListener(v -> {
                category = index;
                showCategory();
            });
            tabs[i] = b;
            binding.categoryBar.addView(b);
        }
    }

    private void showCategory() {
        for (int i = 0; i < tabs.length; i++) {
            tabs[i].setChecked(false);
            tabs[i].setAlpha(i == category ? 1f : 0.6f);
            tabs[i].setTypeface(null, i == category
                    ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
        }

        binding.listAdhkar.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);
        List<AdhkarRepository.Item> items = AdhkarRepository.forCategory(category);
        for (AdhkarRepository.Item item : items) {
            ItemAdhkarBinding row = ItemAdhkarBinding.inflate(inflater, binding.listAdhkar, false);
            row.txtAdhkarArabic.setText(item.arabic);
            row.txtAdhkarMeaning.setText(Lang.pick(this, item.en, item.ta, "\n\n"));
            row.txtAdhkarSource.setText(item.source);

            final int[] left = {item.repeat};
            updateCounter(row.btnAdhkarCount, left[0], item.repeat);
            row.btnAdhkarCount.setOnClickListener(v -> {
                left[0] = left[0] > 0 ? left[0] - 1 : item.repeat; // tap again after done to restart
                updateCounter(row.btnAdhkarCount, left[0], item.repeat);
            });
            Ui.animatePress(row.btnAdhkarCount);
            binding.listAdhkar.addView(row.getRoot());
        }
    }

    private void updateCounter(android.widget.Button button, int left, int total) {
        if (left == 0) {
            button.setText(R.string.adhkar_done);
        } else if (total == 1) {
            button.setText(R.string.adhkar_tap_once);
        } else {
            button.setText(getString(R.string.adhkar_remaining, left, total));
        }
    }
}
