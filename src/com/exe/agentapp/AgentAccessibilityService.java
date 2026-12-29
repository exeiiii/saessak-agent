package com.exe.agentapp;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

public class AgentAccessibilityService extends AccessibilityService {
    public static volatile AgentAccessibilityService instance;

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        instance = this;
    }

    @Override
    public void onDestroy() {
        if (instance == this) instance = null;
        super.onDestroy();
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        // 이벤트는 저장하지 않는다.
    }

    @Override
    public void onInterrupt() {
    }

    public boolean goBack() {
        return performGlobalAction(GLOBAL_ACTION_BACK);
    }

    public boolean goHome() {
        return performGlobalAction(GLOBAL_ACTION_HOME);
    }

    public String readScreenText() {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return null;
        StringBuilder sb = new StringBuilder();
        collect(root, sb, 0);
        root.recycle();
        String out = sb.toString().trim();
        if (out.length() > 3000) out = out.substring(0, 3000) + "…";
        return out;
    }

    private void collect(AccessibilityNodeInfo node, StringBuilder sb, int depth) {
        if (node == null || depth > 30 || sb.length() > 4000) return;
        if (!node.isPassword()) {
            CharSequence t = node.getText();
            if (t != null && t.toString().trim().length() > 0) {
                sb.append(t.toString().trim()).append('\n');
            } else {
                CharSequence d = node.getContentDescription();
                if (d != null && d.toString().trim().length() > 0) {
                    sb.append(d.toString().trim()).append('\n');
                }
            }
        }
        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo child = node.getChild(i);
            if (child != null) {
                collect(child, sb, depth + 1);
                child.recycle();
            }
        }
    }
}
