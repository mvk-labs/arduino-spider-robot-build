package com.mvklabs.spiderbot;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothSocket;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * SpiderBot BT v2.0 — Renkli, Animasyonlu Android Bluetooth Kumanda Uygulamasi.
 * Arduino Nano + HC-05/HC-06 (9600 baud SPP) + SSD1306 OLED (0x3C)
 *
 * Ozellikler:
 *   - 3 canli neon renk temasi (Cyan / Emerald / Amber)
 *   - Gercek OLED goz ifadeleri + bakis kaydirma + manuel ifade test seridi
 *   - D-Pad merkezinde animasyonlu 4 bacakli mini orumcek yuruyus gostergesi
 *   - Tek Adim / Basili Tut (Surekli Yuru) modu
 *   - 1-tik otomatik hareket/dans rotalari (Devriye, Selamla, Kare Tur)
 *   - Istege bagli sci-fi tus sesi + titresim + canli TX sayaci & sure
 *   - Ozel seri komut gonderme kutusu + canli TX/RX konsolu
 */
public class MainActivity extends Activity {

    private static final UUID SPP_UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B47FB");
    private static final int REQ_BT_PERMS = 1001;
    private static final long HOLD_REPEAT_MS = 1200L;

    private static final int COL_BG = Color.parseColor("#080D18");
    private static final int COL_CARD = Color.parseColor("#111827");
    private static final int COL_BORDER = Color.parseColor("#1F2937");
    private static final int COL_TEXT = Color.parseColor("#F1F5F9");
    private static final int COL_MUTED = Color.parseColor("#94A3B8");
    private static final int COL_SLATE = Color.parseColor("#1E293B");
    private static final int COL_SLATE_PRESS = Color.parseColor("#334155");
    private static final int COL_GREEN = Color.parseColor("#16A34A");
    private static final int COL_GREEN_DARK = Color.parseColor("#15803D");
    private static final int COL_RED = Color.parseColor("#DC2626");
    private static final int COL_RED_DARK = Color.parseColor("#B91C1C");

    // 3 Renkli Tema: {accent, gradTop, gradBottom, pressTop, label}
    private static final int[][] THEMES = {
            {Color.parseColor("#22D3EE"), Color.parseColor("#0EA5E9"), Color.parseColor("#0369A1"), Color.parseColor("#38BDF8")},
            {Color.parseColor("#34D399"), Color.parseColor("#10B981"), Color.parseColor("#047857"), Color.parseColor("#6EE7B7")},
            {Color.parseColor("#FBBF24"), Color.parseColor("#F59E0B"), Color.parseColor("#B45309"), Color.parseColor("#FDE68A")},
    };
    private int themeIdx = 0;

    private final Handler uiHandler = new Handler(Looper.getMainLooper());
    private final SimpleDateFormat timeFmt = new SimpleDateFormat("HH:mm:ss", Locale.US);
    private final List<String> logLines = new ArrayList<>();
    private final long sessionStartMs = System.currentTimeMillis();

    private BluetoothAdapter btAdapter;
    private BluetoothSocket btSocket;
    private OutputStream btOut;
    private InputStream btIn;
    private volatile boolean connected = false;
    private boolean demoMode = false;
    private boolean soundEnabled = true;
    private boolean holdMode = false;
    private int txCount = 0;
    private String connectedName = "";

    private ToneGenerator toneGen;
    private Vibrator vibrator;

    private TextView txtStatusBadge;
    private TextView txtTitle;
    private TextView txtMetrics;
    private TextView txtRoutineStatus;
    private TextView txtLastCmd;
    private TextView txtLog;
    private ScrollView logScroll;
    private EditText edtRaw;

    private Button btnConnect;
    private Button btnDemo;
    private Button btnSound;
    private Button btnHold;
    private Button btnF, btnB, btnL, btnR;
    private final Button[] themeDots = new Button[3];

    private OledEyeView oledView;
    private SpiderMiniView spiderMini;

    // Basili tut tekrarlayici
    private Runnable holdRepeatTask = null;
    // Otomatik rota oynatici
    private boolean routineActive = false;
    private int routineStep = 0;
    private char[] routineSeq = null;
    private String routineName = "";

    private final Runnable blinkTask = new Runnable() {
        @Override
        public void run() {
            if (!isFinishing()) {
                oledView.setExpression(OledEyeView.Expression.BLINK, "BEKLEMEDE");
                uiHandler.postDelayed(() -> {
                    if (!isFinishing()) {
                        oledView.setExpression(OledEyeView.Expression.HAPPY, "HAZIR");
                    }
                }, 170);
                uiHandler.postDelayed(this, 5200);
            }
        }
    };

