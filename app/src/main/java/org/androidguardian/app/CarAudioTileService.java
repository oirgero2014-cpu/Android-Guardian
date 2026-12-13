package org.androidguardian.app;

import android.app.PendingIntent;
import android.content.Intent;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;
import android.widget.Toast;

/** A user-tapped launch shortcut to the read-only car-audio diagnosis. */
public final class CarAudioTileService extends TileService {
    @Override public void onStartListening() {
        super.onStartListening();
        Tile tile = getQsTile();
        if (tile == null) return;
        tile.setState(Tile.STATE_INACTIVE);
        tile.setLabel("Guardian Áudio Car");
        tile.setSubtitle("Diagnóstico do Android Auto");
        tile.updateTile();
    }

    @Override public void onClick() {
        super.onClick();
        if (isLocked()) unlockAndRun(this::openControl);
        else openControl();
    }

    // API 33 has only the Intent overload; the guarded fallback cannot run on API 34+.
    @android.annotation.SuppressLint("StartActivityAndCollapseDeprecated")
    private void openControl() {
        Intent intent = new Intent(this, MainActivity.class).setAction(MainActivity.OPEN_AUDIO).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        try {
            PendingIntent pending = PendingIntent.getActivity(this, 120,
                intent, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            if(android.os.Build.VERSION.SDK_INT>=34)startActivityAndCollapse(pending);
            else startActivityAndCollapse(intent);
        } catch (RuntimeException ignored) {
            Toast.makeText(this, "Abra o Guardian Audio pelo aplicativo.", Toast.LENGTH_LONG).show();
        }
    }
}
