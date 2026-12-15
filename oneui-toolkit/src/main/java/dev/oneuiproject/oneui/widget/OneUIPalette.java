package dev.oneuiproject.oneui.widget;

import android.content.Context;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;

import dev.oneuiproject.oneui.design.R;

final class OneUIPalette {
    static final int BACKGROUND = android.R.attr.colorBackground;
    static final int FOREGROUND = android.R.attr.textColorPrimary;
    static final int OUTLINE = android.R.attr.textColorSecondary;
    static final int PRIMARY = android.R.attr.colorAccent;

    private OneUIPalette() { }

    static Context wrap(Context context, AttributeSet attrs) {
        return context;
    }

    static int color(Context context, int resource) {
        return context.getColor(resource);
    }

    static int secondaryText(Context context) {
        return color(context, R.color.oui_floating_nav_secondary);
    }

    static int get(Context context, int role) {
        TypedValue value = new TypedValue();
        if (!context.getTheme().resolveAttribute(role, value, true)) {
            return color(context, R.color.oui_primary_text_color);
        }
        if (value.resourceId != 0) {
            return context.getColorStateList(value.resourceId).getDefaultColor();
        }
        return value.data;
    }

    static void observe(View view, Runnable refresh) {
        view.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View attached) { refresh.run(); }
            @Override public void onViewDetachedFromWindow(View detached) { }
        });
    }
}
