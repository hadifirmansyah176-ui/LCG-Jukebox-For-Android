package com.musikH.lcgjukebox;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaMetadata;
import android.media.MediaMetadataRetriever;
import android.media.MediaPlayer;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.media.audiofx.LoudnessEnhancer;
import android.media.audiofx.Visualizer;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;

import java.io.File;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Random;

public class PlayerService extends Service {

    public static class Track {
        public final String uri, name;
        public Track(String u, String n) { uri = u; name = n; }
    }

    public static PlayerService inst;

    // ---- berkas lirik & gambar kustom (dipakai juga oleh MainActivity)
    static String md5(String s) {
        try {
            byte[] d = MessageDigest.getInstance("MD5").digest(s.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte b : d) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            return Integer.toHexString(s.hashCode());
        }
    }

    public static File lrcFile(Context c, String uri) {
        return new File(new File(c.getFilesDir(), "lirik"), md5(uri) + ".lrc");
    }

    public static File artFile(Context c, String uri) {
        return new File(new File(c.getFilesDir(), "art"), md5(uri) + ".jpg");
    }

    public static File noArtFile(Context c, String uri) {
        return new File(new File(c.getFilesDir(), "art"), md5(uri) + ".none");
    }

    // muat ulang lagu yang sedang aktif (mis. setelah berkasnya ditulis ulang), lanjut di posisi yang sama
    public void reloadCurrent(boolean play) {
        if (list.isEmpty()) return;
        seekOnPrepared = pos();
        load(index, play);
    }

    public void refreshMeta() {
        if (list.isEmpty() || index >= list.size()) return;
        fetchMeta(list.get(index).uri, ++loadId);
    }

    public final ArrayList<Track> list = new ArrayList<Track>();
    public int index = 0;
    public int version = 0;                 // naik setiap lagu/daftar berubah
    public int nextIdx = 0;                 // lagu berikutnya (sudah dipilih, juga saat acak)
    public boolean shuffle = false, boost = false, prepared = false;
    public volatile byte[] wave = null;     // data gelombang (tidak dipakai lagi)
    public volatile byte[] fft = null;      // data spektrum untuk visualizer ala Winamp

    private MediaPlayer mp;
    private LoudnessEnhancer enhancer;
    private Visualizer viz;
    private AudioManager am;
    private SharedPreferences sp;
    private final Handler h = new Handler(Looper.getMainLooper());
    private final Random rnd = new Random();
    private boolean wantPlay = false, fg = false, resumeOnGain = false;
    private int errCount = 0;
    private long sleepEnd = 0;
    private MediaSession session;
    private PowerManager.WakeLock wl;
    private String metaTitle, metaArtist;
    private Bitmap metaArt;
    private int loadId = 0;
    private int seekOnPrepared = 0;

    private final Runnable sleepRun = new Runnable() {
        @Override public void run() { sleepEnd = 0; pause(); }
    };

    private final AudioManager.OnAudioFocusChangeListener focus = new AudioManager.OnAudioFocusChangeListener() {
        @Override public void onAudioFocusChange(int c) {
            if (c == AudioManager.AUDIOFOCUS_LOSS) {
                resumeOnGain = false;
                pause();
            } else if (c == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT
                    || c == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK) {
                if (isPlaying()) { pause(); resumeOnGain = true; }
            } else if (c == AudioManager.AUDIOFOCUS_GAIN) {
                if (resumeOnGain) { resumeOnGain = false; startPlay(); }
            }
        }
    };

