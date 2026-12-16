package org.androidguardian.app;

import android.app.Activity;
import android.os.CancellationSignal;
import androidx.credentials.*;
import androidx.credentials.exceptions.*;
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;

/** Identity only. No credential or token is written to Guardian preferences or chat. */
final class GuardianGoogleAuth {
    interface Result { void finished(boolean success,String message); }
    private final Activity activity;
    private final CredentialManager manager;
    private final FirebaseAuth auth;
    private final String clientId;
    private CancellationSignal cancellation;
    private boolean busy;

    GuardianGoogleAuth(Activity activity){
        this.activity=activity;
        clientId=webClientId(activity);
        FirebaseAuth service=null;
        if(!clientId.isEmpty()&&!FirebaseApp.getApps(activity).isEmpty()){
            try {service=FirebaseAuth.getInstance();}catch(RuntimeException ignored){}
        }
        auth=service;
        manager=auth==null?null:CredentialManager.create(activity);
    }
    private static String webClientId(Activity a){
        int id=a.getResources().getIdentifier("default_web_client_id","string",a.getPackageName());
        return id==0?"":a.getString(id).trim();
    }
    boolean configured(){return auth!=null&&manager!=null;}
    FirebaseUser user(){return configured()?auth.getCurrentUser():null;}
    boolean busy(){return busy;}
    void signIn(Result callback){
        if(!configured()||busy)return;
        busy=true;
        cancellation=new CancellationSignal();
        GetSignInWithGoogleOption option=new GetSignInWithGoogleOption.Builder(clientId).build();
        GetCredentialRequest request=new GetCredentialRequest.Builder().addCredentialOption(option).build();
        try{
            manager.getCredentialAsync(activity,request,cancellation,activity.getMainExecutor(),
                new CredentialManagerCallback<GetCredentialResponse,GetCredentialException>(){
                    @Override public void onResult(GetCredentialResponse result){
                        try{
                            Credential c=result.getCredential();
                            if(!(c instanceof CustomCredential)||!GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL.equals(c.getType())){
                                complete(callback,false,"O serviço não retornou uma credencial Google.");return;
                            }
                            GoogleIdTokenCredential token=GoogleIdTokenCredential.createFrom(c.getData());
                            auth.signInWithCredential(GoogleAuthProvider.getCredential(token.getIdToken(),null))
                                .addOnCompleteListener(activity,task->complete(callback,task.isSuccessful()&&user()!=null,
                                    task.isSuccessful()&&user()!=null?"Conta Google autenticada.":"A autenticação Google não foi confirmada."));
                        }catch(Exception e){complete(callback,false,"Não foi possível validar a credencial Google.");}
                    }
                    @Override public void onError(GetCredentialException e){complete(callback,false,
                        e instanceof GetCredentialCancellationException?"Login cancelado.":"Não foi possível entrar. Confira a conexão e a configuração do Google.");}
                });
        }catch(RuntimeException e){complete(callback,false,"Login Google indisponível neste aparelho.");}
    }
    void signOut(Result callback){
        if(!configured()||busy)return;
        busy=true;
        auth.signOut();
        try{
            manager.clearCredentialStateAsync(new ClearCredentialStateRequest(),new CancellationSignal(),activity.getMainExecutor(),
                new CredentialManagerCallback<Void,ClearCredentialException>(){
                    @Override public void onResult(Void result){complete(callback,true,"Sessão encerrada.");}
                    @Override public void onError(ClearCredentialException e){complete(callback,true,"Sessão encerrada; o seletor de contas não pôde ser reiniciado.");}
                });
        }catch(RuntimeException e){complete(callback,true,"Sessão encerrada.");}
    }
    private void complete(Result callback,boolean success,String message){
        busy=false;cancellation=null;
        if(!activity.isFinishing()&&!activity.isDestroyed())callback.finished(success,message);
    }
    void close(){if(cancellation!=null)cancellation.cancel();}
}
