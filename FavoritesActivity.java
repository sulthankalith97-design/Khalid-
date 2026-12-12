package com.deendaily.app;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.deendaily.app.databinding.ActivityFavoritesBinding;
import com.deendaily.app.databinding.ItemFavoriteBinding;

import java.util.Set;

/** Lists the verses / hadith the user has saved with the heart button. */
public class FavoritesActivity extends AppCompatActivity {

    private ActivityFavoritesBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityFavoritesBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Ui.applySystemBarInsets(binding.favoritesRoot);

        binding.btnBack.setOnClickListener(v -> finish());
        refresh();
            Ui.animateImportantControls(getWindow().getDecorView());
    }

    private void refresh() {
        binding.listFavorites.removeAllViews();
        Set<String> favs = Prefs.getFavorites(this);
        LayoutInflater inflater = LayoutInflater.from(this);
        int shown = 0;

        for (VerseRepository.Verse v : VerseRepository.all()) {
            if (!favs.contains(v.key())) continue;
            shown++;

            ItemFavoriteBinding row = ItemFavoriteBinding.inflate(inflater, binding.listFavorites, false);
            row.txtKind.setText(VerseRepository.HADITH.equals(v.kind)
                    ? R.string.hadith_label : R.string.verse_label);
            row.txtItemText.setText(VerseRepository.body(this, v));
            row.txtItemRef.setText("— " + v.reference);
            row.btnItemShare.setOnClickListener(x -> share(v));
            row.btnItemRemove.setOnClickListener(x -> {
                Prefs.toggleFavorite(this, v.key());
                refresh();
            });
            binding.listFavorites.addView(row.getRoot());
        }

        binding.txtEmpty.setVisibility(shown == 0 ? View.VISIBLE : View.GONE);
    }

    private void share(VerseRepository.Verse v) {
        String body = VerseRepository.body(this, v) + "\n— " + v.reference + "\n\n" + getString(R.string.share_footer);
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_TEXT, body);
        startActivity(Intent.createChooser(send, getString(R.string.share_chooser)));
    }
}