    private final BroadcastReceiver noisy = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) { pause(); }
    };

    // ---------------------------------------------------------------- siklus hidup

    @Override public void onCreate() {
        super.onCreate();
        inst = this;
        am = (AudioManager) getSystemService(AUDIO_SERVICE);
        sp = getSharedPreferences("lcg", MODE_PRIVATE);
        shuffle = sp.getBoolean("shuffle", false);
        boost = sp.getBoolean("boost", false);
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel("lcg", "Pemutar musik", NotificationManager.IMPORTANCE_LOW);
            ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(ch);
        }
        session = new MediaSession(this, "LCGJukebox");
        session.setFlags(MediaSession.FLAG_HANDLES_MEDIA_BUTTONS | MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS);
        session.setCallback(new MediaSession.Callback() {
            @Override public void onPlay() { if (!isPlaying()) toggle(); }
            @Override public void onPause() { pause(); }
            @Override public void onStop() { pause(); }
            @Override public void onSkipToNext() { next(); }
            @Override public void onSkipToPrevious() { prev(); }
            @Override public void onSeekTo(long pos) { seekTo((int) pos); }
        });
        session.setActive(true);
        try { registerReceiver(noisy, new IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)); } catch (Throwable t) { }
        loadList();
        if (!list.isEmpty()) load(index, false);
    }

    @Override public int onStartCommand(Intent i, int f, int id) {
        String a = (i == null) ? null : i.getAction();
        if ("lcg.PREV".equals(a)) prev();
        else if ("lcg.NEXT".equals(a)) next();
        else if ("lcg.TOGGLE".equals(a)) toggle();
        return START_NOT_STICKY;
    }

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public void onTaskRemoved(Intent root) {
        if (!(wantPlay || isPlaying())) stopSelf();
    }

    @Override public void onDestroy() {
        inst = null;
        h.removeCallbacksAndMessages(null);
        releasePlayer();
        try { unregisterReceiver(noisy); } catch (Throwable t) { }
        try { am.abandonAudioFocus(focus); } catch (Throwable t) { }
        try { stopForeground(true); } catch (Throwable t) { }
        try { session.setActive(false); session.release(); } catch (Throwable t) { }
        holdWake(false);
        super.onDestroy();
    }

    // ---------------------------------------------------------------- daftar lagu

    private void loadList() {
        list.clear();
        String s = sp.getString("list", "");
        if (s.length() > 0) {
            for (String line : s.split("\n")) {
                String[] p = line.split("\t", 2);
                if (p.length == 2 && p[0].length() > 0) list.add(new Track(p[0], p[1]));
            }
        }
        index = sp.getInt("index", 0);
        if (index < 0 || index >= list.size()) index = 0;
    }

    private void save() {
        StringBuilder sb = new StringBuilder();
        for (Track t : list) {
            sb.append(t.uri).append('\t')
              .append(t.name.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ')).append('\n');
        }
        sp.edit().putString("list", sb.toString()).putInt("index", index).apply();
    }

    public void addTracks(ArrayList<Track> add) {
        String cur = (!list.isEmpty() && index < list.size()) ? list.get(index).uri : null;
        HashSet<String> have = new HashSet<String>();
        for (Track t : list) have.add(t.uri);
        for (Track t : add) if (have.add(t.uri)) list.add(t);
        Collections.sort(list, new Comparator<Track>() {
            @Override public int compare(Track a, Track b) { return a.name.compareToIgnoreCase(b.name); }
        });
        if (cur != null) {
            for (int i = 0; i < list.size(); i++) if (list.get(i).uri.equals(cur)) { index = i; break; }
        }
        computeNext();
        version++;
        save();
        if (mp == null && !list.isEmpty()) load(index, false);
    }

    public void removeAt(int i) {
        if (i < 0 || i >= list.size()) return;
        boolean was = (i == index);
        list.remove(i);
        if (list.isEmpty()) { clearAll(); return; }
        if (i < index) index--;
        if (index >= list.size()) index = 0;
        computeNext();
        version++;
        save();
        if (was) load(index, wantPlay);
    }

    public void clearAll() {
        releasePlayer();
        list.clear();
        index = 0;
        nextIdx = 0;
        wantPlay = false;
        version++;
        save();
        notifyState();
    }

    // ---------------------------------------------------------------- pemutaran

    public void load(int i, boolean play) {
        if (list.isEmpty()) return;
        if (i < 0 || i >= list.size()) i = 0;
        index = i;
        computeNext();
        metaTitle = null; metaArtist = null; metaArt = null;
        fetchMeta(list.get(i).uri, ++loadId);
        version++;
        sp.edit().putInt("index", i).apply();
        releasePlayer();
        prepared = false;
        wantPlay = play;
        try {
            final MediaPlayer m = new MediaPlayer();
            mp = m;
            m.setWakeMode(getApplicationContext(), PowerManager.PARTIAL_WAKE_LOCK);
            m.setAudioAttributes(new AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(AudioAttributes.USAGE_MEDIA).build());
            m.setDataSource(getApplicationContext(), Uri.parse(list.get(i).uri));
            m.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
                @Override public void onPrepared(MediaPlayer x) {
                    if (x != mp) return;
                    prepared = true;
                    errCount = 0;
                    if (seekOnPrepared > 0) {
                        try { x.seekTo(seekOnPrepared); } catch (Throwable t) { }
                        seekOnPrepared = 0;
                    }
                    setupEffects();
                    if (wantPlay) startPlay(); else notifyState();
                }
            });
            m.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                @Override public void onCompletion(MediaPlayer x) {
                    if (x != mp) return;
                    onEnd();
                }
            });
            m.setOnErrorListener(new MediaPlayer.OnErrorListener() {
                @Override public boolean onError(MediaPlayer x, int what, int extra) {
                    if (x == mp) skipBad();
                    return true;
                }
            });
            m.prepareAsync();
        } catch (Exception e) {
            skipBad();
        }
        notifyState();
    }

    private void skipBad() {
        h.post(new Runnable() {
            @Override public void run() {
                if (list.isEmpty()) return;
                if (errCount < list.size()) {
                    errCount++;
                    load((index + 1) % list.size(), wantPlay);
                } else {
                    errCount = 0;
                    wantPlay = false;
                    notifyState();
                }
            }
        });
    }

    private void onEnd() {
        if (shuffle && list.size() > 1) load(nextIdx, true);
        else if (index + 1 < list.size()) load(index + 1, true);
        else load(0, false);               // daftar selesai -> berhenti (PAUSE) di lagu pertama
    }

    private void computeNext() {
        int n = list.size();
        if (n == 0) { nextIdx = 0; return; }
        nextIdx = (shuffle && n > 1) ? randomOther() : (index + 1) % n;
    }

    private int randomOther() {
        int n = list.size();
        if (n < 2) return 0;
        int r;
        do { r = rnd.nextInt(n); } while (r == index);
        return r;
    }

    private void setupEffects() {
        try {
            if (enhancer != null) enhancer.release();
            enhancer = new LoudnessEnhancer(mp.getAudioSessionId());
            enhancer.setTargetGain(boost ? 1400 : 0);   // 1400 mB = +14 dB = sekitar 500%
            enhancer.setEnabled(boost);
        } catch (Throwable t) { enhancer = null; }
        try {
            if (viz != null) { viz.setEnabled(false); viz.release(); viz = null; }
            if (Build.VERSION.SDK_INT < 23
                    || checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                Visualizer v = new Visualizer(mp.getAudioSessionId());
                int[] rg = Visualizer.getCaptureSizeRange();
                v.setCaptureSize(Math.max(rg[0], Math.min(512, rg[1])));
                v.setDataCaptureListener(new Visualizer.OnDataCaptureListener() {
                    @Override public void onWaveFormDataCapture(Visualizer vz, byte[] w, int rate) { }
                    @Override public void onFftDataCapture(Visualizer vz, byte[] f, int rate) { fft = f.clone(); }
                }, Visualizer.getMaxCaptureRate(), false, true);
                v.setEnabled(true);
                viz = v;
            }
        } catch (Throwable t) { viz = null; }
    }

    private void releasePlayer() {
        try { if (viz != null) { viz.setEnabled(false); viz.release(); } } catch (Throwable t) { }
        viz = null;
        wave = null;
        fft = null;
        try { if (enhancer != null) enhancer.release(); } catch (Throwable t) { }
        enhancer = null;
        MediaPlayer old = mp;
        mp = null;
        prepared = false;
        if (old != null) {
            try { old.reset(); } catch (Throwable t) { }
            try { old.release(); } catch (Throwable t) { }
        }
    }

    private void startPlay() {
        if (mp == null || !prepared) return;
        try { am.requestAudioFocus(focus, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN); } catch (Throwable t) { }
        try { mp.start(); wantPlay = true; } catch (Throwable t) { }
        notifyState();
    }

    public void pause() {
        try { if (mp != null && prepared && mp.isPlaying()) mp.pause(); } catch (Throwable t) { }
        wantPlay = false;
        wave = null;
        fft = null;
        notifyState();
    }

    public void toggle() {
        if (list.isEmpty()) return;
        if (mp == null) { load(index, true); return; }
        if (!prepared) { wantPlay = !wantPlay; return; }
        if (isPlaying()) pause(); else startPlay();
    }

    public void next() {
        if (list.isEmpty()) return;
        load(nextIdx, true);
    }

    public void prev() {
        if (list.isEmpty()) return;
        if (pos() > 3000) { seekTo(0); return; }
        load((index - 1 + list.size()) % list.size(), true);
    }

    public void seekTo(int ms) {
        try { if (mp != null && prepared) mp.seekTo(ms); } catch (Throwable t) { }
        updateSession();
    }

    public boolean isPlaying() {
        try { return mp != null && prepared && mp.isPlaying(); } catch (Throwable t) { return false; }
    }

    public int pos() {
        try { return (mp != null && prepared) ? mp.getCurrentPosition() : 0; } catch (Throwable t) { return 0; }
    }

    public int dur() {
        try { return (mp != null && prepared) ? mp.getDuration() : 0; } catch (Throwable t) { return 0; }
    }

    public void setShuffle(boolean b) {
        shuffle = b;
        sp.edit().putBoolean("shuffle", b).apply();
        computeNext();
    }

    public void setBoost(boolean b) {
        boost = b;
        sp.edit().putBoolean("boost", b).apply();
        try {
            if (enhancer != null) { enhancer.setTargetGain(b ? 1400 : 0); enhancer.setEnabled(b); }
        } catch (Throwable t) { }
    }

    // ---------------------------------------------------------------- timer

    public void setSleep(int minutes) {
        h.removeCallbacks(sleepRun);
        if (minutes <= 0) { sleepEnd = 0; return; }
        sleepEnd = SystemClock.elapsedRealtime() + minutes * 60000L;
        h.postDelayed(sleepRun, minutes * 60000L);
    }

    public long sleepLeft() {
        return sleepEnd == 0 ? 0 : Math.max(0, sleepEnd - SystemClock.elapsedRealtime());
    }

    // ---------------------------------------------------------------- notifikasi

    private void fetchMeta(final String uri, final int id) {
        new Thread(new Runnable() {
            @Override public void run() {
                String t = null, a = null;
                Bitmap bm = null;
                MediaMetadataRetriever r = new MediaMetadataRetriever();
                try {
                    r.setDataSource(getApplicationContext(), Uri.parse(uri));
                    t = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE);
                    a = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST);
                    byte[] pic = r.getEmbeddedPicture();
                    if (pic != null) {
                        BitmapFactory.Options o = new BitmapFactory.Options();
                        o.inJustDecodeBounds = true;
                        BitmapFactory.decodeByteArray(pic, 0, pic.length, o);
                        int ss = 1;
                        while (Math.max(o.outWidth, o.outHeight) / ss > 300) ss *= 2;
                        BitmapFactory.Options o2 = new BitmapFactory.Options();
                        o2.inSampleSize = ss;
                        bm = BitmapFactory.decodeByteArray(pic, 0, pic.length, o2);
                    }
                } catch (Throwable e) {
                } finally {
                    try { r.release(); } catch (Throwable e) { }
                }
                try {   // gambar kustom menggantikan gambar bawaan lagu
                    File af = artFile(getApplicationContext(), uri);
                    if (af.exists()) {
                        BitmapFactory.Options o = new BitmapFactory.Options();
                        o.inJustDecodeBounds = true;
                        BitmapFactory.decodeFile(af.getAbsolutePath(), o);
                        int ss = 1;
                        while (Math.max(o.outWidth, o.outHeight) / ss > 300) ss *= 2;
                        BitmapFactory.Options o2 = new BitmapFactory.Options();
                        o2.inSampleSize = ss;
                        Bitmap cb = BitmapFactory.decodeFile(af.getAbsolutePath(), o2);
                        if (cb != null) bm = cb;
                    }
                } catch (Throwable e) { }
                try { if (noArtFile(getApplicationContext(), uri).exists()) bm = null; } catch (Throwable e) { }
                final String ft = t, fa = a;
                final Bitmap fb = bm;
                h.post(new Runnable() {
                    @Override public void run() {
                        if (id != loadId) return;
                        metaTitle = ft; metaArtist = fa; metaArt = fb;
                        notifyState();
                    }
                });
            }
        }).start();
    }

    private String displayTitle() {
        if (metaTitle != null && metaTitle.trim().length() > 0) return metaTitle;
        if (list.isEmpty() || index >= list.size()) return "LCG Jukebox";
        return list.get(index).name;
    }

    private void updateSession() {
        if (session == null) return;
        try {
            MediaMetadata.Builder mb = new MediaMetadata.Builder()
                    .putString(MediaMetadata.METADATA_KEY_TITLE, displayTitle())
                    .putString(MediaMetadata.METADATA_KEY_ARTIST, metaArtist != null ? metaArtist : "")
                    .putLong(MediaMetadata.METADATA_KEY_DURATION, dur());
            if (metaArt != null) mb.putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, metaArt);
            session.setMetadata(mb.build());
            int st = list.isEmpty() ? PlaybackState.STATE_NONE
                    : (isPlaying() ? PlaybackState.STATE_PLAYING
                    : (wantPlay ? PlaybackState.STATE_BUFFERING : PlaybackState.STATE_PAUSED));
            long actions = PlaybackState.ACTION_PLAY | PlaybackState.ACTION_PAUSE | PlaybackState.ACTION_PLAY_PAUSE
                    | PlaybackState.ACTION_SKIP_TO_NEXT | PlaybackState.ACTION_SKIP_TO_PREVIOUS
                    | PlaybackState.ACTION_SEEK_TO | PlaybackState.ACTION_STOP;
            session.setPlaybackState(new PlaybackState.Builder()
                    .setActions(actions).setState(st, pos(), isPlaying() ? 1f : 0f).build());
        } catch (Throwable t) { }
    }

    private PendingIntent act(String action, int code) {
        Intent i = new Intent(this, PlayerService.class);
        i.setAction(action);
        return PendingIntent.getService(this, code, i,
                PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0));
    }

    private Notification buildNotif() {
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, "lcg") : new Notification.Builder(this);
        Intent open = new Intent(this, MainActivity.class);
        open.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(this, 0, open,
                Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
        boolean pl = wantPlay || isPlaying();
        b.setSmallIcon(android.R.drawable.ic_media_play)
         .setContentTitle(displayTitle())
         .setContentText((metaArtist != null && metaArtist.trim().length() > 0) ? metaArtist : "LCG Jukebox")
         .setContentIntent(pi)
         .setOngoing(pl)
         .setShowWhen(false)
         .setVisibility(Notification.VISIBILITY_PUBLIC);
        if (metaArt != null) b.setLargeIcon(metaArt);
        b.addAction(android.R.drawable.ic_media_previous, "Sebelumnya", act("lcg.PREV", 1));
        b.addAction(pl ? android.R.drawable.ic_media_pause : android.R.drawable.ic_media_play,
                pl ? "Jeda" : "Putar", act("lcg.TOGGLE", 2));
        b.addAction(android.R.drawable.ic_media_next, "Berikutnya", act("lcg.NEXT", 3));
        b.setStyle(new Notification.MediaStyle()
                .setMediaSession(session.getSessionToken())
                .setShowActionsInCompactView(0, 1, 2));
        return b.build();
    }

    // kunci CPU selama lagu berjalan, termasuk saat pindah lagu, agar tidak tertidur ketika HP terkunci
    private void holdWake(boolean on) {
        try {
            if (on) {
                if (wl == null) {
                    wl = ((PowerManager) getSystemService(POWER_SERVICE))
                            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "lcgjukebox:play");
                    wl.setReferenceCounted(false);
                }
                if (!wl.isHeld()) wl.acquire();
            } else if (wl != null && wl.isHeld()) {
                wl.release();
            }
        } catch (Throwable t) { }
    }

    private void notifyState() {
        updateSession();
        // tetap "foreground" selama ingin memutar (termasuk saat berganti lagu), bukan hanya saat suara keluar
        boolean active = wantPlay || isPlaying();
        holdWake(active);
        try {
            if (active) {
                startForeground(1, buildNotif());
                fg = true;
            } else if (fg) {
                stopForeground(false);
                ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).notify(1, buildNotif());
            }
        } catch (Throwable t) { }
    }
}
