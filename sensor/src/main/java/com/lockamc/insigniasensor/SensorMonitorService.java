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

    private void report(String message) {
        getSharedPreferences("stress", MODE_PRIVATE).edit()
                .putString("diagnostic", message).apply();
        android.util.Log.i("InsigniaSensor", message);
    }

    @Override public void onCreate() {
        super.onCreate();
        createNotificationChannel();
        Notification notification = new NotificationCompat.Builder(this, CHANNEL)
                .setSmallIcon(android.R.drawable.ic_menu_info_details)
                .setContentTitle("Insignia sensör takibi")
                .setContentText("Samsung sensör servisine bağlanıyor")
                .setOngoing(true).build();
        startForeground(7, notification);
        report("Samsung Health Sensor Service bağlantısı kuruluyor...");

        try {
            healthService = new HealthTrackingService(new ConnectionListener() {
                @Override public void onConnectionSuccess() {
                    try {
                        List<HealthTrackerType> available =
                                healthService.getTrackingCapability().getSupportHealthTrackerTypes();
                        if (!available.contains(HealthTrackerType.HEART_RATE_CONTINUOUS)) {
                            report("BAĞLANDI fakat HEART_RATE_CONTINUOUS desteklenmiyor. Saat/SDK yeteneği kontrol edilmeli.");
                            return;
                        }
                        report("Samsung servisine bağlandı. Sürekli nabız sensörü başlatılıyor...");
                        heartRateTracker = healthService.getHealthTracker(HealthTrackerType.HEART_RATE_CONTINUOUS);
                        heartRateTracker.setEventListener(new HealthTracker.TrackerEventListener() {
                            @Override public void onDataReceived(List<DataPoint> points) {
                                for (DataPoint point : points) consume(point);
                            }
                            @Override public void onFlushCompleted() {
                                report("Sensör verisi alındı; aktarım tamamlandı.");
                            }
                            @Override public void onError(HealthTracker.TrackerError error) {
                                report("SENSÖR HATASI: " + String.valueOf(error));
                            }
                        });
                        report("Sensör dinleyicisi açıldı. İlk nabız/IBI verisi bekleniyor...");
                    } catch (Exception e) {
                        report("YETENEK/SENSÖR BAŞLATMA HATASI: " + errorText(e));
                    }
                }
                @Override public void onConnectionEnded() {
                    report("Samsung sensör servisi bağlantıyı sonlandırdı.");
                }
                @Override public void onConnectionFailed(HealthTrackerException exception) {
                    report("SAMSUNG SERVİS BAĞLANTI HATASI: " + errorText(exception)
                            + ". Health Sensor Service geliştirici modu/uyumluluk kontrol edilmeli.");
                }
            }, getApplicationContext());
            healthService.connectService();
        } catch (Exception e) {
            report("SERVİS BAŞLATMA HATASI: " + errorText(e));
        }
    }

    private String errorText(Exception e) {
        String message = e.getMessage();
        return e.getClass().getSimpleName() + (message == null ? "" : ": " + message);
    }

    private synchronized void consume(DataPoint point) {
        Integer bpm = point.getValue(ValueKey.HeartRateSet.HEART_RATE);
        Integer status = point.getValue(ValueKey.HeartRateSet.HEART_RATE_STATUS);
        List<Integer> values = point.getValue(ValueKey.HeartRateSet.IBI_LIST);
        List<Integer> statuses = point.getValue(ValueKey.HeartRateSet.IBI_STATUS_LIST);
        int accepted = 0;

        if (bpm != null && bpm > 0 && status != null && status == 1) {
            getSharedPreferences("stress", MODE_PRIVATE).edit().putInt("bpm", bpm).apply();
        }
        if (values != null) {
            for (int i = 0; i < values.size(); i++) {
                int v = values.get(i);
                int st = (statuses != null && i < statuses.size()) ? statuses.get(i) : -1;
                if (st == 0 && v >= 300 && v <= 2000) {
                    ibiWindow.addLast(v);
                    accepted++;
                    while (ibiWindow.size() > 60) ibiWindow.removeFirst();
                }
            }
        }
        getSharedPreferences("stress", MODE_PRIVATE).edit()
                .putInt("ibi_count", ibiWindow.size()).apply();
        if (bpm != null || values != null) {
            report("VERİ GELİYOR. Nabız: " + (bpm == null ? "yok" : bpm)
                    + " bpm; bu pakette kabul edilen IBI: " + accepted
                    + "; toplam IBI örneği: " + ibiWindow.size() + ".");
        }
        if (ibiWindow.size() >= 20) {
            double rmssd = calculateRmssd(ibiWindow);
            // Experimental HRV indicator only; deliberately not presented as a clinical stress score.
            getSharedPreferences("stress", MODE_PRIVATE).edit()
                    .putFloat("rmssd", (float) rmssd).putBoolean("ready", false).apply();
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
