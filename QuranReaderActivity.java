package com.deendaily.app;

import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AbsListView;
import android.widget.BaseAdapter;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

/** Reads one surah: Arabic verse + translation in the chosen language, adjustable text size. */
public class QuranReaderActivity extends AppCompatActivity {

    static final String EXTRA_SURAH = "surah";
    static final String EXTRA_POS = "pos";

    private int surah;
    private int startPos;
    private boolean hasBismillahHeader;
    private ListView list;
    private TextView txtLang;
    private TextView txtCaption;
    private TextView txtProgress;
    private TextView btnSaved;
    private android.widget.ProgressBar progressBar;
    private VerseAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        surah = Math.max(1, Math.min(114, getIntent().getIntExtra(EXTRA_SURAH, 1)));
        startPos = Math.max(0, getIntent().getIntExtra(EXTRA_POS, 0));
        // Surah 1 has the bismillah as verse 1; surah 9 has none
        hasBismillahHeader = surah != 1 && surah != 9;

        int pad = getResources().getDimensionPixelSize(R.dimen.screen_padding);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(ContextCompat.getColor(this, R.color.bg));
        root.setPadding(pad, pad, pad, pad);

        // Header: back, surah name, language
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.addView(QuranUi.backButton(this));
        header.addView(QuranUi.title(this, surah + ". " + QuranRepository.surahName(surah)),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        txtLang = QuranUi.pill(this, "");
        txtLang.setOnClickListener(v -> QuranRepository.pickEdition(this, this::reload));
        header.addView(txtLang);
        btnSaved = QuranUi.outlinePill(this, "Saved");
        LinearLayout.LayoutParams savedLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        savedLp.leftMargin = Ui.dp(this, 6);
        header.addView(btnSaved, savedLp);
        btnSaved.setOnClickListener(v -> showBookmarks());
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.bottomMargin = Ui.dp(this, 10);
        root.addView(header, hlp);

        // Row 2: caption + text size
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        txtCaption = new TextView(this);
        txtCaption.setTextSize(12);
        txtCaption.setTextColor(ContextCompat.getColor(this, R.color.text_muted));
        bar.addView(txtCaption, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView smaller = QuranUi.outlinePill(this, "A-");
        TextView bigger = QuranUi.outlinePill(this, "A+");
        smaller.setOnClickListener(v -> changeSize(-2));
        bigger.setOnClickListener(v -> changeSize(2));
        bar.addView(smaller);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.leftMargin = Ui.dp(this, 8);
        bar.addView(bigger, blp);
        LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        barLp.bottomMargin = Ui.dp(this, 10);
        root.addView(bar, barLp);

        txtProgress = new TextView(this);
        txtProgress.setTextSize(12);
        txtProgress.setTextColor(ContextCompat.getColor(this, R.color.text_muted));
        txtProgress.setPadding(Ui.dp(this, 2), 0, 0, Ui.dp(this, 6));
        root.addView(txtProgress);

        // Thin last-read progress bar (emerald fill on a soft track)
        progressBar = new android.widget.ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setMax(100);
        android.graphics.drawable.GradientDrawable track = Ui.round(this,
                ContextCompat.getColor(this, R.color.divider), 0, 0, 4);
        android.graphics.drawable.GradientDrawable fill = Ui.round(this,
                ContextCompat.getColor(this, R.color.primary), 0, 0, 4);
        android.graphics.drawable.LayerDrawable bars = new android.graphics.drawable.LayerDrawable(
                new android.graphics.drawable.Drawable[]{track,
                        new android.graphics.drawable.ClipDrawable(fill, Gravity.START,
                                android.graphics.drawable.ClipDrawable.HORIZONTAL)});
        bars.setId(0, android.R.id.background);
        bars.setId(1, android.R.id.progress);
        progressBar.setProgressDrawable(bars);
        LinearLayout.LayoutParams pbLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 4));
        pbLp.bottomMargin = Ui.dp(this, 10);
        root.addView(progressBar, pbLp);

        list = new ListView(this);
        list.setDivider(null);
        list.setDividerHeight(0);
        list.setVerticalScrollBarEnabled(false);
        list.setOnScrollListener(new AbsListView.OnScrollListener() {
            @Override
            public void onScrollStateChanged(AbsListView view, int scrollState) {
                if (scrollState == SCROLL_STATE_IDLE) saveProgress();
            }

            @Override
            public void onScroll(AbsListView view, int first, int visible, int total) {
                updateProgress(first, total);
            }
        });
        list.setOnItemLongClickListener((parent, view, position, id) -> {
            int ayah = position - (hasBismillahHeader ? 1 : 0) + 1;
            if (ayah >= 1) shareVerse(ayah);
            return true;
        });
        root.addView(list, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);
        Ui.applySystemBarInsets(root);

