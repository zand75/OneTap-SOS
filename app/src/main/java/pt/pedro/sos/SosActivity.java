package pt.pedro.sos;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.telephony.SmsManager;
import android.widget.Button;
import android.widget.TextView;

import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

/**
 * Aberta pelo atalho / widget: obtém a localização e envia logo.
 * Tem uma janela mínima de 3 s com botão CANCELAR (contra toques acidentais).
 */
public class SosActivity extends Activity implements LocationListener {

    private static final long MIN_WAIT_MS = 3_000;   // tempo para cancelar
    private static final long MAX_WAIT_MS = 20_000;  // tempo máximo à espera de GPS
    private static final float GOOD_ACCURACY_M = 30f;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private LocationManager lm;
    private Location best;
    private long startedAt;
    private boolean sent, cancelled;
    private TextView statusView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sos);
        statusView = findViewById(R.id.sos_status);
        ((Button) findViewById(R.id.btn_cancel)).setOnClickListener(v -> {
            cancelled = true;
            stopLocation();
            finish();
        });

        if (Prefs.smsList(this).length == 0 && Prefs.waNumber(this).isEmpty()) {
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }

        if (!hasLocationPerm() || !hasSmsPerm()) {
            requestPermissions(new String[]{
                    Manifest.permission.SEND_SMS,
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION}, 1);
        } else {
            start();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        start(); // continua mesmo sem alguma permissão: envia o que for possível
    }

    private boolean hasLocationPerm() {
        return checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    private boolean hasSmsPerm() {
        return checkSelfPermission(Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED;
    }

    @SuppressWarnings("MissingPermission")
    private void start() {
        startedAt = System.currentTimeMillis();
        setStatus("A obter localização GPS…\nEnvio automático dentro de segundos.");
        lm = (LocationManager) getSystemService(LOCATION_SERVICE);

        if (hasLocationPerm() && lm != null) {
            // Última posição conhecida como recurso
            for (String p : lm.getProviders(true)) {
                try {
                    Location l = lm.getLastKnownLocation(p);
                    if (l != null && (best == null || l.getTime() > best.getTime())) best = l;
                } catch (SecurityException ignored) {}
            }
            for (String p : new String[]{LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER}) {
                try {
                    if (lm.isProviderEnabled(p)) lm.requestLocationUpdates(p, 0, 0, this, Looper.getMainLooper());
                } catch (Exception ignored) {}
            }
        }
        handler.postDelayed(this::maybeSend, MIN_WAIT_MS);
        handler.postDelayed(this::sendNow, MAX_WAIT_MS);
    }

    @Override
    public void onLocationChanged(Location l) {
        if (best == null || isFresher(l, best)) best = l;
        if (best != null) {
            setStatus("A obter localização GPS…\nPrecisão atual: ±" + Math.round(best.getAccuracy()) + " m");
        }
        maybeSend();
    }

    private boolean isFresher(Location n, Location o) {
        long age = n.getTime() - o.getTime();
        if (age > 60_000) return true;                     // muito mais recente
        return n.getAccuracy() <= o.getAccuracy() || age > 10_000;
    }

    private void maybeSend() {
        if (sent || cancelled) return;
        if (System.currentTimeMillis() - startedAt < MIN_WAIT_MS) return;
        boolean fresh = best != null && System.currentTimeMillis() - best.getTime() < 60_000;
        if (fresh && best.getAccuracy() <= GOOD_ACCURACY_M) sendNow();
    }

    private void sendNow() {
        if (sent || cancelled) return;
        sent = true;
        stopLocation();
        findViewById(R.id.btn_cancel).setEnabled(false);

        String msg = buildMessage();
        StringBuilder report = new StringBuilder();

        // 1) SMS – envio direto, sem mais toques
        String[] numbers = Prefs.smsList(this);
        if (numbers.length > 0) {
            if (hasSmsPerm()) {
                SmsManager sms = getSystemService(SmsManager.class);
                if (sms == null) sms = SmsManager.getDefault();
                for (String n : numbers) {
                    try {
                        ArrayList<String> parts = sms.divideMessage(msg);
                        sms.sendMultipartTextMessage(n, null, parts, null, null);
                        report.append("✅ SMS enviado para ").append(n).append('\n');
                    } catch (Exception e) {
                        report.append("❌ SMS falhou para ").append(n).append('\n');
                    }
                }
            } else {
                report.append("❌ Sem permissão para SMS\n");
            }
        }

        // 2) WhatsApp – abre a conversa com a mensagem pronta
        String wa = Prefs.digits(Prefs.waNumber(this));
        if (!wa.isEmpty()) {
            try {
                Prefs.get(this).edit().putLong(Prefs.WA_PENDING_UNTIL, System.currentTimeMillis() + 30_000).apply();
                Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(
                        "https://api.whatsapp.com/send?phone=" + wa + "&text=" + URLEncoder.encode(msg, "UTF-8")));
                String pkg = installed("com.whatsapp") ? "com.whatsapp"
                        : installed("com.whatsapp.w4b") ? "com.whatsapp.w4b" : null;
                if (pkg != null) i.setPackage(pkg);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
                report.append(WhatsAppSendService.isEnabled(this)
                        ? "✅ WhatsApp: a enviar automaticamente\n"
                        : "👉 WhatsApp aberto: toque em ENVIAR\n");
            } catch (Exception e) {
                report.append("❌ Não foi possível abrir o WhatsApp\n");
            }
        }

        setStatus(report.toString().trim());
        handler.postDelayed(this::finish, 8_000);
    }

    private String buildMessage() {
        StringBuilder sb = new StringBuilder(Prefs.message(this)).append('\n');
        if (best != null) {
            String lat = String.format(Locale.US, "%.6f", best.getLatitude());
            String lon = String.format(Locale.US, "%.6f", best.getLongitude());
            String hora = new SimpleDateFormat("HH:mm dd/MM", Locale.getDefault()).format(new Date(best.getTime()));
            sb.append("https://maps.google.com/?q=").append(lat).append(',').append(lon).append('\n')
              .append("Precisao: +/-").append(Math.round(best.getAccuracy())).append(" m, ").append(hora);
        } else {
            sb.append("(Localizacao GPS indisponivel neste momento)");
        }
        return sb.toString();
    }

    private boolean installed(String pkg) {
        try {
            getPackageManager().getPackageInfo(pkg, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    private void stopLocation() {
        if (lm != null) {
            try { lm.removeUpdates(this); } catch (Exception ignored) {}
        }
    }

    private void setStatus(String s) { statusView.setText(s); }

    @Override public void onProviderEnabled(String provider) {}
    @Override public void onProviderDisabled(String provider) {}
    @Override public void onStatusChanged(String provider, int status, Bundle extras) {}

    @Override
    protected void onDestroy() {
        // Se a app for fechada antes do envio (sem ser por CANCELAR), envia já com o que tiver
        if (!sent && !cancelled && startedAt > 0) sendNow();
        stopLocation();
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
