package __PKG__;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.provider.Settings;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

@CapacitorPlugin(name = "MediaCtl")
public class MediaPlugin extends Plugin {

    private boolean hasAccess() {
        String s = Settings.Secure.getString(getContext().getContentResolver(), "enabled_notification_listeners");
        return s != null && s.contains(getContext().getPackageName() + "/");
    }

    private MediaController active() {
        if (!hasAccess()) return null;
        try {
            MediaSessionManager m = (MediaSessionManager) getContext().getSystemService(Context.MEDIA_SESSION_SERVICE);
            MediaController first = null;
            for (MediaController c : m.getActiveSessions(new ComponentName(getContext(), MediaListener.class))) {
                if (c.getPackageName().equals(getContext().getPackageName())) continue;
                PlaybackState p = c.getPlaybackState();
                if (p != null && p.getState() == PlaybackState.STATE_PLAYING) return c;
                if (first == null) first = c;
            }
            return first;
        } catch (Exception e) {
            return null;
        }
    }

    @PluginMethod
    public void state(PluginCall call) {
        JSObject o = new JSObject();
        o.put("access", hasAccess());
        MediaController c = active();
        o.put("found", c != null);
        if (c != null) {
            MediaMetadata d = c.getMetadata();
            PlaybackState p = c.getPlaybackState();
            if (d != null) {
                o.put("title", d.getString(MediaMetadata.METADATA_KEY_TITLE));
                o.put("artist", d.getString(MediaMetadata.METADATA_KEY_ARTIST));
                o.put("dur", d.getLong(MediaMetadata.METADATA_KEY_DURATION) / 1000);
            }
            o.put("playing", p != null && p.getState() == PlaybackState.STATE_PLAYING);
            if (p != null) o.put("pos", p.getPosition() / 1000);
        }
        call.resolve(o);
    }

    @PluginMethod
    public void control(PluginCall call) {
        MediaController c = active();
        if (c == null) { call.reject("No player"); return; }
        String a = call.getString("action", "");
        MediaController.TransportControls t = c.getTransportControls();
        if (a.equals("next")) t.skipToNext();
        else if (a.equals("prev")) t.skipToPrevious();
        else if (a.equals("play")) t.play();
        else if (a.equals("pause")) t.pause();
        call.resolve();
    }

    @PluginMethod
    public void openAccess(PluginCall call) {
        try {
            Intent i = new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS");
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getContext().startActivity(i);
            call.resolve();
        } catch (Exception e) {
            call.reject("No settings screen");
        }
    }
}
