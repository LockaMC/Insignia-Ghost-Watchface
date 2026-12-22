package com.lockamc.insigniasensor;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.widget.TextView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

public class MainActivity extends Activity {
    private static final int REQUEST_SENSORS = 41;
    private TextView view;
    private final Handler handler = new Handler();
    private final Runnable refresh = new Runnable() {
        @Override public void run() {
            showStatus();
            handler.postDelayed(this, 1000);
        }
    };

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        view = new TextView(this);
        view.setTextSize(15);
        view.setGravity(Gravity.CENTER);
        view.setPadding(22, 22, 22, 22);
        setContentView(view);
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.BODY_SENSORS)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.BODY_SENSORS}, REQUEST_SENSORS);
        } else {
            startMonitor();
        }
    }

    @Override protected void onResume() {
        super.onResume();
        handler.removeCallbacks(refresh);
        handler.post(refresh);
    }

    @Override protected void onPause() {
        handler.removeCallbacks(refresh);
        super.onPause();
    }

    private void showStatus() {
        String status = getSharedPreferences("stress", MODE_PRIVATE)
                .getString("diagnostic", "Uygulama başlatıldı; servis durumu bekleniyor.");
        int bpm = getSharedPreferences("stress", MODE_PRIVATE).getInt("bpm", 0);
        int ibi = getSharedPreferences("stress", MODE_PRIVATE).getInt("ibi_count", 0);
        String result = "INSIGNIA SENSOR BRIDGE\n\n" + status
                + "\n\nNabız: " + (bpm > 0 ? bpm + " bpm" : "Henüz veri yok")
                + "\nIBI örneği: " + ibi
                + "\n\nBu ekran tanılama içindir. Stres skoru henüz doğrulanmadı.";
        view.setText(result);
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode == REQUEST_SENSORS && results.length > 0
                && results[0] == PackageManager.PERMISSION_GRANTED) {
            startMonitor();
        } else if (requestCode == REQUEST_SENSORS) {
            getSharedPreferences("stress", MODE_PRIVATE).edit()
                    .putString("diagnostic", "Android BODY_SENSORS izni reddedildi. Saat ayarlarından izin verip uygulamayı yeniden aç.").apply();
            showStatus();
        }
    }

    private void startMonitor() {
        getSharedPreferences("stress", MODE_PRIVATE).edit()
                .putString("diagnostic", "Android sensör izni var. Samsung Health Sensor Service bağlantısı başlatılıyor...").apply();
        Intent intent = new Intent(this, SensorMonitorService.class);
        if (Build.VERSION.SDK_INT >= 26) ContextCompat.startForegroundService(this, intent);
        else startService(intent);
    }
}
