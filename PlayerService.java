package com.musikH.lcgjukebos;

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
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.audiofx.LoudnessEnhancer;
import android.media.audiofx.Visualizer;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;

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

    public final ArrayList<Track> list = new ArrayList<Track>();
    public int index = 0;
    public int version = 0;                 // naik setiap lagu/daftar berubah
    public int nextIdx = 0;                 // lagu berikutnya (sudah dipilih, juga saat acak)
    public boolean shuffle = false, boost = false, prepared = false;
    public volatile byte[] wave = null;     // data gelombang untuk tampilan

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
        try { registerReceiver(noisy, new IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)); } catch (Throwable t) { }
        loadList();
        if (!list.isEmpty()) load(index, false);
    }

    @Override public int onStartCommand(Intent i, int f, int id) { return START_NOT_STICKY; }

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public void onTaskRemoved(Intent root) {
        if (!isPlaying()) stopSelf();
    }

    @Override public void onDestroy() {
        inst = null;
        h.removeCallbacksAndMessages(null);
        releasePlayer();
        try { unregisterReceiver(noisy); } catch (Throwable t) { }
        try { am.abandonAudioFocus(focus); } catch (Throwable t) { }
        try { stopForeground(true); } catch (Throwable t) { }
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
            enhancer.setTargetGain(boost ? 1000 : 0);
            enhancer.setEnabled(boost);
        } catch (Throwable t) { enhancer = null; }
        try {
            if (viz != null) { viz.setEnabled(false); viz.release(); viz = null; }
            if (Build.VERSION.SDK_INT < 23
                    || checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                Visualizer v = new Visualizer(mp.getAudioSessionId());
                v.setCaptureSize(Visualizer.getCaptureSizeRange()[0]);
                v.setDataCaptureListener(new Visualizer.OnDataCaptureListener() {
                    @Override public void onWaveFormDataCapture(Visualizer vz, byte[] w, int rate) { wave = w.clone(); }
                    @Override public void onFftDataCapture(Visualizer vz, byte[] f, int rate) { }
                }, Visualizer.getMaxCaptureRate() / 2, true, false);
                v.setEnabled(true);
                viz = v;
            }
        } catch (Throwable t) { viz = null; }
    }

    private void releasePlayer() {
        try { if (viz != null) { viz.setEnabled(false); viz.release(); } } catch (Throwable t) { }
        viz = null;
        wave = null;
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
            if (enhancer != null) { enhancer.setTargetGain(b ? 1000 : 0); enhancer.setEnabled(b); }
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

    private Notification buildNotif() {
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, "lcg") : new Notification.Builder(this);
        String t = (list.isEmpty() || index >= list.size()) ? "LCG Jukebox" : list.get(index).name;
        Intent open = new Intent(this, MainActivity.class);
        open.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(this, 0, open,
                Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
        b.setSmallIcon(android.R.drawable.ic_media_play)
         .setContentTitle("LCG Jukebox")
         .setContentText(t)
         .setContentIntent(pi)
         .setOngoing(isPlaying());
        return b.build();
    }

    private void notifyState() {
        try {
            if (isPlaying()) {
                startForeground(1, buildNotif());
                fg = true;
            } else if (fg) {
                stopForeground(false);
                ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).notify(1, buildNotif());
            }
        } catch (Throwable t) { }
    }
}
