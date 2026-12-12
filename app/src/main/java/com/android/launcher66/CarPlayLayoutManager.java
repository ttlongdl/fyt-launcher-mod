package com.android.launcher66;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

/** Four equal vertical tiles; icon size follows the actual dock width and tile height. */
final class CarPlayLayoutManager extends LinearLayoutManager {
    CarPlayLayoutManager(Context context) { super(context, RecyclerView.VERTICAL, false); }
    @Override public boolean canScrollVertically() { return false; }
    @Override public void measureChildWithMargins(View child, int widthUsed, int heightUsed) {
        int w = Math.max(1, getWidth() - getPaddingLeft() - getPaddingRight());
        int h = Math.max(1, (getHeight() - getPaddingTop() - getPaddingBottom()) / CarPlayDock.APP_COUNT);
        ViewGroup.LayoutParams lp = child.getLayoutParams();
        lp.width = w;
        lp.height = h;
        ImageView icon = child.findViewById(R.id.cycler_app_icon);
        if (icon != null) {
            int size = Math.max(1, Math.round(Math.min(w, h) * .82f));
            ViewGroup.LayoutParams ip = icon.getLayoutParams();
            ip.width = size;
            ip.height = size;
        }
        super.measureChildWithMargins(child, widthUsed, heightUsed);
    }
}