        reload();
            Ui.animateImportantControls(getWindow().getDecorView());
    }

    @Override
    protected void onPause() {
        super.onPause();
        saveProgress();
    }

    private void saveProgress() {
        if (adapter != null) {
            QuranRepository.setLastRead(this, surah, list.getFirstVisiblePosition());
        }
    }

    private void changeSize(int delta) {
        QuranRepository.setArabicSp(this, QuranRepository.getArabicSp(this) + delta);
        if (adapter != null) {
            int keep = list.getFirstVisiblePosition();
            adapter.notifyDataSetChanged();
            list.setSelection(keep);
        }
    }

    private void reload() {
        final String lang = QuranRepository.getLang(this);
        txtLang.setText(QuranRepository.pillLabel(this, lang));
        final int keep = adapter == null ? startPos : list.getFirstVisiblePosition();

        QuranRepository.load(this, lang, () -> {
            if (!QuranRepository.arabicReady()) {
                Toast.makeText(this, R.string.quran_load_failed, Toast.LENGTH_LONG).show();
                finish();
                return;
            }
            if (!QuranRepository.NONE.equals(lang) && !QuranRepository.hasTranslation()) {
                Toast.makeText(this, R.string.quran_translation_missing, Toast.LENGTH_LONG).show();
            }
            txtCaption.setText(getString(R.string.quran_reader_caption, QuranRepository.verseCount(surah)));
            if (adapter == null) {
                adapter = new VerseAdapter();
                list.setAdapter(adapter);
            } else {
                adapter.notifyDataSetChanged();
            }
            list.setSelection(keep);
        });
    }

    private String arabicFor(int ayah) {
        String ar = QuranRepository.arabicVerse(surah, ayah);
        if (ayah == 1 && hasBismillahHeader) ar = QuranRepository.stripBismillah(ar);
        return ar;
    }

    private void shareVerse(int ayah) {
        String tr = QuranRepository.translationVerse(surah, ayah);
        String body = arabicFor(ayah) + "\n\n" + (tr != null ? tr + "\n\n" : "")
                + "\u2014 Quran " + QuranRepository.surahName(surah) + " " + surah + ":" + ayah
                + "\n\n" + getString(R.string.share_footer);
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_TEXT, body);
        startActivity(Intent.createChooser(send, getString(R.string.share_chooser)));
    }

    private void updateProgress(int first, int total) {
        if (txtProgress == null || total <= 0) return;
        int verse = Math.max(1, Math.min(QuranRepository.verseCount(surah), first - (hasBismillahHeader ? 1 : 0) + 1));
        int count = Math.max(1, QuranRepository.verseCount(surah));
        int percent = Math.min(100, Math.round(verse * 100f / count));
        txtProgress.setText("Reading progress  ·  Ayah " + verse + "/" + count + "  ·  " + percent + "%");
        if (progressBar != null) progressBar.setProgress(percent);
    }

    private void showAyahActions(int ayah) {
        String[] actions = {"Bookmark / remove bookmark", "Highlight this Ayah", "Word-by-word meaning", "Tafsir / explanation", "Share Ayah"};
        Ui.showActionSheet(this, QuranRepository.surahName(surah) + "  \u00B7  Ayah " + surah + ":" + ayah, actions,
                which -> {
                    if (which == 0) {
                        boolean added = QuranStudyStore.toggleBookmark(this, surah, ayah);
                        Toast.makeText(this, added ? "Ayah bookmarked" : "Bookmark removed", Toast.LENGTH_SHORT).show();
                        if (adapter != null) adapter.notifyDataSetChanged();
                    } else if (which == 1) showHighlightPicker(ayah);
                    else if (which == 2) showContentUnavailable("Word-by-word translation", "A verified Arabic word-alignment dataset is not included in this project yet. We will add it with its source and attribution before displaying word meanings.");
                    else if (which == 3) showContentUnavailable("Tafsir", "A verified Tafsir edition and its usage permission are required. No Tafsir text is bundled in this project yet, so no explanation will be invented.");
                    else shareVerse(ayah);
                });
    }

    private void showHighlightPicker(int ayah) {
        String[] labels = {"No highlight", "Soft yellow", "Soft green", "Soft blue", "Soft pink"};
        int[] colors = {0, 0xFFFFF2C6, 0xFFDDF1DF, 0xFFDCEBFA, 0xFFF8DFE5};
        Ui.showActionSheet(this, "Highlight Ayah " + surah + ":" + ayah, labels,
                which -> {
                    QuranStudyStore.setHighlight(this, surah, ayah, colors[which]);
                    if (adapter != null) adapter.notifyDataSetChanged();
                    Toast.makeText(this, which == 0 ? "Highlight cleared" : "Highlight saved", Toast.LENGTH_SHORT).show();
                });
    }

    private void showBookmarks() {
        java.util.List<String> items = new java.util.ArrayList<>(QuranStudyStore.bookmarks(this));
        java.util.Collections.sort(items, (x,y) -> {
            String[] a=x.split(":"); String[] b=y.split(":");
            int c=Integer.compare(Integer.parseInt(a[0]),Integer.parseInt(b[0]));
            return c != 0 ? c : Integer.compare(Integer.parseInt(a[1]),Integer.parseInt(b[1]));
        });
        if (items.isEmpty()) {
            new AlertDialog.Builder(this).setTitle("Saved Ayahs").setMessage("You have not bookmarked any Ayahs yet. Tap an Ayah and choose Bookmark.").setPositiveButton(android.R.string.ok,null).show();
            return;
        }
        String[] labels = new String[items.size()];
        for (int i=0;i<items.size();i++) {
            String[] p=items.get(i).split(":"); int s=Integer.parseInt(p[0]), a=Integer.parseInt(p[1]);
            labels[i]=s+":"+a+"  ·  "+QuranRepository.surahName(s);
        }
        Ui.showActionSheet(this, "Saved Ayahs ("+items.size()+")", labels, which -> {
                    String[] p=items.get(which).split(":"); int s=Integer.parseInt(p[0]), a=Integer.parseInt(p[1]);
                    if (s==surah) list.setSelection(a-1+(hasBismillahHeader?1:0));
                    else { Intent i=new Intent(this,QuranReaderActivity.class); i.putExtra(EXTRA_SURAH,s); i.putExtra(EXTRA_POS,a-1+(s != 1 && s != 9 ? 1 : 0)); startActivity(i); }
                });
    }

    private void showContentUnavailable(String title, String message) {
        new AlertDialog.Builder(this).setTitle(title).setMessage(message)
                .setPositiveButton(android.R.string.ok,null).show();
    }

    private final class VerseAdapter extends BaseAdapter {

        private final class Holder {
            TextView badge;
            TextView ref;
            TextView ar;
            TextView tr;
        }

        /** Inset card background so every ayah reads as its own soft card. */
        private android.graphics.drawable.Drawable cardBackground(QuranReaderActivity a, int fill) {
            android.graphics.drawable.Drawable d = Ui.ripple(a, Ui.round(a, fill,
                    ContextCompat.getColor(a, R.color.divider), 1, 20));
            return new android.graphics.drawable.InsetDrawable(d, 0, Ui.dp(a, 5), 0, Ui.dp(a, 5));
        }

        /** Legacy highlight colours were saved as light pastel ARGB ints; map them to theme-aware tones. */
        private int themedHighlight(QuranReaderActivity a, int saved) {
            if (saved == 0xFFFFF2C6) return ContextCompat.getColor(a, R.color.hl_yellow);
            if (saved == 0xFFDDF1DF) return ContextCompat.getColor(a, R.color.hl_green);
            if (saved == 0xFFDCEBFA) return ContextCompat.getColor(a, R.color.hl_blue);
            if (saved == 0xFFF8DFE5) return ContextCompat.getColor(a, R.color.hl_pink);
            return saved;
        }

        private int offset() {
            return hasBismillahHeader ? 1 : 0;
        }

        @Override
        public int getCount() {
            return QuranRepository.verseCount(surah) + offset();
        }

        @Override
        public Object getItem(int position) {
            return position;
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public int getViewTypeCount() {
            return 2;
        }

        @Override
        public int getItemViewType(int position) {
            return (hasBismillahHeader && position == 0) ? 0 : 1;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            if (getItemViewType(position) == 0) return bismillahView(convertView);
            return verseView(position - offset() + 1, convertView);
        }

        private View bismillahView(View convertView) {
            TextView t;
            if (convertView instanceof TextView) {
                t = (TextView) convertView;
            } else {
                t = new TextView(QuranReaderActivity.this);
                t.setGravity(Gravity.CENTER);
                t.setTextDirection(View.TEXT_DIRECTION_RTL);
                t.setTextColor(ContextCompat.getColor(QuranReaderActivity.this, R.color.gold));
                t.setPadding(0, Ui.dp(QuranReaderActivity.this, 14), 0, Ui.dp(QuranReaderActivity.this, 14));
                t.setBackground(new android.graphics.drawable.InsetDrawable(
                        Ui.round(QuranReaderActivity.this,
                                ContextCompat.getColor(QuranReaderActivity.this, R.color.gold_soft),
                                ContextCompat.getColor(QuranReaderActivity.this, R.color.gold_light), 1, 20),
                        0, Ui.dp(QuranReaderActivity.this, 4), 0, Ui.dp(QuranReaderActivity.this, 8)));
            }
            t.setTextSize(QuranRepository.getArabicSp(QuranReaderActivity.this));
            t.setText(QuranRepository.bismillah());
            return t;
        }

        private View verseView(int ayah, View convertView) {
            QuranReaderActivity a = QuranReaderActivity.this;
            Holder h;
            LinearLayout row = (LinearLayout) convertView;
            if (row == null) {
                row = new LinearLayout(a);
                row.setOrientation(LinearLayout.VERTICAL);
                row.setPadding(Ui.dp(a, 16), Ui.dp(a, 18), Ui.dp(a, 16), Ui.dp(a, 20));
                row.setBackground(cardBackground(a, ContextCompat.getColor(a, R.color.surface)));

                h = new Holder();
                LinearLayout top = new LinearLayout(a);
                top.setOrientation(LinearLayout.HORIZONTAL);
                top.setGravity(Gravity.CENTER_VERTICAL);
                h.badge = new TextView(a);
                h.badge.setGravity(Gravity.CENTER);
                h.badge.setTextSize(12);
                h.badge.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
                h.badge.setTextColor(ContextCompat.getColor(a, R.color.primary));
                h.badge.setBackgroundResource(R.drawable.bg_ayah_badge);
                h.badge.setIncludeFontPadding(false);
                LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(Ui.dp(a, 34), Ui.dp(a, 34));
                blp.rightMargin = Ui.dp(a, 10);
                top.addView(h.badge, blp);
                h.ref = new TextView(a);
                h.ref.setTextSize(12);
                h.ref.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
                h.ref.setTextColor(ContextCompat.getColor(a, R.color.gold));
                top.addView(h.ref, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                row.addView(top);

                h.ar = new TextView(a);
                h.ar.setGravity(Gravity.RIGHT);
                h.ar.setTextDirection(View.TEXT_DIRECTION_RTL);
                h.ar.setTextColor(ContextCompat.getColor(a, R.color.on_surface));
                h.ar.setLineSpacing(Ui.dp(a, 5), 1.35f);
                LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                alp.topMargin = Ui.dp(a, 14);
                row.addView(h.ar, alp);

                h.tr = new TextView(a);
                h.tr.setTextColor(ContextCompat.getColor(a, R.color.text_secondary));
                h.tr.setLineSpacing(Ui.dp(a, 3), 1.12f);
                LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                tlp.topMargin = Ui.dp(a, 14);
                row.addView(h.tr, tlp);
                row.setTag(h);
            } else {
                h = (Holder) row.getTag();
            }

            int arabicSp = QuranRepository.getArabicSp(a);
            h.badge.setText(String.valueOf(ayah));
            h.ref.setText(surah + ":" + ayah + (QuranStudyStore.isBookmarked(a, surah, ayah) ? "   ★ Saved" : ""));
            h.ar.setTextSize(arabicSp);
            h.ar.setText(arabicFor(ayah));
            int highlight = QuranStudyStore.highlight(a, surah, ayah);
            row.setBackground(cardBackground(a, highlight == 0
                    ? ContextCompat.getColor(a, R.color.surface)
                    : themedHighlight(a, highlight)));
            row.setOnClickListener(v -> showAyahActions(ayah));

            String tr = QuranRepository.translationVerse(surah, ayah);
            if (tr == null) {
                h.tr.setVisibility(View.GONE);
            } else {
                QuranRepository.Edition e = QuranRepository.edition(QuranRepository.getLang(a));
                boolean rtl = e != null && e.rtl;
                h.tr.setTextDirection(rtl ? View.TEXT_DIRECTION_RTL : View.TEXT_DIRECTION_LTR);
                h.tr.setGravity(rtl ? Gravity.RIGHT : Gravity.LEFT);
                h.tr.setTextSize(Math.max(14, Math.round(arabicSp * 0.6f)));
                h.tr.setText(tr);
                h.tr.setVisibility(View.VISIBLE);
            }
            return row;
        }
    }
}
