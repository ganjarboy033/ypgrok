package com.google.android.youtube.pro.converter;

import android.app.Activity;
import android.app.DownloadManager;
import android.content.ClipData;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.EditText;
import android.app.AlertDialog;
import java.util.ArrayList;

public class ConverterActivity extends Activity {
    static final int[] KB = {32, 48, 64, 96, 128, 160, 192, 224, 256, 320};
    final ArrayList<Uri> files = new ArrayList<>();
    Spinner sf, sb;
    CheckBox mono;
    Button go, stop;
    ProgressBar bar;
    TextView info, log;

    int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

    Button btn(String t, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(t);
        b.setOnClickListener(l);
        return b;
    }

    TextView label(String t) {
        TextView v = new TextView(this);
        v.setText(t);
        v.setPadding(0, dp(12), 0, 0);
        return v;
    }

    @Override protected void onCreate(Bundle s) {
        super.onCreate(s);
        ScrollView sv = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(32), dp(16), dp(16));
        sv.addView(root);

        TextView title = new TextView(this);
        title.setText("NMusic Converter");
        title.setTextSize(24);
        root.addView(title);
        TextView sub = new TextView(this);
        sub.setText("Video/audio ke MP3, M4A, AAC, WAV\nHasil: Download/NMusic/Musik");
        root.addView(sub);

        root.addView(btn("Pilih File (bisa banyak)", v -> pick()));
        info = new TextView(this);
        info.setText("Belum ada file");
        root.addView(info);

