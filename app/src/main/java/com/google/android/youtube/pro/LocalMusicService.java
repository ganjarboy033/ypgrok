package com.google.android.youtube.pro;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.MediaMetadata;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.net.Uri;
import android.os.Build;
import android.os.IBinder;
import java.util.ArrayList;

/** Small platform-native playback service; no additional player framework is bundled. */
public class LocalMusicService extends Service {
    public static final String ACTION_PLAY="com.nexora.nmusic.local.PLAY", ACTION_TOGGLE="com.nexora.nmusic.local.TOGGLE", ACTION_NEXT="com.nexora.nmusic.local.NEXT", ACTION_PREVIOUS="com.nexora.nmusic.local.PREVIOUS", ACTION_STOP="com.nexora.nmusic.local.STOP", ACTION_SHUFFLE="com.nexora.nmusic.local.SHUFFLE", ACTION_REPEAT="com.nexora.nmusic.local.REPEAT";
    public static final String EXTRA_URIS="queue_uris", EXTRA_TITLES="queue_titles", EXTRA_ARTISTS="queue_artists", EXTRA_INDEX="queue_index";
    private static final String CHANNEL="nmusic_local_playback"; private static final int NOTIFICATION_ID=7312;
    private final ArrayList<String> uris=new ArrayList<>(), titles=new ArrayList<>(), artists=new ArrayList<>();
    private MediaPlayer player; private MediaSession session; private int index=0; private boolean prepared=false, shuffle=false, repeatOne=false; private final java.util.Random random=new java.util.Random();

    @Override public void onCreate() { super.onCreate(); createChannel(); session=new MediaSession(this,"NMusicLocalPlayer"); session.setCallback(new MediaSession.Callback(){
        @Override public void onPlay(){ resume(); }
        @Override public void onPause(){ pause(); }
        @Override public void onSkipToNext(){ next(); }
        @Override public void onSkipToPrevious(){ previous(); }
        @Override public void onStop(){ stopPlayback(); }
    }); session.setFlags(MediaSession.FLAG_HANDLES_MEDIA_BUTTONS|MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS); session.setActive(true); }

    @Override public int onStartCommand(Intent intent,int flags,int startId) {
        if(intent==null) { stopSelf(); return START_NOT_STICKY; }
        String action=intent.getAction();
        if(!ACTION_PLAY.equals(action) && uris.isEmpty()) { stopSelf(); return START_NOT_STICKY; }
        if(!ACTION_PLAY.equals(action)) startForeground(NOTIFICATION_ID, buildNotification(player!=null && prepared && player.isPlaying()));
        if(ACTION_PLAY.equals(action)) {
            ArrayList<String> u=intent.getStringArrayListExtra(EXTRA_URIS), t=intent.getStringArrayListExtra(EXTRA_TITLES), a=intent.getStringArrayListExtra(EXTRA_ARTISTS);
            if(u!=null){uris.clear();uris.addAll(u);} if(t!=null){titles.clear();titles.addAll(t);} if(a!=null){artists.clear();artists.addAll(a);}
            index=Math.max(0,Math.min(intent.getIntExtra(EXTRA_INDEX,0),Math.max(0,uris.size()-1)));
            startForeground(NOTIFICATION_ID,buildNotification(false)); startTrack();
        } else if(ACTION_TOGGLE.equals(action)) { if(player!=null&&prepared&&player.isPlaying()) pause(); else resume(); }
        else if(ACTION_NEXT.equals(action)) next();
        else if(ACTION_PREVIOUS.equals(action)) previous();
        else if(ACTION_STOP.equals(action)) stopPlayback();
        else if(ACTION_SHUFFLE.equals(action)) shuffle=!shuffle;
        else if(ACTION_REPEAT.equals(action)) repeatOne=!repeatOne;
        return START_NOT_STICKY;
    }

