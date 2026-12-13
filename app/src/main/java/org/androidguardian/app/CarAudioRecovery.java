package org.androidguardian.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;

/** Supplemental shell command and direct, consented Guardian activation; never opens another app. */
final class CarAudioRecovery {
    static void openControl(Activity activity) {
        activity.startActivity(new Intent(activity, CarAudioActivationActivity.class));
    }
    static void showCommand(Activity activity) {
        String command = CarAudioCommand.display();
        new AlertDialog.Builder(activity).setTitle("Comando aShell / Shizuku")
            .setMessage(command + "\n\nOpcional: abre o controle próprio. Não abre o gravador. Confirme Ligar na tela se executar manualmente.")
            .setNeutralButton("Copiar", (d,w) -> {
                ClipboardManager clipboard = activity.getSystemService(ClipboardManager.class);
                if (clipboard != null) clipboard.setPrimaryClip(ClipData.newPlainText("Guardian Audio", command));
            }).setPositiveButton("Fechar", null).show();
    }
}
