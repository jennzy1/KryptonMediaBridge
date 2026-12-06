package dev.krypton.bridge;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.os.IBinder;
import android.util.Log;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.net.InetAddress;

public class BridgeService extends Service {

    private static final String TAG = "KryptonBridge";
    private static final int    PORT = 38173;
    private static final String CHANNEL_ID = "krypton_bridge";
    private static final int    NOTIF_ID = 1;

    private volatile boolean running = false;
    private Thread bridgeThread;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if ("STOP".equals(intent != null ? intent.getAction() : null)) {
            stopSelf();
            return START_NOT_STICKY;
        }
        startForegroundNotification();
        startBridge();
        return START_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }

    @Override
    public void onDestroy() {
        running = false;
        if (bridgeThread != null) bridgeThread.interrupt();
        super.onDestroy();
    }

    private void startForegroundNotification() {
        NotificationManager nm = getSystemService(NotificationManager.class);
        NotificationChannel ch = new NotificationChannel(
                CHANNEL_ID, "Krypton Bridge", NotificationManager.IMPORTANCE_LOW);
        nm.createNotificationChannel(ch);

        Intent stopIntent = new Intent(this, BridgeService.class);
        stopIntent.setAction("STOP");
        PendingIntent stopPi = PendingIntent.getService(this, 0, stopIntent,
                PendingIntent.FLAG_IMMUTABLE);

        Intent openIntent = new Intent(this, MainActivity.class);
        PendingIntent openPi = PendingIntent.getActivity(this, 0, openIntent,
                PendingIntent.FLAG_IMMUTABLE);

        Notification notif = new Notification.Builder(this, CHANNEL_ID)
                .setContentTitle("Krypton Media Bridge")
                .setContentText("Waiting for Minecraft...")
                .setSmallIcon(android.R.drawable.ic_media_play)
                .setContentIntent(openPi)
                .addAction(android.R.drawable.ic_delete, "Stop", stopPi)
                .setOngoing(true)
                .build();

        startForeground(NOTIF_ID, notif);
    }

    private void updateNotification(String status) {
        NotificationManager nm = getSystemService(NotificationManager.class);

        Intent stopIntent = new Intent(this, BridgeService.class);
        stopIntent.setAction("STOP");
        PendingIntent stopPi = PendingIntent.getService(this, 0, stopIntent,
                PendingIntent.FLAG_IMMUTABLE);

        Intent openIntent = new Intent(this, MainActivity.class);
        PendingIntent openPi = PendingIntent.getActivity(this, 0, openIntent,
                PendingIntent.FLAG_IMMUTABLE);

        Notification notif = new Notification.Builder(this, CHANNEL_ID)
                .setContentTitle("Krypton Media Bridge")
                .setContentText(status)
                .setSmallIcon(android.R.drawable.ic_media_play)
                .setContentIntent(openPi)
                .addAction(android.R.drawable.ic_delete, "Stop", stopPi)
                .setOngoing(true)
                .build();

        nm.notify(NOTIF_ID, notif);
    }

    private void startBridge() {
        running = true;
        bridgeThread = new Thread(this::bridgeLoop, "KryptonBridgeThread");
        bridgeThread.setDaemon(true);
        bridgeThread.start();
    }

    private void bridgeLoop() {
        while (running) {
            try {
                updateNotification("Connecting to Minecraft...");
                Socket socket = new Socket(InetAddress.getByName("127.0.0.1"), PORT);
                socket.setTcpNoDelay(true);
                socket.setSoTimeout(5000);
                updateNotification("Connected to Minecraft ✓");

                DataOutputStream out = new DataOutputStream(socket.getOutputStream());
                DataInputStream  in  = new DataInputStream(socket.getInputStream());
                sendLoop(socket, out, in);
                socket.close();

            } catch (IOException e) {
                updateNotification("Waiting for Minecraft...");
            }

            try { Thread.sleep(3000); } catch (InterruptedException e) { break; }
        }
    }

    private void sendLoop(Socket socket, DataOutputStream out, DataInputStream in) {
        String lastSent = "";
        while (running && !socket.isClosed()) {
            try {
                if (in.available() > 0) {
                    in.readUTF();
                }

                MediaSnapshot snap = MediaNotificationListener.getSnapshot();
                String json = snapshotToJson(snap);

                if (!json.equals(lastSent)) {
                    out.writeUTF(json);
                    out.flush();
                    lastSent = json;
                }

                Thread.sleep(300);
            } catch (Exception e) {
                break;
            }
        }
    }

    private String snapshotToJson(MediaSnapshot snap) {
        return String.format(
            "{\"title\":\"%s\",\"artist\":\"%s\",\"album\":\"%s\"," +
            "\"duration\":%d,\"position\":%d,\"playing\":%b}",
            escapeJson(snap.title), escapeJson(snap.artist), escapeJson(snap.album),
            snap.duration, snap.position, snap.isPlaying
        );
    }

    private String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "\\r");
    }
    }
