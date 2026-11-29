package com.google.android.youtube.pro;

import android.app.DownloadManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.widget.Toast;

/** Posts a user-tappable notification after a download+convert task; avoids a background Activity launch. */
public class DownloadCompleteReceiver extends BroadcastReceiver {
    private static final String CHANNEL = "nmusic_convert_ready";
    @Override public void onReceive(Context context, Intent intent) {
        if (!DownloadManager.ACTION_DOWNLOAD_COMPLETE.equals(intent.getAction())) return;
        long id = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L);
        if (id < 0) return;
        SharedPreferences prefs = context.getSharedPreferences("n music_download_convert", Context.MODE_PRIVATE);
        String key = "convert_" + id;
        if (!prefs.getBoolean(key, false)) return;
        DownloadManager dm = (DownloadManager) context.getSystemService(Context.DOWNLOAD_SERVICE);
        Uri local = null;
        try (Cursor c = dm.query(new DownloadManager.Query().setFilterById(id))) {
            if (c != null && c.moveToFirst() && c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)) == DownloadManager.STATUS_SUCCESSFUL) {
                String value = c.getString(c.getColumnIndexOrThrow(DownloadManager.COLUMN_LOCAL_URI));
                if (value != null) local = Uri.parse(value);
            }
        } catch (Exception ignored) {}
        int fmt = prefs.getInt("format_" + id, 0);
        int kbps = prefs.getInt("bitrate_" + id, 128);
        prefs.edit().remove(key).remove("format_" + id).remove("bitrate_" + id).apply();
        if (local == null) {
            Toast.makeText(context, "Download gagal. Periksa Download/NMusic/Incoming.", Toast.LENGTH_LONG).show();
            return;
        }
        Intent open = new Intent(context, com.google.android.youtube.pro.converter.ConverterActivity.class);
        open.setAction(Intent.ACTION_SEND);
        open.putExtra(Intent.EXTRA_STREAM, local);
        open.putExtra("n_music_auto_convert", true);
        open.putExtra("n_music_format", fmt);
        open.putExtra("n_music_bitrate", kbps);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_GRANT_READ_URI_PERMISSION);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
        PendingIntent pending = PendingIntent.getActivity(context, (int)(id & 0x7fffffff), open, flags);
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(CHANNEL, "NMusic Converter", NotificationManager.IMPORTANCE_DEFAULT);
            ((NotificationManager)context.getSystemService(Context.NOTIFICATION_SERVICE)).createNotificationChannel(channel);
        }
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(context, CHANNEL) : new Notification.Builder(context);
        Notification notification = builder.setSmallIcon(android.R.drawable.stat_sys_download_done)
                .setContentTitle("Download selesai")
                .setContentText("Ketuk untuk melanjutkan konversi media di NMusic")
                .setContentIntent(pending).setAutoCancel(true).build();
        ((NotificationManager)context.getSystemService(Context.NOTIFICATION_SERVICE)).notify((int)(id & 0x7fffffff), notification);
    }
}
