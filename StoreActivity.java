package com.deendaily.app;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.deendaily.app.databinding.ActivityStoreBinding;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

/** Store: affiliate links grouped by category. The catalogue comes from assets/store/store.json. */
public class StoreActivity extends AppCompatActivity {

    private static final String STATE_SELECTED = "store_selected";

    /** Compact tiles: fixed height so every card in the grid is the same small size. */
    private static final int CARD_HEIGHT_DP = 150;
    /** Set to true to also show the description (the tiles then need more height, see CARD_HEIGHT_DP). */
    private static final boolean SHOW_DESCRIPTION = false;

    private ActivityStoreBinding binding;
    private StoreRepository.Catalog catalog;
    private MaterialButton[] chips;
    private int selected = 0; // 0 = All, otherwise index + 1 into catalog.categories

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityStoreBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Ui.applySystemBarInsets(binding.storeRoot);
        binding.btnBack.setOnClickListener(v -> finish());

        if (savedInstanceState != null) selected = savedInstanceState.getInt(STATE_SELECTED, 0);

        catalog = StoreRepository.load(this);
        buildChips();
        render();

        // Picks up a newer online copy (only if StoreRepository.REMOTE_URL is set)
        StoreRepository.refresh(this, () -> {
            if (isFinishing() || isDestroyed()) return;
            catalog = StoreRepository.load(this);
            buildChips();
            render();
        });
            Ui.animateImportantControls(getWindow().getDecorView());
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_SELECTED, selected);
    }

    private void buildChips() {
        binding.categoryBar.removeAllViews();
        int n = catalog.categories.size() + 1;
        if (selected >= n) selected = 0;
        chips = new MaterialButton[n];
        for (int i = 0; i < n; i++) {
            final int index = i;
            MaterialButton b = new MaterialButton(this, null,
                    com.google.android.material.R.attr.materialButtonOutlinedStyle);
            if (i == 0) {
                b.setText(R.string.store_all);
            } else {
                StoreRepository.Category cat = catalog.categories.get(i - 1);
                b.setText(Lang.pick(this, cat.name, cat.nameTa, " · "));
            }
            b.setAllCaps(false);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(Ui.dp(this, 8));
            b.setLayoutParams(lp);
            b.setOnClickListener(v -> {
                selected = index;
                render();
            });
            chips[i] = b;
            binding.categoryBar.addView(b);
        }
        binding.categoryBar.setVisibility(n <= 1 ? View.GONE : View.VISIBLE);
    }

    private void render() {
        for (int i = 0; i < chips.length; i++) {
            chips[i].setChecked(false);
            chips[i].setAlpha(i == selected ? 1f : 0.6f);
            chips[i].setTypeface(null, i == selected
                    ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
        }

        String wanted = selected == 0 ? null : catalog.categories.get(selected - 1).id;
        List<StoreRepository.Item> shown = new ArrayList<>();
        for (StoreRepository.Item item : catalog.items) {
            if (wanted == null || wanted.equals(item.category)) shown.add(item);
        }

        // Grid: two cards per row
        binding.listStore.removeAllViews();
        for (int i = 0; i < shown.size(); i += 2) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rlp.bottomMargin = Ui.dp(this, 12);
            row.addView(itemView(shown.get(i), true));
            if (i + 1 < shown.size()) {
                row.addView(itemView(shown.get(i + 1), false));
            } else {
                View spacer = new View(this);
                spacer.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));
                row.addView(spacer);
            }
            binding.listStore.addView(row, rlp);
        }
        binding.txtEmpty.setVisibility(shown.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private View itemView(final StoreRepository.Item item, boolean left) {
        int surface = ContextCompat.getColor(this, R.color.surface);
        int divider = ContextCompat.getColor(this, R.color.divider);
        int primary = ContextCompat.getColor(this, R.color.primary);
        int muted = ContextCompat.getColor(this, R.color.text_muted);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.setBackground(Ui.ripple(this, Ui.round(this, surface, divider, 1, 20)));
        card.setClickable(true);
        card.setPadding(Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 12));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                0, Ui.dp(this, SHOW_DESCRIPTION ? CARD_HEIGHT_DP + 40 : CARD_HEIGHT_DP), 1f);
        if (left) clp.rightMargin = Ui.dp(this, 6); else clp.leftMargin = Ui.dp(this, 6);
        card.setLayoutParams(clp);

        // Emoji in a soft green circle
        TextView icon = new TextView(this);
        icon.setText(item.icon.isEmpty() ? "\uD83D\uDECD\uFE0F" : item.icon);
        icon.setTextSize(22);
        icon.setGravity(Gravity.CENTER);
        icon.setBackground(Ui.round(this, (primary & 0x00FFFFFF) | 0x26000000, 0, 0, 22));
        icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        card.addView(icon, new LinearLayout.LayoutParams(Ui.dp(this, 44), Ui.dp(this, 44)));

        TextView title = new TextView(this);
        title.setText(Lang.pick(this, item.title, item.titleTa, "\n"));
        title.setTextSize(14);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setTextColor(ContextCompat.getColor(this, R.color.on_surface));
        title.setGravity(Gravity.CENTER);
        title.setMaxLines(2);
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = Ui.dp(this, 8);
        card.addView(title, tlp);

        String descText = Lang.pick(this, item.desc, item.descTa, "\n");
        if (SHOW_DESCRIPTION && !descText.isEmpty()) {
            TextView desc = new TextView(this);
            desc.setText(descText);
            desc.setTextSize(11);
            desc.setTextColor(muted);
            desc.setGravity(Gravity.CENTER);
            desc.setMaxLines(2);
            desc.setEllipsize(android.text.TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            dlp.topMargin = Ui.dp(this, 4);
            card.addView(desc, dlp);
        }

        // Pushes the "View on ..." line to the bottom so both cards in a row line up
        View filler = new View(this);
        card.addView(filler, new LinearLayout.LayoutParams(1, 0, 1f));

        TextView action = new TextView(this);
        action.setText(item.store.isEmpty()
                ? getString(R.string.store_view) : getString(R.string.store_view_on, item.store));
        action.setTextSize(12);
        action.setTypeface(null, android.graphics.Typeface.BOLD);
        action.setTextColor(primary);
        action.setGravity(Gravity.CENTER);
        action.setMaxLines(1);
        action.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        alp.topMargin = Ui.dp(this, 6);
        card.addView(action, alp);

        card.setOnClickListener(v -> openLink(item.url));
        return card;
    }

    private void openLink(String url) {
        if (!StoreRepository.isSafeUrl(url)) return;
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, R.string.store_no_browser, Toast.LENGTH_SHORT).show();
        }
    }
}
