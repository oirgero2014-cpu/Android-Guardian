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
        boolean engaged = CarAudioSessionService.engaged();
        tile.setState(engaged ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        tile.setLabel("Guardian Áudio Car");
        tile.setSubtitle(engaged ? "Microfone ativo · abrir" : "Abrir controle sem gravação");
        tile.updateTile();
    }

    @Override public void onClick() {
        super.onClick();
        if (isLocked()) unlockAndRun(this::openControl);
        else openControl();
    }

    private void openControl() {
        Intent intent = new Intent(this, MainActivity.class).setAction(MainActivity.OPEN_AUDIO).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        try {
            PendingIntent pending = PendingIntent.getActivity(this, 120,
                intent, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            startActivityAndCollapse(pending);
        } catch (RuntimeException ignored) {
            Toast.makeText(this, "Abra o Guardian Audio pelo aplicativo.", Toast.LENGTH_LONG).show();
        }
    }
}
