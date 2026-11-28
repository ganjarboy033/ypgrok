package com.google.android.youtube.pro;

import android.app.AlertDialog;
import android.app.DownloadManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Environment;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.Toast;
import android.view.ViewGroup;
import android.widget.TextView;
import com.google.android.youtube.pro.utils.DownloadUtils;

/** Native download workflow: keep the source download and optional conversion in one flow. */
public final class DownloadOptions {
    private static final int[] BITRATES = {32, 48, 64, 96, 128, 160, 192, 224, 256, 320};
    private DownloadOptions() {}

    public static void show(MainActivity activity, String name, String url, String mime) {
        if (activity == null || activity.isFinishing()) return;
        boolean convertible = mime != null && (mime.startsWith("audio/") || mime.startsWith("video/"));
        final String[] actions = convertible
                ? new String[]{"Download Original", "Download + Convert Audio", "Convert File Lokal"}
                : new String[]{"Download Original", "Convert File Lokal"};
        new AlertDialog.Builder(activity)
            .setTitle("Pilihan Download")
            .setItems(actions, (dialog, which) -> {
                if (which == 0) {
                    DownloadUtils.downloadFile(activity, name, url, mime);
                } else if (convertible && which == 1) {
                    chooseAudioSettings(activity, name, url, mime);
                } else {
                    activity.startActivity(new android.content.Intent(activity, com.google.android.youtube.pro.converter.ConverterActivity.class));
                }
            }).setNegativeButton("Tutup", null).show();
    }

    private static void chooseAudioSettings(MainActivity a, String name, String url, String mime) {
        LinearLayout box = new LinearLayout(a);
        box.setPadding(40, 12, 40, 0);
        box.setOrientation(LinearLayout.VERTICAL);
        TextView fLabel = new TextView(a); fLabel.setText("Format output audio"); box.addView(fLabel);
        Spinner format = new Spinner(a);
        format.setAdapter(new ArrayAdapter<>(a, android.R.layout.simple_spinner_dropdown_item,
                new String[]{"MP3", "M4A (AAC)", "AAC (ADTS)", "WAV"}));
        box.addView(format, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        TextView bLabel = new TextView(a); bLabel.setText("Bitrate"); box.addView(bLabel);
        Spinner bitrate = new Spinner(a);
        String[] labels = new String[BITRATES.length];
        for (int i=0;i<BITRATES.length;i++) labels[i] = BITRATES[i] + " kbps";
        bitrate.setAdapter(new ArrayAdapter<>(a, android.R.layout.simple_spinner_dropdown_item, labels));
        bitrate.setSelection(2); box.addView(bitrate);
        new AlertDialog.Builder(a).setTitle("Download + Convert")
            .setMessage("Media akan diunduh terlebih dahulu, lalu dibuka otomatis di converter NMusic.")
            .setView(box).setNegativeButton("Batal", null)
            .setPositiveButton("Mulai", (d,w) -> enqueueForConversion(a, name, url, mime, format.getSelectedItemPosition(), BITRATES[bitrate.getSelectedItemPosition()]))
            .show();
    }

    private static void enqueueForConversion(MainActivity a, String name, String url, String mime, int format, int kbps) {
        try {
            DownloadManager dm = (DownloadManager) a.getSystemService(Context.DOWNLOAD_SERVICE);
            DownloadManager.Request req = new DownloadManager.Request(Uri.parse(url));
            req.setTitle(name).setDescription("NMusic: mengunduh sebelum konversi")
                .setAllowedOverMetered(true).setAllowedOverRoaming(true)
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "NMusic/Incoming/" + safeName(name))
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            if (mime != null && !mime.isEmpty()) req.setMimeType(mime);
            long id = dm.enqueue(req);
            SharedPreferences p = a.getSharedPreferences("n music_download_convert", Context.MODE_PRIVATE);
            p.edit().putInt("format_"+id, format).putInt("bitrate_"+id, kbps).putBoolean("convert_"+id, true).apply();
            Toast.makeText(a, "Download dimulai. Converter akan terbuka setelah selesai.", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(a, "Tidak dapat memulai download: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private static String safeName(String n) {
        if (n == null || n.trim().isEmpty()) n = "media";
        return n.replaceAll("[\\\\/:*?\"<>|]", "_");
    }
}