        root.addView(label("Format output"));
        sf = new Spinner(this);
        sf.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
                new String[]{"MP3", "M4A (AAC)", "AAC (ADTS)", "WAV (tanpa kompresi)"}));
        root.addView(sf);

        root.addView(label("Bitrate (kbps)"));
        sb = new Spinner(this);
        String[] bs = new String[KB.length];
        for (int i = 0; i < KB.length; i++) bs[i] = KB[i] + " kbps";
        sb.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, bs));
        sb.setSelection(2);
        root.addView(sb);
        sf.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            public void onItemSelected(AdapterView<?> a, View v, int pos, long id) { sb.setEnabled(pos != 3); }
            public void onNothingSelected(AdapterView<?> a) {}
        });

        mono = new CheckBox(this);
        mono.setText("Mono (ukuran file lebih kecil)");
        root.addView(mono);

        go = btn("Mulai Convert", v -> start());
        stop = btn("Batal", v -> Converter.cancel = true);
        stop.setEnabled(false);
        root.addView(go);
        root.addView(stop);

        bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100);
        root.addView(bar);

        root.addView(btn("Atur Folder Output", v -> chooseOutputFolder()));
        root.addView(btn("Buka Download", v -> {
            try { startActivity(new Intent(DownloadManager.ACTION_VIEW_DOWNLOADS)); }
            catch (Exception e) { Toast.makeText(this, "Buka Files > Download > NMusic", Toast.LENGTH_LONG).show(); }
        }));

        log = new TextView(this);
        log.setPadding(0, dp(12), 0, 0);
        root.addView(log);

        setContentView(sv);
        handle(getIntent());
        if (getIntent() != null && getIntent().getBooleanExtra("n_music_auto_convert", false)) {
            sf.setSelection(Math.max(0, Math.min(3, getIntent().getIntExtra("n_music_format", 0))));
            int target = getIntent().getIntExtra("n_music_bitrate", 128);
            for (int i=0;i<KB.length;i++) if (KB[i] == target) sb.setSelection(i);
            go.post(this::start);
        }
    }

    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i); setIntent(i); handle(i);
        if (i != null && i.getBooleanExtra("n_music_auto_convert", false)) {
            sf.setSelection(Math.max(0, Math.min(3, i.getIntExtra("n_music_format", 0))));
            int target = i.getIntExtra("n_music_bitrate", 128);
            for (int k=0;k<KB.length;k++) if (KB[k] == target) sb.setSelection(k);
            go.post(this::start);
        }
    }

    @SuppressWarnings({"deprecation", "unchecked"})
    void handle(Intent i) {
        if (i == null) return;
        String a = i.getAction();
        if (Intent.ACTION_SEND.equals(a)) {
            Uri u = i.getParcelableExtra(Intent.EXTRA_STREAM);
            if (u != null) add(u);
        } else if (Intent.ACTION_SEND_MULTIPLE.equals(a)) {
            ArrayList<Uri> l = i.getParcelableArrayListExtra(Intent.EXTRA_STREAM);
            if (l != null) for (Uri u : l) add(u);
        }
    }

    void add(Uri u) {
        files.add(u);
        info.setText(files.size() + " file dipilih");
    }

    void pick() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        i.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"video/*", "audio/*"});
        i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        startActivityForResult(i, 1);
    }

    @Override @SuppressWarnings("deprecation")
    protected void onActivityResult(int rc, int res, Intent d) {
        super.onActivityResult(rc, res, d);
        if (res != RESULT_OK || d == null) return;
        ClipData c = d.getClipData();
        if (c != null) { for (int i = 0; i < c.getItemCount(); i++) add(c.getItemAt(i).getUri()); }
        else if (d.getData() != null) add(d.getData());
    }

    void chooseOutputFolder() {
        String current = getSharedPreferences("NMusicConverter", MODE_PRIVATE).getString("output_folder", "Download/NMusic/Musik");
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setText(current);
        input.setHint("Download/NMusic/Musik");
        new AlertDialog.Builder(this).setTitle("Folder Output")
            .setMessage("Masukkan folder relatif pada penyimpanan Download. Contoh: Download/NMusic/Audio/MP3")
            .setView(input).setNegativeButton("Batal", null)
            .setPositiveButton("Simpan", (d, w) -> {
                String path = input.getText().toString().trim().replace('\\', '/');
                while (path.startsWith("/")) path = path.substring(1);
                if (!path.startsWith("Download/")) path = "Download/" + path;
                if (path.contains("..") || path.length() > 180) {
                    Toast.makeText(this, "Folder tidak valid", Toast.LENGTH_SHORT).show();
                    return;
                }
                getSharedPreferences("NMusicConverter", MODE_PRIVATE).edit().putString("output_folder", path).apply();
                Toast.makeText(this, "Folder output: " + path, Toast.LENGTH_LONG).show();
            }).show();
    }

    void say(String t) { runOnUiThread(() -> log.append(t + "\n")); }

    void start() {
        if (files.isEmpty()) { Toast.makeText(this, "Pilih file dulu", Toast.LENGTH_SHORT).show(); return; }
        final int fmt = sf.getSelectedItemPosition();
        final int kb = KB[sb.getSelectedItemPosition()];
        final boolean mn = mono.isChecked();
        final ArrayList<Uri> list = new ArrayList<>(files);
        final int n = list.size();
        Converter.cancel = false;
        go.setEnabled(false);
        stop.setEnabled(true);
        log.setText("");
        new Thread(() -> {
            int ok = 0;
            for (int i = 0; i < n; i++) {
                final int idx = i;
                Uri u = list.get(i);
                say("(" + (i + 1) + "/" + n + ") " + Converter.name(this, u));
                try {
                    Converter.convert(this, u, fmt, kb, mn, p -> runOnUiThread(() -> bar.setProgress((idx * 100 + p) / n)));
                    ok++;
                    say("   selesai");
                } catch (InterruptedException e) {
                    say("   dibatalkan");
                    break;
                } catch (Exception e) {
                    say("   gagal: " + e.getMessage());
                }
            }
            final int done = ok;
            runOnUiThread(() -> {
                bar.setProgress(done == n ? 100 : bar.getProgress());
                log.append("\n" + done + "/" + n + " berhasil. Folder: Download/NMusic/Musik\n");
                files.clear();
                info.setText("Belum ada file");
                go.setEnabled(true);
                stop.setEnabled(false);
            });
        }).start();
    }
}