    private void startTrack() {
        if(uris.isEmpty()) { stopPlayback(); return; }
        releasePlayer(); prepared=false;
        try {
            player=new MediaPlayer(); player.setWakeMode(getApplicationContext(),android.os.PowerManager.PARTIAL_WAKE_LOCK);
            player.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());
            player.setDataSource(this,Uri.parse(uris.get(index)));
            player.setOnPreparedListener(mp->{prepared=true; mp.start(); updateSession(true); updateNotification(true);});
            player.setOnCompletionListener(mp->next());
            player.setOnErrorListener((mp,what,extra)->{ next(); return true; });
            player.prepareAsync(); updateSession(false); updateNotification(false);
        } catch(Exception e) { stopPlayback(); }
    }
    private void resume(){ if(player!=null&&prepared){player.start();updateSession(true);updateNotification(true);} else if(!uris.isEmpty()) startTrack(); }
    private void pause(){ if(player!=null&&prepared&&player.isPlaying()) player.pause(); updateSession(false); updateNotification(false); }
    private void next(){ if(uris.isEmpty()) return; if(repeatOne){ if(player!=null&&prepared){player.seekTo(0);resume();return;} } else if(shuffle&&uris.size()>1){int n=index;while(n==index)n=random.nextInt(uris.size());index=n;} else index=(index+1)%uris.size(); startTrack(); }
    private void previous(){ if(uris.isEmpty()) return; if(player!=null&&prepared&&player.getCurrentPosition()>3000){player.seekTo(0);resume();}else{index=(index-1+uris.size())%uris.size();startTrack();} }
    private void stopPlayback(){ releasePlayer(); if(session!=null){session.setActive(false);session.setMetadata(null);} stopForeground(true); stopSelf(); }
    private void releasePlayer(){ if(player!=null){try{player.stop();}catch(Exception ignored){} try{player.release();}catch(Exception ignored){} player=null;} prepared=false; }

    private void updateSession(boolean playing) {
        if(session==null) return;
        String title=current(titles), artist=current(artists);
        session.setMetadata(new MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE,title).putString(MediaMetadata.METADATA_KEY_ARTIST,artist).build());
        long actions=PlaybackState.ACTION_PLAY|PlaybackState.ACTION_PAUSE|PlaybackState.ACTION_PLAY_PAUSE|PlaybackState.ACTION_SKIP_TO_NEXT|PlaybackState.ACTION_SKIP_TO_PREVIOUS|PlaybackState.ACTION_STOP;
        session.setPlaybackState(new PlaybackState.Builder().setActions(actions).setState(playing?PlaybackState.STATE_PLAYING:PlaybackState.STATE_PAUSED,player!=null&&prepared?player.getCurrentPosition():0,playing?1f:0f).build());
        session.setActive(true);
    }
    private String current(ArrayList<String> list){return index>=0&&index<list.size()?list.get(index):"NMusic";}
    private void createChannel(){if(Build.VERSION.SDK_INT>=26){NotificationChannel c=new NotificationChannel(CHANNEL,"NMusic Playback",NotificationManager.IMPORTANCE_LOW);c.setDescription("Kontrol pemutar musik NMusic");((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(c);}}
    private PendingIntent action(String a,int request){Intent i=new Intent(this,LocalMusicService.class);i.setAction(a);int f=PendingIntent.FLAG_UPDATE_CURRENT|(Build.VERSION.SDK_INT>=23?PendingIntent.FLAG_IMMUTABLE:0);return PendingIntent.getService(this,request,i,f);}
    private Notification buildNotification(boolean playing){
        Intent open=new Intent(this,LocalMusicActivity.class);int f=PendingIntent.FLAG_UPDATE_CURRENT|(Build.VERSION.SDK_INT>=23?PendingIntent.FLAG_IMMUTABLE:0);PendingIntent content=PendingIntent.getActivity(this,40,open,f);
        Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(this,CHANNEL):new Notification.Builder(this);
        b.setSmallIcon(android.R.drawable.ic_media_play).setContentTitle(current(titles)).setContentText(current(artists)).setContentIntent(content).setOngoing(playing).setVisibility(Notification.VISIBILITY_PUBLIC)
         .addAction(new Notification.Action.Builder(android.R.drawable.ic_media_previous,"Previous",action(ACTION_PREVIOUS,41)).build())
         .addAction(new Notification.Action.Builder(playing?android.R.drawable.ic_media_pause:android.R.drawable.ic_media_play,playing?"Pause":"Play",action(ACTION_TOGGLE,42)).build())
         .addAction(new Notification.Action.Builder(android.R.drawable.ic_media_next,"Next",action(ACTION_NEXT,43)).build());
        if(Build.VERSION.SDK_INT>=21&&session!=null)b.setStyle(new Notification.MediaStyle().setMediaSession(session.getSessionToken()).setShowActionsInCompactView(0,1,2));
        return b.build();
    }
    private void updateNotification(boolean playing){((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).notify(NOTIFICATION_ID,buildNotification(playing));}
    @Override public void onDestroy(){releasePlayer();if(session!=null){session.setActive(false);session.release();session=null;}super.onDestroy();}
    @Override public IBinder onBind(Intent intent){return null;}
}
