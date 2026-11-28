package com.google.android.youtube.pro;

import android.app.DownloadManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.widget.Toast;

/** Opens the native converter after a user-requested download-and-convert task finishes. */
public class DownloadCompleteReceiver extends BroadcastReceiver {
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
        prefs.edit().remove(key).remove("format_"+id).remove("bitrate_"+id).apply();
        if (local == null) {
            Toast.makeText(context, "Download gagal. File asli tetap dapat diperiksa di Download/NMusic/Incoming.", Toast.LENGTH_LONG).show();
            return;
        }
        Intent open = new Intent(context, com.google.android.youtube.pro.converter.ConverterActivity.class);
        open.setAction(Intent.ACTION_SEND);
        open.putExtra(Intent.EXTRA_STREAM, local);
        open.putExtra("n_music_auto_convert", true);
        open.putExtra("n_music_format", fmt);
        open.putExtra("n_music_bitrate", kbps);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_GRANT_READ_URI_PERMISSION);
        context.startActivity(open);
    }
}
