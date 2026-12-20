package com.saber.muslimgift;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.os.Build;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.content.Intent;
import java.util.ArrayList;
import java.util.List;

public class SaberScreenReaderService extends AccessibilityService {
    private static volatile SaberScreenReaderService active;
    private String lastSpoken = "";
    private long lastSpokenAt = 0;
    private final List<AccessibilityNodeInfo> navNodes = new ArrayList<>();
    private int navIndex = -1;

    public static SaberScreenReaderService activeInstance() { return active; }

    public void moveToNextPublic() { moveNext(1); }

    public void readAllPublic() { readAll(); }

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        active = this;
        AccessibilityServiceInfo info = getServiceInfo();
        if (info == null) info = new AccessibilityServiceInfo();
        info.eventTypes = AccessibilityEvent.TYPE_VIEW_FOCUSED
                | AccessibilityEvent.TYPE_VIEW_CLICKED
                | AccessibilityEvent.TYPE_VIEW_SELECTED
                | AccessibilityEvent.TYPE_VIEW_LONG_CLICKED
                | AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED
                | AccessibilityEvent.TYPE_VIEW_SCROLLED
                | AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
                | AccessibilityEvent.TYPE_WINDOWS_CHANGED
                | AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED
                | AccessibilityEvent.TYPE_NOTIFICATION_STATE_CHANGED;
        info.feedbackType = AccessibilityServiceInfo.FEEDBACK_SPOKEN | AccessibilityServiceInfo.FEEDBACK_HAPTIC | AccessibilityServiceInfo.FEEDBACK_AUDIBLE;
        info.flags |= AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS
                | AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS
                | AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS;
        if (Build.VERSION.SDK_INT >= 16) info.flags |= AccessibilityServiceInfo.FLAG_REQUEST_TOUCH_EXPLORATION_MODE;
        if (Build.VERSION.SDK_INT >= 18) info.flags |= AccessibilityServiceInfo.FLAG_REQUEST_ENHANCED_WEB_ACCESSIBILITY;
        if (Build.VERSION.SDK_INT >= 21) info.flags |= AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS;
        info.notificationTimeout = 80;
        setServiceInfo(info);
        speakOnce("صابر سكرين ليدر جاهز. استخدم مفاتيح الصوت للتنقل بين العناصر، أو مفاتيح الوسائط للتحكم.", true);
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null) return;
        Prefs p = new Prefs(this);
        if (!p.getBoolean("saber_sr_enabled", true)) return;
        int type = event.getEventType();
        String text = null;

        if (type == AccessibilityEvent.TYPE_VIEW_SCROLLED) {
            if (!p.getBoolean("saber_sr_scroll", true)) return;
            text = "تم التمرير";
            if (Build.VERSION.SDK_INT >= 16) {
                if (event.getScrollDeltaX() > 0) text = "تمرير يمين";
                else if (event.getScrollDeltaX() < 0) text = "تمرير يسار";
                else if (event.getScrollDeltaY() > 0) text = "تمرير أسفل";
                else if (event.getScrollDeltaY() < 0) text = "تمرير أعلى";
            }
            clearNav();
        } else if (type == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED || type == AccessibilityEvent.TYPE_WINDOWS_CHANGED) {
            clearNav();
            if (!p.getBoolean("saber_sr_window", true)) return;
            CharSequence t = event.getText() != null && !event.getText().isEmpty() ? event.getText().get(0) : null;
            if (t != null) text = t.toString();
            if ((text == null || text.trim().isEmpty()) && event.getContentDescription() != null) text = event.getContentDescription().toString();
            if (text != null && !text.trim().isEmpty()) text = "نافذة: " + text;
        } else if (type == AccessibilityEvent.TYPE_NOTIFICATION_STATE_CHANGED) {
            if (event.getText() != null && !event.getText().isEmpty()) text = join(event);
        } else if (type == AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED) {
            AccessibilityNodeInfo src = event.getSource();
            if (src != null) {
                try {
                    if (src.isFocused() || (Build.VERSION.SDK_INT >= 16 && src.isAccessibilityFocused())) {
                        CharSequence cs = event.getText() != null && !event.getText().isEmpty() ? event.getText().get(0) : src.getText();
                        if (cs != null) text = cs.toString();
                    }
                } finally { recycle(src); }
            }
        } else if (type == AccessibilityEvent.TYPE_VIEW_FOCUSED || type == AccessibilityEvent.TYPE_VIEW_SELECTED || type == AccessibilityEvent.TYPE_VIEW_CLICKED || type == AccessibilityEvent.TYPE_VIEW_LONG_CLICKED) {
            if ((type == AccessibilityEvent.TYPE_VIEW_FOCUSED || type == AccessibilityEvent.TYPE_VIEW_SELECTED) && !p.getBoolean("saber_sr_focus", true)) return;
            text = bestText(event, p.getBoolean("saber_sr_hints", true));
            if (type == AccessibilityEvent.TYPE_VIEW_CLICKED && text != null) text = "تم الضغط: " + text;
            if (type == AccessibilityEvent.TYPE_VIEW_LONG_CLICKED && text != null) text = "ضغط مطول: " + text;
        } else if (type == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED) {
            clearNav();
            return;
        } else {
            return;
        }

        if (text == null) return;
        text = text.replace('\n', ' ').trim();
        if (text.isEmpty()) return;
        if (text.length() > 250) text = text.substring(0, 250);
        speakOnce(text, type == AccessibilityEvent.TYPE_VIEW_CLICKED || type == AccessibilityEvent.TYPE_VIEW_LONG_CLICKED);
    }

    @Override
    protected boolean onKeyEvent(KeyEvent event) {
        Prefs p = new Prefs(this);
        if (!p.getBoolean("saber_sr_enabled", true) || !p.getBoolean("saber_sr_keys", false)) return super.onKeyEvent(event);
        if (event.getAction() != KeyEvent.ACTION_DOWN) return false;
        if (AdhanPlayer.isPlaying()) return false;
        int keyCode = event.getKeyCode();
        if (keyCode == KeyEvent.KEYCODE_VOLUME_DOWN || keyCode == KeyEvent.KEYCODE_MEDIA_NEXT) { moveNext(1); return true; }
        if (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_MEDIA_PREVIOUS) { moveNext(-1); return true; }
        if (keyCode == KeyEvent.KEYCODE_MEDIA_PLAY || keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER) { activateCurrent(); return true; }
        if (keyCode == KeyEvent.KEYCODE_MEDIA_STOP || keyCode == KeyEvent.KEYCODE_MEDIA_PAUSE) { try { ScreenReaderTts.stop(); } catch (Exception ignored) {} return true; }
        if (keyCode == KeyEvent.KEYCODE_HEADSETHOOK) { readAll(); return true; }
        return super.onKeyEvent(event);
    }

    private void moveNext(int delta) {
        buildNav();
        if (navNodes.isEmpty()) { speakOnce("لا توجد عناصر للتنقل", true); return; }
        if (navIndex < 0 || navIndex >= navNodes.size()) navIndex = 0;
        else navIndex = (navIndex + delta + navNodes.size()) % navNodes.size();
        AccessibilityNodeInfo node = navNodes.get(navIndex);
        if (node == null) return;
        if (Build.VERSION.SDK_INT >= 16) node.performAction(AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS);
        try { node.performAction(AccessibilityNodeInfo.ACTION_FOCUS); } catch (Exception ignored) {}
        String text = describeNode(node);
        if (text != null && !text.trim().isEmpty()) speakOnce(text, true);
        else speakOnce("عنصر " + (navIndex + 1) + " من " + navNodes.size(), true);
    }

    private void activateCurrent() {
        AccessibilityNodeInfo node = null;
        if (navIndex >= 0 && navIndex < navNodes.size()) node = navNodes.get(navIndex);
        if (node == null && Build.VERSION.SDK_INT >= 16) {
            for (AccessibilityNodeInfo n : navNodes) {
                if (n != null && n.isAccessibilityFocused()) { node = n; break; }
            }
        }
        if (node == null) { speakOnce("لا يوجد عنصر محدد", true); return; }
        if (node.performAction(AccessibilityNodeInfo.ACTION_CLICK)) speakOnce("تم التفعيل", true);
        else speakOnce("لا يمكن تفعيل هذا العنصر", true);
    }

    private void readAll() {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) { speakOnce("لا توجد شاشة للقراءة", true); return; }
        StringBuilder sb = new StringBuilder();
        collectText(root, sb, 0);
        if (sb.length() == 0) speakOnce("لا يوجد نص للقراءة", true);
        else speakOnce(sb.toString(), true);
    }

    private void collectText(AccessibilityNodeInfo node, StringBuilder sb, int depth) {
        if (node == null || depth > 12 || sb.length() > 500) return;
        CharSequence t = node.getText();
        if (t == null) t = node.getContentDescription();
        if (t != null && t.toString().trim().length() > 0) {
            String s = t.toString().replace('\n', ' ').trim();
            if (sb.length() > 0) sb.append(". ");
            sb.append(s);
        }
        for (int i = 0; i < node.getChildCount() && sb.length() <= 500; i++) collectText(node.getChild(i), sb, depth + 1);
    }

    private void buildNav() {
        clearNav();
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return;
        collectInteractive(root, 0);
    }

    private void collectInteractive(AccessibilityNodeInfo node, int depth) {
        if (node == null || depth > 12 || navNodes.size() >= 200) return;
        boolean usable = node.isClickable() || node.isFocusable() || node.isCheckable() || node.isEditable() || node.isScrollable();
        if (usable && describeNode(node) != null) navNodes.add(node);
        for (int i = 0; i < node.getChildCount(); i++) collectInteractive(node.getChild(i), depth + 1);
    }

    private void clearNav() {
        for (AccessibilityNodeInfo n : navNodes) recycle(n);
        navNodes.clear();
        navIndex = -1;
    }

    private String describeNode(AccessibilityNodeInfo node) {
        String base = null;
        CharSequence cd = node.getContentDescription();
        if (cd != null && cd.toString().trim().length() > 0) base = cd.toString();
        if (base == null) {
            CharSequence tx = node.getText();
            if (tx != null && tx.toString().trim().length() > 0) base = tx.toString();
        }
        String role = "";
        Prefs p = new Prefs(this);
        if (p.getBoolean("saber_sr_hints", true)) {
            CharSequence cls = node.getClassName();
            if (cls != null) {
                String c = cls.toString();
                if (c.endsWith("Button") || c.endsWith("ImageButton")) role = "زر";
                else if (c.endsWith("Switch") || c.endsWith("SwitchCompat")) role = node.isChecked() ? "مفتاح مفعّل" : "مفتاح متوقف";
                else if (c.endsWith("CheckBox")) role = node.isChecked() ? "مربع محدد" : "مربع غير محدد";
                else if (c.endsWith("RadioButton")) role = node.isChecked() ? "خيار محدد" : "خيار غير محدد";
                else if (c.endsWith("EditText")) role = "حقل تحرير";
                else if (c.endsWith("SeekBar")) role = "شريط تمرير";
            }
            if (node.isScrollable() && role.isEmpty()) role = "قائمة قابلة للتمرير";
        }
        if (base != null && !role.isEmpty() && !base.equals(role)) return base + ". " + role;
        if (base != null) return base;
        if (!role.isEmpty()) return role;
        return null;
    }

    private String bestText(AccessibilityEvent event) { return bestText(event, true); }

    private String bestText(AccessibilityEvent event, boolean hints) {
        if (event.getContentDescription() != null && event.getContentDescription().toString().trim().length() > 0)
            return event.getContentDescription().toString();
        if (event.getText() != null && !event.getText().isEmpty()) {
            String t = join(event);
            if (t.trim().length() > 0) return t;
        }
        AccessibilityNodeInfo src = event.getSource();
        if (src != null) {
            try {
                String text = describeNode(src);
                if (text != null) return text;
            } finally { recycle(src); }
        }
        return null;
    }

    private String join(AccessibilityEvent e) {
        StringBuilder sb = new StringBuilder();
        for (Object o : e.getText()) {
            if (o == null) continue;
            String s = o.toString().trim();
            if (s.isEmpty()) continue;
            if (sb.length() > 0) sb.append(" ");
            sb.append(s);
        }
        return sb.toString();
    }

    private void speakOnce(String text, boolean force) {
        long now = System.currentTimeMillis();
        if (!force && text.equals(lastSpoken) && (now - lastSpokenAt) < 1200) return;
        lastSpoken = text;
        lastSpokenAt = now;
        try { ScreenReaderTts.speak(this, text); } catch (Exception ignored) {}
    }

    private static void recycle(AccessibilityNodeInfo n) {
        if (n == null) return;
        try { n.recycle(); } catch (Exception ignored) {}
    }

    @Override
    public void onInterrupt() { try { ScreenReaderTts.stop(); } catch (Exception ignored) {} }

    @Override
    public boolean onUnbind(Intent intent) { active = null; clearNav(); try { ScreenReaderTts.stop(); } catch (Exception ignored) {} return super.onUnbind(intent); }
}
