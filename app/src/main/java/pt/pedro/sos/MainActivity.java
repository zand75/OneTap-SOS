package pt.pedro.sos;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.graphics.drawable.Icon;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

/** Ecrã de configuração. */
public class MainActivity extends Activity {

    private EditText smsField, waField, msgField;
    private TextView status;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        smsField = findViewById(R.id.sms_numbers);
        waField = findViewById(R.id.wa_number);
        msgField = findViewById(R.id.message);
        status = findViewById(R.id.status);

        smsField.setText(Prefs.smsNumbers(this));
        waField.setText(Prefs.waNumber(this));
        msgField.setText(Prefs.message(this));

        ((Button) findViewById(R.id.btn_save)).setOnClickListener(v -> save());
        ((Button) findViewById(R.id.btn_perms)).setOnClickListener(v -> askPermissions());
        ((Button) findViewById(R.id.btn_shortcut)).setOnClickListener(v -> addShortcut());
        ((Button) findViewById(R.id.btn_accessibility)).setOnClickListener(v ->
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        ((Button) findViewById(R.id.btn_test)).setOnClickListener(v -> {
            save();
            startActivity(new Intent(this, SosActivity.class));
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshStatus();
    }

    private void save() {
        Prefs.get(this).edit()
                .putString(Prefs.SMS_NUMBERS, smsField.getText().toString().trim())
                .putString(Prefs.WA_NUMBER, waField.getText().toString().trim())
                .putString(Prefs.MESSAGE, msgField.getText().toString().trim())
                .apply();
        Toast.makeText(this, "Guardado", Toast.LENGTH_SHORT).show();
        refreshStatus();
    }

    private void askPermissions() {
        requestPermissions(new String[]{
                Manifest.permission.SEND_SMS,
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION}, 1);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        refreshStatus();
    }

    private void addShortcut() {
        save();
        ShortcutManager sm = getSystemService(ShortcutManager.class);
        if (sm == null || !sm.isRequestPinShortcutSupported()) {
            Toast.makeText(this, "O launcher não suporta atalhos. Use o widget \"Botão SOS\".",
                    Toast.LENGTH_LONG).show();
            return;
        }
        Intent i = new Intent(this, SosActivity.class).setAction(Intent.ACTION_VIEW)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        ShortcutInfo info = new ShortcutInfo.Builder(this, "sos_emergencia")
                .setShortLabel("SOS")
                .setLongLabel("Enviar localização de emergência")
                .setIcon(Icon.createWithResource(this, R.drawable.ic_sos_shortcut))
                .setIntent(i)
                .build();
        sm.requestPinShortcut(info, null);
    }

    private void refreshStatus() {
        boolean sms = checkSelfPermission(Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED;
        boolean loc = checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        boolean acc = WhatsAppSendService.isEnabled(this);
        String s = (sms ? "✅" : "❌") + " Permissão SMS\n"
                + (loc ? "✅" : "❌") + " Permissão localização precisa\n"
                + (acc ? "✅ Envio automático no WhatsApp ativo"
                       : "⚠️ WhatsApp: abre a conversa pronta, mas é preciso tocar em Enviar (ative o envio automático abaixo)") + "\n"
                + (Prefs.smsList(this).length > 0 ? "✅" : "❌") + " Números SMS: " + Prefs.smsList(this).length + "\n"
                + (Prefs.waNumber(this).isEmpty() ? "— Sem número WhatsApp" : "✅ WhatsApp: +" + Prefs.digits(Prefs.waNumber(this)));
        status.setText(s);
    }
}
