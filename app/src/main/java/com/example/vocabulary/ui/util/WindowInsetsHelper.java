package com.example.vocabulary.ui.util;

import android.app.Activity;
import android.graphics.Color;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

/**
 * Utilitário para tornar as telas responsivas às barras do sistema
 * (barra de status/notificações, barra de navegação e teclado virtual).
 */
public class WindowInsetsHelper {

    public static void configureSystemBars(Activity activity, String themeKey) {
        Window window = activity.getWindow();
        WindowCompat.setDecorFitsSystemWindows(window, false);

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            window.setStatusBarColor(Color.TRANSPARENT);
            window.setNavigationBarColor(Color.TRANSPARENT);
        }

        View decorView = window.getDecorView();
        WindowInsetsControllerCompat controller = WindowCompat.getInsetsController(window, decorView);
        if (controller != null) {
            // Todos os temas usam toolbar escura/saturada com texto claro no topo
            controller.setAppearanceLightStatusBars(false);
            // Barra de navegação clara nos temas Claro e Café; escura no tema Drácula
            boolean isLightNav = !ThemeManager.THEME_DRACULA.equals(themeKey);
            controller.setAppearanceLightNavigationBars(isLightNav);
        }
    }

    public static void applyTopBarInsets(View appBarView) {
        final int initialLeft = appBarView.getPaddingLeft();
        final int initialTop = appBarView.getPaddingTop();
        final int initialRight = appBarView.getPaddingRight();
        final int initialBottom = appBarView.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(appBarView, (v, windowInsets) -> {
            Insets insets = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout()
            );
            v.setPadding(
                    initialLeft + insets.left,
                    initialTop + insets.top,
                    initialRight + insets.right,
                    initialBottom
            );
            return windowInsets;
        });
        ViewCompat.requestApplyInsets(appBarView);
    }

    public static void applyBottomScrollInsets(View scrollableView) {
        final int initialLeft = scrollableView.getPaddingLeft();
        final int initialTop = scrollableView.getPaddingTop();
        final int initialRight = scrollableView.getPaddingRight();
        final int initialBottom = scrollableView.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(scrollableView, (v, windowInsets) -> {
            Insets bars = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout()
            );
            Insets ime = windowInsets.getInsets(WindowInsetsCompat.Type.ime());
            int bottomInset = Math.max(bars.bottom, ime.bottom);

            v.setPadding(
                    initialLeft + bars.left,
                    initialTop,
                    initialRight + bars.right,
                    initialBottom + bottomInset
            );
            return windowInsets;
        });
        ViewCompat.requestApplyInsets(scrollableView);
    }

    public static void applyFabInsets(View fabView) {
        ViewGroup.LayoutParams lp = fabView.getLayoutParams();
        if (!(lp instanceof ViewGroup.MarginLayoutParams)) {
            return;
        }
        ViewGroup.MarginLayoutParams mlp = (ViewGroup.MarginLayoutParams) lp;
        final int initialLeft = mlp.leftMargin;
        final int initialTop = mlp.topMargin;
        final int initialRight = mlp.rightMargin;
        final int initialBottom = mlp.bottomMargin;

        ViewCompat.setOnApplyWindowInsetsListener(fabView, (v, windowInsets) -> {
            Insets bars = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout()
            );
            ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) v.getLayoutParams();
            params.leftMargin = initialLeft + bars.left;
            params.topMargin = initialTop;
            params.rightMargin = initialRight + bars.right;
            params.bottomMargin = initialBottom + bars.bottom;
            v.setLayoutParams(params);
            return windowInsets;
        });
        ViewCompat.requestApplyInsets(fabView);
    }
}
