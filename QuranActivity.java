package com.deendaily.app;

import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

/** List of the 114 surahs, a "continue reading" shortcut and the translation-language button. */
public class QuranActivity extends AppCompatActivity {

    private TextView txtLang;
    private TextView txtStatus;
    private TextView btnContinue;
    private ListView list;
    private SurahAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        int pad = getResources().getDimensionPixelSize(R.dimen.screen_padding);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(ContextCompat.getColor(this, R.color.bg));
        root.setPadding(pad, pad, pad, pad);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.addView(QuranUi.backButton(this));
        TextView title = QuranUi.title(this, getString(R.string.quran_title));
        header.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        txtLang = QuranUi.pill(this, "");
        txtLang.setOnClickListener(v -> QuranRepository.pickEdition(this, this::refresh));
        header.addView(txtLang);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.bottomMargin = Ui.dp(this, 16);
        root.addView(header, hlp);

        btnContinue = new TextView(this);
        btnContinue.setTextSize(16);
        btnContinue.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        btnContinue.setTextColor(ContextCompat.getColor(this, R.color.on_surface));
        btnContinue.setBackground(Ui.ripple(this, Ui.round(this,
                ContextCompat.getColor(this, R.color.gold_soft),
                ContextCompat.getColor(this, R.color.gold_light), 1, 20)));
        btnContinue.setPadding(Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16));
        btnContinue.setGravity(Gravity.CENTER_VERTICAL);
        btnContinue.setCompoundDrawablePadding(Ui.dp(this, 12));
        btnContinue.setCompoundDrawablesRelativeWithIntrinsicBounds(
                0, 0, R.drawable.ic_chevron_primary, 0);
        btnContinue.setClickable(true);
        btnContinue.setVisibility(View.GONE);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.bottomMargin = Ui.dp(this, 12);
        root.addView(btnContinue, clp);

        txtStatus = new TextView(this);
        txtStatus.setTextSize(15);
        txtStatus.setGravity(Gravity.CENTER);
        txtStatus.setLineSpacing(Ui.dp(this, 3), 1f);
        txtStatus.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
        txtStatus.setCompoundDrawablesWithIntrinsicBounds(0, R.drawable.ic_state_empty, 0, 0);
        txtStatus.setCompoundDrawablePadding(Ui.dp(this, 14));
        txtStatus.setPadding(Ui.dp(this, 24), Ui.dp(this, 48), Ui.dp(this, 24), 0);
        root.addView(txtStatus, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        list = new ListView(this);
        list.setDivider(null);
        list.setDividerHeight(Ui.dp(this, 10));
        list.setClipToPadding(false);
        list.setPadding(0, Ui.dp(this, 2), 0, Ui.dp(this, 16));
        list.setOverScrollMode(View.OVER_SCROLL_NEVER);
        list.setVerticalScrollBarEnabled(false);
        list.setVisibility(View.GONE);
        list.setOnItemClickListener((parent, view, position, id) -> openSurah(position + 1, 0));
        root.addView(list, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);
        Ui.applySystemBarInsets(root);
            Ui.animateImportantControls(getWindow().getDecorView());
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        String lang = QuranRepository.getLang(this);
        txtLang.setText(QuranRepository.pillLabel(this, lang));
        updateContinue();

        if (!QuranRepository.hasArabic(this)) {
            showMessage(getString(R.string.quran_missing));
            return;
        }
        if (!QuranRepository.arabicReady()) showMessage(getString(R.string.quran_loading));
        QuranRepository.load(this, lang, this::showList);
    }

    private void showMessage(String msg) {
        list.setVisibility(View.GONE);
        txtStatus.setText(msg);
        txtStatus.setVisibility(View.VISIBLE);
    }

    private void showList() {
        if (!QuranRepository.arabicReady()) {
            showMessage(getString(R.string.quran_load_failed));
            return;
        }
        txtStatus.setVisibility(View.GONE);
        list.setVisibility(View.VISIBLE);
        if (adapter == null) {
            adapter = new SurahAdapter();
            list.setAdapter(adapter);
        } else {
            adapter.notifyDataSetChanged();
        }
    }

    private void updateContinue() {
        final int surah = QuranRepository.getLastSurah(this);
        if (surah < 1 || !QuranRepository.hasArabic(this)) {
            btnContinue.setVisibility(View.GONE);
            return;
        }
        btnContinue.setText(getString(R.string.quran_continue) + "  \u00B7  " + surah + ". "
                + QuranRepository.surahName(surah));
        btnContinue.setOnClickListener(v -> openSurah(surah, QuranRepository.getLastPos(this)));
        btnContinue.setVisibility(View.VISIBLE);
    }

    private void openSurah(int surah, int pos) {
        Intent i = new Intent(this, QuranReaderActivity.class);
        i.putExtra(QuranReaderActivity.EXTRA_SURAH, surah);
        i.putExtra(QuranReaderActivity.EXTRA_POS, pos);
        startActivity(i);
    }

    private final class SurahAdapter extends BaseAdapter {

        private final class Holder {
            TextView num;
            TextView name;
            TextView sub;
        }

        @Override
        public int getCount() {
            return 114;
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
                LinearLayout card = new LinearLayout(QuranActivity.this);
                card.setOrientation(LinearLayout.HORIZONTAL);
                card.setGravity(Gravity.CENTER_VERTICAL);
                card.setPadding(Ui.dp(QuranActivity.this, 14), Ui.dp(QuranActivity.this, 14),
                        Ui.dp(QuranActivity.this, 16), Ui.dp(QuranActivity.this, 14));
                card.setBackground(Ui.ripple(QuranActivity.this, Ui.round(QuranActivity.this,
                        ContextCompat.getColor(QuranActivity.this, R.color.surface),
                        ContextCompat.getColor(QuranActivity.this, R.color.divider), 1, 20)));

                h = new Holder();
                h.num = new TextView(QuranActivity.this);
                h.num.setGravity(Gravity.CENTER);
                h.num.setTextSize(14);
                h.num.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
                h.num.setTextColor(ContextCompat.getColor(QuranActivity.this, R.color.primary));
                h.num.setBackgroundResource(R.drawable.bg_ayah_badge);
                LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                        Ui.dp(QuranActivity.this, 44), Ui.dp(QuranActivity.this, 44));
                nlp.rightMargin = Ui.dp(QuranActivity.this, 14);
                card.addView(h.num, nlp);

                LinearLayout col = new LinearLayout(QuranActivity.this);
                col.setOrientation(LinearLayout.VERTICAL);
                h.name = new TextView(QuranActivity.this);
                h.name.setTextSize(17);
                h.name.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
                h.name.setTextColor(ContextCompat.getColor(QuranActivity.this, R.color.on_surface));
                col.addView(h.name);
                h.sub = new TextView(QuranActivity.this);
                h.sub.setTextSize(13);
                h.sub.setTextColor(ContextCompat.getColor(QuranActivity.this, R.color.text_muted));
                col.addView(h.sub);
                card.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                card.setTag(h);
                row = card;
            } else {
                h = (Holder) row.getTag();
            }
            int surah = position + 1;
            h.num.setText(String.valueOf(surah));
            h.name.setText(QuranRepository.surahName(surah));
            h.sub.setText(getString(R.string.quran_verses_fmt, QuranRepository.verseCount(surah)));
            return row;
        }
    }
}
