package dev.krypton.bridge;

import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.service.notification.NotificationListenerService;
import android.content.ComponentName;
import android.content.Context;

import java.util.List;

public class MediaNotificationListener extends NotificationListenerService {

    private static MediaSnapshot currentSnapshot = new MediaSnapshot();
    private static MediaNotificationListener instance;

    public static MediaSnapshot getSnapshot() {
        return currentSnapshot;
    }

    public static boolean isConnected() {
        return instance != null;
    }

    @Override
    public void onListenerConnected() {
        super.onListenerConnected();
        instance = this;
        refreshMediaInfo();
    }

    @Override
    public void onListenerDisconnected() {
        super.onListenerDisconnected();
        instance = null;
    }

    @Override
    public void onNotificationPosted(android.service.notification.StatusBarNotification sbn) {
        refreshMediaInfo();
    }

    @Override
    public void onNotificationRemoved(android.service.notification.StatusBarNotification sbn) {
        refreshMediaInfo();
    }

    private void refreshMediaInfo() {
        try {
            MediaSessionManager mgr = (MediaSessionManager)
                    getSystemService(Context.MEDIA_SESSION_SERVICE);
            if (mgr == null) return;

            List<MediaController> controllers = mgr.getActiveSessions(
                    new ComponentName(this, MediaNotificationListener.class));

            MediaSnapshot snap = new MediaSnapshot();

            for (MediaController ctrl : controllers) {
                PlaybackState state = ctrl.getPlaybackState();
                if (state == null) continue;

                boolean isPlaying = state.getState() == PlaybackState.STATE_PLAYING;
                MediaMetadata meta = ctrl.getMetadata();

                if (meta != null) {
                    snap.title    = nullToEmpty(meta.getString(MediaMetadata.METADATA_KEY_TITLE));
                    snap.artist   = nullToEmpty(meta.getString(MediaMetadata.METADATA_KEY_ARTIST));
                    snap.album    = nullToEmpty(meta.getString(MediaMetadata.METADATA_KEY_ALBUM));
                    snap.duration = meta.getLong(MediaMetadata.METADATA_KEY_DURATION);
                    snap.isPlaying = isPlaying;
                    snap.packageName = ctrl.getPackageName();

                    if (state.getPosition() >= 0) {
                        snap.position = state.getPosition();
                    }

                    String pkg = ctrl.getPackageName();
                    if (pkg != null && (pkg.contains("spotify") || pkg.contains("music")
                            || pkg.contains("soundcloud") || pkg.contains("youtube"))) {
                        currentSnapshot = snap;
                        return;
                    }
                }
            }

            if (snap.title != null && !snap.title.isEmpty()) {
                currentSnapshot = snap;
            } else if (!controllers.isEmpty()) {
                currentSnapshot = new MediaSnapshot();
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private String nullToEmpty(String s) {
        return s == null ? "" : s;
    }
}