    private final Runnable metricsTask = new Runnable() {
        @Override
        public void run() {
            if (!isFinishing()) {
                long sec = (System.currentTimeMillis() - sessionStartMs) / 1000L;
                String mmss = String.format(Locale.US, "%02d:%02d", sec / 60L, sec % 60L);
                txtMetrics.setText("TX: " + txCount + "  ·  " + mmss + "  ·  9600 baud  ·  "
                        + (connected ? "SPP AKTİF" : (demoMode ? "DEMO" : "HAZIR")));
                uiHandler.postDelayed(this, 1000);
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        btAdapter = BluetoothAdapter.getDefaultAdapter();
        vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
        try {
            toneGen = new ToneGenerator(AudioManager.STREAM_MUSIC, 42);
        } catch (Exception ignored) {
            toneGen = null;
        }

        buildUi();
        applyTheme(0);
        appendLog("SISTEM", "SpiderBot BT v2.0 hazir (HC-05/HC-06 · 9600 baud).");
        appendLog("BILGI", "Renk temalarini, Demo Modu ve Otomatik Rotalari deneyin.");
        uiHandler.postDelayed(blinkTask, 3500);
        uiHandler.post(metricsTask);
    }

    @Override
    protected void onDestroy() {
        stopHoldRepeat();
        stopRoutine(false);
        uiHandler.removeCallbacksAndMessages(null);
        disconnectBluetooth(false);
        if (toneGen != null) {
            try { toneGen.release(); } catch (Exception ignored) {}
            toneGen = null;
        }
        super.onDestroy();
    }

    private int dp(float v) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()));
    }

    private GradientDrawable roundBg(int fill, int stroke, float radiusDp) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fill);
        gd.setCornerRadius(dp(radiusDp));
        if (stroke != 0) gd.setStroke(dp(1.2f), stroke);
        return gd;
    }

    private GradientDrawable gradBg(int top, int bottom, int stroke, float radiusDp) {
        GradientDrawable gd = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM, new int[]{top, bottom});
        gd.setCornerRadius(dp(radiusDp));
        if (stroke != 0) gd.setStroke(dp(1.2f), stroke);
        return gd;
    }

    private StateListDrawable gradButtonBg(int top, int bottom, int pressTop, int stroke, float radiusDp) {
        StateListDrawable sd = new StateListDrawable();
        sd.addState(new int[]{android.R.attr.state_pressed}, gradBg(pressTop, top, stroke, radiusDp));
        sd.addState(new int[]{}, gradBg(top, bottom, stroke, radiusDp));
        return sd;
    }

    private LinearLayout makeCard(LinearLayout parent, int padDp, int bottomMarginDp) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(roundBg(COL_CARD, COL_BORDER, 16));
        card.setPadding(dp(padDp), dp(padDp), dp(padDp), dp(padDp));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(bottomMarginDp);
        parent.addView(card, lp);
        return card;
    }

    private Button makeGradButton(String text, int top, int bottom, int press, int border, float textSp, float hDp) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextColor(COL_TEXT);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setBackground(gradButtonBg(top, bottom, press, border, 14));
        b.setPadding(dp(6), dp(3), dp(6), dp(3));
        b.setMinHeight(dp(hDp));
        b.setMinimumHeight(dp(hDp));
        b.setStateListAnimator(null);
        return b;
    }

    private void buildUi() {
        ScrollView rootScroll = new ScrollView(this);
        rootScroll.setFillViewport(true);
        rootScroll.setBackgroundColor(COL_BG);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(12), dp(12), dp(12), dp(12));
        rootScroll.addView(root);

        // --- 1. UST BASLIK + TEMA SECICI + BAGLANTI ---
        LinearLayout hdrCard = makeCard(root, 11, 8);

        LinearLayout topRow = new LinearLayout(this);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);
        hdrCard.addView(topRow);

        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        topRow.addView(titleCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        txtTitle = new TextView(this);
        txtTitle.setText("SpiderBot BT v2.0");
        txtTitle.setTextColor(COL_TEXT);
        txtTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19);
        txtTitle.setTypeface(Typeface.DEFAULT_BOLD);
        titleCol.addView(txtTitle);

        TextView sub = new TextView(this);
        sub.setText("12-DOF Örümcek Robot · Neon Kumanda");
        sub.setTextColor(COL_MUTED);
        sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        titleCol.addView(sub);

        txtStatusBadge = new TextView(this);
        txtStatusBadge.setText("● BAĞLI DEĞİL");
        txtStatusBadge.setTextColor(Color.parseColor("#CBD5E1"));
        txtStatusBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        txtStatusBadge.setTypeface(Typeface.DEFAULT_BOLD);
        txtStatusBadge.setBackground(roundBg(COL_SLATE, Color.parseColor("#334155"), 99));
        txtStatusBadge.setPadding(dp(9), dp(4), dp(9), dp(4));
        topRow.addView(txtStatusBadge);

        // Tema & Ses satiri
        LinearLayout prefRow = new LinearLayout(this);
        prefRow.setOrientation(LinearLayout.HORIZONTAL);
        prefRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams prefLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        prefLp.topMargin = dp(8);
        hdrCard.addView(prefRow, prefLp);

        TextView tLbl = new TextView(this);
        tLbl.setText("Tema:");
        tLbl.setTextColor(COL_MUTED);
        tLbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        tLbl.setPadding(0, 0, dp(6), 0);
        prefRow.addView(tLbl);

        String[] tNames = {"● Cyan", "● Yeşil", "● Amber"};
        for (int i = 0; i < 3; i++) {
            final int ti = i;
            Button d = makeGradButton(tNames[i], COL_SLATE, COL_SLATE, COL_SLATE_PRESS, THEMES[i][0], 10f, 28);
            d.setTextColor(THEMES[i][0]);
            d.setOnClickListener(v -> {
                haptic(v);
                applyTheme(ti);
            });
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(28));
            dlp.rightMargin = dp(5);
            prefRow.addView(d, dlp);
            themeDots[i] = d;
        }

        View spacer = new View(this);
        prefRow.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1f));

        btnSound = makeGradButton("Ses: Açık", COL_SLATE, COL_SLATE, COL_SLATE_PRESS, Color.parseColor("#334155"), 10f, 28);
        btnSound.setOnClickListener(v -> {
            soundEnabled = !soundEnabled;
            btnSound.setText(soundEnabled ? "Ses: Açık" : "Ses: Kapalı");
            haptic(v);
        });
        prefRow.addView(btnSound, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(28)));

        // Baglan & Demo
        LinearLayout btRow = new LinearLayout(this);
        btRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams btLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        btLp.topMargin = dp(8);
        hdrCard.addView(btRow, btLp);

        btnConnect = makeGradButton("Bluetooth Bağlan", COL_GREEN, COL_GREEN_DARK, Color.parseColor("#22C55E"), 0, 13f, 40);
        btnConnect.setOnClickListener(v -> {
            haptic(v);
            if (connected) disconnectBluetooth(true);
            else startBluetoothPickerFlow();
        });
        LinearLayout.LayoutParams b1Lp = new LinearLayout.LayoutParams(0, dp(40), 1.3f);
        b1Lp.rightMargin = dp(7);
        btRow.addView(btnConnect, b1Lp);

        btnDemo = makeGradButton("Demo Modu", COL_SLATE, COL_SLATE, COL_SLATE_PRESS, Color.parseColor("#334155"), 12f, 40);
        btnDemo.setOnClickListener(v -> {
            haptic(v);
            toggleDemoMode();
        });
        btRow.addView(btnDemo, new LinearLayout.LayoutParams(0, dp(40), 1f));

        // --- 2. CANLI OLED 0x3C + IFADE SERIDI + METRIKLER ---
        LinearLayout oledCard = makeCard(root, 9, 8);

        oledView = new OledEyeView(this);
        oledCard.addView(oledView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(96)));

        // Manuel ifade secici chipler
        LinearLayout exprRow = new LinearLayout(this);
        exprRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams erLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        erLp.topMargin = dp(6);
        oledCard.addView(exprRow, erLp);

        Object[][] exDefs = {
                {"Mutlu", OledEyeView.Expression.HAPPY, "MUTLU"},
                {"Üzgün", OledEyeView.Expression.SAD, "ÜZGÜN"},
                {"Kızgın", OledEyeView.Expression.ANGRY_RIGHT, "KIZGIN"},
                {"Şaşkın", OledEyeView.Expression.OPEN, "ŞAŞKIN"},
                {"Kırp", OledEyeView.Expression.WINK, "GÖZ KIRP"},
        };
        for (int i = 0; i < exDefs.length; i++) {
            final String lbl = (String) exDefs[i][0];
            final OledEyeView.Expression ex = (OledEyeView.Expression) exDefs[i][1];
            final String cap = (String) exDefs[i][2];
            Button eb = makeGradButton(lbl, Color.parseColor("#0F172A"), Color.parseColor("#0F172A"),
                    COL_SLATE_PRESS, Color.parseColor("#334155"), 9.5f, 26);
            eb.setOnClickListener(v -> {
                haptic(v);
                oledView.setExpression(ex, cap);
            });
            LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(0, dp(26), 1f);
            if (i < exDefs.length - 1) elp.rightMargin = dp(4);
            exprRow.addView(eb, elp);
        }

        txtLastCmd = new TextView(this);
        txtLastCmd.setText("Son Komut: —");
        txtLastCmd.setTextColor(COL_TEXT);
        txtLastCmd.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
        txtLastCmd.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams lcLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lcLp.topMargin = dp(5);
        oledCard.addView(txtLastCmd, lcLp);

        txtMetrics = new TextView(this);
        txtMetrics.setText("TX: 0  ·  00:00  ·  9600 baud  ·  HAZIR");
        txtMetrics.setTextColor(COL_MUTED);
        txtMetrics.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f);
        txtMetrics.setGravity(Gravity.CENTER);
        oledCard.addView(txtMetrics);

        // --- 3. YURUYUS KONTROL (D-PAD + ANIMASYONLU MINI ORUMCEK) ---
        LinearLayout padCard = makeCard(root, 10, 8);

        LinearLayout padHdr = new LinearLayout(this);
        padHdr.setOrientation(LinearLayout.HORIZONTAL);
        padHdr.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams phLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        phLp.bottomMargin = dp(6);
        padCard.addView(padHdr, phLp);

        TextView padLbl = new TextView(this);
        padLbl.setText("YÜRÜYÜŞ KONTROLÜ");
        padLbl.setTextColor(COL_MUTED);
        padLbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        padLbl.setTypeface(Typeface.DEFAULT_BOLD);
        padHdr.addView(padLbl, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        btnHold = makeGradButton("Mod: Tek Adım", COL_SLATE, COL_SLATE, COL_SLATE_PRESS, Color.parseColor("#334155"), 9.5f, 26);
        btnHold.setOnClickListener(v -> {
            holdMode = !holdMode;
            stopHoldRepeat();
            btnHold.setText(holdMode ? "Mod: Basılı Tut" : "Mod: Tek Adım");
            int ac = THEMES[themeIdx][0];
            btnHold.setBackground(gradButtonBg(
                    holdMode ? THEMES[themeIdx][2] : COL_SLATE,
                    holdMode ? THEMES[themeIdx][2] : COL_SLATE,
                    COL_SLATE_PRESS,
                    holdMode ? ac : Color.parseColor("#334155"), 12));
            haptic(v);
        });
        padHdr.addView(btnHold, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(26)));

        LinearLayout rowUp = new LinearLayout(this);
        rowUp.setGravity(Gravity.CENTER);
        padCard.addView(rowUp);
        btnF = makeGradButton("▲\nİLERİ [F]", THEMES[0][1], THEMES[0][2], THEMES[0][3], THEMES[0][0], 12.5f, 60);
        bindWalkButton(btnF, 'F', "İleri adım", OledEyeView.Expression.HAPPY, "İLERİ", "F", 0f, -2.5f);
        rowUp.addView(btnF, new LinearLayout.LayoutParams(dp(114), dp(60)));

        LinearLayout rowMid = new LinearLayout(this);
        rowMid.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams rmLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rmLp.topMargin = dp(6);
        rmLp.bottomMargin = dp(6);
        padCard.addView(rowMid, rmLp);

        btnL = makeGradButton("◀\nSOLA [L]", THEMES[0][1], THEMES[0][2], THEMES[0][3], THEMES[0][0], 12f, 62);
        bindWalkButton(btnL, 'L', "Sola dönüş", OledEyeView.Expression.ANGRY_LEFT, "SOLA", "L", -5f, 0f);
        LinearLayout.LayoutParams blLp = new LinearLayout.LayoutParams(0, dp(62), 1f);
        blLp.rightMargin = dp(6);
        rowMid.addView(btnL, blLp);

        spiderMini = new SpiderMiniView(this);
        LinearLayout.LayoutParams smLp = new LinearLayout.LayoutParams(dp(82), dp(62));
        smLp.rightMargin = dp(6);
        rowMid.addView(spiderMini, smLp);

        btnR = makeGradButton("▶\nSAĞA [R]", THEMES[0][1], THEMES[0][2], THEMES[0][3], THEMES[0][0], 12f, 62);
        bindWalkButton(btnR, 'R', "Sağa dönüş", OledEyeView.Expression.ANGRY_RIGHT, "SAĞA", "R", 5f, 0f);
        rowMid.addView(btnR, new LinearLayout.LayoutParams(0, dp(62), 1f));

        LinearLayout rowDown = new LinearLayout(this);
        rowDown.setGravity(Gravity.CENTER);
        padCard.addView(rowDown);
        btnB = makeGradButton("▼\nGERİ [B]", THEMES[0][1], THEMES[0][2], THEMES[0][3], THEMES[0][0], 12.5f, 60);
        bindWalkButton(btnB, 'B', "Geri adım", OledEyeView.Expression.SAD, "GERİ", "B", 0f, 2.5f);
        rowDown.addView(btnB, new LinearLayout.LayoutParams(dp(114), dp(60)));

        // --- 4. OZEL HAREKETLER + OTOMATIK ROTALAR ---
        LinearLayout actCard = makeCard(root, 10, 8);

        TextView actLbl = new TextView(this);
        actLbl.setText("ÖZEL HAREKETLER & OTOMATİK ROTA");
        actLbl.setTextColor(COL_MUTED);
        actLbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        actLbl.setTypeface(Typeface.DEFAULT_BOLD);
        actLbl.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams alLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        alLp.bottomMargin = dp(6);
        actCard.addView(actLbl, alLp);

        LinearLayout actRow = new LinearLayout(this);
        actRow.setOrientation(LinearLayout.HORIZONTAL);
        actCard.addView(actRow);

        Button btnU = makeGradButton("El Sıkış\n[U]", Color.parseColor("#F59E0B"), Color.parseColor("#B45309"),
                Color.parseColor("#FBBF24"), Color.parseColor("#FDE68A"), 11.5f, 48);
        btnU.setOnClickListener(v -> sendCommand(v, 'U', "El sıkışma", OledEyeView.Expression.OPEN, "EL SIKIŞ", "SHAKE", 0f, -1f));
        LinearLayout.LayoutParams uLp = new LinearLayout.LayoutParams(0, dp(48), 1f);
        uLp.rightMargin = dp(5);
        actRow.addView(btnU, uLp);

        Button btnW = makeGradButton("El Salla\n[W]", Color.parseColor("#EC4899"), Color.parseColor("#BE185D"),
                Color.parseColor("#F472B6"), Color.parseColor("#FBCFE8"), 11.5f, 48);
        btnW.setOnClickListener(v -> sendCommand(v, 'W', "El sallama", OledEyeView.Expression.WINK, "EL SALLA", "WAVE", 0f, 0f));
        LinearLayout.LayoutParams wLp = new LinearLayout.LayoutParams(0, dp(48), 1f);
        wLp.rightMargin = dp(5);
        actRow.addView(btnW, wLp);

        Button btnV = makeGradButton("Dans\n[V]", Color.parseColor("#8B5CF6"), Color.parseColor("#6D28D9"),
                Color.parseColor("#A78BFA"), Color.parseColor("#DDD6FE"), 11.5f, 48);
        btnV.setOnClickListener(v -> sendCommand(v, 'V', "Gövde dansı", OledEyeView.Expression.HAPPY, "DANS!", "DANCE", 0f, -2f));
        actRow.addView(btnV, new LinearLayout.LayoutParams(0, dp(48), 1f));

        // Otomatik rota satiri
        LinearLayout rtRow = new LinearLayout(this);
        rtRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rtLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rtLp.topMargin = dp(6);
        actCard.addView(rtRow, rtLp);

        Button r1 = makeGradButton("▶ Devriye", Color.parseColor("#0F766E"), Color.parseColor("#115E59"),
                Color.parseColor("#14B8A6"), Color.parseColor("#2DD4BF"), 10.5f, 32);
        r1.setOnClickListener(v -> startRoutine(v, "Devriye", new char[]{'F', 'R', 'F', 'L'}));
        LinearLayout.LayoutParams r1Lp = new LinearLayout.LayoutParams(0, dp(32), 1f);
        r1Lp.rightMargin = dp(4);
        rtRow.addView(r1, r1Lp);

        Button r2 = makeGradButton("▶ Selamla", Color.parseColor("#1D4ED8"), Color.parseColor("#1E40AF"),
                Color.parseColor("#3B82F6"), Color.parseColor("#60A5FA"), 10.5f, 32);
        r2.setOnClickListener(v -> startRoutine(v, "Selamla", new char[]{'W', 'U', 'V'}));
        LinearLayout.LayoutParams r2Lp = new LinearLayout.LayoutParams(0, dp(32), 1f);
        r2Lp.rightMargin = dp(4);
        rtRow.addView(r2, r2Lp);

        Button r3 = makeGradButton("▶ Kare", Color.parseColor("#4338CA"), Color.parseColor("#3730A3"),
                Color.parseColor("#6366F1"), Color.parseColor("#818CF8"), 10.5f, 32);
        r3.setOnClickListener(v -> startRoutine(v, "Kare Tur", new char[]{'F', 'R', 'F', 'R', 'F', 'R', 'F', 'R'}));
        LinearLayout.LayoutParams r3Lp = new LinearLayout.LayoutParams(0, dp(32), 1f);
        r3Lp.rightMargin = dp(4);
        rtRow.addView(r3, r3Lp);

        Button rStop = makeGradButton("■ Dur", COL_RED, COL_RED_DARK, Color.parseColor("#EF4444"), 0, 10.5f, 32);
        rStop.setOnClickListener(v -> {
            haptic(v);
            stopRoutine(true);
        });
        rtRow.addView(rStop, new LinearLayout.LayoutParams(dp(58), dp(32)));

        txtRoutineStatus = new TextView(this);
        txtRoutineStatus.setText("Rota: Beklemede (Devriye / Selamla / Kare Tur)");
        txtRoutineStatus.setTextColor(COL_MUTED);
        txtRoutineStatus.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.8f);
        txtRoutineStatus.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams rsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rsLp.topMargin = dp(4);
        actCard.addView(txtRoutineStatus, rsLp);

        // --- 5. SERI KONSOL (TX/RX) + OZEL KOMUT ---
        LinearLayout logCard = makeCard(root, 9, 0);

        LinearLayout logHdr = new LinearLayout(this);
        logHdr.setOrientation(LinearLayout.HORIZONTAL);
        logHdr.setGravity(Gravity.CENTER_VERTICAL);
        logCard.addView(logHdr);

        TextView logTitle = new TextView(this);
        logTitle.setText("SERİ KONSOL (TX / RX)");
        logTitle.setTextColor(COL_MUTED);
        logTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f);
        logTitle.setTypeface(Typeface.DEFAULT_BOLD);
        logHdr.addView(logTitle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Button btnClear = makeGradButton("Temizle", COL_SLATE, COL_SLATE, COL_SLATE_PRESS, 0, 9.5f, 24);
        btnClear.setOnClickListener(v -> {
            logLines.clear();
            txtLog.setText("");
        });
        logHdr.addView(btnClear, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(24)));

        logScroll = new ScrollView(this);
        logScroll.setBackground(roundBg(Color.parseColor("#040812"), Color.parseColor("#1E293B"), 10));
        logScroll.setPadding(dp(7), dp(5), dp(7), dp(5));
        LinearLayout.LayoutParams lsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(84));
        lsLp.topMargin = dp(5);
        logCard.addView(logScroll, lsLp);

        txtLog = new TextView(this);
        txtLog.setTypeface(Typeface.MONOSPACE);
        txtLog.setTextColor(Color.parseColor("#CBD5E1"));
        txtLog.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.8f);
        logScroll.addView(txtLog);

        // Ozel komut gonderme satiri
        LinearLayout rawRow = new LinearLayout(this);
        rawRow.setOrientation(LinearLayout.HORIZONTAL);
        rawRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams rrLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rrLp.topMargin = dp(6);
        logCard.addView(rawRow, rrLp);

        edtRaw = new EditText(this);
        edtRaw.setHint("Özel seri komut (ör. F, U, V)");
        edtRaw.setHintTextColor(Color.parseColor("#64748B"));
        edtRaw.setTextColor(COL_TEXT);
        edtRaw.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        edtRaw.setSingleLine(true);
        edtRaw.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
        edtRaw.setBackground(roundBg(Color.parseColor("#050911"), Color.parseColor("#334155"), 10));
        edtRaw.setPadding(dp(10), dp(4), dp(10), dp(4));
        LinearLayout.LayoutParams edLp = new LinearLayout.LayoutParams(0, dp(34), 1f);
        edLp.rightMargin = dp(6);
        rawRow.addView(edtRaw, edLp);

        Button btnRaw = makeGradButton("Gönder", THEMES[0][1], THEMES[0][2], THEMES[0][3], THEMES[0][0], 11f, 34);
        btnRaw.setOnClickListener(v -> sendRawText(v));
        rawRow.addView(btnRaw, new LinearLayout.LayoutParams(dp(74), dp(34)));

        setContentView(rootScroll);
    }

    @SuppressLint("ClickableViewAccessibility")
    private void bindWalkButton(Button b, final char cmd, final String label,
                                final OledEyeView.Expression exp, final String oledLabel,
                                final String animMode, final float gx, final float gy) {
        b.setOnClickListener(v -> {
            if (!holdMode) {
                sendCommand(v, cmd, label, exp, oledLabel, animMode, gx, gy);
            }
        });
        b.setOnTouchListener((v, ev) -> {
            if (!holdMode) return false;
            int action = ev.getAction();
            if (action == MotionEvent.ACTION_DOWN) {
                v.setPressed(true);
                stopHoldRepeat();
                sendCommand(v, cmd, label, exp, oledLabel, animMode, gx, gy);
                holdRepeatTask = new Runnable() {
                    @Override
                    public void run() {
                        if (holdMode && v.isPressed()) {
                            sendCommand(v, cmd, label + " (sürekli)", exp, oledLabel, animMode, gx, gy);
                            uiHandler.postDelayed(this, HOLD_REPEAT_MS);
                        }
                    }
                };
                uiHandler.postDelayed(holdRepeatTask, HOLD_REPEAT_MS);
                return true;
            } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                v.setPressed(false);
                stopHoldRepeat();
                return true;
            }
            return false;
        });
    }

    private void stopHoldRepeat() {
        if (holdRepeatTask != null) {
            uiHandler.removeCallbacks(holdRepeatTask);
            holdRepeatTask = null;
        }
    }

    private void applyTheme(int idx) {
        themeIdx = idx % THEMES.length;
        int accent = THEMES[themeIdx][0];
        int top = THEMES[themeIdx][1];
        int bot = THEMES[themeIdx][2];
        int press = THEMES[themeIdx][3];

        txtTitle.setTextColor(COL_TEXT);
        oledView.applyTheme(accent);
        spiderMini.applyTheme(accent);

        for (Button wb : new Button[]{btnF, btnB, btnL, btnR}) {
            wb.setBackground(gradButtonBg(top, bot, press, accent, 14));
        }
        for (int i = 0; i < 3; i++) {
            boolean sel = (i == themeIdx);
            themeDots[i].setBackground(gradButtonBg(
                    sel ? THEMES[i][2] : COL_SLATE,
                    sel ? THEMES[i][2] : COL_SLATE,
                    COL_SLATE_PRESS,
                    sel ? THEMES[i][0] : Color.parseColor("#334155"), 12));
        }
        if (holdMode) {
            btnHold.setBackground(gradButtonBg(bot, bot, press, accent, 12));
        }
    }

    private void startRoutine(View v, String name, char[] seq) {
        haptic(v);
        if (!connected && !demoMode) {
            Toast.makeText(this, "Rota için önce Bluetooth bağlayın veya Demo Modu açın.", Toast.LENGTH_SHORT).show();
            appendLog("UYARI", "Rota baslatilamadi: Baglanti veya Demo Modu gerekli.");
            return;
        }
        stopRoutine(false);
        routineActive = true;
        routineName = name;
        routineSeq = seq;
        routineStep = 0;
        appendLog("ROTA", name + " baslatildi (" + seq.length + " adim).");
        runNextRoutineStep();
    }

    private void runNextRoutineStep() {
        if (!routineActive || routineSeq == null) return;
        if (routineStep >= routineSeq.length) {
            String doneName = routineName;
            stopRoutine(false);
            txtRoutineStatus.setText("Rota: " + doneName + " tamamlandı ✓");
            appendLog("ROTA", doneName + " tamamlandi.");
            return;
        }
        char c = routineSeq[routineStep];
        int stepNo = routineStep + 1;
        txtRoutineStatus.setText("Rota: " + routineName + " (" + stepNo + "/" + routineSeq.length + ") -> [" + c + "]");
        long delayMs = 2000L;
        switch (c) {
            case 'F': sendCommand(null, 'F', "Rota: İleri", OledEyeView.Expression.HAPPY, "İLERİ", "F", 0f, -2.5f); break;
            case 'B': sendCommand(null, 'B', "Rota: Geri", OledEyeView.Expression.SAD, "GERİ", "B", 0f, 2.5f); break;
            case 'L': sendCommand(null, 'L', "Rota: Sola", OledEyeView.Expression.ANGRY_LEFT, "SOLA", "L", -5f, 0f); break;
            case 'R': sendCommand(null, 'R', "Rota: Sağa", OledEyeView.Expression.ANGRY_RIGHT, "SAĞA", "R", 5f, 0f); break;
            case 'U': sendCommand(null, 'U', "Rota: El Sıkış", OledEyeView.Expression.OPEN, "EL SIKIŞ", "SHAKE", 0f, -1f); delayMs = 2600L; break;
            case 'W': sendCommand(null, 'W', "Rota: El Salla", OledEyeView.Expression.WINK, "EL SALLA", "WAVE", 0f, 0f); delayMs = 2600L; break;
            case 'V': sendCommand(null, 'V', "Rota: Dans", OledEyeView.Expression.HAPPY, "DANS!", "DANCE", 0f, -2f); delayMs = 3400L; break;
            default: break;
        }
        routineStep++;
        uiHandler.postDelayed(this::runNextRoutineStep, delayMs);
    }

    private void stopRoutine(boolean logMsg) {
        routineActive = false;
        routineSeq = null;
        routineStep = 0;
        if (logMsg) {
            txtRoutineStatus.setText("Rota: Durduruldu");
            appendLog("ROTA", "Otomatik rota durduruldu.");
        }
    }

    private void sendRawText(View v) {
        haptic(v);
        String s = edtRaw.getText().toString().trim();
        if (s.isEmpty()) return;
        char c = s.charAt(0);
        edtRaw.setText("");
        sendCommand(null, c, "Özel komut (" + s + ")", OledEyeView.Expression.IDLE, "KOMUT [" + c + "]", "DANCE", 0f, 0f);
    }

    private void haptic(View v) {
        try {
            if (v != null) v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            if (vibrator != null && vibrator.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(18, VibrationEffect.DEFAULT_AMPLITUDE));
                } else {
                    vibrator.vibrate(18);
                }
            }
            if (soundEnabled && toneGen != null) {
                toneGen.startTone(ToneGenerator.TONE_PROP_BEEP, 28);
            }
        } catch (Exception ignored) {
        }
    }

    private void toggleDemoMode() {
        demoMode = !demoMode;
        if (demoMode) {
            if (connected) disconnectBluetooth(false);
            btnDemo.setText("Demo: Açık");
            btnDemo.setBackground(gradButtonBg(THEMES[themeIdx][1], THEMES[themeIdx][2], THEMES[themeIdx][3], THEMES[themeIdx][0], 14));
            txtStatusBadge.setText("● DEMO MODU");
            txtStatusBadge.setTextColor(Color.parseColor("#7DD3FC"));
            txtStatusBadge.setBackground(roundBg(Color.parseColor("#0C4A6E"), Color.parseColor("#0284C7"), 99));
            oledView.setConnected(true);
            appendLog("DEMO", "Demo modu acik — tuslar, gozler ve rotalar aktif.");
        } else {
            stopRoutine(false);
            btnDemo.setText("Demo Modu");
            btnDemo.setBackground(gradButtonBg(COL_SLATE, COL_SLATE, COL_SLATE_PRESS, Color.parseColor("#334155"), 14));
            updateConnectionUi(false, "");
            appendLog("DEMO", "Demo modu kapatildi.");
        }
    }

    private void updateConnectionUi(boolean isConn, String devName) {
        connected = isConn;
        connectedName = devName == null ? "" : devName;
        oledView.setConnected(isConn || demoMode);
        if (isConn) {
            txtStatusBadge.setText("● " + (connectedName.isEmpty() ? "BAĞLI" : connectedName));
            txtStatusBadge.setTextColor(Color.parseColor("#86EFAC"));
            txtStatusBadge.setBackground(roundBg(Color.parseColor("#14532D"), COL_GREEN, 99));
            btnConnect.setText("Bağlantıyı Kes");
            btnConnect.setBackground(gradButtonBg(COL_RED, COL_RED_DARK, Color.parseColor("#EF4444"), 0, 14));
        } else {
            txtStatusBadge.setText(demoMode ? "● DEMO MODU" : "● BAĞLI DEĞİL");
            txtStatusBadge.setTextColor(Color.parseColor(demoMode ? "#7DD3FC" : "#CBD5E1"));
            txtStatusBadge.setBackground(roundBg(
                    demoMode ? Color.parseColor("#0C4A6E") : COL_SLATE,
                    demoMode ? Color.parseColor("#0284C7") : Color.parseColor("#334155"), 99));
            btnConnect.setText("Bluetooth Bağlan");
            btnConnect.setBackground(gradButtonBg(COL_GREEN, COL_GREEN_DARK, Color.parseColor("#22C55E"), 0, 14));
        }
    }

    private boolean hasBtConnectPerm() {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.S
                || checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED;
    }

    private void startBluetoothPickerFlow() {
        if (btAdapter == null) {
            Toast.makeText(this, "Bu cihazda Bluetooth desteği yok.", Toast.LENGTH_LONG).show();
            appendLog("HATA", "Bluetooth adaptoru bulunamadi.");
            return;
        }
        if (!hasBtConnectPerm()) {
            requestPermissions(new String[]{
                    Manifest.permission.BLUETOOTH_CONNECT,
                    Manifest.permission.BLUETOOTH_SCAN
            }, REQ_BT_PERMS);
            return;
        }
        if (!btAdapter.isEnabled()) {
            Toast.makeText(this, "Lütfen önce telefon Bluetooth'unu açın.", Toast.LENGTH_LONG).show();
            appendLog("UYARI", "Bluetooth kapali. Ayarlardan acin.");
            return;
        }
        showPairedDevicesDialog();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        if (requestCode == REQ_BT_PERMS) {
            if (hasBtConnectPerm()) startBluetoothPickerFlow();
            else {
                Toast.makeText(this, "HC-05/HC-06 için Bluetooth izni gerekli.", Toast.LENGTH_LONG).show();
                appendLog("UYARI", "Bluetooth izni reddedildi.");
            }
        }
    }

    @SuppressLint("MissingPermission")
    private void showPairedDevicesDialog() {
        Set<BluetoothDevice> bonded = btAdapter.getBondedDevices();
        if (bonded == null || bonded.isEmpty()) {
            Toast.makeText(this, "Eşleşmiş cihaz yok. HC-05/HC-06 eşleştirin (PIN: 1234).", Toast.LENGTH_LONG).show();
            appendLog("UYARI", "Eslesmis Bluetooth cihazi bulunamadi.");
            return;
        }
        final List<BluetoothDevice> list = new ArrayList<>(bonded);
        Collections.sort(list, new Comparator<BluetoothDevice>() {
            private int rank(BluetoothDevice d) {
                String n = safeDevName(d).toLowerCase(Locale.US);
                if (n.contains("hc-05") || n.contains("hc-06") || n.contains("hc05") || n.contains("hc06")
                        || n.contains("spider") || n.contains("bt")) return 0;
                return 1;
            }
            @Override
            public int compare(BluetoothDevice a, BluetoothDevice b) {
                int r = Integer.compare(rank(a), rank(b));
                return r != 0 ? r : safeDevName(a).compareToIgnoreCase(safeDevName(b));
            }
        });
        String[] labels = new String[list.size()];
        for (int i = 0; i < list.size(); i++) {
            labels[i] = safeDevName(list.get(i)) + "  (" + list.get(i).getAddress() + ")";
        }
        new AlertDialog.Builder(this)
                .setTitle("HC-05 / HC-06 Seçin")
                .setItems(labels, (dialog, which) -> connectToDevice(list.get(which)))
                .setNegativeButton("İptal", null)
                .show();
    }

    @SuppressLint("MissingPermission")
    private String safeDevName(BluetoothDevice d) {
        try {
            String n = d.getName();
            return (n == null || n.trim().isEmpty()) ? "Bilinmeyen Cihaz" : n.trim();
        } catch (Exception e) {
            return "Bluetooth Cihaz";
        }
    }

    @SuppressLint("MissingPermission")
    private void connectToDevice(final BluetoothDevice device) {
        final String devName = safeDevName(device);
        demoMode = false;
        btnDemo.setText("Demo Modu");
        btnDemo.setBackground(gradButtonBg(COL_SLATE, COL_SLATE, COL_SLATE_PRESS, Color.parseColor("#334155"), 14));
        txtStatusBadge.setText("● BAĞLANIYOR...");
        appendLog("BT", devName + " baglantisi kuruluyor...");

        new Thread(() -> {
            try {
                disconnectBluetooth(false);
                try { btAdapter.cancelDiscovery(); } catch (Exception ignored) {}
                BluetoothSocket sock = device.createRfcommSocketToServiceRecord(SPP_UUID);
                sock.connect();
                btSocket = sock;
                btOut = sock.getOutputStream();
                btIn = sock.getInputStream();
                uiHandler.post(() -> {
                    updateConnectionUi(true, devName);
                    oledView.setExpression(OledEyeView.Expression.HAPPY, "BAĞLANDI");
                    spiderMini.triggerAction("WAVE", 1200);
                    appendLog("OK", devName + " baglandi (SPP hazir).");
                });
                startRxLoop();
            } catch (Exception e) {
                final String msg = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
                uiHandler.post(() -> {
                    updateConnectionUi(false, "");
                    appendLog("HATA", "Baglanti basarisiz: " + msg);
                    Toast.makeText(MainActivity.this, "Bağlantı başarısız: " + msg, Toast.LENGTH_LONG).show();
                });
            }
        }, "bt-connect").start();
    }

    private void startRxLoop() {
        Thread rxThread = new Thread(() -> {
            byte[] buf = new byte[128];
            StringBuilder lineBuf = new StringBuilder();
            while (connected && btIn != null) {
                try {
                    int n = btIn.read(buf);
                    if (n < 0) break;
                    String chunk = new String(buf, 0, n);
                    for (int i = 0; i < chunk.length(); i++) {
                        char c = chunk.charAt(i);
                        if (c == '\n') {
                            final String ln = lineBuf.toString().trim();
                            lineBuf.setLength(0);
                            if (!ln.isEmpty()) uiHandler.post(() -> appendLog("RX", ln));
                        } else if (c != '\r') {
                            lineBuf.append(c);
                        }
                    }
                } catch (IOException e) {
                    break;
                }
            }
            if (connected) {
                uiHandler.post(() -> {
                    stopRoutine(false);
                    updateConnectionUi(false, "");
                    appendLog("UYARI", "Bluetooth baglantisi koptu.");
                });
            }
        }, "bt-rx");
        rxThread.start();
    }

    private void disconnectBluetooth(boolean logMsg) {
        connected = false;
        stopRoutine(false);
        try { if (btIn != null) btIn.close(); } catch (Exception ignored) {}
        try { if (btOut != null) btOut.close(); } catch (Exception ignored) {}
        try { if (btSocket != null) btSocket.close(); } catch (Exception ignored) {}
        btIn = null;
        btOut = null;
        btSocket = null;
        if (logMsg) {
            uiHandler.post(() -> {
                updateConnectionUi(false, "");
                appendLog("BT", "Baglanti kapatildi.");
            });
        }
    }

    private void sendCommand(View v, final char cmd, final String label,
                             final OledEyeView.Expression exp, final String oledLabel,
                             final String animMode, final float gx, final float gy) {
        haptic(v);
        oledView.setExpression(exp, oledLabel, gx, gy);
        spiderMini.triggerAction(animMode, "DANCE".equals(animMode) ? 1800 : 1200);
        txtLastCmd.setText("Son Komut: [" + cmd + "] " + label + "   ·   "
                + (connected ? connectedName : (demoMode ? "DEMO" : "Bağlı değil")));

        if (demoMode) {
            txCount++;
            appendLog("DEMO-TX", "'" + cmd + "' -> " + label);
            return;
        }
        if (!connected || btOut == null) {
            appendLog("UYARI", "Bagli degil ('" + cmd + "' gonderilmedi). Bluetooth veya Demo Modu acin.");
            Toast.makeText(this, "Önce Bluetooth bağlayın veya Demo Modu'nu açın.", Toast.LENGTH_SHORT).show();
            return;
        }
        new Thread(() -> {
            try {
                btOut.write((byte) cmd);
                btOut.flush();
                uiHandler.post(() -> {
                    txCount++;
                    appendLog("TX", "'" + cmd + "' -> " + label);
                });
            } catch (IOException e) {
                uiHandler.post(() -> {
                    appendLog("HATA", "Gonderme hatasi: " + e.getMessage());
                    disconnectBluetooth(true);
                });
            }
        }, "bt-tx").start();
    }

    private void appendLog(String tag, String msg) {
        logLines.add(timeFmt.format(new Date()) + " [" + tag + "] " + msg);
        while (logLines.size() > 40) logLines.remove(0);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < logLines.size(); i++) {
            if (i > 0) sb.append('\n');
            sb.append(logLines.get(i));
        }
        txtLog.setText(sb.toString());
        logScroll.post(() -> logScroll.fullScroll(View.FOCUS_DOWN));
    }
}
