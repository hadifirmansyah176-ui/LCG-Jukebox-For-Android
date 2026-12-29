package com.musikH.lcgjukebox;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ContentUris;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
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
import android.provider.OpenableColumns;
import android.provider.Settings;
import android.text.InputType;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.StyleSpan;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainActivity extends Activity {

    // ================================================================ SKIN (warna tampilan)

    static final String[] KEYS = {"BAR", "BAR_TXT", "BG1", "BG2", "PANEL", "TXT", "STROKE", "SELBG", "SELTXT",
            "ROWBG", "DIV", "BTN", "BTN_STROKE", "BTN_TXT", "ON", "VOLBTN", "VOLBTN_TXT", "WAVEBG", "WAVELINE",
            "ARTBG", "HILITE", "VOLOFF", "SEEK"};

    static int BAR, BAR_TXT, BG1, BG2, PANEL, TXT, STROKE, SELBG, SELTXT, ROWBG, DIV, BTN, BTN_STROKE, BTN_TXT,
            ON, VOLBTN, VOLBTN_TXT, WAVEBG, WAVELINE, ARTBG, HILITE, VOLOFF, SEEK;

    static void applyColors(int[] c) {
        BAR = c[0]; BAR_TXT = c[1]; BG1 = c[2]; BG2 = c[3]; PANEL = c[4]; TXT = c[5]; STROKE = c[6];
        SELBG = c[7]; SELTXT = c[8]; ROWBG = c[9]; DIV = c[10]; BTN = c[11]; BTN_STROKE = c[12];
        BTN_TXT = c[13]; ON = c[14]; VOLBTN = c[15]; VOLBTN_TXT = c[16]; WAVEBG = c[17]; WAVELINE = c[18];
        ARTBG = c[19]; HILITE = c[20]; VOLOFF = c[21]; SEEK = c[22];
    }

    static int[] currentColors() {
        return new int[]{BAR, BAR_TXT, BG1, BG2, PANEL, TXT, STROKE, SELBG, SELTXT, ROWBG, DIV, BTN, BTN_STROKE,
                BTN_TXT, ON, VOLBTN, VOLBTN_TXT, WAVEBG, WAVELINE, ARTBG, HILITE, VOLOFF, SEEK};
    }

    static class Skin {
        String name, group;
        int[] c;
        Skin(String n, String g, int... col) {
            name = n;
            group = g;
            c = col.clone();
            for (int i = 0; i < c.length; i++) c[i] |= 0xFF000000;
        }
    }

    static final ArrayList<Skin> SKINS = new ArrayList<Skin>();

    static {
        SKINS.add(new Skin("Biru Laut (bawaan)", "Modern",
                0x1A2B6B, 0xFFFFFF, 0xD3D9F7, 0x8EA0E6, 0xE6EAFA, 0x1A2B6B, 0x1A2B6B, 0x1A2B6B, 0xFFFFFF,
                0xE9ECFB, 0xC5CCEC, 0xD32F2F, 0x8E1B1B, 0xFFFFFF, 0x3FCB3F, 0x7FE5D0, 0x1A2B6B, 0x22328A,
                0xFFFFFF, 0x5C6BC0, 0xE65100, 0x4A5278, 0xFFC107));
        SKINS.add(new Skin("Midnight Neon", "Modern",
                0x0A0B1A, 0xE8EAFF, 0x14162B, 0x1F2347, 0x232850, 0xE8EAFF, 0x00B8D4, 0x00B8D4, 0x001018,
                0x1B1F40, 0x2D3366, 0xFF2E63, 0xFF8FAB, 0xFFFFFF, 0x00E676, 0x00E5FF, 0x001018, 0x0A0B1A,
                0x00E5FF, 0x2D3366, 0xFFEA00, 0x3A4080, 0x00E5FF));
        SKINS.add(new Skin("Aurora Teal", "Modern",
                0x00695C, 0xFFFFFF, 0xE0F7F4, 0x9FDDD3, 0xF1FBF9, 0x004D40, 0x00695C, 0x00897B, 0xFFFFFF,
                0xE8F6F3, 0xB2DFDB, 0xFF7043, 0xBF360C, 0xFFFFFF, 0x00C853, 0x80CBC4, 0x004D40, 0x004D40,
                0xB9F6CA, 0x4DB6AC, 0xD84315, 0x5A8A83, 0xFF7043));
        SKINS.add(new Skin("Sunset", "Modern",
                0x4A148C, 0xFFFFFF, 0xFFE0B2, 0xF48FB1, 0xFFF3E0, 0x4A148C, 0x6A1B9A, 0x6A1B9A, 0xFFFFFF,
                0xFFF8EE, 0xF8BBD0, 0xE64A19, 0x8C2A0B, 0xFFFFFF, 0x43A047, 0xFFCC80, 0x4A148C, 0x4A148C,
                0xFFD54F, 0xBA68C8, 0xC2185B, 0x7E57C2, 0xFF6F00));
        SKINS.add(new Skin("Graphite Oranye", "Modern",
                0x121212, 0xFFFFFF, 0x2B2B2B, 0x1A1A1A, 0x333333, 0xF2F2F2, 0xFF9100, 0xFF9100, 0x000000,
                0x2A2A2A, 0x444444, 0x424242, 0xFF9100, 0xFFFFFF, 0x76FF03, 0xFF9100, 0x000000, 0x000000,
                0xFF9100, 0x424242, 0xFFAB40, 0x555555, 0xFF9100));
        SKINS.add(new Skin("Symbian Perak", "Klasik",
                0x2C4A7A, 0xFFFFFF, 0xF4F6F8, 0xC9D1DC, 0xFFFFFF, 0x1F2A3A, 0x7C8CA3, 0x3B6FB6, 0xFFFFFF,
                0xFFFFFF, 0xD0D6DE, 0xC0C7D1, 0x7C8CA3, 0x1F2A3A, 0x4CAF50, 0xD0D6DE, 0x1F2A3A, 0x1F2A3A,
                0x8FD3FF, 0xA9B6C7, 0x1565C0, 0x9AA6B5, 0x3B6FB6));
        SKINS.add(new Skin("Winamp Hijau", "Klasik",
                0x0B0B0B, 0x00FF00, 0x2A2A32, 0x15151A, 0x0F1A0F, 0x66FF66, 0x3A7A3A, 0x1E5B1E, 0xB6FFB6,
                0x0B140B, 0x1F3A1F, 0x2E2E36, 0x5A5A66, 0x66FF66, 0x00FF00, 0x2E2E36, 0x00FF00, 0x000000,
                0x00FF00, 0x1A2A1A, 0xFFFF00, 0x1F3A1F, 0x00FF00));
        SKINS.add(new Skin("Retro Amber", "Klasik",
                0x1A1100, 0xFFB000, 0x2A1D00, 0x120C00, 0x1F1600, 0xFFB000, 0x8A6200, 0x8A6200, 0xFFE9A8,
                0x171000, 0x3A2A00, 0x3A2A00, 0xFFB000, 0xFFB000, 0xFFB000, 0x3A2A00, 0xFFB000, 0x000000,
                0xFFB000, 0x2A1D00, 0xFFFFFF, 0x4A3600, 0xFFB000));
        SKINS.add(new Skin("Kayu Hi-Fi", "Klasik",
                0x3E2723, 0xFFE0B2, 0xD7CCC8, 0xA1887F, 0xEFEBE9, 0x3E2723, 0x5D4037, 0x5D4037, 0xFFE0B2,
                0xF5F0EE, 0xD7CCC8, 0x8D6E63, 0x4E342E, 0xFFFFFF, 0x7CB342, 0xFFCC80, 0x3E2723, 0x3E2723,
                0xFFCC80, 0x8D6E63, 0xBF360C, 0x6D4C41, 0xFF8F00));
    }

    static String skinJson(Skin k) throws Exception {
        JSONObject o = new JSONObject();
        o.put("name", k.name);
        o.put("group", k.group);
        for (int i = 0; i < KEYS.length; i++) o.put(KEYS[i], String.format("#%06X", k.c[i] & 0xFFFFFF));
        return o.toString();
    }

    static Skin skinFrom(JSONObject o) throws Exception {
        int[] base = SKINS.get(0).c;
        int[] c = new int[KEYS.length];
        for (int i = 0; i < KEYS.length; i++)
            c[i] = o.has(KEYS[i]) ? Color.parseColor(o.getString(KEYS[i])) : base[i];
        return new Skin(o.optString("name", "Skin"), o.optString("group", "Saya"), c);
    }

    // ================================================================ data & tampilan

    PlayerService s;
    int lastVersion = -1;
    int pane = 0;                       // 0 = daftar lagu, 1 = lirik, 2 = album art
    boolean dragging, exiting;
    final Handler h = new Handler(Looper.getMainLooper());
    AudioManager am;

    TextView tvTime, tvElapsed, tvTotal, tvVol, tvBitrate, tvArtist, tvTitle, tvNext, tvTrack, tvHeader, tvTimer;
    TransportIcon btnPlay;
    ImageView art, artBig;
    WaveView waveView;
    VolView volView;
    Dot dotShuffle, dotBoost;
    SeekBar seek;
    LinearLayout listBox, lyricPane, artPane, lyBox;
    ScrollView listScroll, lyScroll;
    TextView lyStatus, artStatus;
    FrameLayout lbox;

    // lirik
    final ArrayList<Long> lyT = new ArrayList<Long>();
    final ArrayList<String> lyL = new ArrayList<String>();
    final ArrayList<TextView> lyViews = new ArrayList<TextView>();
    boolean lySynced;
    boolean skinRandom = false;         // ganti skin otomatis tiap lagu berganti
    String lastTrackUri;
    final java.util.Random rnd = new java.util.Random();
    String lyRaw, lyUri, pendingSkinJson;
    String pendSaveUri;      // lagu yang sedang disimpan ke file (untuk ulang setelah izin)
    byte[] pendSaveImg;
    int lyCur = -1, lyReq = 0;
    boolean lyRun = true;               // lirik berjalan (sorot + gulir otomatis) ON/OFF
    TextView btnLyRun;

    // album art
    Bitmap curArt;
    String curTitle = "";

    // ================================================================ siklus hidup

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        am = (AudioManager) getSystemService(AUDIO_SERVICE);
        setVolumeControlStream(AudioManager.STREAM_MUSIC);
        applyColors(SKINS.get(0).c);
        lyRun = getSharedPreferences("lcg", MODE_PRIVATE).getBoolean("ly_run", true);
        skinRandom = getSharedPreferences("lcg", MODE_PRIVATE).getBoolean("skin_random", false);
        try {
            String j = getSharedPreferences("lcg", MODE_PRIVATE).getString("skin_cur", null);
            if (j != null) applyColors(skinFrom(new JSONObject(j)).c);
        } catch (Throwable e) { }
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
        if (pane != 0) { setPane(0); return; }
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
            waveView.setData(sv != null ? sv.fft : null);
            h.postDelayed(this, 60);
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
        x.setTextColor(TXT);
        if (bold) x.setTypeface(Typeface.DEFAULT_BOLD);
        return x;
    }

    LinearLayout.LayoutParams lp(int w, int hh, int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, hh);
        p.setMargins(dp(l), dp(t), dp(r), dp(b));
        return p;
    }

    // satu baris waktu: angka selalu di tengah; tanda "-" menggantung di kiri angka agar semua angka rata
    LinearLayout timeRow(TextView digits, String lead) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView left = txt(lead, 17, true);
        left.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        left.setIncludeFontPadding(false);
        row.addView(left, new LinearLayout.LayoutParams(0, -2, 1f));
        digits.setGravity(Gravity.CENTER);
        row.addView(digits, new LinearLayout.LayoutParams(-2, -2));
        row.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));
        return row;
    }

    TextView barBtn(String t, View.OnClickListener c) {
        TextView x = txt(t, 26, true);
        x.setTextColor(BAR_TXT);
        x.setGravity(Gravity.CENTER);
        x.setOnClickListener(c);
        return x;
    }

    TextView tbtn(String label, boolean danger, View.OnClickListener l) {
        TextView t = txt(label, 12, true);
        t.setGravity(Gravity.CENTER);
        t.setSingleLine(true);
        t.setTextColor(danger ? 0xFFFFFFFF : SELTXT);
        t.setBackground(box(danger ? 0xFFC62828 : SELBG, danger ? 0xFF8E1B1B : STROKE, 8, 1));
        t.setOnClickListener(l);
        return t;
    }

    LinearLayout toolbar(TextView... bs) {
        LinearLayout r = new LinearLayout(this);
        r.setPadding(dp(4), dp(4), dp(4), dp(4));
        r.setBackgroundColor(ROWBG);
        for (TextView t : bs) {
            float wgt = (t.getTag() instanceof Float) ? (Float) t.getTag() : 1f;
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -1, wgt);
            p.setMargins(dp(2), 0, dp(2), 0);
            r.addView(t, p);
        }
        return r;
    }

    // tombol ACAK/BOOST ukuran kecil + titik status di sebelahnya
    View compactToggle(String label, final boolean isShuffle, int widthDp) {
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        TextView t = txt(label, 12, true);
        t.setTextColor(BTN_TXT);
        t.setGravity(Gravity.CENTER);
        t.setIncludeFontPadding(false);
        t.setBackground(box(BTN, BTN_STROKE, 8, 2));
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
        r.addView(t, new LinearLayout.LayoutParams(dp(widthDp), dp(26)));
        r.addView(d, lp(dp(18), dp(18), 6, 0, 0, 0));
        return r;
    }

    View toggleRow(String label, final boolean isShuffle) {
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        TextView t = txt(label, 16, true);
        t.setTextColor(BTN_TXT);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(10), dp(6), dp(10), dp(6));
        t.setBackground(box(BTN, BTN_STROKE, 8, 2));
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
        View.OnClickListener c = new View.OnClickListener() {
            @Override public void onClick(View v) {
                am.adjustStreamVolume(AudioManager.STREAM_MUSIC,
                        up ? AudioManager.ADJUST_RAISE : AudioManager.ADJUST_LOWER, 0);
                refresh();
            }
        };
        int id = getResources().getIdentifier(up ? "vol_up" : "vol_down", "drawable", getPackageName());
        if (id != 0) {   // pakai gambar sendiri jika ada (vol_up.png / vol_down.png)
            ImageView iv = new ImageView(this);
            iv.setImageResource(id);
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            iv.setOnClickListener(c);
            return iv;
        }
        TextView t = txt(up ? "+" : "\u2212", 24, true);
        t.setTextColor(VOLBTN_TXT);
        t.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(VOLBTN);
        t.setBackground(g);
        t.setOnClickListener(c);
        return t;
    }

    void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{BG1, BG2}));

        // ---- bar judul: tombol lirik (kiri), judul, timer (kanan)
        FrameLayout bar = new FrameLayout(this);
        bar.setBackgroundColor(BAR);
        TextView title = txt("LCG Jukebox", 20, true);
        title.setTextColor(BAR_TXT);
        title.setGravity(Gravity.CENTER);
        bar.addView(title, new FrameLayout.LayoutParams(-1, -1));

        FrameLayout lb = new FrameLayout(this);
        lb.setBackground(box(PANEL, BAR_TXT, 8, 1));
        lb.addView(new LyricsIcon(this), new FrameLayout.LayoutParams(-1, -1));
        lb.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { setPane(pane == 1 ? 0 : 1); }
        });
        FrameLayout.LayoutParams llp = new FrameLayout.LayoutParams(dp(44), dp(44),
                Gravity.START | Gravity.CENTER_VERTICAL);
        llp.leftMargin = dp(8);
        bar.addView(lb, llp);

        FrameLayout sb = new FrameLayout(this);
        sb.setBackground(box(PANEL, BAR_TXT, 8, 1));
        sb.addView(new ArrowIcon(this), new FrameLayout.LayoutParams(-1, -1));
        sb.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { nextSkin(); }
        });
        sb.setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) { skinDialog(); return true; }
        });
        FrameLayout.LayoutParams slp = new FrameLayout.LayoutParams(dp(44), dp(44),
                Gravity.START | Gravity.CENTER_VERTICAL);
        slp.leftMargin = dp(8 + 44 + 8);
        bar.addView(sb, slp);

        FrameLayout tb = new FrameLayout(this);
        tb.setBackground(box(PANEL, BAR_TXT, 8, 1));
        int tid = getResources().getIdentifier("ikon_timer", "drawable", getPackageName());
        if (tid != 0) {
            ImageView iv = new ImageView(this);
            iv.setImageResource(tid);
            iv.setPadding(dp(3), dp(3), dp(3), dp(3));
            tb.addView(iv, new FrameLayout.LayoutParams(-1, -1));
        } else {
            tb.addView(new TimerIcon(this), new FrameLayout.LayoutParams(-1, -1));
        }
        tvTimer = txt("", 10, true);
        tvTimer.setTextColor(BAR_TXT);
        tvTimer.setBackground(box(BAR, BAR_TXT, 6, 1));
        tvTimer.setPadding(dp(3), dp(1), dp(3), dp(1));
        tvTimer.setVisibility(View.GONE);
        FrameLayout.LayoutParams bdg = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        bdg.bottomMargin = dp(1);
        tb.addView(tvTimer, bdg);
        tb.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { timerDialog(); }
        });
        FrameLayout.LayoutParams tlp = new FrameLayout.LayoutParams(dp(44), dp(44),
                Gravity.END | Gravity.CENTER_VERTICAL);
        tlp.rightMargin = dp(8);
        bar.addView(tb, tlp);

        FrameLayout ab = new FrameLayout(this);
        ab.setBackground(box(PANEL, BAR_TXT, 8, 1));
        ab.addView(new ArtIcon(this), new FrameLayout.LayoutParams(-1, -1));
        ab.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { setPane(pane == 2 ? 0 : 2); }
        });
        FrameLayout.LayoutParams alp = new FrameLayout.LayoutParams(dp(44), dp(44),
                Gravity.END | Gravity.CENTER_VERTICAL);
        alp.rightMargin = dp(8 + 44 + 8);
        bar.addView(ab, alp);
        root.addView(bar, new LinearLayout.LayoutParams(-1, dp(50)));

        // ---- isi
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(10), dp(8), dp(10), dp(6));
        root.addView(body, new LinearLayout.LayoutParams(-1, 0, 1f));

        // blok atas (susunan baru): kiri = gambar album, waktu, ACAK/BOOST; kanan = visualizer, volume
        FrameLayout top = new FrameLayout(this);
        int sw = (int) (getResources().getDisplayMetrics().widthPixels / getResources().getDisplayMetrics().density);
        int vizW = Math.max(120, Math.min(182, sw - 20 - 150 - 6));

        waveView = new WaveView(this);
        waveView.setBackground(box(WAVEBG, STROKE, 12, 2));
        top.addView(waveView, new FrameLayout.LayoutParams(dp(vizW), dp(76), Gravity.END | Gravity.TOP));

        art = new ImageView(this);
        art.setScaleType(ImageView.ScaleType.FIT_CENTER);
        art.setPadding(dp(3), dp(3), dp(3), dp(3));
        art.setBackground(box(ARTBG, STROKE, 12, 2));
        art.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { setPane(pane == 2 ? 0 : 2); }
        });
        FrameLayout.LayoutParams al = new FrameLayout.LayoutParams(dp(120), dp(116), Gravity.START | Gravity.TOP);
        al.leftMargin = dp(12);
        al.topMargin = dp(3);
        top.addView(art, al);

        // waktu dalam satu baris: maju | sisa | panjang lagu
        LinearLayout timeBox = new LinearLayout(this);
        timeBox.setOrientation(LinearLayout.HORIZONTAL);
        timeBox.setGravity(Gravity.CENTER_VERTICAL);
        timeBox.setPadding(dp(4), 0, dp(4), 0);
        timeBox.setBackground(box(PANEL, STROKE, 12, 2));
        tvElapsed = txt("0:00", 15, true);
        tvElapsed.setTextColor(HILITE);
        tvTime = txt("-0:00", 15, true);
        tvTotal = txt("0:00", 15, true);
        for (TextView t : new TextView[]{tvElapsed, tvTime, tvTotal}) {
            t.setGravity(Gravity.CENTER);
            t.setSingleLine(true);
            t.setIncludeFontPadding(false);
            timeBox.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        }
        FrameLayout.LayoutParams tl = new FrameLayout.LayoutParams(dp(148), dp(26), Gravity.START | Gravity.TOP);
        tl.topMargin = dp(123);
        top.addView(timeBox, tl);

        // ACAK dan BOOST berdampingan di bawah waktu
        FrameLayout.LayoutParams acl = new FrameLayout.LayoutParams(-2, dp(26), Gravity.START | Gravity.TOP);
        acl.leftMargin = dp(2);
        acl.topMargin = dp(162);
        top.addView(compactToggle("ACAK", true, 71), acl);
        FrameLayout.LayoutParams bol = new FrameLayout.LayoutParams(-2, dp(26), Gravity.START | Gravity.TOP);
        bol.leftMargin = dp(106);
        bol.topMargin = dp(162);
        top.addView(compactToggle("BOOST", false, 68), bol);

        // volume: angka di atas bar, tombol di kanannya
        LinearLayout volBox = new LinearLayout(this);
        volBox.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout barsCol = new LinearLayout(this);
        barsCol.setOrientation(LinearLayout.VERTICAL);
        barsCol.setGravity(Gravity.CENTER_HORIZONTAL);
        tvVol = txt("0", 22, true);
        tvVol.setGravity(Gravity.CENTER);
        tvVol.setIncludeFontPadding(false);
        barsCol.addView(tvVol, new LinearLayout.LayoutParams(-2, dp(26)));
        volView = new VolView(this);
        barsCol.addView(volView, new LinearLayout.LayoutParams(dp(34), dp(79)));
        volBox.addView(barsCol, new LinearLayout.LayoutParams(-2, -2));
        LinearLayout vb = new LinearLayout(this);
        vb.setOrientation(LinearLayout.VERTICAL);
        vb.addView(volButton(true), new LinearLayout.LayoutParams(dp(38), dp(38)));
        vb.addView(volButton(false), lp(dp(38), dp(38), 0, 4, 0, 0));
        LinearLayout.LayoutParams vbl = new LinearLayout.LayoutParams(-2, -2);
        vbl.leftMargin = dp(12);
        vbl.topMargin = dp(26);
        volBox.addView(vb, vbl);
        FrameLayout.LayoutParams vgl = new FrameLayout.LayoutParams(-2, -2, Gravity.END | Gravity.TOP);
        vgl.topMargin = dp(83);
        top.addView(volBox, vgl);

        body.addView(top, lp(-1, dp(188), 0, 0, 0, 8));


        // info lagu
        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setPadding(dp(12), dp(4), dp(12), dp(6));
        info.setBackground(box(PANEL, STROKE, 12, 2));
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
        seek.getThumb().setColorFilter(SEEK, PorterDuff.Mode.SRC_IN);
        seek.getProgressDrawable().setColorFilter(VOLOFF, PorterDuff.Mode.SRC_IN);
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar sb, int p, boolean user) {
                if (user && s != null) {
                    tvTime.setText("-" + fmt(Math.max(0, s.dur() - p)));
                    tvElapsed.setText(fmt(p));
                }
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
        nx.setBackground(box(PANEL, STROKE, 12, 2));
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

        // judul bagian bawah (daftar lagu / lirik / album art)
        tvHeader = txt("Daftar Lagu (0)", 15, true);
        body.addView(tvHeader, lp(-1, -2, 0, 6, 0, 3));

        // kotak berbingkai: tiga tampilan yang saling bergantian
        lbox = new FrameLayout(this);
        lbox.setBackground(box(BAR, STROKE, 14, 2));
        lbox.setPadding(dp(5), dp(5), dp(5), dp(5));
        lbox.setMinimumHeight(dp(110));
        FrameLayout inner = new FrameLayout(this);
        inner.setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View v, Outline o) {
                o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), dp(9));
            }
        });
        inner.setClipToOutline(true);

        // (0) daftar lagu
        listBox = new LinearLayout(this);
        listBox.setOrientation(LinearLayout.VERTICAL);
        listBox.setBackgroundColor(DIV);
        listScroll = new ScrollView(this);
        listScroll.setVerticalScrollBarEnabled(false);
        listScroll.addView(listBox, new FrameLayout.LayoutParams(-1, -2));
        inner.addView(listScroll, new FrameLayout.LayoutParams(-1, -1));

        // (1) lirik
        lyricPane = new LinearLayout(this);
        lyricPane.setOrientation(LinearLayout.VERTICAL);
        lyricPane.setBackgroundColor(PANEL);
        lyricPane.addView(toolbar(
                tbtn("Download", false, new View.OnClickListener() {
                    @Override public void onClick(View v) { lyricsPick(null); }
                }),
                tbtn("Save as", false, new View.OnClickListener() {
                    @Override public void onClick(View v) { saveLyricsAs(); }
                }),
                tbtn("Hapus", true, new View.OnClickListener() {
                    @Override public void onClick(View v) { deleteLyrics(); }
                })), new LinearLayout.LayoutParams(-1, dp(40)));
        FrameLayout lyFrame = new FrameLayout(this);
        lyBox = new LinearLayout(this);
        lyBox.setOrientation(LinearLayout.VERTICAL);
        lyBox.setPadding(dp(6), dp(60), dp(6), dp(120));
        lyScroll = new ScrollView(this);
        lyScroll.setVerticalScrollBarEnabled(false);
        lyScroll.addView(lyBox, new FrameLayout.LayoutParams(-1, -2));
        lyFrame.addView(lyScroll, new FrameLayout.LayoutParams(-1, -1));
        lyStatus = txt("", 14, false);
        lyStatus.setGravity(Gravity.CENTER);
        lyStatus.setPadding(dp(16), dp(16), dp(16), dp(16));
        lyFrame.addView(lyStatus, new FrameLayout.LayoutParams(-1, -1));
        btnLyRun = new TextView(this);
        btnLyRun.setGravity(Gravity.CENTER);
        btnLyRun.setTextColor(Color.WHITE);
        btnLyRun.setTypeface(Typeface.DEFAULT_BOLD);
        btnLyRun.setTextSize(11);
        btnLyRun.setShadowLayer(3f, 0f, 1f, 0xFF000000);
        GradientDrawable yg = new GradientDrawable();
        yg.setShape(GradientDrawable.OVAL);
        yg.setColor(0xFFFFC107);
        btnLyRun.setBackground(yg);
        btnLyRun.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { toggleLyRun(); }
        });
        FrameLayout.LayoutParams brl = new FrameLayout.LayoutParams(dp(40), dp(40), Gravity.END | Gravity.TOP);
        brl.topMargin = dp(10);
        brl.rightMargin = dp(10);
        lyFrame.addView(btnLyRun, brl);
        updateLyRunButton();
        lyricPane.addView(lyFrame, new LinearLayout.LayoutParams(-1, 0, 1f));
        inner.addView(lyricPane, new FrameLayout.LayoutParams(-1, -1));

        // (2) album art
        artPane = new LinearLayout(this);
        artPane.setOrientation(LinearLayout.VERTICAL);
        artPane.setBackgroundColor(PANEL);
        TextView aIns = tbtn("Insert Picture", false, new View.OnClickListener() {
            @Override public void onClick(View v) { artInsert(); }
        });
        TextView aDl = tbtn("Download", false, new View.OnClickListener() {
            @Override public void onClick(View v) { artDownload(); }
        });
        TextView aSv = tbtn("Save", false, new View.OnClickListener() {
            @Override public void onClick(View v) { artSaveToFile(); }
        });
        TextView aSa = tbtn("Save As", false, new View.OnClickListener() {
            @Override public void onClick(View v) { artSaveAs(); }
        });
        TextView aDel = tbtn("Delete", true, new View.OnClickListener() {
            @Override public void onClick(View v) { artDelete(); }
        });
        for (TextView t : new TextView[]{aIns, aDl, aSv, aSa, aDel}) t.setTextSize(10);
        aIns.setTag(1.7f);
        artPane.addView(toolbar(aIns, aDl, aSv, aSa, aDel), new LinearLayout.LayoutParams(-1, dp(40)));
        artBig = new ImageView(this);
        artBig.setScaleType(ImageView.ScaleType.FIT_CENTER);
        artBig.setPadding(dp(8), dp(8), dp(8), dp(8));
        artPane.addView(artBig, new LinearLayout.LayoutParams(-1, 0, 1f));
        artStatus = txt("", 12, false);
        artStatus.setGravity(Gravity.CENTER);
        artStatus.setPadding(dp(6), 0, dp(6), dp(6));
        artPane.addView(artStatus, new LinearLayout.LayoutParams(-1, -2));
        inner.addView(artPane, new FrameLayout.LayoutParams(-1, -1));

        lbox.addView(inner, new FrameLayout.LayoutParams(-1, -1));
        body.addView(lbox, new LinearLayout.LayoutParams(-1, 0, 1f));

        // ---- bar bawah
        LinearLayout bottom = new LinearLayout(this);
        bottom.setBackgroundColor(BAR);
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
        try { getWindow().setStatusBarColor(BAR); } catch (Throwable t) { }
        setPane(pane);
        if (!lyL.isEmpty()) renderLyrics(null);
    }

    void setPane(int p) {
        pane = p;
        listScroll.setVisibility(p == 0 ? View.VISIBLE : View.GONE);
        lyricPane.setVisibility(p == 1 ? View.VISIBLE : View.GONE);
        artPane.setVisibility(p == 2 ? View.VISIBLE : View.GONE);
        updateHeader();
        lyCur = -1;
        if (p == 1) getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        else getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (p == 1) ensureLyrics();
        if (p == 2) showArtPane();
    }

    void updateHeader() {
        int n = s == null ? 0 : s.list.size();
        tvHeader.setText(pane == 0 ? "Daftar Lagu (" + n + ")" : (pane == 1 ? "Lirik" : "Album Art"));
    }

    // ================================================================ pembaruan tampilan

    static String fmt(int ms) {
        int sec = ms / 1000;
        return String.format(Locale.US, "%d:%02d", sec / 60, sec % 60);
    }

    void toast(String m) { Toast.makeText(this, m, Toast.LENGTH_SHORT).show(); }

    String curUri() {
        if (s == null || s.list.isEmpty() || s.index >= s.list.size()) return null;
        return s.list.get(s.index).uri;
    }

    void refresh() {
        if (exiting) return;
        s = PlayerService.inst;
        if (s == null) {
            try { startService(new Intent(this, PlayerService.class)); } catch (Throwable t) { }
            return;
        }
        if (s.version != lastVersion) {
            lastVersion = s.version;
            String cu = curUri();
            boolean trackChanged = lastTrackUri != null && cu != null && !cu.equals(lastTrackUri);
            lastTrackUri = cu;
            onTrackChanged();
            refreshRows();
            if (trackChanged && skinRandom) randomSkin();
        }
        btnPlay.setType(s.isPlaying() ? TransportIcon.PAUSE : TransportIcon.PLAY);
        int d = s.dur(), p = s.pos();
        tvTotal.setText(fmt(d));
        if (!dragging) {
            seek.setMax(Math.max(d, 1));
            seek.setProgress(p);
            tvTime.setText("-" + fmt(Math.max(0, d - p)));
            tvElapsed.setText(fmt(p));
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
        tvTimer.setVisibility(left > 0 ? View.VISIBLE : View.GONE);
        if (pane == 1) updateLyricHighlight();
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
        int kbps, hz, dur;
        Bitmap art;
    }

    void onTrackChanged() {
        int n = s.list.size();
        updateHeader();
        if (n == 0 || s.index >= n) {
            setLabel(tvArtist, "Artist: ", "-");
            setLabel(tvTitle, "Title: ", "-");
            tvNext.setText("-");
            tvTrack.setText("Track: 0/0");
            tvBitrate.setText("");
            art.setImageDrawable(null);
            curArt = null;
            return;
        }
        final PlayerService.Track t = s.list.get(s.index);
        final int idx = s.index;
        tvTrack.setText("Track: " + (idx + 1) + "/" + n);
        tvNext.setText(s.list.get(s.nextIdx < n ? s.nextIdx : 0).name);
        setLabel(tvArtist, "Artist: ", "-");
        setLabel(tvTitle, "Title: ", (idx + 1) + ". " + t.name);
        tvBitrate.setText("");
        art.setImageDrawable(null);

        final int ver = s.version;
        new Thread(new Runnable() {
            @Override public void run() {
                final Meta m = readMeta(t.uri);
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (s == null || s.version != ver) return;
                        showMeta(m, t.name, idx);
                    }
                });
            }
        }).start();
        ensureLyrics();
    }

    void showMeta(Meta m, String fallback, int idx) {
        String ti = (m.title != null && m.title.trim().length() > 0) ? m.title : fallback;
        String ar = (m.artist != null && m.artist.trim().length() > 0) ? m.artist : "-";
        curTitle = ti;
        curArt = m.art;
        setLabel(tvArtist, "Artist: ", ar);
        setLabel(tvTitle, "Title: ", (idx + 1) + ". " + ti);
        String br = "";
        if (m.kbps > 0) br = m.kbps + "kbps";
        if (m.hz > 0) br += (br.length() > 0 ? "/" : "") + (m.hz / 1000) + "KHz";
        tvBitrate.setText(br);
        if (m.art != null) art.setImageBitmap(m.art); else art.setImageDrawable(null);
        if (pane == 2) showArtPane();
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
            String du = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
            if (du != null) m.dur = Integer.parseInt(du);
            byte[] pic = r.getEmbeddedPicture();
            if (pic != null) m.art = decodeScaled(pic, 400);
        } catch (Throwable e) {
        } finally {
            try { r.release(); } catch (Throwable e) { }
        }
        try {   // gambar kustom (hasil download / insert) menggantikan gambar bawaan lagu
            File af = PlayerService.artFile(this, uri);
            if (af.exists()) {
                Bitmap cb = BitmapFactory.decodeFile(af.getAbsolutePath());
                if (cb != null) m.art = cb;
            }
        } catch (Throwable e) { }
        try { if (PlayerService.noArtFile(this, uri).exists()) m.art = null; } catch (Throwable e) { }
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

    static Bitmap decodeScaled(byte[] d, int max) {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(d, 0, d.length, o);
        int ss = 1;
        while (Math.max(o.outWidth, o.outHeight) / ss > max) ss *= 2;
        BitmapFactory.Options o2 = new BitmapFactory.Options();
        o2.inSampleSize = ss;
        return BitmapFactory.decodeByteArray(d, 0, d.length, o2);
    }

    // ================================================================ daftar lagu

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
                        .setPositiveButton("Hapus", new DialogInterface.OnClickListener() {
                            @Override public void onClick(DialogInterface d, int w) { s.removeAt(pos); }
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
            t.setBackgroundColor(cur ? SELBG : ROWBG);
            t.setTextColor(cur ? SELTXT : TXT);
        }
        final int y = Math.max(0, s.index - 2) * dp(35);
        listScroll.post(new Runnable() {
            @Override public void run() { listScroll.scrollTo(0, y); }
        });
    }

    // ================================================================ LIRIK

    static class LyLine {
        long t;
        String s;
        LyLine(long t, String s) { this.t = t; this.s = s; }
    }

    void ensureLyrics() {
        if (pane != 1) return;
        String u = curUri();
        if (u == null) { showLyricsText(null, "Belum ada lagu"); return; }
        if (!u.equals(lyUri)) lyricsLoad(false);
    }

    void lyricsLoad(final boolean force) {
        final String uri = curUri();
        if (uri == null) { showLyricsText(null, "Belum ada lagu"); return; }
        final String trackName = s.list.get(s.index).name;
        lyUri = uri;
        final int req = ++lyReq;
        showLyricsText(null, "Mencari lirik\u2026");
        new Thread(new Runnable() {
            @Override public void run() {
                String raw = null;
                boolean saved = false;
                File f = PlayerService.lrcFile(getApplicationContext(), uri);
                try {
                    if (!force && f.exists()) raw = new String(readAll(new java.io.FileInputStream(f)), "UTF-8");
                    if (raw == null) {
                        Meta m = readMeta(uri);
                        String t = (m.title != null && m.title.trim().length() > 0) ? m.title : stripArtist(trackName);
                        raw = fetchLyrics(t, m.dur);
                        if (raw != null && force) { writeBytes(f, raw.getBytes("UTF-8")); saved = true; }
                    }
                } catch (Throwable e) { }
                final String fr = raw;
                final boolean fs = saved;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (req != lyReq) return;
                        if (fr != null) {
                            showLyricsText(fr, null);
                            if (force) toast(fs ? "Lirik diunduh dan disimpan" : "Lirik ditemukan");
                        } else {
                            showLyricsText(null, "Lirik tidak ditemukan.\nPeriksa internet lalu tekan Download.");
                            if (force) toast("Gagal mengunduh lirik");
                        }
                    }
                });
            }
        }).start();
    }

    // ---- Download: cari beberapa kandidat lirik lalu pilih yang pas
    static class Cand {
        String track, artist, synced, plain;
        double dur, diff;
        boolean hasSynced() { return synced != null && synced.trim().length() > 0; }
        String raw() { return hasSynced() ? synced : plain; }
    }

    ArrayList<Cand> fetchCandidates(String title, String manual, int durMs) {
        ArrayList<String> urls = new ArrayList<String>();
        String base = "https://lrclib.net/api/search?";
        if (manual != null && manual.trim().length() > 0) {
            urls.add(base + "q=" + enc(manual.trim()));
        } else {
            String c = cleanQuery(title);
            if (c.length() == 0) return new ArrayList<Cand>();
            int dash = c.indexOf(" - ");
            if (dash > 0) {
                String a = c.substring(0, dash).trim(), t = c.substring(dash + 3).trim();
                urls.add(base + "track_name=" + enc(t) + "&artist_name=" + enc(a));
                urls.add(base + "q=" + enc(a + " " + t));
                urls.add(base + "q=" + enc(t));
            } else {
                urls.add(base + "q=" + enc(c));
            }
        }
        ArrayList<Cand> out = new ArrayList<Cand>();
        java.util.HashSet<String> seen = new java.util.HashSet<String>();
        for (String u : urls) {
            try {
                JSONArray arr = new JSONArray(httpText(u));
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.getJSONObject(i);
                    String sy = o.isNull("syncedLyrics") ? "" : o.optString("syncedLyrics", "");
                    String pl = o.isNull("plainLyrics") ? "" : o.optString("plainLyrics", "");
                    if (sy.trim().length() == 0 && pl.trim().length() == 0) continue;
                    String key = o.optString("id", "") + "|" + o.optString("trackName", "") + "|" + o.optString("artistName", "");
                    if (!seen.add(key)) continue;
                    Cand k = new Cand();
                    k.track = o.optString("trackName", "?");
                    k.artist = o.optString("artistName", "?");
                    k.synced = sy;
                    k.plain = pl;
                    k.dur = o.optDouble("duration", 0);
                    k.diff = (durMs > 0 && k.dur > 0) ? Math.abs(k.dur - durMs / 1000.0) : 9999;
                    out.add(k);
                }
            } catch (Throwable e) { }
        }
        Collections.sort(out, new Comparator<Cand>() {
            @Override public int compare(Cand a, Cand b) {
                if (a.hasSynced() != b.hasSynced()) return a.hasSynced() ? -1 : 1;
                return a.diff < b.diff ? -1 : (a.diff > b.diff ? 1 : 0);
            }
        });
        while (out.size() > 15) out.remove(out.size() - 1);
        return out;
    }

    void lyricsPick(final String manual) {
        final String uri = curUri();
        if (uri == null) { toast("Belum ada lagu"); return; }
        final String trackName = s.list.get(s.index).name;
        toast("Mencari lirik yang pas\u2026");
        new Thread(new Runnable() {
            @Override public void run() {
                ArrayList<Cand> found = null;
                String t = "";
                try {
                    Meta m = readMeta(uri);
                    t = (m.title != null && m.title.trim().length() > 0) ? m.title : stripArtist(trackName);
                    found = fetchCandidates(t, manual, m.dur);
                } catch (Throwable e) { }
                final ArrayList<Cand> fl = (found == null) ? new ArrayList<Cand>() : found;
                final String fq = (manual != null && manual.trim().length() > 0) ? manual.trim() : cleanQuery(t);
                runOnUiThread(new Runnable() {
                    @Override public void run() { showCandDialog(uri, fl, fq); }
                });
            }
        }).start();
    }

    void showCandDialog(final String uri, final ArrayList<Cand> list, final String query) {
        if (list.isEmpty()) {
            toast("Lirik tidak ditemukan. Coba cari manual");
            manualSearchDialog(query);
            return;
        }
        String[] labels = new String[list.size()];
        for (int i = 0; i < list.size(); i++) {
            Cand k = list.get(i);
            String d = k.dur > 0 ? fmt((int) (k.dur * 1000)) : "?";
            labels[i] = k.artist + " \u2014 " + k.track + "\n" + d + (k.hasSynced() ? "  \u2022 berwaktu" : "  \u2022 teks saja");
        }
        new AlertDialog.Builder(this).setTitle("Pilih lirik yang pas")
                .setItems(labels, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        String raw = list.get(w).raw();
                        try { writeBytes(PlayerService.lrcFile(MainActivity.this, uri), raw.getBytes("UTF-8")); }
                        catch (Throwable e) { }
                        if (uri.equals(curUri())) { lyUri = uri; lyReq++; showLyricsText(raw, null); }
                        toast("Lirik disimpan");
                    }
                })
                .setNeutralButton("Cari manual\u2026", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) { manualSearchDialog(query); }
                })
                .setNegativeButton("Batal", null).show();
    }

    void manualSearchDialog(String q) {
        final EditText e = new EditText(this);
        e.setText(q);
        e.setSingleLine(true);
        e.setHint("judul lagu / artis");
        new AlertDialog.Builder(this).setTitle("Cari lirik")
                .setView(e)
                .setPositiveButton("Cari", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) { lyricsPick(e.getText().toString()); }
                })
                .setNegativeButton("Batal", null).show();
    }

    void showLyricsText(String raw, String status) {
        lyRaw = raw;
        lyL.clear();
        lyT.clear();
        if (raw != null && raw.trim().length() > 0) parseLyrics(raw);
        renderLyrics(status);
    }

    void parseLyrics(String raw) {
        Pattern tp = Pattern.compile("\\[(\\d{1,3}):(\\d{1,2})(?:[.:](\\d{1,3}))?\\]");
        ArrayList<LyLine> timed = new ArrayList<LyLine>();
        ArrayList<String> plain = new ArrayList<String>();
        boolean any = false;
        for (String line : raw.split("\\r?\\n")) {
            ArrayList<Long> ts = new ArrayList<Long>();
            int pos = 0;
            while (true) {
                Matcher m = tp.matcher(line);
                m.region(pos, line.length());
                if (!m.lookingAt()) break;
                long ms = Long.parseLong(m.group(1)) * 60000L + Long.parseLong(m.group(2)) * 1000L;
                String f = m.group(3);
                if (f != null) ms += Integer.parseInt((f + "00").substring(0, 3));
                ts.add(ms);
                pos = m.end();
            }
            String text = line.substring(pos).trim();
            if (!ts.isEmpty()) {
                any = true;
                if (text.length() > 0) for (Long t : ts) timed.add(new LyLine(t, text));
            } else if (text.length() > 0 && !text.matches("^\\[[A-Za-z]+:.*\\]$")) {
                plain.add(text);
            }
        }
        lyL.clear();
        lyT.clear();
        if (any) {
            Collections.sort(timed, new Comparator<LyLine>() {
                @Override public int compare(LyLine a, LyLine b) { return a.t < b.t ? -1 : (a.t > b.t ? 1 : 0); }
            });
            for (LyLine l : timed) { lyT.add(l.t); lyL.add(l.s); }
            lySynced = true;
        } else {
            lyL.addAll(plain);
            lySynced = false;
        }
    }

    void renderLyrics(String status) {
        lyBox.removeAllViews();
        lyViews.clear();
        lyCur = -1;
        if (lyL.isEmpty()) {
            lyStatus.setText(status == null ? "" : status);
            lyStatus.setVisibility(View.VISIBLE);
            return;
        }
        lyStatus.setVisibility(View.GONE);
        for (String line : lyL) {
            TextView t = txt(line, 15, false);
            t.setGravity(Gravity.CENTER);
            t.setPadding(dp(6), dp(6), dp(6), dp(6));
            lyBox.addView(t, new LinearLayout.LayoutParams(-1, -2));
            lyViews.add(t);
        }
        updateLyricHighlight();
    }

    int lyIndexAt(int pos) {
        int n = lyL.size();
        if (n == 0) return -1;
        if (lySynced) {
            int idx = -1;
            long p = pos + 250;
            for (int i = 0; i < n; i++) {
                if (lyT.get(i) <= p) idx = i; else break;
            }
            return idx;
        }
        int d = s.dur();
        if (d <= 0) return 0;
        int idx = (int) ((long) pos * n / d);   // lirik tanpa waktu: perkiraan sebanding dengan durasi
        return Math.min(n - 1, Math.max(0, idx));
    }

    void updateLyricHighlight() {
        if (pane != 1 || lyViews.isEmpty() || s == null || !lyRun) return;
        int idx = lyIndexAt(s.pos());
        if (idx == lyCur) return;
        lyCur = idx;
        for (int i = 0; i < lyViews.size(); i++) {
            TextView t = lyViews.get(i);
            if (i == idx) {
                t.setTextColor(HILITE);
                t.setTypeface(Typeface.DEFAULT_BOLD);
                t.setTextSize(17);
                t.setAlpha(1f);
            } else {
                t.setTextColor(TXT);
                t.setTypeface(Typeface.DEFAULT);
                t.setTextSize(15);
                t.setAlpha(i < idx ? 0.5f : 1f);
            }
        }
        if (idx >= 0) {
            final TextView cv = lyViews.get(idx);
            lyScroll.post(new Runnable() {
                @Override public void run() {
                    int y = cv.getTop() - (lyScroll.getHeight() - cv.getHeight()) / 2;
                    lyScroll.smoothScrollTo(0, Math.max(0, y));
                }
            });
        }
    }

    void updateLyRunButton() {
        btnLyRun.setText(lyRun ? "ON" : "OFF");
        btnLyRun.setAlpha(lyRun ? 1f : 0.6f);
    }

    void toggleLyRun() {
        lyRun = !lyRun;
        getSharedPreferences("lcg", MODE_PRIVATE).edit().putBoolean("ly_run", lyRun).apply();
        updateLyRunButton();
        if (lyRun) {
            lyCur = -1;
            updateLyricHighlight();
            toast("Lirik berjalan: ON");
        } else {
            for (TextView t : lyViews) {   // semua baris tampil biasa, gulir manual
                t.setTextColor(TXT);
                t.setTypeface(Typeface.DEFAULT);
                t.setTextSize(15);
                t.setAlpha(1f);
            }
            toast("Lirik berjalan: OFF");
        }
    }

    void deleteLyrics() {
        String u = curUri();
        if (u == null) return;
        File f = PlayerService.lrcFile(this, u);
        boolean had = f.exists();
        if (had) f.delete();
        lyUri = u;   // jangan cari otomatis lagi untuk lagu ini sampai Download ditekan
        lyReq++;
        showLyricsText(null, "Lirik dihapus.\nTekan Download untuk mengambil lagi.");
        toast(had ? "Lirik tersimpan dihapus" : "Tampilan lirik dihapus");
    }

    void saveLyricsAs() {
        if (lyRaw == null || lyRaw.trim().length() == 0) { toast("Belum ada lirik"); return; }
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_TITLE, safeName(curTitle.length() > 0 ? curTitle : "lirik") + ".lrc");
        startActivityForResult(i, 4);
    }

    static String safeName(String n) {
        String x = n.replaceAll("[\\\\/:*?\"<>|\\n\\r\\t]", " ").replaceAll("\\s+", " ").trim();
        return x.length() > 60 ? x.substring(0, 60).trim() : (x.length() == 0 ? "lagu" : x);
    }

    static String stripArtist(String n) {
        int i = n.lastIndexOf(" \u2014 ");
        return i > 0 ? n.substring(0, i) : n;
    }

    static String cleanQuery(String s) {
        if (s == null) return "";
        int bar = s.indexOf('|');
        if (bar > 0) s = s.substring(0, bar);
        s = s.replaceAll("\\([^)]*\\)", " ").replaceAll("\\[[^\\]]*\\]", " ");
        s = s.replaceAll("(?i)\\b(official|video|music|lyrics?|lirik|hd|hq|quality|audio|mv|clip|drum cover|cover|full album)\\b", " ");
        return s.replaceAll("\\s+", " ").trim();
    }

    static String enc(String s) {
        try { return URLEncoder.encode(s, "UTF-8"); } catch (Exception e) { return s; }
    }

    String fetchLyrics(String title, int durMs) {
        String c = cleanQuery(title);
        if (c.length() == 0) return null;
        ArrayList<String> urls = new ArrayList<String>();
        String base = "https://lrclib.net/api/search?";
        int dash = c.indexOf(" - ");
        if (dash > 0) {
            String a = c.substring(0, dash).trim(), t = c.substring(dash + 3).trim();
            urls.add(base + "track_name=" + enc(t) + "&artist_name=" + enc(a));
            urls.add(base + "q=" + enc(a + " " + t));
            urls.add(base + "q=" + enc(t));
        } else {
            urls.add(base + "q=" + enc(c));
        }
        for (String u : urls) {
            try {
                JSONArray arr = new JSONArray(httpText(u));
                String best = pickLyrics(arr, durMs);
                if (best != null) return best;
            } catch (Throwable e) { }
        }
        return null;
    }

    String pickLyrics(JSONArray arr, int durMs) throws Exception {
        String bestSynced = null, anyPlain = null;
        double bestDiff = 1e9;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.getJSONObject(i);
            String sy = o.isNull("syncedLyrics") ? "" : o.optString("syncedLyrics", "");
            String pl = o.isNull("plainLyrics") ? "" : o.optString("plainLyrics", "");
            double d = o.optDouble("duration", 0);
            double diff = (durMs > 0 && d > 0) ? Math.abs(d - durMs / 1000.0) : 0;
            if (sy.trim().length() > 0) {
                if (diff < bestDiff) { bestDiff = diff; bestSynced = sy; }
            } else if (pl.trim().length() > 0 && anyPlain == null) {
                anyPlain = pl;
            }
        }
        return bestSynced != null ? bestSynced : anyPlain;
    }

    // ================================================================ ALBUM ART

    void showArtPane() {
        if (curArt != null) artBig.setImageBitmap(curArt); else artBig.setImageDrawable(null);
        String u = curUri();
        boolean custom = u != null && PlayerService.artFile(this, u).exists();
        boolean none = u != null && PlayerService.noArtFile(this, u).exists();
        artStatus.setText(none ? "Gambar dihapus"
                : custom ? "Gambar kustom (tersimpan di aplikasi)"
                : (curArt != null ? "Gambar dari file lagu" : "Belum ada Album Art \u2014 tekan Download atau Insert"));
    }

    void reloadMeta() {
        lastVersion = -1;
        if (PlayerService.inst != null) PlayerService.inst.refreshMeta();
        refresh();
    }

    void artDownload() {
        final String uri = curUri();
        if (uri == null) { toast("Belum ada lagu"); return; }
        final String trackName = s.list.get(s.index).name;
        artStatus.setText("Mencari Album Art\u2026");
        final byte[][] hold = new byte[1][];
        new Thread(new Runnable() {
            @Override public void run() {
                boolean ok = false;
                try {
                    Meta m = readMeta(uri);
                    String t = (m.title != null && m.title.trim().length() > 0) ? m.title : stripArtist(trackName);
                    byte[] b = fetchArt(t);
                    if (b != null) {
                        writeBytes(PlayerService.artFile(getApplicationContext(), uri), b);
                        PlayerService.noArtFile(getApplicationContext(), uri).delete();
                        hold[0] = b;
                        ok = true;
                    }
                } catch (Throwable e) { }
                final boolean fok = ok;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (fok) { toast("Album Art diunduh"); reloadMeta(); autoSaveToFile(uri, hold[0]); }
                        else { toast("Album Art tidak ditemukan"); showArtPane(); }
                    }
                });
            }
        }).start();
    }

    byte[] fetchArt(String title) {
        String q = cleanQuery(title).replace(" - ", " ");
        if (q.length() == 0) return null;
        try {
            JSONArray r = new JSONObject(httpText("https://itunes.apple.com/search?media=music&entity=song&limit=5&term="
                    + enc(q))).getJSONArray("results");
            for (int i = 0; i < r.length(); i++) {
                String u = r.getJSONObject(i).optString("artworkUrl100", "");
                if (u.length() == 0) continue;
                byte[] b = httpBytes(u.replace("100x100bb", "600x600bb"));
                if (b != null && decodeScaled(b, 200) != null) return b;
            }
        } catch (Throwable e) { }
        try {
            JSONArray r = new JSONObject(httpText("https://api.deezer.com/search?limit=3&q=" + enc(q))).getJSONArray("data");
            for (int i = 0; i < r.length(); i++) {
                String u = r.getJSONObject(i).getJSONObject("album").optString("cover_big", "");
                if (u.length() == 0) continue;
                byte[] b = httpBytes(u);
                if (b != null && decodeScaled(b, 200) != null) return b;
            }
        } catch (Throwable e) { }
        return null;
    }

    void artInsert() {
        if (curUri() == null) { toast("Belum ada lagu"); return; }
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("image/*");
        startActivityForResult(i, 5);
    }

    void artSaveAs() {
        if (curArt == null) { toast("Belum ada Album Art"); return; }
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("image/jpeg");
        i.putExtra(Intent.EXTRA_TITLE, safeName(curTitle.length() > 0 ? curTitle : "albumart") + ".jpg");
        startActivityForResult(i, 6);
    }

    // ---- menulis gambar ke tag ID3 file MP3

    static int syncsafe(byte[] b, int o) {
        return ((b[o] & 0x7F) << 21) | ((b[o + 1] & 0x7F) << 14) | ((b[o + 2] & 0x7F) << 7) | (b[o + 3] & 0x7F);
    }

    static int be32(byte[] b, int o) {
        return ((b[o] & 0xFF) << 24) | ((b[o + 1] & 0xFF) << 16) | ((b[o + 2] & 0xFF) << 8) | (b[o + 3] & 0xFF);
    }

    static void putBE32(ByteArrayOutputStream o, int v) {
        o.write((v >> 24) & 0xFF); o.write((v >> 16) & 0xFF); o.write((v >> 8) & 0xFF); o.write(v & 0xFF);
    }

    static void putSyncsafe(ByteArrayOutputStream o, int v) {
        o.write((v >> 21) & 0x7F); o.write((v >> 14) & 0x7F); o.write((v >> 7) & 0x7F); o.write(v & 0x7F);
    }

    static int readFully(InputStream in, byte[] b, int len) throws IOException {
        int t = 0;
        while (t < len) {
            int n = in.read(b, t, len - t);
            if (n <= 0) break;
            t += n;
        }
        return t;
    }

    static byte[] deunsync(byte[] b) {
        ByteArrayOutputStream o = new ByteArrayOutputStream(b.length);
        for (int i = 0; i < b.length; i++) {
            o.write(b[i]);
            if ((b[i] & 0xFF) == 0xFF && i + 1 < b.length && b[i + 1] == 0) i++;
        }
        return o.toByteArray();
    }

    static boolean validId(byte[] b, int o, int n) {
        for (int i = 0; i < n; i++) {
            int c = b[o + i] & 0xFF;
            if (!((c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9'))) return false;
        }
        return true;
    }

    static String map22(String id) {
        String[][] mp = {{"TT2", "TIT2"}, {"TP1", "TPE1"}, {"TP2", "TPE2"}, {"TAL", "TALB"}, {"TYE", "TYER"},
                {"TCO", "TCON"}, {"TRK", "TRCK"}, {"TCM", "TCOM"}, {"COM", "COMM"}, {"ULT", "USLT"},
                {"TXX", "TXXX"}, {"TPA", "TPOS"}};
        for (String[] e : mp) if (e[0].equals(id)) return e[1];
        return null;
    }

    static byte[] makeFrame(String id, byte[] src, int off, int size, int major, int f0, int f1) {
        ByteArrayOutputStream o = new ByteArrayOutputStream(size + 10);
        for (int i = 0; i < id.length(); i++) o.write(id.charAt(i));
        if (major == 4) putSyncsafe(o, size); else putBE32(o, size);
        o.write(f0);
        o.write(f1);
        o.write(src, off, size);
        return o.toByteArray();
    }

    // ambil semua frame tag lama kecuali gambar (APIC)
    static ArrayList<byte[]> parseFrames(byte[] body, int p, int major) {
        ArrayList<byte[]> out = new ArrayList<byte[]>();
        java.nio.charset.Charset cs = java.nio.charset.Charset.forName("ISO-8859-1");
        if (major == 2) {
            while (p + 6 <= body.length) {
                if (!validId(body, p, 3)) break;
                String id = new String(body, p, 3, cs);
                int size = ((body[p + 3] & 0xFF) << 16) | ((body[p + 4] & 0xFF) << 8) | (body[p + 5] & 0xFF);
                if (p + 6 + size > body.length) break;
                String nid = map22(id);
                if (nid != null) out.add(makeFrame(nid, body, p + 6, size, 3, 0, 0));
                p += 6 + size;
            }
        } else {
            while (p + 10 <= body.length) {
                if (!validId(body, p, 4)) break;
                String id = new String(body, p, 4, cs);
                int size = (major == 4) ? syncsafe(body, p + 4) : be32(body, p + 4);
                if (size < 0 || p + 10 + size > body.length) break;
                if (!id.equals("APIC"))
                    out.add(makeFrame(id, body, p + 10, size, major, body[p + 8] & 0xFF, body[p + 9] & 0xFF));
                p += 10 + size;
            }
        }
        return out;
    }

    void buildMp3(String srcUri, byte[] img, OutputStream out) throws Exception {
        InputStream in = new java.io.BufferedInputStream(getContentResolver().openInputStream(Uri.parse(srcUri)), 65536);
        byte[] head = new byte[10];
        if (readFully(in, head, 10) < 10) throw new IOException("file kosong");
        boolean hasTag = head[0] == 'I' && head[1] == 'D' && head[2] == '3';
        boolean looksMp3 = hasTag || ((head[0] & 0xFF) == 0xFF && (head[1] & 0xE0) == 0xE0);
        if (!looksMp3) throw new IOException("hanya untuk file MP3");
        byte[] buf = new byte[65536];
        int n;
        if (!hasTag && img == null) {          // tidak ada tag dan tidak ada gambar baru: salin apa adanya
            out.write(head);
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            out.flush();
            in.close();
            return;
        }
        int outMajor = 3;
        ArrayList<byte[]> keep = new ArrayList<byte[]>();
        byte[] leftover = null;
        if (hasTag) {
            int major = head[3] & 0xFF, flags = head[5] & 0xFF;
            if (major < 2 || major > 4) throw new IOException("versi tag tidak didukung");
            if (major == 4 && (flags & 0x80) != 0) throw new IOException("tag ID3 jenis ini belum didukung");
            int size = syncsafe(head, 6);
            if (size < 0 || size > 30 * 1024 * 1024) throw new IOException("tag terlalu besar");
            byte[] body = new byte[size];
            if (readFully(in, body, size) < size) throw new IOException("tag rusak");
            if (major == 4 && (flags & 0x10) != 0) readFully(in, new byte[10], 10);   // footer
            if (major == 3 && (flags & 0x80) != 0) body = deunsync(body);
            int p = 0;
            if ((flags & 0x40) != 0 && body.length >= 4) {
                int ext = (major == 4) ? syncsafe(body, 0) : (be32(body, 0) + 4);
                p = Math.max(0, Math.min(ext, body.length));
            }
            keep = parseFrames(body, p, major);
            outMajor = (major == 2) ? 3 : major;
        } else {
            leftover = head;
        }
        byte[] apic = null;
        if (img != null) {
            ByteArrayOutputStream ad = new ByteArrayOutputStream();
            ad.write(0);
            byte[] mime = ((img[0] & 0xFF) == 0x89 ? "image/png" : "image/jpeg").getBytes("ISO-8859-1");
            ad.write(mime, 0, mime.length);
            ad.write(0);
            ad.write(3);   // jenis: sampul depan
            ad.write(0);   // deskripsi kosong
            ad.write(img, 0, img.length);
            apic = makeFrame("APIC", ad.toByteArray(), 0, ad.size(), outMajor, 0, 0);
        }
        int total = (apic == null) ? 0 : apic.length;
        for (byte[] fr : keep) total += fr.length;
        ByteArrayOutputStream hd = new ByteArrayOutputStream();
        hd.write('I'); hd.write('D'); hd.write('3');
        hd.write(outMajor); hd.write(0); hd.write(0);
        putSyncsafe(hd, total);
        out.write(hd.toByteArray());
        for (byte[] fr : keep) out.write(fr);
        if (apic != null) out.write(apic);
        if (leftover != null) out.write(leftover);
        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        out.flush();
        in.close();
    }

    // tulis ulang MP3 dengan gambar baru (img == null berarti hapus gambar). Dibuat dulu di berkas sementara.
    void rewriteMp3Art(String uriStr, byte[] img) throws Exception {
        File tmp = new File(getCacheDir(), "tag_tmp.mp3");
        try {
            FileOutputStream fo = new FileOutputStream(tmp);
            try { buildMp3(uriStr, img, fo); } finally { fo.close(); }
            if (tmp.length() < 1024) throw new IOException("hasil tidak valid");
            Uri target = Uri.parse(writeTarget(uriStr));
            OutputStream o;
            try {
                o = getContentResolver().openOutputStream(target, "wt");
            } catch (IllegalArgumentException | java.io.FileNotFoundException e) {
                o = getContentResolver().openOutputStream(target, "w");
            }
            if (o == null) throw new IOException("tidak bisa menulis");
            java.io.FileInputStream fi = new java.io.FileInputStream(tmp);
            byte[] buf = new byte[65536];
            int n;
            try {
                while ((n = fi.read(buf)) > 0) o.write(buf, 0, n);
            } finally {
                fi.close();
                o.close();
            }
        } finally {
            tmp.delete();
        }
    }

    String writeTarget(String uriStr) {
        return getSharedPreferences("lcg", MODE_PRIVATE).getString("wmap_" + PlayerService.md5(uriStr), uriStr);
    }

    // simpan otomatis ke file lagu; bila izin tulis belum ada, minta izinnya lalu ulangi
    void autoSaveToFile(final String uriStr, final byte[] img) {
        pendSaveUri = uriStr;
        pendSaveImg = img;
        final boolean isCur = uriStr.equals(curUri());
        final boolean wasPlaying = isCur && s != null && s.isPlaying();
        if (isCur && s != null) s.pause();   // hindari bentrok saat berkas ditulis ulang
        new Thread(new Runnable() {
            @Override public void run() {
                Throwable err = null;
                try { rewriteMp3Art(uriStr, img); } catch (Throwable e) { err = e; }
                final Throwable fe = err;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        PlayerService sv = PlayerService.inst;
                        if (isCur && sv != null && uriStr.equals(curUri())) sv.reloadCurrent(wasPlaying);
                        onAutoSaveDone(uriStr, img, fe);
                    }
                });
            }
        }).start();
    }

    void onAutoSaveDone(String uriStr, byte[] img, Throwable e) {
        if (e == null) {
            if (img == null) {
                try { PlayerService.noArtFile(this, uriStr).delete(); } catch (Throwable t) { }
                reloadMeta();
                toast("Gambar dihapus dari file lagu");
            } else {
                toast("Gambar tersimpan ke file lagu");
            }
            return;
        }
        Throwable root = e;
        if (!(e instanceof SecurityException) && e.getCause() instanceof SecurityException) root = e.getCause();
        if (root instanceof SecurityException) { askWriteAccess(uriStr, root); return; }
        String msg = e.getMessage() == null ? "gagal" : e.getMessage();
        toast("Tersimpan di aplikasi saja (" + msg + ")");
    }

    void askWriteAccess(final String uriStr, Throwable e) {
        Uri u = Uri.parse(uriStr);
        if ("media".equals(u.getAuthority())) {
            try {
                if (Build.VERSION.SDK_INT >= 30) {
                    android.app.PendingIntent pi = MediaStore.createWriteRequest(getContentResolver(),
                            java.util.Collections.singletonList(u));
                    startIntentSenderForResult(pi.getIntentSender(), 11, null, 0, 0, 0);
                    return;
                } else if (Build.VERSION.SDK_INT == 29 && e instanceof android.app.RecoverableSecurityException) {
                    startIntentSenderForResult(((android.app.RecoverableSecurityException) e).getUserAction()
                            .getActionIntent().getIntentSender(), 11, null, 0, 0, 0);
                    return;
                } else if (Build.VERSION.SDK_INT >= 23) {
                    requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, 3);
                    return;
                }
            } catch (Throwable t) { }
            toast("Tersimpan di aplikasi saja (izin tulis tidak tersedia)");
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Izin menyimpan ke file lagu")
                .setMessage("Agar gambar tersimpan di file lagunya, pilih file lagu ini sekali lagi lalu izinkan.\n\n"
                        + "Kalau dilewati, gambar tetap tersimpan di aplikasi.")
                .setPositiveButton("Pilih file", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                        i.addCategory(Intent.CATEGORY_OPENABLE);
                        i.setType("audio/*");
                        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
                        startActivityForResult(i, 10);
                    }
                })
                .setNegativeButton("Nanti", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) { toast("Tersimpan di aplikasi saja"); }
                }).show();
    }

    // tombol Save: tulis gambar yang tampil sekarang ke file lagu
    void artSaveToFile() {
        String u = curUri();
        if (u == null) { toast("Belum ada lagu"); return; }
        byte[] img = null;
        try {
            File af = PlayerService.artFile(this, u);
            if (af.exists()) {
                img = readAll(new java.io.FileInputStream(af));
            } else if (curArt != null) {
                ByteArrayOutputStream bo = new ByteArrayOutputStream();
                curArt.compress(Bitmap.CompressFormat.JPEG, 92, bo);
                img = bo.toByteArray();
            }
        } catch (Throwable e) { }
        if (img == null) { toast("Belum ada gambar untuk disimpan"); return; }
        toast("Menyimpan ke file lagu\u2026");
        autoSaveToFile(u, img);
    }

    // tombol Delete: hapus gambar (di aplikasi dan di file lagu, otomatis)
    void artDelete() {
        String u = curUri();
        if (u == null) return;
        try {
            File f = PlayerService.artFile(this, u);
            if (f.exists()) f.delete();
            writeBytes(PlayerService.noArtFile(this, u), new byte[]{1});
        } catch (Throwable e) { }
        toast("Menghapus gambar\u2026");
        reloadMeta();
        autoSaveToFile(u, null);
    }

    // ================================================================ jaringan & berkas

    static byte[] readAll(InputStream in) throws IOException {
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] b = new byte[8192];
        int n;
        while ((n = in.read(b)) > 0) bo.write(b, 0, n);
        in.close();
        return bo.toByteArray();
    }

    static void writeBytes(File f, byte[] b) throws IOException {
        File p = f.getParentFile();
        if (p != null) p.mkdirs();
        FileOutputStream fo = new FileOutputStream(f);
        fo.write(b);
        fo.close();
    }

    static byte[] httpBytes(String u) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(u).openConnection();
        c.setConnectTimeout(10000);
        c.setReadTimeout(15000);
        c.setInstanceFollowRedirects(true);
        c.setRequestProperty("User-Agent", "LCGJukebox/2.0 (Android; hiburan pribadi)");
        try {
            if (c.getResponseCode() != 200) return null;
            return readAll(c.getInputStream());
        } finally {
            c.disconnect();
        }
    }

    static String httpText(String u) throws IOException {
        byte[] b = httpBytes(u);
        return b == null ? null : new String(b, "UTF-8");
    }

    void writeUri(Uri u, byte[] b) {
        try {
            OutputStream o = getContentResolver().openOutputStream(u);
            o.write(b);
            o.close();
            toast("Tersimpan");
        } catch (Throwable e) {
            toast("Gagal menyimpan");
        }
    }

    // ================================================================ SKIN: dialog

    ArrayList<Skin> loadCustomSkins() {
        ArrayList<Skin> r = new ArrayList<Skin>();
        try {
            String j = getSharedPreferences("lcg", MODE_PRIVATE).getString("skins_custom", "[]");
            JSONArray a = new JSONArray(j);
            for (int i = 0; i < a.length(); i++) r.add(skinFrom(a.getJSONObject(i)));
        } catch (Throwable e) { }
        return r;
    }

    void storeCustomSkins(ArrayList<Skin> l) {
        try {
            JSONArray a = new JSONArray();
            for (Skin k : l) a.put(new JSONObject(skinJson(k)));
            getSharedPreferences("lcg", MODE_PRIVATE).edit().putString("skins_custom", a.toString()).apply();
        } catch (Throwable e) { }
    }

    void useSkin(Skin k) { useSkin(k, false); }

    void toggleSkinRandom() {
        skinRandom = !skinRandom;
        getSharedPreferences("lcg", MODE_PRIVATE).edit().putBoolean("skin_random", skinRandom).apply();
        toast(skinRandom ? "Skin Random ON: skin berganti setiap lagu berganti" : "Skin Random OFF");
    }

    void randomSkin() {
        ArrayList<Skin> all = new ArrayList<Skin>(SKINS);
        all.addAll(loadCustomSkins());
        if (all.size() < 2) return;
        int[] cc = currentColors();
        Skin pick = null;
        for (int tries = 0; tries < 20; tries++) {
            Skin k = all.get(rnd.nextInt(all.size()));
            if (!java.util.Arrays.equals(k.c, cc)) { pick = k; break; }
        }
        if (pick != null) useSkin(pick, true);
    }

    void useSkin(Skin k, boolean quiet) {
        applyColors(k.c);
        try {
            getSharedPreferences("lcg", MODE_PRIVATE).edit().putString("skin_cur", skinJson(k)).apply();
        } catch (Throwable e) { }
        buildUi();
        lastVersion = -1;
        refresh();
        if (!quiet) toast("Skin: " + k.name);
    }

    void nextSkin() {
        ArrayList<Skin> all = new ArrayList<Skin>(SKINS);
        all.addAll(loadCustomSkins());
        int cur = -1;
        int[] cc = currentColors();
        for (int i = 0; i < all.size(); i++) {
            if (java.util.Arrays.equals(all.get(i).c, cc)) { cur = i; break; }
        }
        useSkin(all.get((cur + 1) % all.size()));
    }

    void skinDialog() {
        final ArrayList<Skin> pick = new ArrayList<Skin>();
        final ArrayList<String> labels = new ArrayList<String>();
        pick.add(null);
        labels.add("Skin Random: " + (skinRandom ? "ON \u2713 (ketuk untuk OFF)" : "OFF (ketuk untuk ON)"));
        for (Skin k : SKINS) { pick.add(k); labels.add("[" + k.group + "]  " + k.name); }
        for (Skin k : loadCustomSkins()) { pick.add(k); labels.add("[Saya]  " + k.name); }
        final int count = pick.size();
        labels.add("Save as skin\u2026");
        labels.add("Buka skin dari file\u2026");
        labels.add("Hapus semua skin saya");
        new AlertDialog.Builder(this).setTitle("Skin")
                .setItems(labels.toArray(new String[0]), new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        if (w == 0) toggleSkinRandom();
                        else if (w < count) useSkin(pick.get(w));
                        else if (w == count) saveAsSkinDialog();
                        else if (w == count + 1) {
                            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                            i.addCategory(Intent.CATEGORY_OPENABLE);
                            i.setType("*/*");
                            startActivityForResult(i, 8);
                        } else {
                            storeCustomSkins(new ArrayList<Skin>());
                            toast("Skin saya dihapus");
                        }
                    }
                }).show();
    }

    void saveAsSkinDialog() {
        final EditText e = new EditText(this);
        e.setHint("nama skin");
        e.setText("Skin saya " + (loadCustomSkins().size() + 1));
        new AlertDialog.Builder(this).setTitle("Save as skin").setView(e)
                .setPositiveButton("Simpan di aplikasi", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        String nm = e.getText().toString().trim();
                        if (nm.length() == 0) nm = "Skin saya";
                        ArrayList<Skin> l = loadCustomSkins();
                        l.add(new Skin(nm, "Saya", currentColors()));
                        storeCustomSkins(l);
                        toast("Skin \"" + nm + "\" disimpan");
                    }
                })
                .setNeutralButton("Simpan ke file", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        String nm = e.getText().toString().trim();
                        if (nm.length() == 0) nm = "Skin saya";
                        try { pendingSkinJson = skinJson(new Skin(nm, "Saya", currentColors())); }
                        catch (Throwable t) { return; }
                        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                        i.addCategory(Intent.CATEGORY_OPENABLE);
                        i.setType("application/json");
                        i.putExtra(Intent.EXTRA_TITLE, safeName(nm) + ".lcgskin.json");
                        startActivityForResult(i, 7);
                    }
                })
                .setNegativeButton("Batal", null).show();
    }

    // ================================================================ menu & dialog

    void menuDialog() {
        final String[] it = {"Tambah lagu", "Tambah folder", "Cari semua lagu di HP", "Skin", "Lirik", "Album Art",
                "Timer pemutaran", "Tetap jalan saat HP terkunci", "Hapus daftar", "Tentang"};
        ArrayAdapter<String> ad = new ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, it) {
            @Override public View getView(int p, View cv, ViewGroup parent) {
                View v = super.getView(p, cv, parent);
                TextView t = (TextView) v;
                boolean red = it[p].equals("Hapus daftar");
                t.setTextColor(red ? 0xFFD32F2F : 0xFF222222);
                t.setTypeface(red ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
                return v;
            }
        };
        new AlertDialog.Builder(this).setTitle("Menu").setAdapter(ad, new DialogInterface.OnClickListener() {
            @Override public void onClick(DialogInterface d, int w) {
                String sel = it[w];
                if (sel.equals("Tambah lagu")) {
                    Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                    i.addCategory(Intent.CATEGORY_OPENABLE);
                    i.setType("audio/*");
                    i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
                    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
                    startActivityForResult(i, 1);
                } else if (sel.equals("Tambah folder")) {
                    Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
                    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
                    startActivityForResult(i, 2);
                } else if (sel.equals("Cari semua lagu di HP")) {
                    scanAllWithPermission();
                } else if (sel.equals("Skin")) {
                    skinDialog();
                } else if (sel.equals("Lirik")) {
                    setPane(1);
                } else if (sel.equals("Album Art")) {
                    setPane(2);
                } else if (sel.equals("Timer pemutaran")) {
                    timerDialog();
                } else if (sel.equals("Tetap jalan saat HP terkunci")) {
                    keepAliveDialog();
                } else if (sel.equals("Hapus daftar")) {
                    new AlertDialog.Builder(MainActivity.this)
                            .setMessage("Hapus semua lagu dari daftar?\n(file asli tidak dihapus)")
                            .setPositiveButton("Hapus", new DialogInterface.OnClickListener() {
                                @Override public void onClick(DialogInterface d2, int w2) {
                                    if (s != null) s.clearAll();
                                }
                            }).setNegativeButton("Batal", null).show();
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
        new AlertDialog.Builder(this).setTitle("Timer pemutaran").setItems(it, new DialogInterface.OnClickListener() {
            @Override public void onClick(DialogInterface d, int w) {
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
                .setPositiveButton("Mulai", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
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
        SharedPreferences sp = getSharedPreferences("lcg", MODE_PRIVATE);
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
                .setPositiveButton("Izinkan di latar", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) { requestBatteryFree(); }
                })
                .setNeutralButton("Info aplikasi", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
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
        } else if (req == 3) {
            if (res.length > 0 && res[0] == PackageManager.PERMISSION_GRANTED && pendSaveUri != null)
                autoSaveToFile(pendSaveUri, pendSaveImg);
            else toast("Izin tulis ditolak: gambar tersimpan di aplikasi saja");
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
        if (req == 11) {   // izin tulis dari sistem (MediaStore)
            if (res == RESULT_OK && pendSaveUri != null) autoSaveToFile(pendSaveUri, pendSaveImg);
            else toast("Izin tulis ditolak: gambar tersimpan di aplikasi saja");
            return;
        }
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
        } else if (req == 4) {                       // simpan lirik ke file
            if (data.getData() != null && lyRaw != null) {
                try { writeUri(data.getData(), lyRaw.getBytes("UTF-8")); } catch (Throwable e) { }
            }
        } else if (req == 5) {                       // sisipkan gambar
            Uri u = data.getData();
            String cu = curUri();
            if (u == null || cu == null) return;
            try {
                byte[] raw = readAll(getContentResolver().openInputStream(u));
                Bitmap bm = decodeScaled(raw, 800);
                if (bm == null) { toast("Gambar tidak bisa dibaca"); return; }
                File f = PlayerService.artFile(this, cu);
                f.getParentFile().mkdirs();
                FileOutputStream fo = new FileOutputStream(f);
                bm.compress(Bitmap.CompressFormat.JPEG, 90, fo);
                fo.close();
                PlayerService.noArtFile(this, cu).delete();
                byte[] saved = readAll(new java.io.FileInputStream(f));
                toast("Gambar disisipkan");
                reloadMeta();
                autoSaveToFile(cu, saved);
            } catch (Throwable e) {
                toast("Gagal menyisipkan gambar");
            }
        } else if (req == 6) {                       // simpan Album Art ke file
            if (data.getData() != null && curArt != null) {
                ByteArrayOutputStream bo = new ByteArrayOutputStream();
                curArt.compress(Bitmap.CompressFormat.JPEG, 92, bo);
                writeUri(data.getData(), bo.toByteArray());
            }
        } else if (req == 7) {        } else if (req == 10) {                      // pilih ulang file lagu untuk izin tulis
            Uri picked = data.getData();
            if (picked == null || pendSaveUri == null) return;
            try {
                getContentResolver().takePersistableUriPermission(picked,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            } catch (Throwable e) { }
            String a = queryName(Uri.parse(pendSaveUri)), b = queryName(picked);
            if (a != null && b != null && !a.equals(b)) { toast("Pilih file lagu yang sama: " + a); return; }
            getSharedPreferences("lcg", MODE_PRIVATE).edit()
                    .putString("wmap_" + PlayerService.md5(pendSaveUri), picked.toString()).apply();
            autoSaveToFile(pendSaveUri, pendSaveImg);
        } else if (req == 7) {                       // simpan skin ke file
            if (data.getData() != null && pendingSkinJson != null) {
                try { writeUri(data.getData(), pendingSkinJson.getBytes("UTF-8")); } catch (Throwable e) { }
            }
        } else if (req == 8) {                       // buka skin dari file
            Uri u = data.getData();
            if (u == null) return;
            try {
                Skin k = skinFrom(new JSONObject(new String(readAll(getContentResolver().openInputStream(u)), "UTF-8")));
                ArrayList<Skin> l = loadCustomSkins();
                l.add(k);
                storeCustomSkins(l);
                useSkin(k);
            } catch (Throwable e) {
                toast("File skin tidak valid");
            }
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

    // visualizer spektrum ala Winamp: batang bertingkat hijau-ke-kuning dengan penanda puncak yang turun pelan
    static class WaveView extends View {
        static final int N = 24;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final float[] cur = new float[N], peak = new float[N];

        WaveView(Context c) {
            super(c);
            p.setStyle(Paint.Style.FILL);
        }

        static int mix(int a, int b, float t) {
            int r = (int) (((a >> 16) & 0xFF) * (1 - t) + ((b >> 16) & 0xFF) * t);
            int g = (int) (((a >> 8) & 0xFF) * (1 - t) + ((b >> 8) & 0xFF) * t);
            int bl = (int) ((a & 0xFF) * (1 - t) + (b & 0xFF) * t);
            return 0xFF000000 | (r << 16) | (g << 8) | bl;
        }

        void setData(byte[] fft) {
            float[] tgt = new float[N];
            if (fft != null && fft.length >= 8) {
                int bins = fft.length / 2 - 1;      // pasangan (real, imajiner) mulai indeks 2
                for (int i = 0; i < N; i++) {
                    int lo = Math.max(1, (int) Math.pow(bins, (double) i / N));
                    int hi = (int) Math.pow(bins, (double) (i + 1) / N);
                    if (hi <= lo) hi = lo + 1;
                    if (hi > bins + 1) hi = bins + 1;
                    float mx = 0;
                    for (int k = lo; k < hi; k++) {
                        int idx = 2 * k;
                        if (idx + 1 >= fft.length) break;
                        float mag = (float) Math.hypot(fft[idx], fft[idx + 1]);
                        if (mag > mx) mx = mag;
                    }
                    float v = (float) Math.sqrt(mx / 100f) * (1f + i * 0.05f);
                    tgt[i] = Math.min(1f, v);
                }
            }
            for (int i = 0; i < N; i++) {
                cur[i] = Math.max(tgt[i], cur[i] - 0.09f);     // naik cepat, turun pelan
                peak[i] = Math.max(cur[i], peak[i] - 0.03f);   // puncak turun lebih pelan
            }
            invalidate();
        }

        @Override protected void onDraw(Canvas c) {
            float d = getResources().getDisplayMetrics().density;
            float w = getWidth(), hh = getHeight();
            float padX = 10 * d, padY = 7 * d, segH = 3 * d, gap = 1 * d;
            int rows = Math.max(1, (int) ((hh - 2 * padY + gap) / (segH + gap)));
            float bw = (w - 2 * padX) / N, bgap = Math.max(1.5f * d, bw * 0.2f);
            for (int i = 0; i < N; i++) {
                float x0 = padX + i * bw + bgap / 2f, x1 = padX + (i + 1) * bw - bgap / 2f;
                int lit = Math.round(cur[i] * rows);
                for (int r = 0; r < rows; r++) {
                    float yb = hh - padY - r * (segH + gap), yt = yb - segH;
                    if (r < lit) {
                        p.setColor(mix(WAVELINE, HILITE, rows > 1 ? (float) r / (rows - 1) : 0f));
                    } else if (r == 0) {
                        p.setColor((WAVELINE & 0x00FFFFFF) | 0x55000000);   // dasar redup saat sepi
                    } else {
                        break;
                    }
                    c.drawRect(x0, yt, x1, yb, p);
                }
                int pr = Math.round(peak[i] * rows) - 1;                  // penanda puncak
                if (pr >= lit && pr < rows && pr > 0) {
                    float yb = hh - padY - pr * (segH + gap);
                    p.setColor(BAR_TXT);
                    c.drawRect(x0, yb - segH, x1, yb, p);
                }
            }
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
                p.setColor(lit ? ON : VOLOFF);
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
            p.setColor(on ? ON : BTN);
            c.drawCircle(getWidth() / 2f, getHeight() / 2f, r, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(st);
            p.setColor(STROKE);
            c.drawCircle(getWidth() / 2f, getHeight() / 2f, r, p);
        }
    }

    // tombol kendali putih: sebelumnya, putar, jeda, berikutnya
    static class TransportIcon extends View {
        static final int PREV = 0, PLAY = 1, PAUSE = 2, NEXT = 3;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        int type;

        TransportIcon(Context c, int t) {
            super(c);
            type = t;
            p.setStyle(Paint.Style.FILL);
        }

        void setType(int t) {
            if (t != type) { type = t; invalidate(); }
        }

        @Override protected void onDraw(Canvas c) {
            p.setColor(BAR_TXT);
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

    // ikon lirik (kiri bar judul): baris teks dengan satu baris disorot
    static class LyricsIcon extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        LyricsIcon(Context c) { super(c); }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), hh = getHeight(), m = Math.min(w, hh);
            float cx = w / 2f, cy = hh / 2f;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(m * 0.085f);
            float[] len = {0.52f, 0.62f, 0.40f, 0.56f};
            for (int i = 0; i < 4; i++) {
                float y = cy + (i - 1.5f) * m * 0.19f;
                p.setColor(i == 1 ? HILITE : STROKE);
                c.drawLine(cx - len[i] * m / 2f, y, cx + len[i] * m / 2f, y, p);
            }
        }
    }

    // panah ke kanan: ganti ke skin berikutnya (tekan lama = daftar skin)
    static class ArrowIcon extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        ArrowIcon(Context c) { super(c); }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), hh = getHeight(), m = Math.min(w, hh);
            float cx = w / 2f, cy = hh / 2f;
            p.setColor(STROKE);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeJoin(Paint.Join.ROUND);
            p.setStrokeWidth(m * 0.09f);
            c.drawLine(cx - 0.24f * m, cy, cx + 0.22f * m, cy, p);
            Path head = new Path();
            head.moveTo(cx + 0.02f * m, cy - 0.20f * m);
            head.lineTo(cx + 0.24f * m, cy);
            head.lineTo(cx + 0.02f * m, cy + 0.20f * m);
            c.drawPath(head, p);
        }
    }

    // ikon Album Art: bingkai gambar dengan matahari dan gunung
    static class ArtIcon extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        ArtIcon(Context c) { super(c); }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), hh = getHeight(), m = Math.min(w, hh);
            float cx = w / 2f, cy = hh / 2f, half = 0.31f * m;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeJoin(Paint.Join.ROUND);
            p.setStrokeWidth(m * 0.07f);
            p.setColor(STROKE);
            c.drawRoundRect(new android.graphics.RectF(cx - half, cy - 0.25f * m, cx + half, cy + 0.25f * m),
                    0.07f * m, 0.07f * m, p);
            Path mt = new Path();
            mt.moveTo(cx - half + 0.04f * m, cy + 0.17f * m);
            mt.lineTo(cx - 0.06f * m, cy - 0.02f * m);
            mt.lineTo(cx + 0.04f * m, cy + 0.10f * m);
            mt.lineTo(cx + 0.12f * m, cy + 0.02f * m);
            mt.lineTo(cx + half - 0.04f * m, cy + 0.17f * m);
            c.drawPath(mt, p);
            p.setStyle(Paint.Style.FILL);
            p.setColor(HILITE);
            c.drawCircle(cx - 0.13f * m, cy - 0.10f * m, 0.06f * m, p);
        }
    }

    static class TimerIcon extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        TimerIcon(Context c) { super(c); }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), hh = getHeight(), m = Math.min(w, hh);
            float cx = w / 2f, cy = hh / 2f + m * 0.07f, r = m * 0.30f, sw = m * 0.075f;
            p.setColor(STROKE);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(sw);
            p.setStrokeCap(Paint.Cap.ROUND);
            c.drawCircle(cx, cy, r, p);
            c.drawLine(cx, cy - r, cx, cy - r - m * 0.09f, p);
            c.drawLine(cx - m * 0.10f, cy - r - m * 0.10f, cx + m * 0.10f, cy - r - m * 0.10f, p);
            c.drawLine(cx + r * 0.72f, cy - r * 0.72f, cx + r * 0.95f, cy - r * 0.95f, p);
            c.drawLine(cx, cy, cx + r * 0.50f, cy - r * 0.45f, p);
            p.setStyle(Paint.Style.FILL);
            c.drawCircle(cx, cy, sw * 0.8f, p);
        }
    }
}
