package org.jarvis.mobile;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONObject;

public class MainActivity extends Activity {
    private TextView statusText;
    private TextView chatText;
    private ScrollView scrollView;
    private LinearLayout pinPanel;
    private EditText pinInput;
    private EditText cmdInput;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestNeededPermissions();

        Intent svc = new Intent(this, JarvisService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(svc);
        } else {
            startService(svc);
        }

        buildHudInterface();
        JarvisService.uiUpdater = () -> runOnUiThread(this::refreshUi);
        if (JarvisService.LOG_HISTORY.isEmpty()) {
            JarvisService.addLog("[SISTEMA] Inserisci il PIN (default 1234) per collegarti al PC.");
        }
        refreshUi();
    }

    private void requestNeededPermissions() {
        String[] perms = new String[]{
                Manifest.permission.CALL_PHONE,
                Manifest.permission.CAMERA,
                Manifest.permission.POST_NOTIFICATIONS
        };
        boolean need = false;
        for (String p : perms) {
            if (checkSelfPermission(p) != PackageManager.PERMISSION_GRANTED) {
                need = true;
                break;
            }
        }
        if (need) {
            requestPermissions(perms, 101);
        }
    }

    private GradientDrawable hudBox(int fillColor, int borderColor, int radiusPx) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fillColor);
        gd.setStroke(3, borderColor);
        gd.setCornerRadius(radiusPx);
        return gd;
    }

    private void buildHudInterface() {
        int bgDark = Color.parseColor("#050A12");
        int panelDark = Color.parseColor("#091424");
        int cyan = Color.parseColor("#00F3FF");
        int cyanDim = Color.parseColor("#0D2B3E");

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(bgDark);
        root.setPadding(28, 36, 28, 28);

        // Barra superiore
        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(0, 0, 0, 20);

        statusText = new TextView(this);
        statusText.setText("J.A.R.V.I.S. // BLOCCATO");
        statusText.setTextColor(cyan);
        statusText.setTextSize(15);
        statusText.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        LinearLayout.LayoutParams lpStatus = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        topBar.addView(statusText, lpStatus);

        Button btnSettings = new Button(this);
        btnSettings.setText("IMPOSTAZIONI");
        btnSettings.setTextColor(cyan);
        btnSettings.setTextSize(12);
        btnSettings.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        btnSettings.setBackground(hudBox(cyanDim, cyan, 18));
        btnSettings.setPadding(24, 14, 24, 14);
        btnSettings.setOnClickListener(v -> openSettingsDialog());
        topBar.addView(btnSettings);
        root.addView(topBar);

        // Pannello sblocco PIN
        pinPanel = new LinearLayout(this);
        pinPanel.setOrientation(LinearLayout.VERTICAL);
        pinPanel.setBackground(hudBox(panelDark, cyan, 24));
        pinPanel.setPadding(28, 28, 28, 28);
        LinearLayout.LayoutParams lpPinPanel = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lpPinPanel.setMargins(0, 0, 0, 20);

        pinInput = new EditText(this);
        pinInput.setHint("Inserisci PIN (default 1234)");
        pinInput.setHintTextColor(Color.parseColor("#558899"));
        pinInput.setTextColor(Color.WHITE);
        pinInput.setGravity(Gravity.CENTER);
        pinInput.setTextSize(20);
        pinInput.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        pinInput.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        pinInput.setBackground(hudBox(bgDark, cyan, 16));
        pinInput.setPadding(20, 22, 20, 22);
        pinPanel.addView(pinInput);

        Button btnUnlock = new Button(this);
        btnUnlock.setText("CONNETTI AL PC");
        btnUnlock.setTextColor(bgDark);
        btnUnlock.setTextSize(15);
        btnUnlock.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        btnUnlock.setBackground(hudBox(cyan, cyan, 16));
        LinearLayout.LayoutParams lpUnlock = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lpUnlock.setMargins(0, 20, 0, 0);
        btnUnlock.setOnClickListener(v -> tryUnlock());
        pinPanel.addView(btnUnlock, lpUnlock);
        root.addView(pinPanel, lpPinPanel);

        // Area log / chat
        scrollView = new ScrollView(this);
        scrollView.setBackground(hudBox(panelDark, Color.parseColor("#114455"), 20));
        scrollView.setPadding(24, 24, 24, 24);
        LinearLayout.LayoutParams lpScroll = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        lpScroll.setMargins(0, 0, 0, 20);

        chatText = new TextView(this);
        chatText.setTextColor(Color.parseColor("#D8FAFF"));
        chatText.setTextSize(14);
        chatText.setTypeface(Typeface.MONOSPACE);
        chatText.setLineSpacing(6f, 1.1f);
        scrollView.addView(chatText);
        root.addView(scrollView, lpScroll);

        // Barra inferiore invio comando
        LinearLayout bottomBar = new LinearLayout(this);
        bottomBar.setOrientation(LinearLayout.HORIZONTAL);
        bottomBar.setGravity(Gravity.CENTER_VERTICAL);

        cmdInput = new EditText(this);
        cmdInput.setHint("Comanda il PC...");
        cmdInput.setHintTextColor(Color.parseColor("#558899"));
        cmdInput.setTextColor(Color.WHITE);
        cmdInput.setTextSize(15);
        cmdInput.setTypeface(Typeface.MONOSPACE);
        cmdInput.setBackground(hudBox(panelDark, cyan, 18));
        cmdInput.setPadding(24, 20, 24, 20);
        LinearLayout.LayoutParams lpCmd = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lpCmd.setMargins(0, 0, 16, 0);
        bottomBar.addView(cmdInput, lpCmd);

        Button btnSend = new Button(this);
        btnSend.setText("INVIA");
        btnSend.setTextColor(bgDark);
        btnSend.setTextSize(14);
        btnSend.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        btnSend.setBackground(hudBox(cyan, cyan, 18));
        btnSend.setPadding(28, 20, 28, 20);
        btnSend.setOnClickListener(v -> sendCommand());
        bottomBar.addView(btnSend);

        root.addView(bottomBar);
        setContentView(root);
    }

    private void tryUnlock() {
        SharedPreferences prefs = getSharedPreferences("jarvis_cfg", MODE_PRIVATE);
        String savedPin = prefs.getString("pin", "1234");
        String entered = pinInput.getText().toString().trim();

        if (entered.equals(savedPin)) {
            JarvisService.isUnlocked = true;
            pinInput.setText("");
            JarvisService.addLog("[SISTEMA] Accesso autorizzato. Sincronizzazione con PC avviata.");
            refreshUi();
        } else {
            JarvisService.addLog("[ERRORE] PIN non valido.");
        }
    }

    private void sendCommand() {
        if (!JarvisService.isUnlocked) {
            JarvisService.addLog("[AVVISO] Inserisci prima il PIN.");
            return;
        }
        String text = cmdInput.getText().toString().trim();
        if (text.isEmpty()) return;
        cmdInput.setText("");
        JarvisService.addLog("TU: " + text);

        new Thread(() -> {
            SharedPreferences prefs = getSharedPreferences("jarvis_cfg", MODE_PRIVATE);
            String ip = prefs.getString("ip", "10.33.86.240");
            String port = prefs.getString("port", "8765");
            String pin = prefs.getString("pin", "1234");

            try {
                JSONObject payload = new JSONObject();
                payload.put("pin", pin);
                payload.put("command", text);
                JSONObject res = JarvisService.postJson("http://" + ip + ":" + port + "/api/pc_command", payload);
                if (res == null) {
                    JarvisService.addLog("[OFFLINE] PC non raggiungibile su " + ip + ":" + port);
                } else if ("pc_not_ready".equals(res.optString("status"))) {
                    JarvisService.addLog("JARVIS: Sessione vocale sul PC non ancora pronta.");
                }
            } catch (Exception e) {
                JarvisService.addLog("[ERRORE] " + e.getMessage());
            }
        }).start();
    }

    private void openSettingsDialog() {
        SharedPreferences prefs = getSharedPreferences("jarvis_cfg", MODE_PRIVATE);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(40, 30, 40, 10);

        EditText ipField = new EditText(this);
        ipField.setHint("IP del PC (es. 10.33.86.240)");
        ipField.setText(prefs.getString("ip", "10.33.86.240"));

        EditText pinField = new EditText(this);
        pinField.setHint("Nuovo PIN (min 4 cifre)");
        pinField.setInputType(InputType.TYPE_CLASS_NUMBER);
        pinField.setText(prefs.getString("pin", "1234"));

        box.addView(ipField);
        box.addView(pinField);

        new AlertDialog.Builder(this)
                .setTitle("Impostazioni Connessione & PIN")
                .setView(box)
                .setPositiveButton("SALVA", (d, w) -> {
                    String newIp = ipField.getText().toString().trim();
                    String newPin = pinField.getText().toString().trim();
                    String oldPin = prefs.getString("pin", "1234");
                    if (newPin.length() >= 4 && !newIp.isEmpty()) {
                        prefs.edit().putString("ip", newIp).putString("pin", newPin).apply();
                        JarvisService.addLog("[IMPOSTAZIONI] Salvato IP=" + newIp + " | PIN=" + newPin);
                        new Thread(() -> {
                            try {
                                JSONObject p = new JSONObject();
                                p.put("pin", oldPin);
                                p.put("new_pin", newPin);
                                JarvisService.postJson("http://" + newIp + ":8765/api/change_pin", p);
                            } catch (Exception ignored) {
                            }
                        }).start();
                    } else {
                        JarvisService.addLog("[ERRORE] IP non valido o PIN inferiore a 4 cifre.");
                    }
                })
                .setNeutralButton("BLOCCA APP", (d, w) -> {
                    JarvisService.isUnlocked = false;
                    JarvisService.pcOnline = false;
                    refreshUi();
                })
                .setNegativeButton("ANNULLA", null)
                .show();
    }

    private void refreshUi() {
        pinPanel.setVisibility(JarvisService.isUnlocked ? View.GONE : View.VISIBLE);
        if (!JarvisService.isUnlocked) {
            statusText.setText("J.A.R.V.I.S. // BLOCCATO");
            statusText.setTextColor(Color.parseColor("#00F3FF"));
        } else if (JarvisService.pcOnline) {
            statusText.setText("J.A.R.V.I.S. // PC ONLINE");
            statusText.setTextColor(Color.parseColor("#00FF99"));
        } else {
            statusText.setText("J.A.R.V.I.S. // RICERCA PC...");
            statusText.setTextColor(Color.parseColor("#FFAA00"));
        }

        StringBuilder sb = new StringBuilder();
        synchronized (JarvisService.LOG_HISTORY) {
            for (String line : JarvisService.LOG_HISTORY) {
                sb.append(line).append("\n\n");
            }
        }
        chatText.setText(sb.toString());
        scrollView.post(() -> scrollView.fullScroll(View.FOCUS_DOWN));
    }

    @Override
    protected void onDestroy() {
        JarvisService.uiUpdater = null;
        super.onDestroy();
    }
}
