package pt.pedro.sos;

import android.accessibilityservice.AccessibilityService;
import android.content.ComponentName;
import android.content.Context;
import android.provider.Settings;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

import java.util.List;

/**
 * Opcional: carrega em "Enviar" no WhatsApp, mas SÓ nos 30 s seguintes
 * a um alerta SOS desta app. Fora disso não faz nada.
 */
public class WhatsAppSendService extends AccessibilityService {

    private static final String[] SEND_LABELS = {"Enviar", "Send", "Envoyer", "Enviar mensagem"};

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        long until = Prefs.get(this).getLong(Prefs.WA_PENDING_UNTIL, 0);
        if (System.currentTimeMillis() > until) return;

        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return;
        CharSequence pkg = root.getPackageName();
        if (pkg == null || !pkg.toString().startsWith("com.whatsapp")) return;

        AccessibilityNodeInfo btn = null;
        List<AccessibilityNodeInfo> byId = root.findAccessibilityNodeInfosByViewId(pkg + ":id/send");
        if (byId != null && !byId.isEmpty()) btn = byId.get(0);
        if (btn == null) {
            for (String label : SEND_LABELS) {
                List<AccessibilityNodeInfo> l = root.findAccessibilityNodeInfosByText(label);
                if (l == null) continue;
                for (AccessibilityNodeInfo n : l) {
                    CharSequence d = n.getContentDescription();
                    if (d != null && d.toString().equalsIgnoreCase(label)) { btn = n; break; }
                }
                if (btn != null) break;
            }
        }
        if (btn == null) return;

        AccessibilityNodeInfo target = btn;
        while (target != null && !target.isClickable()) target = target.getParent();
        if (target != null && target.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
            Prefs.get(this).edit().putLong(Prefs.WA_PENDING_UNTIL, 0).apply();
        }
    }

    @Override
    public void onInterrupt() {}

    static boolean isEnabled(Context c) {
        String enabled = Settings.Secure.getString(c.getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (enabled == null) return false;
        String me = new ComponentName(c, WhatsAppSendService.class).flattenToString();
        for (String s : enabled.split(":")) {
            if (s.equalsIgnoreCase(me)) return true;
        }
        return false;
    }
}
