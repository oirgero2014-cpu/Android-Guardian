package org.androidguardian.app;

import android.accounts.Account;
import android.accounts.AccountManager;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.CancellationSignal;
import android.widget.Toast;
import androidx.credentials.Credential;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.CustomCredential;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.GetCredentialCancellationException;
import androidx.credentials.exceptions.GetCredentialException;
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;

final class GuardianAccount {
    static final int PICK = 4823;
    private static final String GOOGLE = "com.google";
    private final Activity host;
    private final SharedPreferences prefs;
    private CancellationSignal pending;
    GuardianAccount(Activity host) {
        this.host = host;
        prefs = host.getSharedPreferences("guardian_account", Activity.MODE_PRIVATE);
    }

    // Local display preference only. Never use it as authorization for cloud data.
    private Account selected() {
        String name = prefs.getString("local", "");
        if (name.isEmpty()) return null;
        for (Account account : AccountManager.get(host).getAccountsByType(GOOGLE)) {
            if (name.equals(account.name)) return account;
        }
        prefs.edit().remove("local").apply();
        return null;
    }

    void show() {
        if (host.isFinishing() || host.isDestroyed()) return;
        boolean configured = !BuildConfig.GOOGLE_WEB_CLIENT_ID.isEmpty();
        String email = prefs.getString("profile", "");
        try {
            if (!configured) {
                Account current = selected();
                email = current == null ? "" : current.name;
            }
        } catch (SecurityException denied) {
            notice("O Android restringiu o acesso às contas deste perfil.");
            return;
        }
        String message = configured
            ? "Use o Google para escolher seu perfil no Guardian. O backup na nuvem ainda está indisponível."
            : "O Android compartilha o e-mail escolhido com o Guardian neste aparelho. A seleção é local. Login e backup na nuvem ainda estão indisponíveis.";
        AlertDialog.Builder dialog = new AlertDialog.Builder(host).setTitle("Conta e backup")
            .setMessage(email.isEmpty() ? message : email + "\n\n" + message)
            .setNegativeButton("Fechar", null)
            .setPositiveButton(email.isEmpty() ? (configured ? "Entrar com Google" : "Escolher conta Google") : "Trocar conta",
                (d, which) -> { if (configured) signIn(); else choose(); });
        if (!email.isEmpty()) dialog.setNeutralButton("Desvincular", (d, which) -> {
            prefs.edit().clear().apply();
            notice("Perfil removido do Guardian. A conta permanece no aparelho.");
        });
        dialog.show();
    }

    private void choose() {
        try {
            Intent picker = AccountManager.newChooseAccountIntent(selected(), null,
                new String[]{GOOGLE}, null, null, null, null);
            host.startActivityForResult(picker, PICK);
        } catch (android.content.ActivityNotFoundException | SecurityException e) {
            notice("O seletor de contas está indisponível. Verifique as contas Google nas configurações do Android.");
        }
    }

    void result(int code, Intent data) {
        if (code != Activity.RESULT_OK) return;
        String name = data == null ? null : data.getStringExtra(AccountManager.KEY_ACCOUNT_NAME);
        String type = data == null ? null : data.getStringExtra(AccountManager.KEY_ACCOUNT_TYPE);
        if (valid(type, name)) {
            try {
                for (Account account : AccountManager.get(host).getAccountsByType(GOOGLE)) {
                    if (name.equals(account.name)) {
                        prefs.edit().putString("local", name).remove("profile").apply();
                        show();
                        return;
                    }
                }
            } catch (SecurityException ignored) { }
        }
        notice("O Android não liberou a conta Google. Tente escolher novamente.");
    }

    static boolean valid(String type, String name) {
        return GOOGLE.equals(type) && name != null && !name.trim().isEmpty();
    }

    private void signIn() {
        if (pending != null) return;
        pending = new CancellationSignal();
        try {
            GetSignInWithGoogleOption option = new GetSignInWithGoogleOption.Builder(BuildConfig.GOOGLE_WEB_CLIENT_ID).build();
            GetCredentialRequest request = new GetCredentialRequest.Builder().addCredentialOption(option).build();
            CredentialManager.create(host).getCredentialAsync(host, request, pending, host.getMainExecutor(),
                new CredentialManagerCallback<GetCredentialResponse, GetCredentialException>() {
                    @Override public void onResult(GetCredentialResponse response) {
                        if (pending == null) return;
                        pending = null;
                        Credential credential = response.getCredential();
                        if (credential instanceof CustomCredential &&
                            GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL.equals(credential.getType())) {
                            try {
                                GoogleIdTokenCredential google = GoogleIdTokenCredential.createFrom(credential.getData());
                                if (!google.getId().trim().isEmpty()) {
                                    prefs.edit().putString("profile", google.getId()).remove("local").apply();
                                    show();
                                    return;
                                }
                            } catch (Exception invalidResponse) { /* No credential data in logs. */ }
                        }
                        notice("O Google não retornou um perfil válido.");
                    }
                    @Override public void onError(GetCredentialException error) {
                        if (pending == null) return;
                        pending = null;
                        if (!(error instanceof GetCredentialCancellationException))
                            notice("Não foi possível entrar com Google. Verifique a conexão e a configuração do aplicativo.");
                    }
                });
        } catch (RuntimeException unavailable) {
            pending = null;
            notice("O login do Google está indisponível neste aparelho.");
        }
    }
    void close() {
        CancellationSignal signal = pending;
        pending = null;
        if (signal != null) signal.cancel();
    }
    private void notice(String text) { Toast.makeText(host, text, Toast.LENGTH_LONG).show(); }
}
