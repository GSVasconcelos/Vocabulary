package com.example.vocabulary.ui.activity;

import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.vocabulary.ui.util.LocaleManager;
import com.example.vocabulary.ui.util.ThemeManager;
import com.example.vocabulary.ui.util.WindowInsetsHelper;

public abstract class BaseActivity extends AppCompatActivity {

    private String appliedThemeKey;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        appliedThemeKey = ThemeManager.getSavedTheme(this);
        ThemeManager.applyTheme(this);
        LocaleManager.init(this);
        super.onCreate(savedInstanceState);
        WindowInsetsHelper.configureSystemBars(this, appliedThemeKey);
    }

    @Override
    protected void onResume() {
        super.onResume();
        String currentThemeKey = ThemeManager.getSavedTheme(this);
        if (appliedThemeKey != null && !appliedThemeKey.equals(currentThemeKey)) {
            recreate();
        }
    }
}
