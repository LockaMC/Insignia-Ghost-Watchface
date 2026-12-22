package com.lockamc.insigniasensor;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.TextView;
import android.view.Gravity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

public class MainActivity extends Activity {
    private static final int REQUEST_SENSORS = 41;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        TextView view = new TextView(this);
        view.setText("INSIGNIA SENSOR BRIDGE\n\nNabız ve IBI verisi için sensör izni gerekiyor.\n\nUygulamayı açıp izni ver.");
        view.setGravity(Gravity.CENTER);
        view.setPadding(24, 24, 24, 24);
        setContentView(view);

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.BODY_SENSORS)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.BODY_SENSORS}, REQUEST_SENSORS);
        } else {
            startMonitor();
        }
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode == REQUEST_SENSORS && results.length > 0
                && results[0] == PackageManager.PERMISSION_GRANTED) startMonitor();
    }

    private void startMonitor() {
        Intent intent = new Intent(this, SensorMonitorService.class);
        if (Build.VERSION.SDK_INT >= 26) ContextCompat.startForegroundService(this, intent);
        else startService(intent);
    }
}
