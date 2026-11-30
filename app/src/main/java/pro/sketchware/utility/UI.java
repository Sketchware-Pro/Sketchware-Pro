package pro.sketchware.utility;

import android.animation.ObjectAnimator;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Resources;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.transition.AutoTransition;
import android.transition.TransitionManager;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.DrawableRes;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.bumptech.glide.Glide;

import java.util.List;

import pro.sketchware.R;

public class UI {
    public static void loadImageFromUrl(ImageView image, String url) {
        Glide.with(image.getContext()).load(url).into(image);
    }

    public static void advancedCorners(View view, int color) {
        GradientDrawable gd = new GradientDrawable();
        gd.setCornerRadii(new float[]{0, 0, 30, 30, 30, 30, 0, 0});
        gd.setColor(color);
        view.setBackground(gd);
    }

    public static void shadAnim(View view, String propertyName, double value, double duration) {
        ObjectAnimator anim = new ObjectAnimator();
        anim.setTarget(view);
        anim.setPropertyName(propertyName);
        anim.setFloatValues((float) value);
        anim.setDuration((long) duration);
        anim.start();
    }

    public static void animateLayoutChanges(ViewGroup view) {
        AutoTransition autoTransition = new AutoTransition();
        autoTransition.setDuration(300);
        TransitionManager.beginDelayedTransition(view, autoTransition);
    }

    public static void rippleRound(View view, int focus, int pressed, double round) {
        GradientDrawable GG = new GradientDrawable();
        GG.setCornerRadius((float) round);
        GG.setColor(focus);
        RippleDrawable RE = new RippleDrawable(new ColorStateList(new int[][]{new int[]{}}, new int[]{pressed}), GG, null);
        view.setBackground(RE);
    }

    public static void addSystemWindowInsetToPadding(View view, boolean left, boolean top, boolean right, boolean bottom) {
        addSystemWindowInsetToPadding(view, left, top, right, bottom, false);
    }

    /**
     * Same as {@link #addSystemWindowInsetToPadding(View, boolean, boolean, boolean, boolean)},
     * but when {@code ime} is true the bottom padding also accounts for the IME (keyboard) inset.
     */
    public static void addSystemWindowInsetToPadding(View view, boolean left, boolean top, boolean right, boolean bottom, boolean ime) {
        int initialLeft = view.getPaddingLeft();
        int initialTop = view.getPaddingTop();
        int initialRight = view.getPaddingRight();
        int initialBottom = view.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(view, (v, windowInsets) -> {
            Insets systemInsets = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            Insets navInsets = windowInsets.getInsets(WindowInsetsCompat.Type.navigationBars() | WindowInsetsCompat.Type.displayCutout());
            Insets imeInsets = windowInsets.getInsets(WindowInsetsCompat.Type.ime());
            /* The keyboard can be reported as part of the bottom system inset even when
             * no IME inset was requested. Clamp the non-IME bottom to the real nav bar. */
            int bottomInset = ime ? Math.max(systemInsets.bottom, imeInsets.bottom)
                    : nonImeBottomInset(view, navInsets.bottom);
            view.setPadding(
                    initialLeft + (left ? systemInsets.left : 0),
                    initialTop + (top ? systemInsets.top : 0),
                    initialRight + (right ? systemInsets.right : 0),
                    initialBottom + (bottom ? bottomInset : 0)
            );
            /* Padding affects measurement; request a layout so scroll bounds stay in sync. */
            view.requestLayout();
            return windowInsets;
        });
    }

    /** Keeps the keyboard out of the bottom inset when the IME was not requested. */
    private static int nonImeBottomInset(View view, int reportedBottom) {
        int navBarHeight = 0;
        try {
            int resourceId = view.getResources().getIdentifier("navigation_bar_height", "dimen", "android");
            if (resourceId > 0) {
                navBarHeight = view.getResources().getDimensionPixelSize(resourceId);
            }
        } catch (Resources.NotFoundException ignored) {
        }
        if (navBarHeight > 0 && reportedBottom > navBarHeight * 2) return navBarHeight;
        return reportedBottom;
    }

    public static void addSystemWindowInsetToMargin(View view, boolean left, boolean top, boolean right, boolean bottom) {
        addSystemWindowInsetToMargin(view, left, top, right, bottom, false);
    }

    /**
     * Same as {@link #addSystemWindowInsetToMargin(View, boolean, boolean, boolean, boolean)},
     * but when {@code ime} is true the bottom margin also accounts for the IME (keyboard) inset.
     * Needed in edge-to-edge windows, which are not resized when the soft keyboard appears:
     * without this, content behind the keyboard keeps its full height and popups anchored
     * inside it (e.g. Sora's auto-completion) render over the keyboard.
     */
    public static void addSystemWindowInsetToMargin(View view, boolean left, boolean top, boolean right, boolean bottom, boolean ime) {
        ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) view.getLayoutParams();
        int initialLeft = params.leftMargin;
        int initialTop = params.topMargin;
        int initialRight = params.rightMargin;
        int initialBottom = params.bottomMargin;

        ViewCompat.setOnApplyWindowInsetsListener(view, (v, windowInsets) -> {
            Insets systemInsets = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            Insets navInsets = windowInsets.getInsets(WindowInsetsCompat.Type.navigationBars() | WindowInsetsCompat.Type.displayCutout());
            Insets imeInsets = windowInsets.getInsets(WindowInsetsCompat.Type.ime());
            // When the keyboard is shown the IME inset covers (and exceeds) the nav bar
            // inset, so take the max instead of summing. Otherwise use the nav bar only.
            int bottomInset = ime ? Math.max(systemInsets.bottom, imeInsets.bottom)
                    : nonImeBottomInset(view, navInsets.bottom);
            params.setMargins(
                    initialLeft + (left ? systemInsets.left : 0),
                    initialTop + (top ? systemInsets.top : 0),
                    initialRight + (right ? systemInsets.right : 0),
                    initialBottom + (bottom ? bottomInset : 0)
            );
            view.requestLayout();
            return windowInsets;
        });
    }

    @DrawableRes
    public static <T> int getShapedBackgroundForList(List<T> list, int position) {
        if (list.size() == 1) {
            return R.drawable.shape_alone;
        } else if (position == 0) {
            return R.drawable.shape_top;
        } else if (position == list.size() - 1) {
            return R.drawable.shape_bottom;
        } else {
            return R.drawable.shape_middle;
        }
    }

    @SuppressLint("DiscouragedApi, InternalInsetResource")
    public static int getStatusBarHeight(Context ctx) {
        int result = 0;
        int resourceId = ctx.getResources().getIdentifier("status_bar_height", "dimen", "android");
        if (resourceId > 0) {
            result = ctx.getResources().getDimensionPixelSize(resourceId);
        }
        return result;
    }
}
