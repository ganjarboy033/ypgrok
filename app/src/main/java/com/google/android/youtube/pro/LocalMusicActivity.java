package com.google.android.youtube.pro;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/** Lightweight native local music library and player launcher. */
public class LocalMusicActivity extends Activity {
    private static final int REQ_AUDIO = 410, REQ_NOTIFICATIONS = 411;
    private final ArrayList<Track> allTracks = new ArrayList<>();
    private final ArrayList<Track> visibleTracks = new ArrayList<>();
    private LinearLayout listBox;
    private TextView nowPlaying;
    private EditText search;
    private boolean favoritesOnly = false;

    private static final class Track {
        final long id; final String title; final String artist; final String album; final long duration;
        Track(long id, String title, String artist, String album, long duration) {
            this.id=id; this.title=title; this.artist=artist; this.album=album; this.duration=duration;
        }
        Uri uri() { return Uri.withAppendedPath(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, String.valueOf(id)); }
        String label() { return title + (artist.isEmpty() ? "" : "\n" + artist); }
    }

    private int dp(int n) { return (int)(n * getResources().getDisplayMetrics().density); }
    private Button button(String title, View.OnClickListener listener) {
        Button b = new Button(this); b.setText(title); b.setOnClickListener(listener); return b;
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setPadding(dp(16),dp(18),dp(16),dp(8));
        TextView title = new TextView(this); title.setText("NMusic • Music Library"); title.setTextSize(23); title.setGravity(Gravity.CENTER_VERTICAL); root.addView(title);
        TextView sub = new TextView(this); sub.setText("Pemutar musik lokal ringan • berjalan dengan Android MediaPlayer"); root.addView(sub);
        search = new EditText(this); search.setSingleLine(true); search.setHint("Cari judul, artis, atau album"); root.addView(search);
        LinearLayout actions = new LinearLayout(this); actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.addView(button("Pindai Musik", v -> scan()), new LinearLayout.LayoutParams(0,dp(48),1));
        actions.addView(button("Favorit", v -> { favoritesOnly=!favoritesOnly; render(); }), new LinearLayout.LayoutParams(0,dp(48),1));
        root.addView(actions);
        nowPlaying = new TextView(this); nowPlaying.setText("Belum ada lagu diputar"); nowPlaying.setPadding(0,dp(12),0,dp(4)); root.addView(nowPlaying);
        LinearLayout controls = new LinearLayout(this); controls.setGravity(Gravity.CENTER);
        controls.addView(button("|◀", v -> sendControl(LocalMusicService.ACTION_PREVIOUS)));
        controls.addView(button("▶ / ❚❚", v -> sendControl(LocalMusicService.ACTION_TOGGLE)));
        controls.addView(button("▶|", v -> sendControl(LocalMusicService.ACTION_NEXT)));
        root.addView(controls);
        LinearLayout modes = new LinearLayout(this); modes.setGravity(Gravity.CENTER);
        modes.addView(button("Shuffle", v -> sendControl(LocalMusicService.ACTION_SHUFFLE)));
        modes.addView(button("Repeat One", v -> sendControl(LocalMusicService.ACTION_REPEAT)));
        root.addView(modes);
        ScrollView scroll = new ScrollView(this); listBox = new LinearLayout(this); listBox.setOrientation(LinearLayout.VERTICAL); scroll.addView(listBox);
        root.addView(scroll, new LinearLayout.LayoutParams(-1,0,1));
        setContentView(root);
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s,int st,int c,int a) {}
            public void onTextChanged(CharSequence s,int st,int before,int count) { render(); }
            public void afterTextChanged(Editable e) {}
        });
        if (hasAudioPermission()) scan(); else requestAudioPermission();
        requestNotificationPermission();
    }

    private boolean hasAudioPermission() {
        String p = Build.VERSION.SDK_INT >= 33 ? "android.permission.READ_MEDIA_AUDIO" : Manifest.permission.READ_EXTERNAL_STORAGE;
        return checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED;
    }
    private void requestAudioPermission() {
        String p = Build.VERSION.SDK_INT >= 33 ? "android.permission.READ_MEDIA_AUDIO" : Manifest.permission.READ_EXTERNAL_STORAGE;
        requestPermissions(new String[]{p}, REQ_AUDIO);
    }
    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIFICATIONS);
    }
    @Override public void onRequestPermissionsResult(int requestCode,String[] permissions,int[] results) {
        super.onRequestPermissionsResult(requestCode,permissions,results);
        if (requestCode==REQ_AUDIO) {
            if (results.length>0 && results[0]==PackageManager.PERMISSION_GRANTED) scan();
            else Toast.makeText(this,"Izin audio diperlukan untuk memindai musik lokal.",Toast.LENGTH_LONG).show();
        }
    }

    private void scan() {
        if (!hasAudioPermission()) { requestAudioPermission(); return; }
        allTracks.clear();
        String[] projection = {MediaStore.Audio.Media._ID,MediaStore.Audio.Media.TITLE,MediaStore.Audio.Media.ARTIST,MediaStore.Audio.Media.ALBUM,MediaStore.Audio.Media.DURATION};
        String selection = MediaStore.Audio.Media.IS_MUSIC + "!=0";
        try (Cursor c=getContentResolver().query(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,projection,selection,null,MediaStore.Audio.Media.TITLE+" COLLATE NOCASE ASC")) {
            if (c!=null) while(c.moveToNext()) {
                long id=c.getLong(0); String t=c.getString(1); String a=c.getString(2); String al=c.getString(3); long d=c.getLong(4);
                allTracks.add(new Track(id,t==null?"Unknown title":t,a==null?"":a,al==null?"":al,d));
            }
        } catch(Exception e) { Toast.makeText(this,"Gagal membaca musik: "+e.getMessage(),Toast.LENGTH_LONG).show(); }
        render();
        Toast.makeText(this,allTracks.size()+" lagu ditemukan",Toast.LENGTH_SHORT).show();
    }

    private Set<String> favorites() { return getSharedPreferences("NMusicPlayer",MODE_PRIVATE).getStringSet("favorites",new HashSet<>()); }
    private void render() {
        if (listBox==null) return;
        listBox.removeAllViews(); visibleTracks.clear();
        String q=search==null?"":search.getText().toString().toLowerCase(Locale.ROOT).trim();
        Set<String> fav=favorites();
        for (Track t:allTracks) {
            String hay=(t.title+" "+t.artist+" "+t.album).toLowerCase(Locale.ROOT);
            if (!hay.contains(q)) continue;
            if (favoritesOnly && !fav.contains(String.valueOf(t.id))) continue;
            visibleTracks.add(t);
        }
        if (visibleTracks.isEmpty()) { TextView empty=new TextView(this); empty.setText("Belum ada lagu. Tekan Pindai Musik atau periksa izin audio."); empty.setPadding(0,dp(18),0,dp(18)); listBox.addView(empty); return; }
        for (int i=0;i<visibleTracks.size();i++) {
            final Track t=visibleTracks.get(i); final int index=i;
            LinearLayout row=new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL); row.setGravity(Gravity.CENTER_VERTICAL); row.setPadding(0,dp(4),0,dp(4));
            TextView label=new TextView(this); label.setText(t.label()+"\n"+format(t.duration)); label.setTextSize(15); label.setPadding(dp(8),dp(8),dp(8),dp(8)); row.addView(label,new LinearLayout.LayoutParams(0,-2,1));
            Button favButton=new Button(this); favButton.setText(fav.contains(String.valueOf(t.id))?"♥":"♡"); favButton.setOnClickListener(v->toggleFavorite(t)); row.addView(favButton);
            row.setOnClickListener(v->play(index));
            listBox.addView(row);
            View divider=new View(this); divider.setBackgroundColor(0x22333333); listBox.addView(divider,new LinearLayout.LayoutParams(-1,dp(1)));
        }
    }
    private void toggleFavorite(Track t) {
        Set<String> set=new HashSet<>(favorites()); String id=String.valueOf(t.id);
        if (!set.add(id)) set.remove(id);
        getSharedPreferences("NMusicPlayer",MODE_PRIVATE).edit().putStringSet("favorites",set).apply(); render();
    }
    private void play(int index) {
        if (visibleTracks.isEmpty()) return;
        ArrayList<String> uris=new ArrayList<>(), titles=new ArrayList<>(), artists=new ArrayList<>();
        for (Track t:visibleTracks) { uris.add(t.uri().toString()); titles.add(t.title); artists.add(t.artist); }
        Intent i=new Intent(this,LocalMusicService.class); i.setAction(LocalMusicService.ACTION_PLAY);
        i.putStringArrayListExtra(LocalMusicService.EXTRA_URIS,uris); i.putStringArrayListExtra(LocalMusicService.EXTRA_TITLES,titles); i.putStringArrayListExtra(LocalMusicService.EXTRA_ARTISTS,artists); i.putExtra(LocalMusicService.EXTRA_INDEX,index);
        startPlayerService(i);
        nowPlaying.setText("Memutar: "+visibleTracks.get(index).title+" — "+visibleTracks.get(index).artist);
    }
    private void sendControl(String action) { Intent i=new Intent(this,LocalMusicService.class); i.setAction(action); startPlayerService(i); }
    private void startPlayerService(Intent i) { if(Build.VERSION.SDK_INT>=26) startForegroundService(i); else startService(i); }
    private String format(long ms) { long sec=ms/1000; return String.format(Locale.getDefault(),"%d:%02d",sec/60,sec%60); }
}
