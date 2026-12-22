package com.lockamc.insigniasensor;

import android.content.SharedPreferences;
import android.os.RemoteException;
import androidx.wear.watchface.complications.data.ComplicationData;
import androidx.wear.watchface.complications.data.ComplicationType;
import androidx.wear.watchface.complications.data.PlainComplicationText;
import androidx.wear.watchface.complications.data.ShortTextComplicationData;
import androidx.wear.watchface.complications.datasource.ComplicationDataSourceService;
import androidx.wear.watchface.complications.datasource.ComplicationRequest;

public class StressComplicationService extends ComplicationDataSourceService {
    private ComplicationData makeData() {
        SharedPreferences prefs = getSharedPreferences("stress", MODE_PRIVATE);
        String value = prefs.getBoolean("ready", false)
                ? String.valueOf(prefs.getInt("estimate", 0)) : "--";
        return new ShortTextComplicationData.Builder(
                new PlainComplicationText.Builder(value).build(),
                new PlainComplicationText.Builder("HRV-based estimate").build()).build();
    }

    @Override public ComplicationData getPreviewData(ComplicationType type) {
        return makeData();
    }

    @Override public void onComplicationRequest(
            ComplicationRequest request, ComplicationRequestListener listener) {
        try {
            listener.onComplicationData(makeData());
        } catch (RemoteException e) {
            android.util.Log.e("StressComplication", "Unable to deliver complication data", e);
        }
    }
}