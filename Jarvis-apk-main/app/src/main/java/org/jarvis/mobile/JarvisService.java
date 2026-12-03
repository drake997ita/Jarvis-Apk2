package org.jarvis.mobile;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.hardware.camera2.CameraManager;
import android.media.AudioManager;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Build;
import android.os.IBinder;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class JarvisService extends Service {
    public static final List<String> LOG_HISTORY = new ArrayList<>();
    public static volatile boolean isUnlocked = false;
    public static volatile boolean pcOnline = false;
    public static volatile double lastReplyId = System.currentTimeMillis() / 1000.0;
    public static Runnable uiUpdater = null;

    private volatile boolean running = false;

    public static synchronized void addLog(String line) {
        LOG_HISTORY.add(line);
        if (LOG_HISTORY.size() > 120) {
            LOG_HISTORY.remove(0);
        }
        if (uiUpdater != null) {
            uiUpdater.run();
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        startForegroundNotification();
        if (!running) {
            running = true;
            new Thread(this::pollLoop, "JarvisPollThread").start();
        }
        return START_STICKY;
    }

    private void startForegroundNotification() {
        Intent openIntent = new Intent(this, MainActivity.class);
        int piFlags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            piFlags |= PendingIntent.FLAG_IMMUTABLE;
        }
        PendingIntent pi = PendingIntent.getActivity(this, 0, openIntent, piFlags);

        Notification.Builder builder;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(
                    "jarvis_link", "J.A.R.V.I.S. Link", NotificationManager.IMPORTANCE_LOW);
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm != null) nm.createNotificationChannel(ch);
            builder = new Notification.Builder(this, "jarvis_link");
        } else {
            builder = new Notification.Builder(this);
        }

        Notification notif = builder
                .setContentTitle("J.A.R.V.I.S. Link")
                .setContentText("Servizio bidirezionale PC <-> Telefono attivo")
                .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
                .setContentIntent(pi)
                .build();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(1, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
        } else {
            startForeground(1, notif);
        }
    }

    private void pollLoop() {
        while (running) {
            try {
                if (isUnlocked) {
                    SharedPreferences prefs = getSharedPreferences("jarvis_cfg", MODE_PRIVATE);
                    String ip = prefs.getString("ip", "10.33.86.240");
                    String port = prefs.getString("port", "8765");
                    String pin = prefs.getString("pin", "1234");

                    JSONObject payload = new JSONObject();
                    payload.put("pin", pin);
                    payload.put("since", lastReplyId);
                    payload.put("battery", getBatteryLevel());

                    JSONObject res = postJson("http://" + ip + ":" + port + "/api/poll", payload);
                    if (res != null && res.optBoolean("ok", false)) {
                        if (!pcOnline) {
                            pcOnline = true;
                            if (uiUpdater != null) uiUpdater.run();
                        }
                        JSONArray replies = res.optJSONArray("replies");
                        if (replies != null) {
                            for (int i = 0; i < replies.length(); i++) {
                                JSONObject r = replies.getJSONObject(i);
                                double id = r.optDouble("id", 0);
                                if (id > lastReplyId) lastReplyId = id;
                                addLog("JARVIS: " + r.optString("text", ""));
                            }
                        }
                        JSONArray tasks = res.optJSONArray("tasks");
                        if (tasks != null) {
                            for (int i = 0; i < tasks.length(); i++) {
                                JSONObject t = tasks.getJSONObject(i);
                                executeAndroidTask(t);
                            }
                        }
                    } else if (pcOnline) {
                        pcOnline = false;
                        if (uiUpdater != null) uiUpdater.run();
                    }
                }
            } catch (Exception e) {
                if (pcOnline) {
                    pcOnline = false;
                    if (uiUpdater != null) uiUpdater.run();
                }
            }
            try {
                Thread.sleep(2000);
            } catch (InterruptedException ignored) {
            }
        }
    }

    private String getBatteryLevel() {
        try {
            BatteryManager bm = (BatteryManager) getSystemService(BATTERY_SERVICE);
            if (bm != null) {
                int pct = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
                return pct + "%";
            }
        } catch (Exception ignored) {
        }
        return "N/D";
    }

    private void executeAndroidTask(JSONObject task) {
        String action = task.optString("action", "").toLowerCase();
        String value = task.optString("value", "").trim();
        addLog("[AZIONE DA PC] " + action + " -> " + value);

        try {
            if ("open_app".equals(action)) {
                String pkg = value.toLowerCase();
                if (pkg.contains("whatsapp")) pkg = "com.whatsapp";
                else if (pkg.contains("youtube")) pkg = "com.google.android.youtube";
                else if (pkg.contains("maps")) pkg = "com.google.android.apps.maps";
                else if (pkg.contains("instagram")) pkg = "com.instagram.android";
                else if (pkg.contains("chrome")) pkg = "com.android.chrome";
                else if (pkg.contains("telegram")) pkg = "org.telegram.messenger";

                Intent launch;
                if (pkg.contains("impostazioni") || pkg.contains("settings")) {
                    launch = new Intent(android.provider.Settings.ACTION_SETTINGS);
                } else {
                    PackageManager pm = getPackageManager();
                    launch = pm.getLaunchIntentForPackage(pkg);
                }
                if (launch != null) {
                    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(launch);
                } else {
                    addLog("[AVVISO] App non trovata: " + value);
                }
            } else if ("call".equals(action) && !value.isEmpty()) {
                Intent callIntent = new Intent(Intent.ACTION_CALL, Uri.parse("tel:" + value));
                callIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(callIntent);
            } else if ("sms".equals(action) && value.contains("|")) {
                String[] parts = value.split("\\|", 2);
                Intent smsIntent = new Intent(Intent.ACTION_VIEW, Uri.parse("sms:" + parts[0]));
                smsIntent.putExtra("sms_body", parts[1]);
                smsIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(smsIntent);
            } else if ("volume".equals(action)) {
                AudioManager am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
                if (am != null) {
                    int max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
                    int pct = Math.max(0, Math.min(100, Integer.parseInt(value.replaceAll("[^0-9]", ""))));
                    am.setStreamVolume(AudioManager.STREAM_MUSIC, (max * pct) / 100, AudioManager.FLAG_SHOW_UI);
                }
            } else if ("torch".equals(action)) {
                CameraManager cm = (CameraManager) getSystemService(Context.CAMERA_SERVICE);
                if (cm != null && cm.getCameraIdList().length > 0) {
                    String camId = cm.getCameraIdList()[0];
                    boolean on = value.equalsIgnoreCase("on") || value.equalsIgnoreCase("true")
                            || value.equals("1") || value.equalsIgnoreCase("accendi");
                    cm.setTorchMode(camId, on);
                }
            }
        } catch (Exception e) {
            addLog("[ERRORE AZIONE] " + e.getMessage());
        }
    }

    public static JSONObject postJson(String urlStr, JSONObject payload) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(urlStr);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(3500);
            conn.setReadTimeout(3500);
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");

            try (OutputStream os = conn.getOutputStream()) {
                os.write(payload.toString().getBytes(StandardCharsets.UTF_8));
            }

            int code = conn.getResponseCode();
            if (code >= 200 && code < 300) {
                BufferedReader br = new BufferedReader(
                        new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) sb.append(line);
                return new JSONObject(sb.toString());
            }
        } catch (Exception ignored) {
        } finally {
            if (conn != null) conn.disconnect();
        }
        return null;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
