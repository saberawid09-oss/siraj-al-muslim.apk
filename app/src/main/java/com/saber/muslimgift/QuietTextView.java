package com.saber.muslimgift;

import android.content.Context;
import android.util.AttributeSet;
import android.view.accessibility.AccessibilityEvent;
import android.widget.TextView;

public class QuietTextView extends TextView {
    public QuietTextView(Context context) { super(context); }
    public QuietTextView(Context context, AttributeSet attrs) { super(context, attrs); }

    @Override
    public void sendAccessibilityEvent(int eventType) {
        if (eventType == AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED
                || eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED) return;
        super.sendAccessibilityEvent(eventType);
    }
}
