package com.musikH.lcgjukebox;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ContentUris;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.DocumentsContract;
import android.provider.MediaStore;
import android.provider.Settings;
import android.provider.OpenableColumns;
import android.text.InputType;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.StyleSpan;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Locale;

public class MainActivity extends Activity {

    static final int NAVY = 0xFF1A2B6B, PANEL = 0xFFE6EAFA, RED = 0xFFD32F2F,
            GREEN = 0xFF3FCB3F, TEAL = 0xFF7FE5D0;

    PlayerService s;
    int lastVersion = -1;
    boolean dragging, exiting;
    final Handler h = new Handler(Looper.getMainLooper());
    AudioManager am;

    TextView tvTime, tvVol, tvBitrate, tvArtist, tvTitle, tvNext, tvTrack, tvHeader, tvTimer;
    TransportIcon btnPlay;
    ImageView art;
    WaveView waveView;
    VolView volView;
    Dot dotShuffle, dotBoost;
    SeekBar seek;
    LinearLayout listBox;
    ScrollView scroll, listScroll;
    FrameLayout lbox;
    View timerIcon;

    // ================================================================ siklus hidup

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        am = (AudioManager) getSystemService(AUDIO_SERVICE);
        setVolumeControlStream(AudioManager.STREAM_MUSIC);
        buildUi();
        startService(new Intent(this, PlayerService.class));
        askPermissions();
    }

    @Override protected void onResume() {
        super.onResume();
        h.post(tick);
        h.post(waveTick);
    }

    @Override protected void onPause() {
        super.onPause();
        h.removeCallbacks(tick);
        h.removeCallbacks(waveTick);
    }

    @Override public void onBackPressed() {
        moveTaskToBack(true);   // musik tetap jalan; keluar total pakai tombol Exit
    }

    void askPermissions() {
        ArrayList<String> need = new ArrayList<String>();
        if (Build.VERSION.SDK_INT >= 23
                && checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED)
            need.add(Manifest.permission.RECORD_AUDIO);   // hanya untuk kotak gelombang
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED)
            need.add("android.permission.POST_NOTIFICATIONS");
        if (!need.isEmpty()) requestPermissions(need.toArray(new String[0]), 1);
    }

    final Runnable tick = new Runnable() {
        @Override public void run() {
            refresh();
            h.postDelayed(this, 300);
        }
    };

    final Runnable waveTick = new Runnable() {
        @Override public void run() {
            PlayerService sv = PlayerService.inst;
            waveView.setData(sv != null ? sv.wave : null);
            h.postDelayed(this, 90);
        }
    };

    // ================================================================ pembuatan tampilan

    int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    GradientDrawable box(int fill, int stroke, int radiusDp, int strokeDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(radiusDp));
        g.setStroke(dp(strokeDp), stroke);
        return g;
    }

    TextView txt(String t, int sp, boolean bold) {
        TextView x = new TextView(this);
        x.setText(t);
        x.setTextSize(sp);
        x.setTextColor(NAVY);
        if (bold) x.setTypeface(Typeface.DEFAULT_BOLD);
        return x;
    }

    LinearLayout.LayoutParams lp(int w, int hh, int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, hh);
        p.setMargins(dp(l), dp(t), dp(r), dp(b));
        return p;
    }

    TextView barBtn(String t, View.OnClickListener c) {
        TextView x = txt(t, 26, true);
        x.setTextColor(Color.WHITE);
        x.setGravity(Gravity.CENTER);
        x.setOnClickListener(c);
        return x;
    }

    View toggleRow(String label, final boolean isShuffle) {
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        TextView t = txt(label, 16, true);
        t.setTextColor(Color.WHITE);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(10), dp(6), dp(10), dp(6));
        t.setBackground(box(RED, 0xFF8E1B1B, 8, 2));
        Dot d = new Dot(this);
        if (isShuffle) dotShuffle = d; else dotBoost = d;
        t.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (s == null) return;
                if (isShuffle) s.setShuffle(!s.shuffle); else s.setBoost(!s.boost);
                lastVersion = -1;
                refresh();
            }
        });
        r.addView(t, new LinearLayout.LayoutParams(dp(90), -2));
        r.addView(d, lp(dp(24), dp(24), 8, 0, 0, 0));
        return r;
    }

    View volButton(final boolean up) {
        TextView t = txt(up ? "+" : "\u2212", 24, true);
        t.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(TEAL);
        t.setBackground(g);
        t.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                am.adjustStreamVolume(AudioManager.STREAM_MUSIC,
                        up ? AudioManager.ADJUST_RAISE : AudioManager.ADJUST_LOWER, 0);
                refresh();
            }
        });
        int id = getResources().getIdentifier(up ? "vol_up" : "vol_down", "drawable", getPackageName());
        if (id != 0) {   // pakai gambar sendiri jika ada (vol_up.png / vol_down.png)
            ImageView iv = new ImageView(this);
            iv.setImageResource(id);
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            iv.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    am.adjustStreamVolume(AudioManager.STREAM_MUSIC,
                            up ? AudioManager.ADJUST_RAISE : AudioManager.ADJUST_LOWER, 0);
                    refresh();
                }
            });
            return iv;
        }
        return t;
    }

    void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xFFD3D9F7, 0xFF8EA0E6}));

        // ---- bar judul + tombol timer
        FrameLayout bar = new FrameLayout(this);
        bar.setBackgroundColor(NAVY);
        TextView title = txt("LCG Jukebox", 20, true);
        title.setTextColor(Color.WHITE);
        title.setGravity(Gravity.CENTER);
        bar.addView(title, new FrameLayout.LayoutParams(-1, -1));

        FrameLayout tb = new FrameLayout(this);
        tb.setBackground(box(0xFFE6EAFA, Color.WHITE, 8, 1));
        int tid = getResources().getIdentifier("ikon_timer", "drawable", getPackageName());
        if (tid != 0) {   // ikon sendiri jika ada (ikon_timer.png)
            ImageView iv = new ImageView(this);
            iv.setImageResource(tid);
            iv.setPadding(dp(3), dp(3), dp(3), dp(3));
            tb.addView(iv, new FrameLayout.LayoutParams(-1, -1));
            timerIcon = iv;
        } else {
            timerIcon = new TimerIcon(this);
            tb.addView(timerIcon, new FrameLayout.LayoutParams(-1, -1));
        }
        tvTimer = txt("", 18, true);
        tvTimer.setTextColor(Color.WHITE);
        tb.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { timerDialog(); }
        });
        FrameLayout.LayoutParams tlp = new FrameLayout.LayoutParams(dp(44), dp(44),
                Gravity.END | Gravity.CENTER_VERTICAL);
        tlp.rightMargin = dp(8);
        bar.addView(tb, tlp);
        // sisa waktu timer tampil di bar judul, di kiri ikon timer
        FrameLayout.LayoutParams xl = new FrameLayout.LayoutParams(-2, -2, Gravity.END | Gravity.CENTER_VERTICAL);
        xl.rightMargin = dp(8 + 44 + 12);
        bar.addView(tvTimer, xl);
        root.addView(bar, new LinearLayout.LayoutParams(-1, dp(50)));

        // ---- isi
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(10), dp(8), dp(10), dp(6));
        root.addView(body, new LinearLayout.LayoutParams(-1, 0, 1f));

        // baris A: sisa waktu + gelombang
        LinearLayout rowA = new LinearLayout(this);
        tvTime = txt("-0:00", 20, true);
        tvTime.setGravity(Gravity.CENTER);
        tvTime.setBackground(box(PANEL, NAVY, 12, 2));
        rowA.addView(tvTime, new LinearLayout.LayoutParams(0, dp(40), 0.43f));
        waveView = new WaveView(this);
        waveView.setBackground(box(0xFF22328A, NAVY, 12, 2));
        LinearLayout.LayoutParams wl = new LinearLayout.LayoutParams(0, dp(40), 0.57f);
        wl.leftMargin = dp(10);
        rowA.addView(waveView, wl);
        body.addView(rowA, lp(-1, -2, 0, 0, 0, 8));

        // baris B: gambar album, ACAK/BOOST, bar volume, tombol volume
        LinearLayout rowB = new LinearLayout(this);
        rowB.setGravity(Gravity.CENTER_VERTICAL);
        art = new ImageView(this);
        art.setScaleType(ImageView.ScaleType.FIT_CENTER);
        art.setPadding(dp(3), dp(3), dp(3), dp(3));
        art.setBackground(box(0xFF5C6BC0, NAVY, 12, 2));
        rowB.addView(art, new LinearLayout.LayoutParams(dp(84), dp(80)));

        LinearLayout mid = new LinearLayout(this);
        mid.setOrientation(LinearLayout.VERTICAL);
        mid.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        tvVol = txt("0", 22, true);
        tvVol.setGravity(Gravity.CENTER);
        col.addView(tvVol, new LinearLayout.LayoutParams(dp(90), -2));
        col.addView(toggleRow("ACAK", true), lp(-2, -2, 0, 4, 0, 0));
        col.addView(toggleRow("BOOST", false), lp(-2, -2, 0, 8, 0, 0));
        mid.addView(col, new LinearLayout.LayoutParams(-2, -2));
        rowB.addView(mid, new LinearLayout.LayoutParams(0, -2, 1f));

        volView = new VolView(this);
        rowB.addView(volView, new LinearLayout.LayoutParams(dp(34), dp(80)));

        LinearLayout vb = new LinearLayout(this);
        vb.setOrientation(LinearLayout.VERTICAL);
        vb.addView(volButton(true), new LinearLayout.LayoutParams(dp(38), dp(38)));
        vb.addView(volButton(false), lp(dp(38), dp(38), 0, 4, 0, 0));
        rowB.addView(vb, lp(-2, -2, 8, 0, 0, 0));
        body.addView(rowB, lp(-1, -2, 0, 0, 0, 8));

        // info lagu
        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setPadding(dp(12), dp(4), dp(12), dp(6));
        info.setBackground(box(PANEL, NAVY, 12, 2));
        tvBitrate = txt("", 12, false);
        tvBitrate.setGravity(Gravity.END);
        tvArtist = txt("", 16, false);
        tvTitle = txt("", 16, false);
        for (TextView t : new TextView[]{tvArtist, tvTitle}) {
            t.setSingleLine(true);
            t.setEllipsize(TextUtils.TruncateAt.END);
        }
        info.addView(tvBitrate, new LinearLayout.LayoutParams(-1, -2));
        info.addView(tvArtist, new LinearLayout.LayoutParams(-1, -2));
        info.addView(tvTitle, new LinearLayout.LayoutParams(-1, -2));
        body.addView(info, lp(-1, -2, 0, 0, 0, 0));

        // seekbar
        seek = new SeekBar(this);
        seek.getThumb().setColorFilter(0xFFFFC107, PorterDuff.Mode.SRC_IN);
        seek.getProgressDrawable().setColorFilter(0xFF8E97B8, PorterDuff.Mode.SRC_IN);
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar sb, int p, boolean user) {
                if (user && s != null) tvTime.setText("-" + fmt(Math.max(0, s.dur() - p)));
            }
            @Override public void onStartTrackingTouch(SeekBar sb) { dragging = true; }
            @Override public void onStopTrackingTouch(SeekBar sb) {
                if (s != null) s.seekTo(sb.getProgress());
                dragging = false;
            }
        });
        body.addView(seek, lp(-1, -2, 0, 4, 0, 4));

        // berikutnya
        LinearLayout nx = new LinearLayout(this);
        nx.setOrientation(LinearLayout.VERTICAL);
        nx.setPadding(dp(12), dp(4), dp(12), dp(6));
        nx.setBackground(box(PANEL, NAVY, 12, 2));
        LinearLayout nxTop = new LinearLayout(this);
        TextView nl = txt("Next:", 14, false);
        nl.setTypeface(Typeface.DEFAULT, Typeface.ITALIC);
        nxTop.addView(nl, new LinearLayout.LayoutParams(0, -2, 1f));
        tvTrack = txt("Track: 0/0", 14, false);
        nxTop.addView(tvTrack);
        tvNext = txt("-", 16, true);
        tvNext.setSingleLine(true);
        tvNext.setEllipsize(TextUtils.TruncateAt.END);
        nx.addView(nxTop, new LinearLayout.LayoutParams(-1, -2));
        nx.addView(tvNext, new LinearLayout.LayoutParams(-1, -2));
        body.addView(nx, lp(-1, -2, 0, 0, 0, 0));

        // daftar lagu: ditampilkan sepanjang jumlah lagu, halaman yang digulir
        tvHeader = txt("Daftar Lagu (0)", 15, true);
        body.addView(tvHeader, lp(-1, -2, 0, 6, 0, 3));
        lbox = new FrameLayout(this);
        lbox.setBackground(box(NAVY, NAVY, 14, 2));
        lbox.setPadding(dp(5), dp(5), dp(5), dp(5));
        listBox = new LinearLayout(this);
        listBox.setOrientation(LinearLayout.VERTICAL);
        listBox.setBackgroundColor(0xFFC5CCEC);
        listScroll = new ScrollView(this);
        listScroll.setVerticalScrollBarEnabled(false);
        // isi daftar dipotong melengkung di dalam kotak
        listScroll.setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View v, Outline o) {
                o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), dp(9));
            }
        });
        listScroll.setClipToOutline(true);
        listScroll.addView(listBox, new FrameLayout.LayoutParams(-1, -2));
        lbox.addView(listScroll, new FrameLayout.LayoutParams(-1, -1));
        lbox.setMinimumHeight(dp(110));
        body.addView(lbox, new LinearLayout.LayoutParams(-1, 0, 1f));

        // ---- bar bawah
        LinearLayout bottom = new LinearLayout(this);
        bottom.setBackgroundColor(NAVY);
        bottom.setGravity(Gravity.CENTER_VERTICAL);
        bottom.addView(barBtn("Menu", new View.OnClickListener() {
            @Override public void onClick(View v) { menuDialog(); }
        }), new LinearLayout.LayoutParams(0, -1, 1.35f));
        TransportIcon ib = new TransportIcon(this, TransportIcon.PREV);
        ib.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { if (s != null) s.prev(); }
        });
        bottom.addView(ib, new LinearLayout.LayoutParams(0, -1, 1f));
        btnPlay = new TransportIcon(this, TransportIcon.PLAY);
        btnPlay.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { if (s != null) { s.toggle(); askBatteryOnce(); } }
        });
        bottom.addView(btnPlay, new LinearLayout.LayoutParams(0, -1, 1f));
        TransportIcon in = new TransportIcon(this, TransportIcon.NEXT);
        in.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { if (s != null) s.next(); }
        });
        bottom.addView(in, new LinearLayout.LayoutParams(0, -1, 1f));
        bottom.addView(barBtn("Exit", new View.OnClickListener() {
            @Override public void onClick(View v) { exitApp(); }
        }), new LinearLayout.LayoutParams(0, -1, 1.35f));
        root.addView(bottom, new LinearLayout.LayoutParams(-1, dp(64)));

        setContentView(root);
    }

    // ================================================================ pembaruan tampilan

    static String fmt(int ms) {
        int sec = ms / 1000;
        return String.format(Locale.US, "%d:%02d", sec / 60, sec % 60);
    }

    void toast(String m) { Toast.makeText(this, m, Toast.LENGTH_SHORT).show(); }

    void refresh() {
        if (exiting) return;
        s = PlayerService.inst;
        if (s == null) {
            try { startService(new Intent(this, PlayerService.class)); } catch (Throwable t) { }
            return;
        }
        if (s.version != lastVersion) {
            lastVersion = s.version;
            onTrackChanged();
            refreshRows();
        }
        btnPlay.setType(s.isPlaying() ? TransportIcon.PAUSE : TransportIcon.PLAY);
        int d = s.dur(), p = s.pos();
        if (!dragging) {
            seek.setMax(Math.max(d, 1));
            seek.setProgress(p);
            tvTime.setText("-" + fmt(Math.max(0, d - p)));
        }
        int max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
        int cur = am.getStreamVolume(AudioManager.STREAM_MUSIC);
        int pct = max == 0 ? 0 : Math.round(cur * 100f / max);
        tvVol.setText(String.valueOf(pct));
        volView.setLevel(Math.round(pct / 10f));
        dotShuffle.setOn(s.shuffle);
        dotBoost.setOn(s.boost);
        long left = s.sleepLeft();
        tvTimer.setText(left > 0 ? fmt((int) left) : "");
    }

    void setLabel(TextView tv, String label, String val) {
        SpannableStringBuilder sb = new SpannableStringBuilder(label + val);
        sb.setSpan(new StyleSpan(Typeface.ITALIC), 0, label.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        if (val.length() > 0)
            sb.setSpan(new StyleSpan(Typeface.BOLD), label.length(), sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        tv.setText(sb);
    }

    static class Meta {
        String artist, title;
        int kbps, hz;
        Bitmap art;
    }

    void onTrackChanged() {
        int n = s.list.size();
        tvHeader.setText("Daftar Lagu (" + n + ")");
        if (n == 0 || s.index >= n) {
            setLabel(tvArtist, "Artist: ", "-");
            setLabel(tvTitle, "Title: ", "-");
            tvNext.setText("-");
            tvTrack.setText("Track: 0/0");
            tvBitrate.setText("");
            art.setImageDrawable(null);
            return;
        }
        final PlayerService.Track t = s.list.get(s.index);
        tvTrack.setText("Track: " + (s.index + 1) + "/" + n);
        tvNext.setText(s.list.get(s.nextIdx < n ? s.nextIdx : 0).name);
        setLabel(tvArtist, "Artist: ", "-");
        setLabel(tvTitle, "Title: ", t.name);
        tvBitrate.setText("");
        art.setImageDrawable(null);

        final int ver = s.version;
        new Thread(new Runnable() {
            @Override public void run() {
                final Meta m = readMeta(t.uri);
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (s == null || s.version != ver) return;
                        showMeta(m, t.name);
                    }
                });
            }
        }).start();
    }

    void showMeta(Meta m, String fallback) {
        String ti = (m.title != null && m.title.trim().length() > 0) ? m.title : fallback;
        String ar = (m.artist != null && m.artist.trim().length() > 0) ? m.artist : "-";
        setLabel(tvArtist, "Artist: ", ar);
        setLabel(tvTitle, "Title: ", ti);
        String br = "";
        if (m.kbps > 0) br = m.kbps + "kbps";
        if (m.hz > 0) br += (br.length() > 0 ? "/" : "") + (m.hz / 1000) + "KHz";
        tvBitrate.setText(br);
        if (m.art != null) art.setImageBitmap(m.art); else art.setImageDrawable(null);
    }

    Meta readMeta(String uri) {
        Meta m = new Meta();
        MediaMetadataRetriever r = new MediaMetadataRetriever();
        try {
            r.setDataSource(this, Uri.parse(uri));
            m.artist = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST);
            m.title = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE);
            String br = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE);
            if (br != null) m.kbps = Integer.parseInt(br) / 1000;
            byte[] pic = r.getEmbeddedPicture();
            if (pic != null) {
                BitmapFactory.Options o = new BitmapFactory.Options();
                o.inJustDecodeBounds = true;
                BitmapFactory.decodeByteArray(pic, 0, pic.length, o);
                int ss = 1;
                while (o.outWidth / ss > 400) ss *= 2;
                BitmapFactory.Options o2 = new BitmapFactory.Options();
                o2.inSampleSize = ss;
                m.art = BitmapFactory.decodeByteArray(pic, 0, pic.length, o2);
            }
        } catch (Throwable e) {
        } finally {
            try { r.release(); } catch (Throwable e) { }
        }
        MediaExtractor ex = new MediaExtractor();
        try {
            ex.setDataSource(this, Uri.parse(uri), null);
            MediaFormat f = ex.getTrackFormat(0);
            if (f.containsKey(MediaFormat.KEY_SAMPLE_RATE)) m.hz = f.getInteger(MediaFormat.KEY_SAMPLE_RATE);
        } catch (Throwable e) {
        } finally {
            try { ex.release(); } catch (Throwable e) { }
        }
        return m;
    }

    // ================================================================ daftar lagu (adapter)

    TextView mkRow(final int pos) {
        TextView t = new TextView(this);
        t.setTextSize(13);
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setPadding(dp(14), 0, dp(10), 0);
        t.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { if (s != null) s.load(pos, true); }
        });
        t.setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) {
                if (s == null) return true;
                new AlertDialog.Builder(MainActivity.this)
                        .setMessage("Hapus lagu ini dari daftar?\n(file asli tidak dihapus)")
                        .setPositiveButton("Hapus", new android.content.DialogInterface.OnClickListener() {
                            @Override public void onClick(android.content.DialogInterface d, int w) { s.removeAt(pos); }
                        })
                        .setNegativeButton("Batal", null).show();
                return true;
            }
        });
        return t;
    }

    void refreshRows() {
        int n = s.list.size();
        while (listBox.getChildCount() > n) listBox.removeViewAt(listBox.getChildCount() - 1);
        while (listBox.getChildCount() < n) {
            int i = listBox.getChildCount();
            listBox.addView(mkRow(i), lp(-1, dp(34), 0, 0, 0, 1));
        }
        for (int i = 0; i < n; i++) {
            TextView t = (TextView) listBox.getChildAt(i);
            boolean cur = (i == s.index);
            t.setText((i + 1) + ". " + s.list.get(i).name);
            t.setBackgroundColor(cur ? NAVY : 0xFFE9ECFB);
            t.setTextColor(cur ? Color.WHITE : NAVY);
        }
        final int y = Math.max(0, s.index - 2) * dp(35);
        listScroll.post(new Runnable() {
            @Override public void run() { listScroll.scrollTo(0, y); }
        });
    }

    // ================================================================ menu & dialog

    void menuDialog() {
        final String[] it = {"Tambah lagu", "Tambah folder", "Cari semua lagu di HP", "Timer pemutaran", "Hapus semua lagu", "Tetap jalan saat HP terkunci", "Tentang"};
        new AlertDialog.Builder(this).setTitle("Menu").setItems(it, new android.content.DialogInterface.OnClickListener() {
            @Override public void onClick(android.content.DialogInterface d, int w) {
                if (w == 0) {
                    Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                    i.addCategory(Intent.CATEGORY_OPENABLE);
                    i.setType("audio/*");
                    i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
                    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
                    startActivityForResult(i, 1);
                } else if (w == 1) {
                    Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
                    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
                    startActivityForResult(i, 2);
                } else if (w == 2) {
                    scanAllWithPermission();
                } else if (w == 3) {
                    timerDialog();
                } else if (w == 4) {
                    new AlertDialog.Builder(MainActivity.this)
                            .setMessage("Hapus semua lagu dari daftar?\n(file asli tidak dihapus)")
                            .setPositiveButton("Hapus", new android.content.DialogInterface.OnClickListener() {
                                @Override public void onClick(android.content.DialogInterface d2, int w2) {
                                    if (s != null) s.clearAll();
                                }
                            }).setNegativeButton("Batal", null).show();
                } else if (w == 5) {
                    keepAliveDialog();
                } else {
                    new AlertDialog.Builder(MainActivity.this)
                            .setTitle("LCG Jukebox Extended")
                            .setMessage("Aplikasi ini hanya untuk Hiburan\npribadi tidak dijual belikan.\nBy. Anonim 11/2026\nAbang R\n\nVersi saat ini : V2.0")
                            .setPositiveButton("OK", null).show();
                }
            }
        }).show();
    }

    void timerDialog() {
        if (s == null) return;
        final String[] it = {"10 menit", "15 menit", "30 menit", "1 jam", "Atur sendiri\u2026", "Batalkan timer"};
        new AlertDialog.Builder(this).setTitle("Timer pemutaran").setItems(it, new android.content.DialogInterface.OnClickListener() {
            @Override public void onClick(android.content.DialogInterface d, int w) {
                int[] m = {10, 15, 30, 60};
                if (w < 4) { s.setSleep(m[w]); toast("Musik akan berhenti " + it[w] + " lagi"); }
                else if (w == 4) customTimer();
                else { s.setSleep(0); toast("Timer dibatalkan"); }
            }
        }).show();
    }

    void customTimer() {
        final EditText e = new EditText(this);
        e.setInputType(InputType.TYPE_CLASS_NUMBER);
        e.setHint("jumlah menit");
        new AlertDialog.Builder(this).setTitle("Atur timer").setView(e)
                .setPositiveButton("Mulai", new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int w) {
                        try {
                            int m = Integer.parseInt(e.getText().toString().trim());
                            if (m > 0 && m <= 1440 && s != null) { s.setSleep(m); toast("Timer " + m + " menit"); }
                        } catch (Exception ex) { }
                    }
                }).setNegativeButton("Batal", null).show();
    }

    // ---- agar musik tidak berhenti saat HP terkunci
    boolean batteryFree() {
        if (Build.VERSION.SDK_INT < 23) return true;
        try {
            return ((PowerManager) getSystemService(POWER_SERVICE)).isIgnoringBatteryOptimizations(getPackageName());
        } catch (Throwable t) { return true; }
    }

    void requestBatteryFree() {
        if (Build.VERSION.SDK_INT < 23) return;
        try {
            startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:" + getPackageName())));
        } catch (Throwable t) {
            try { startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)); } catch (Throwable e) { }
        }
    }

    void askBatteryOnce() {
        android.content.SharedPreferences sp = getSharedPreferences("lcg", MODE_PRIVATE);
        if (!sp.getBoolean("bat_asked", false) && !batteryFree()) {
            sp.edit().putBoolean("bat_asked", true).apply();
            requestBatteryFree();
        }
    }

    void keepAliveDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Tetap jalan saat HP terkunci")
                .setMessage("Status hemat baterai: " + (batteryFree() ? "sudah bebas \u2713" : "belum bebas")
                        + "\n\nAgar musik tidak berhenti saat layar mati:\n"
                        + "1. Izinkan aplikasi berjalan di latar belakang (tombol di bawah).\n"
                        + "2. Di HP Xiaomi/Redmi: Info aplikasi \u2192 Hemat baterai \u2192 Tanpa pembatasan, "
                        + "dan aktifkan Mulai otomatis.\n"
                        + "3. Kunci aplikasi di layar Recent agar tidak ikut dibersihkan.")
                .setPositiveButton("Izinkan di latar", new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int w) { requestBatteryFree(); }
                })
                .setNeutralButton("Info aplikasi", new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int w) {
                        try {
                            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.parse("package:" + getPackageName())));
                        } catch (Throwable t) { }
                    }
                })
                .setNegativeButton("Tutup", null).show();
    }

    void exitApp() {
        exiting = true;
        h.removeCallbacks(tick);
        h.removeCallbacks(waveTick);
        stopService(new Intent(this, PlayerService.class));
        finish();
    }

    // ================================================================ cari semua mp3 di HP

    void scanAllWithPermission() {
        String perm = Build.VERSION.SDK_INT >= 33 ? "android.permission.READ_MEDIA_AUDIO"
                : Manifest.permission.READ_EXTERNAL_STORAGE;
        if (Build.VERSION.SDK_INT >= 23 && checkSelfPermission(perm) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{perm}, 2);
            return;
        }
        scanAll();
    }

    @Override public void onRequestPermissionsResult(int req, String[] perms, int[] res) {
        super.onRequestPermissionsResult(req, perms, res);
        if (req == 2) {
            if (res.length > 0 && res[0] == PackageManager.PERMISSION_GRANTED) scanAll();
            else toast("Izin akses musik ditolak");
        }
    }

    void scanAll() {
        toast("Mencari semua lagu mp3\u2026");
        new Thread(new Runnable() {
            @Override public void run() {
                final ArrayList<PlayerService.Track> tr = new ArrayList<PlayerService.Track>();
                Cursor c = null;
                try {
                    Uri base = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;
                    c = getContentResolver().query(base, new String[]{
                            MediaStore.Audio.Media._ID,
                            MediaStore.Audio.Media.DISPLAY_NAME,
                            MediaStore.Audio.Media.TITLE,
                            MediaStore.Audio.Media.ARTIST},
                            "(" + MediaStore.Audio.Media.DISPLAY_NAME + " LIKE ? OR "
                                    + MediaStore.Audio.Media.MIME_TYPE + " = ?)",
                            new String[]{"%.mp3", "audio/mpeg"}, null);
                    while (c != null && c.moveToNext()) {
                        long id = c.getLong(0);
                        String file = c.getString(1), title = c.getString(2), artist = c.getString(3);
                        String nm = (title != null && title.trim().length() > 0) ? title.trim() : file;
                        if (nm == null) nm = "lagu";
                        if (title != null && title.trim().length() > 0 && artist != null
                                && artist.trim().length() > 0 && !artist.contains("<unknown>"))
                            nm = nm + " \u2014 " + artist.trim();
                        tr.add(new PlayerService.Track(ContentUris.withAppendedId(base, id).toString(), nm));
                    }
                } catch (Exception e) {
                } finally {
                    if (c != null) c.close();
                }
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        PlayerService sv = PlayerService.inst;
                        if (sv != null) sv.addTracks(tr);
                        toast(tr.size() + " lagu mp3 ditemukan");
                    }
                });
            }
        }).start();
    }

    // ================================================================ tambah lagu / folder

    static class F {
        Uri uri;
        String name;
        F(Uri u, String n) { uri = u; name = n; }
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (res != RESULT_OK || data == null) return;
        if (req == 1) {
            final ArrayList<Uri> uris = new ArrayList<Uri>();
            ClipData cd = data.getClipData();
            if (cd != null) {
                for (int i = 0; i < cd.getItemCount(); i++) uris.add(cd.getItemAt(i).getUri());
            } else if (data.getData() != null) uris.add(data.getData());
            for (Uri u : uris) {
                try { getContentResolver().takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION); }
                catch (Exception e) { }
            }
            toast("Memindai lagu\u2026");
            new Thread(new Runnable() {
                @Override public void run() {
                    ArrayList<F> fl = new ArrayList<F>();
                    for (Uri u : uris) fl.add(new F(u, queryName(u)));
                    finishAdd(fl);
                }
            }).start();
        } else if (req == 2) {
            final Uri tree = data.getData();
            if (tree == null) return;
            try { getContentResolver().takePersistableUriPermission(tree, Intent.FLAG_GRANT_READ_URI_PERMISSION); }
            catch (Exception e) { }
            toast("Memindai folder\u2026");
            new Thread(new Runnable() {
                @Override public void run() {
                    ArrayList<F> fl = new ArrayList<F>();
                    walk(tree, DocumentsContract.getTreeDocumentId(tree), fl, 0);
                    finishAdd(fl);
                }
            }).start();
        }
    }

    String queryName(Uri u) {
        Cursor c = null;
        try {
            c = getContentResolver().query(u, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null);
            if (c != null && c.moveToFirst()) return c.getString(0);
        } catch (Exception e) {
        } finally {
            if (c != null) c.close();
        }
        return null;
    }

    boolean isAudioName(String n) {
        if (n == null) return false;
        String l = n.toLowerCase(Locale.US);
        return l.endsWith(".mp3") || l.endsWith(".m4a") || l.endsWith(".aac") || l.endsWith(".ogg")
                || l.endsWith(".opus") || l.endsWith(".wav") || l.endsWith(".flac") || l.endsWith(".wma");
    }

    void walk(Uri tree, String docId, ArrayList<F> out, int depth) {
        if (depth > 8) return;
        Uri kids = DocumentsContract.buildChildDocumentsUriUsingTree(tree, docId);
        ArrayList<String> dirs = new ArrayList<String>();
        Cursor c = null;
        try {
            c = getContentResolver().query(kids, new String[]{
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                    DocumentsContract.Document.COLUMN_MIME_TYPE}, null, null, null);
            while (c != null && c.moveToNext()) {
                String id = c.getString(0), name = c.getString(1), mime = c.getString(2);
                if (DocumentsContract.Document.MIME_TYPE_DIR.equals(mime)) dirs.add(id);
                else if ((mime != null && mime.startsWith("audio/")) || isAudioName(name))
                    out.add(new F(DocumentsContract.buildDocumentUriUsingTree(tree, id), name));
            }
        } catch (Exception e) {
        } finally {
            if (c != null) c.close();
        }
        for (String d : dirs) walk(tree, d, out, depth + 1);
    }

    String niceName(F f) {
        String title = null, artist = null;
        MediaMetadataRetriever r = new MediaMetadataRetriever();
        try {
            r.setDataSource(this, f.uri);
            title = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE);
            artist = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST);
        } catch (Throwable e) {
        } finally {
            try { r.release(); } catch (Throwable e) { }
        }
        String base = f.name;
        if (base == null) base = f.uri.getLastPathSegment();
        if (base == null) base = "lagu";
        int dot = base.lastIndexOf('.');
        if (dot > 0) base = base.substring(0, dot);
        if (title == null || title.trim().length() == 0) return base;
        if (artist != null && artist.trim().length() > 0) return title.trim() + " \u2014 " + artist.trim();
        return title.trim();
    }

    void finishAdd(ArrayList<F> fl) {
        final ArrayList<PlayerService.Track> tr = new ArrayList<PlayerService.Track>();
        for (F f : fl) tr.add(new PlayerService.Track(f.uri.toString(), niceName(f)));
        runOnUiThread(new Runnable() {
            @Override public void run() {
                PlayerService sv = PlayerService.inst;
                if (sv != null) sv.addTracks(tr);
                toast(tr.size() + " lagu ditemukan");
            }
        });
    }

    // ================================================================ tampilan khusus

    static class WaveView extends View {
        final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
        byte[] d;

        WaveView(Context c) {
            super(c);
            line.setColor(Color.WHITE);
            line.setStyle(Paint.Style.STROKE);
            line.setStrokeWidth(2f * c.getResources().getDisplayMetrics().density);
        }

        void setData(byte[] w) { d = w; invalidate(); }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), hh = getHeight(), pad = 10 * getResources().getDisplayMetrics().density;
            if (d == null || d.length < 2) {
                c.drawLine(pad, hh / 2, w - pad, hh / 2, line);
                return;
            }
            Path p = new Path();
            int n = d.length;
            for (int i = 0; i < n; i++) {
                float x = pad + (w - 2 * pad) * i / (n - 1);
                float y = hh / 2 + (((d[i] & 0xFF) - 128) / 128f) * (hh / 2 - pad / 2);
                if (i == 0) p.moveTo(x, y); else p.lineTo(x, y);
            }
            c.drawPath(p, line);
        }
    }

    // tombol kendali putih seperti gambar: sebelumnya, putar, jeda, berikutnya
    static class TransportIcon extends View {
        static final int PREV = 0, PLAY = 1, PAUSE = 2, NEXT = 3;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        int type;

        TransportIcon(Context c, int t) {
            super(c);
            type = t;
            p.setColor(Color.WHITE);
            p.setStyle(Paint.Style.FILL);
        }

        void setType(int t) {
            if (t != type) { type = t; invalidate(); }
        }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), hh = getHeight();
            float H = Math.min(w, hh) * 0.42f;
            float cx = w / 2f, cy = hh / 2f;
            Path path = new Path();
            if (type == PREV || type == NEXT) {
                float bw = 0.17f * H, gap = 0.07f * H, tw = 0.62f * H, total = bw + gap + tw;
                float left = cx - total / 2f;
                if (type == PREV) {
                    c.drawRect(left, cy - H / 2f, left + bw, cy + H / 2f, p);
                    path.moveTo(left + bw + gap, cy);
                    path.lineTo(left + total, cy - 0.39f * H);
                    path.lineTo(left + total, cy + 0.39f * H);
                } else {
                    path.moveTo(left, cy - 0.39f * H);
                    path.lineTo(left + tw, cy);
                    path.lineTo(left, cy + 0.39f * H);
                    c.drawRect(left + tw + gap, cy - H / 2f, left + total, cy + H / 2f, p);
                }
                path.close();
                c.drawPath(path, p);
            } else if (type == PLAY) {
                float tw = 0.75f * H;
                path.moveTo(cx - tw * 0.4f, cy - 0.45f * H);
                path.lineTo(cx + tw * 0.6f, cy);
                path.lineTo(cx - tw * 0.4f, cy + 0.45f * H);
                path.close();
                c.drawPath(path, p);
            } else {
                float bw = 0.28f * H, gap = 0.26f * H, total = 2 * bw + gap;
                float left = cx - total / 2f;
                c.drawRect(left, cy - 0.42f * H, left + bw, cy + 0.42f * H, p);
                c.drawRect(left + bw + gap, cy - 0.42f * H, left + total, cy + 0.42f * H, p);
            }
        }
    }

    static class TimerIcon extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        TimerIcon(Context c) { super(c); }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), hh = getHeight(), m = Math.min(w, hh);
            float cx = w / 2f, cy = hh / 2f + m * 0.07f, r = m * 0.30f, sw = m * 0.075f;
            p.setColor(NAVY);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(sw);
            p.setStrokeCap(Paint.Cap.ROUND);
            c.drawCircle(cx, cy, r, p);
            c.drawLine(cx, cy - r, cx, cy - r - m * 0.09f, p);                       // batang atas
            c.drawLine(cx - m * 0.10f, cy - r - m * 0.10f, cx + m * 0.10f, cy - r - m * 0.10f, p); // tombol atas
            c.drawLine(cx + r * 0.72f, cy - r * 0.72f, cx + r * 0.95f, cy - r * 0.95f, p);        // tombol samping
            c.drawLine(cx, cy, cx + r * 0.50f, cy - r * 0.45f, p);                   // jarum
            p.setStyle(Paint.Style.FILL);
            c.drawCircle(cx, cy, sw * 0.8f, p);
        }
    }

    static class VolView extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        int level = 0;

        VolView(Context c) { super(c); }

        void setLevel(int l) {
            if (l != level) { level = l; invalidate(); }
        }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), hh = getHeight(), bh = hh / 10f;
            for (int i = 0; i < 10; i++) {          // i = 0 baris paling atas (paling lebar)
                boolean lit = (9 - i) < level;
                p.setColor(lit ? GREEN : 0xFF4A5278);
                float bw = w * (1f - 0.05f * i);
                c.drawRect(0, i * bh + 1, bw, (i + 1) * bh - 2, p);
            }
        }
    }

    static class Dot extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        boolean on;

        Dot(Context c) { super(c); }

        void setOn(boolean o) {
            if (o != on) { on = o; invalidate(); }
        }

        @Override protected void onDraw(Canvas c) {
            float st = 2 * getResources().getDisplayMetrics().density;
            float r = Math.min(getWidth(), getHeight()) / 2f - st;
            p.setStyle(Paint.Style.FILL);
            p.setColor(on ? GREEN : RED);
            c.drawCircle(getWidth() / 2f, getHeight() / 2f, r, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(st);
            p.setColor(NAVY);
            c.drawCircle(getWidth() / 2f, getHeight() / 2f, r, p);
        }
    }
}
