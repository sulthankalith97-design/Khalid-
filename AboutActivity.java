package com.deendaily.app;

import android.content.pm.PackageManager;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.deendaily.app.databinding.ActivityAboutBinding;

/** About screen: version, data sources and credits, and what the app does with your data. */
public class AboutActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ActivityAboutBinding binding = ActivityAboutBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Ui.applySystemBarInsets(binding.aboutRoot);

        binding.btnBack.setOnClickListener(v -> finish());
        binding.txtVersion.setText(getString(R.string.about_version, versionName()));
            Ui.animateImportantControls(getWindow().getDecorView());
    }

    private String versionName() {
        try {
            String v = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
            return v != null ? v : "";
        } catch (PackageManager.NameNotFoundException e) {
            return "";
        }
    }
}
