package org.androidguardian.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.ComponentName;
import android.content.pm.ResolveInfo;
import android.content.Intent;
import android.widget.Toast;

/** Reproduces the user-validated POCO workaround: launch the recorder's normal entry point.
 * Never requests/uses the microphone, starts recording, or modifies audio settings itself. */
final class CarAudioRecovery {
    static final String RECORDER_PACKAGE = "com.android.soundrecorder";

    static Intent launcher(Context context) {
        Intent intent = new Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setPackage(RECORDER_PACKAGE)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            // MAIN/LAUNCHER activities need not declare CATEGORY_DEFAULT.
            // Query the launcher filter directly, then deliver an explicit intent.
            for (ResolveInfo candidate : context.getPackageManager().queryIntentActivities(intent, 0)) {
                if (candidate.activityInfo != null && candidate.activityInfo.exported
                    && RECORDER_PACKAGE.equals(candidate.activityInfo.packageName)) {
                    return intent.setComponent(new ComponentName(RECORDER_PACKAGE, candidate.activityInfo.name));
                }
            }
            return null;
        } catch (RuntimeException ignored) { return null; }
    }

    static void confirmAndOpen(Activity activity) {
        new AlertDialog.Builder(activity)
            .setTitle("Recuperação de áudio — experimental")
            .setMessage("Atalho conforme o teste no POCO X6 Pro. Com o carro estacionado, abra o gravador normal do aparelho e, se necessário, inicie uma gravação manualmente. Depois teste a música ao alternar aplicativos. Este atalho não ativa o microfone pelo Guardian, mas o gravador externo pode salvar a gravação. Encerre e descarte-a após o teste. O resultado depende do aparelho; não é uma correção definitiva do Android Auto.")
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Abrir gravador", (dialog, which) -> open(activity))
            .setNeutralButton("Como adicionar ao painel", (dialog, which) ->
                new AlertDialog.Builder(activity)
                    .setTitle("Atalho Guardian Áudio Car")
                    .setMessage("Abra as Configurações rápidas do Android, toque na opção de editar blocos e adicione Guardian Áudio Car. O atalho abre apenas o gravador. A gravação, se necessária, exige sua ação.")
                    .setPositiveButton("Entendi", null).show())
            .show();
    }

    private static void open(Activity activity) {
        try {
            Intent intent = launcher(activity);
            if (intent == null) throw new IllegalStateException("Recorder launcher unavailable");
            activity.startActivity(intent);
        } catch (RuntimeException ignored) {
            Toast.makeText(activity, "Gravador compatível indisponível neste perfil.", Toast.LENGTH_LONG).show();
        }
    }
}
