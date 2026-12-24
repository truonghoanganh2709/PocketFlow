package com.example.pocketflow.util;

import android.view.View;
import android.view.ViewGroup;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

/**
 * Xử lý WindowInsets (status bar, camera cutout, navigation bar) để nội dung không bị che khuất.
 */
public final class EdgeToEdgeUtils {

    private EdgeToEdgeUtils() {
    }

    public static void applySystemBarInsets(
            AppCompatActivity activity,
            View topHeaderView,
            View bottomScrollView,
            View fabView
    ) {
        WindowCompat.setDecorFitsSystemWindows(activity.getWindow(), false);

        View decorView = activity.getWindow().getDecorView();
        WindowInsetsControllerCompat controller =
                new WindowInsetsControllerCompat(activity.getWindow(), decorView);
        controller.setAppearanceLightStatusBars(false);
        controller.setAppearanceLightNavigationBars(false);

        final int initialHeaderPaddingLeft = topHeaderView != null ? topHeaderView.getPaddingLeft() : 0;
        final int initialHeaderPaddingTop = topHeaderView != null ? topHeaderView.getPaddingTop() : 0;
        final int initialHeaderPaddingRight = topHeaderView != null ? topHeaderView.getPaddingRight() : 0;
        final int initialHeaderPaddingBottom = topHeaderView != null ? topHeaderView.getPaddingBottom() : 0;

        final int initialScrollPaddingLeft = bottomScrollView != null ? bottomScrollView.getPaddingLeft() : 0;
        final int initialScrollPaddingTop = bottomScrollView != null ? bottomScrollView.getPaddingTop() : 0;
        final int initialScrollPaddingRight = bottomScrollView != null ? bottomScrollView.getPaddingRight() : 0;
        final int initialScrollPaddingBottom = bottomScrollView != null ? bottomScrollView.getPaddingBottom() : 0;

        final int initialFabBottomMargin;
        if (fabView != null && fabView.getLayoutParams() instanceof ViewGroup.MarginLayoutParams) {
            initialFabBottomMargin = ((ViewGroup.MarginLayoutParams) fabView.getLayoutParams()).bottomMargin;
        } else {
            initialFabBottomMargin = 0;
        }

        ViewCompat.setOnApplyWindowInsetsListener(decorView, (v, windowInsets) -> {
            Insets insets = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout()
            );

            if (topHeaderView != null) {
                topHeaderView.setPadding(
                        initialHeaderPaddingLeft + insets.left,
                        initialHeaderPaddingTop + insets.top,
                        initialHeaderPaddingRight + insets.right,
                        initialHeaderPaddingBottom
                );
            }

            if (bottomScrollView != null) {
                bottomScrollView.setPadding(
                        initialScrollPaddingLeft + insets.left,
                        initialScrollPaddingTop,
                        initialScrollPaddingRight + insets.right,
                        initialScrollPaddingBottom + insets.bottom
                );
            }

            if (fabView != null && fabView.getLayoutParams() instanceof ViewGroup.MarginLayoutParams) {
                ViewGroup.MarginLayoutParams params =
                        (ViewGroup.MarginLayoutParams) fabView.getLayoutParams();
                params.bottomMargin = initialFabBottomMargin + insets.bottom;
                fabView.setLayoutParams(params);
            }

            return windowInsets;
        });

        ViewCompat.requestApplyInsets(decorView);
    }

    /**
     * Dành cho màn hình có BottomNavigationView: tránh bị nhân đôi padding dưới của Material.
     */
    public static void applySystemBarInsetsWithBottomNav(
            AppCompatActivity activity,
            View topHeaderView,
            View bottomNavView
    ) {
        WindowCompat.setDecorFitsSystemWindows(activity.getWindow(), false);

        View decorView = activity.getWindow().getDecorView();
        WindowInsetsControllerCompat controller =
                new WindowInsetsControllerCompat(activity.getWindow(), decorView);
        controller.setAppearanceLightStatusBars(false);
        controller.setAppearanceLightNavigationBars(false);

        final int initialHeaderPaddingLeft = topHeaderView != null ? topHeaderView.getPaddingLeft() : 0;
        final int initialHeaderPaddingTop = topHeaderView != null ? topHeaderView.getPaddingTop() : 0;
        final int initialHeaderPaddingRight = topHeaderView != null ? topHeaderView.getPaddingRight() : 0;
        final int initialHeaderPaddingBottom = topHeaderView != null ? topHeaderView.getPaddingBottom() : 0;

        final int initialNavPaddingLeft = bottomNavView != null ? bottomNavView.getPaddingLeft() : 0;
        final int initialNavPaddingTop = bottomNavView != null ? bottomNavView.getPaddingTop() : 0;
        final int initialNavPaddingRight = bottomNavView != null ? bottomNavView.getPaddingRight() : 0;
        final int initialNavPaddingBottom = bottomNavView != null ? bottomNavView.getPaddingBottom() : 0;

        ViewCompat.setOnApplyWindowInsetsListener(decorView, (v, windowInsets) -> {
            Insets insets = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout()
            );

            if (topHeaderView != null) {
                topHeaderView.setPadding(
                        initialHeaderPaddingLeft + insets.left,
                        initialHeaderPaddingTop + insets.top,
                        initialHeaderPaddingRight + insets.right,
                        initialHeaderPaddingBottom
                );
            }

            if (bottomNavView != null) {
                bottomNavView.setPadding(
                        initialNavPaddingLeft + insets.left,
                        initialNavPaddingTop,
                        initialNavPaddingRight + insets.right,
                        initialNavPaddingBottom + insets.bottom
                );
            }

            return WindowInsetsCompat.CONSUMED;
        });

        ViewCompat.requestApplyInsets(decorView);
    }
}
