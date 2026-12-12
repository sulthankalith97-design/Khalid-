package com.deendaily.app;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.deendaily.app.databinding.ActivityFeaturesBinding;

/** All tools in one place: rounded tiles grouped by section. */
public class FeaturesActivity extends AppCompatActivity {

    private static final class Tile {
        final int label, icon;
        final Class<? extends Activity> target;

        Tile(int label, int icon, Class<? extends Activity> target) {
            this.label = label;
            this.icon = icon;
            this.target = target;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ActivityFeaturesBinding binding = ActivityFeaturesBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        BottomNav.attach(this, BottomNav.FEATURES);

        LinearLayout root = binding.featuresRoot;
        addSection(root, R.string.section_deen, new Tile[]{
                new Tile(R.string.tile_quran, R.drawable.ic_tile_quran, QuranActivity.class),
                new Tile(R.string.tile_listen, R.drawable.ic_tile_listen, AudioActivity.class),
                new Tile(R.string.tile_qibla, R.drawable.ic_tile_qibla, QiblaActivity.class),
                new Tile(R.string.tile_tasbeeh, R.drawable.ic_tile_tasbeeh, TasbeehActivity.class),
                new Tile(R.string.tile_adhkar, R.drawable.ic_tile_adhkar, AdhkarActivity.class),
                new Tile(R.string.tile_saved, R.drawable.ic_tile_saved, FavoritesActivity.class)});
        java.util.List<Tile> utility = new java.util.ArrayList<>();
        utility.add(new Tile(R.string.tile_tracker, R.drawable.ic_tile_tracker, TrackerActivity.class));
        utility.add(new Tile(R.string.tile_calendar, R.drawable.ic_tile_calendar, HijriCalendarActivity.class));
        utility.add(new Tile(R.string.tile_islamic, R.drawable.ic_tile_islamic, IslamicFeaturesActivity.class));
        // Hide the Store tile until the catalogue has at least one real product.
        if (!StoreRepository.load(this).items.isEmpty()) {
            utility.add(new Tile(R.string.tile_store, R.drawable.ic_tile_store, StoreActivity.class));
        }
        addSection(root, R.string.section_utility, utility.toArray(new Tile[0]));
        Ui.animateImportantControls(binding.getRoot());
    }

    private void addSection(LinearLayout root, int title, Tile[] tiles) {
        TextView header = new TextView(this);
        header.setText(title);
        header.setTextSize(18);
        header.setTypeface(android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD));
        header.setTextColor(ContextCompat.getColor(this, R.color.on_surface));
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.topMargin = Ui.dp(this, 8);
        hlp.bottomMargin = Ui.dp(this, 10);
        root.addView(header, hlp);

        for (int i = 0; i < tiles.length; i += 2) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rlp.bottomMargin = Ui.dp(this, 12);
            row.addView(tileView(tiles[i], true));
            if (i + 1 < tiles.length) {
                row.addView(tileView(tiles[i + 1], false));
            } else {
                View spacer = new View(this);
                spacer.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));
                row.addView(spacer);
            }
            root.addView(row, rlp);
        }
    }

    private View tileView(final Tile tile, boolean left) {
        int surface = ContextCompat.getColor(this, R.color.surface);
        int divider = ContextCompat.getColor(this, R.color.divider);

        FrameLayout card = new FrameLayout(this);
        card.setBackground(Ui.ripple(this, Ui.round(this, surface, divider, 1, 21)));
        card.setClickable(true);
        card.setPadding(Ui.dp(this, 17), Ui.dp(this, 16), Ui.dp(this, 17), Ui.dp(this, 16));
        card.setElevation(Ui.dp(this, 2));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Ui.dp(this, 112), 1f);
        if (left) lp.rightMargin = Ui.dp(this, 6); else lp.leftMargin = Ui.dp(this, 6);
        card.setLayoutParams(lp);

        ImageView icon = new ImageView(this);
        icon.setImageResource(tile.icon);
        icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        FrameLayout.LayoutParams ilp = new FrameLayout.LayoutParams(Ui.dp(this, 48), Ui.dp(this, 48),
                Gravity.TOP | Gravity.END);
        card.addView(icon, ilp);

        TextView label = new TextView(this);
        label.setText(tile.label);
        label.setTextSize(16);
        label.setTextColor(ContextCompat.getColor(this, R.color.on_surface));
        FrameLayout.LayoutParams tlp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.START);
        card.addView(label, tlp);

        card.setOnClickListener(v -> startActivity(new Intent(this, tile.target)));
        return card;
    }
}
