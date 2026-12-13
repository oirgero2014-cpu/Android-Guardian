package org.androidguardian.app;

import android.app.PendingIntent;
import android.content.Intent;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;
import android.widget.Toast;

/** A user-tapped launch shortcut, not a microphone toggle or an audio health indicator. */
public final class CarAudioTileService extends TileService {
    @Override public void onStartListening() {
        super.onStartListening();
        Tile tile = getQsTile();
        if (tile == null) return;
        boolean available = CarAudioRecovery.launcher(this) != null;
        tile.setState(available ? Tile.STATE_INACTIVE : Tile.STATE_UNAVAILABLE);
        tile.setLabel("Guardian Áudio Car");
        tile.setSubtitle(available ? "Abrir gravador" : "Gravador indisponível");
        tile.updateTile();
    }

    @Override public void onClick() {
        super.onClick();
        if (isLocked()) unlockAndRun(this::openRecorder);
        else openRecorder();
    }

    private void openRecorder() {
        Intent intent = CarAudioRecovery.launcher(this);
        if (intent == null) return;
        try {
            PendingIntent pending = PendingIntent.getActivity(this, 120,
                intent, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            startActivityAndCollapse(pending);
        } catch (RuntimeException ignored) {
            Toast.makeText(this, "Abra o gravador pelo Guardian Audio.", Toast.LENGTH_LONG).show();
        }
    }
}
