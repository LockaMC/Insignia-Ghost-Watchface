package com.lockamc.insigniasensor;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.ComponentName;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;
import androidx.core.app.NotificationCompat;
import androidx.wear.watchface.complications.datasource.ComplicationDataSourceUpdateRequester;
import com.samsung.android.service.health.tracking.ConnectionListener;
import com.samsung.android.service.health.tracking.HealthTracker;
import com.samsung.android.service.health.tracking.HealthTrackingService;
import com.samsung.android.service.health.tracking.HealthTrackerException;
import com.samsung.android.service.health.tracking.data.DataPoint;
import com.samsung.android.service.health.tracking.data.HealthTrackerType;
import com.samsung.android.service.health.tracking.data.ValueKey;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

public class SensorMonitorService extends Service {
    private static final String CHANNEL = "insignia_sensor";
    private HealthTrackingService healthService;
    private HealthTracker heartRateTracker;
    private final Deque<Integer> ibiWindow = new ArrayDeque<>();

    @Override public void onCreate() {
        super.onCreate();
        createNotificationChannel();
        Notification notification = new NotificationCompat.Builder(this, CHANNEL)
                .setSmallIcon(android.R.drawable.ic_menu_info_details)
                .setContentTitle("Insignia sensör takibi")
                .setContentText("Nabız ve IBI verisi izleniyor")
                .setOngoing(true).build();
        startForeground(7, notification);

        healthService = new HealthTrackingService(new ConnectionListener() {
            @Override public void onConnectionSuccess() {
                List<HealthTrackerType> available =
                        healthService.getTrackingCapability().getSupportHealthTrackerTypes();
                if (!available.contains(HealthTrackerType.HEART_RATE_CONTINUOUS)) return;
                heartRateTracker = healthService.getHealthTracker(HealthTrackerType.HEART_RATE_CONTINUOUS);
                heartRateTracker.setEventListener(new HealthTracker.TrackerEventListener() {
                    @Override public void onDataReceived(List<DataPoint> points) {
                        for (DataPoint point : points) consume(point);
                    }
                    @Override public void onFlushCompleted() { }
                    @Override public void onError(HealthTracker.TrackerError error) { }
                });
            }
            @Override public void onConnectionEnded() { }
            @Override public void onConnectionFailed(HealthTrackerException exception) { }
        }, getApplicationContext());
        healthService.connectService();
    }

    private synchronized void consume(DataPoint point) {
        Integer bpm = point.getValue(ValueKey.HeartRateSet.HEART_RATE);
        Integer status = point.getValue(ValueKey.HeartRateSet.HEART_RATE_STATUS);
        List<Integer> values = point.getValue(ValueKey.HeartRateSet.IBI_LIST);
        List<Integer> statuses = point.getValue(ValueKey.HeartRateSet.IBI_STATUS_LIST);

        if (bpm != null && bpm > 0 && status != null && status == 1) {
            getSharedPreferences("stress", MODE_PRIVATE).edit().putInt("bpm", bpm).apply();
        }
        if (values != null) {
            for (int i = 0; i < values.size(); i++) {
                int v = values.get(i);
                int st = (statuses != null && i < statuses.size()) ? statuses.get(i) : -1;
                if (st == 0 && v >= 300 && v <= 2000) {
                    ibiWindow.addLast(v);
                    while (ibiWindow.size() > 60) ibiWindow.removeFirst();
                }
            }
        }
        if (ibiWindow.size() >= 20) {
            double rmssd = calculateRmssd(ibiWindow);
            // A provisional HRV-derived estimate, not Samsung's official stress score.
            int estimate = (int)Math.max(0, Math.min(100, Math.round(100.0 - rmssd)));
            getSharedPreferences("stress", MODE_PRIVATE).edit()
                    .putInt("estimate", estimate).putFloat("rmssd", (float)rmssd)
                    .putBoolean("ready", true).apply();
        }
        ComplicationDataSourceUpdateRequester.create(this,
                new ComponentName(this, StressComplicationService.class)).requestUpdateAll();
    }

    private double calculateRmssd(Deque<Integer> values) {
        ArrayList<Integer> list = new ArrayList<>(values);
        double sum = 0;
        int n = 0;
        for (int i = 1; i < list.size(); i++) {
            double d = list.get(i) - list.get(i - 1);
            sum += d * d;
            n++;
        }
        return n == 0 ? 0 : Math.sqrt(sum / n);
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(CHANNEL,
                    "Insignia sensor", NotificationManager.IMPORTANCE_LOW);
            getSystemService(NotificationManager.class).createNotificationChannel(channel);
        }
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override public void onDestroy() {
        if (heartRateTracker != null) heartRateTracker.unsetEventListener();
        if (healthService != null) healthService.disconnectService();
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}
