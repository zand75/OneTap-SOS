package pt.pedro.sos;

import android.content.Context;
import android.content.SharedPreferences;

/** Configuração guardada no telemóvel. */
public final class Prefs {
    static final String SMS_NUMBERS = "sms_numbers";
    static final String WA_NUMBER = "wa_number";
    static final String MESSAGE = "message";
    static final String WA_PENDING_UNTIL = "wa_pending_until";

    static final String DEFAULT_MESSAGE = "EMERGENCIA! Preciso de ajuda. Esta e a minha localizacao atual:";

    private Prefs() {}

    static SharedPreferences get(Context c) {
        return c.getSharedPreferences("sos", Context.MODE_PRIVATE);
    }

    static String smsNumbers(Context c) { return get(c).getString(SMS_NUMBERS, "").trim(); }
    static String waNumber(Context c) { return get(c).getString(WA_NUMBER, "").trim(); }
    static String message(Context c) {
        String m = get(c).getString(MESSAGE, "").trim();
        return m.isEmpty() ? DEFAULT_MESSAGE : m;
    }

    /** Apenas dígitos (ex.: +351 912 345 678 -> 351912345678). */
    static String digits(String s) { return s.replaceAll("[^0-9]", ""); }

    /** Separa vários números por vírgula, ponto e vírgula ou nova linha. */
    static String[] smsList(Context c) {
        String raw = smsNumbers(c);
        if (raw.isEmpty()) return new String[0];
        String[] parts = raw.split("[,;\\n]+");
        java.util.List<String> out = new java.util.ArrayList<>();
        for (String p : parts) {
            String n = p.trim().replaceAll("[^0-9+]", "");
            if (!n.isEmpty()) out.add(n);
        }
        return out.toArray(new String[0]);
    }
}
