package dev.krypton.bridge;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

public class MainActivity extends Activity {

    private TextView tvStatus;
    private Button   btnGrant;
    private Button   btnStart;
    private Button   btnStop;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvStatus = findViewById(R.id.tv_status);
        btnGrant = findViewById(R.id.btn_grant);
        btnStart = findViewById(R.id.btn_start);
        btnStop  = findViewById(R.id.btn_stop);

        btnGrant.setOnClickListener(v -> {
            startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
        });

        btnStart.setOnClickListener(v -> {
            startForegroundService(new Intent(this, BridgeService.class));
            updateUI();
        });

        btnStop.setOnClickListener(v -> {
            Intent i = new Intent(this, BridgeService.class);
            i.setAction("STOP");
            startService(i);
            updateUI();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateUI();
    }

    private void updateUI() {
        boolean hasPermission = isNotificationListenerEnabled();

        if (!hasPermission) {
            tvStatus.setText(
                "Krypton Media Bridge\n\n" +
                "⚠ Notification access: NOT enabled yet.\n\n" +
                "1. Tap GRANT NOTIFICATION ACCESS\n" +
                "2. Cari \"Krypton Media Bridge\" dan aktifkan\n" +
                "3. Balik ke sini dan tap START BRIDGE"
            );
            btnGrant.setVisibility(View.VISIBLE);
            btnStart.setVisibility(View.GONE);
            btnStop.setVisibility(View.GONE);
        } else {
            tvStatus.setText(
                "Krypton Media Bridge\n\n" +
                "✓ Notification access: Aktif!\n\n" +
                "Cara pakai:\n" +
                "1. Tap START BRIDGE\n" +
                "2. Buka MJ Launcher\n" +
                "3. Di Krypton, aktifkan Music HUD\n" +
                "4. Play Spotify, lagu muncul di HUD!"
            );
            btnGrant.setVisibility(View.GONE);
            btnStart.setVisibility(View.VISIBLE);
            btnStop.setVisibility(View.VISIBLE);
        }
    }

    private boolean isNotificationListenerEnabled() {
        String flat = Settings.Secure.getString(
                getContentResolver(), "enabled_notification_listeners");
        if (TextUtils.isEmpty(flat)) return false;
        ComponentName cn = new ComponentName(this, MediaNotificationListener.class);
        for (String s : flat.split(":")) {
            if (cn.flattenToString().equals(s)) return true;
        }
        return false;
    }
}
