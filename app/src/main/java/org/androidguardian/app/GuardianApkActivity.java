package org.androidguardian.app;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.*;
import android.net.Uri;
import android.os.Bundle;
import android.widget.*;
import java.io.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.*;

/** APK inspection only. No app installation, execution, network scanning, or permission changes. */
public final class GuardianApkActivity extends Activity {
    private static final int PICK=82;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private GuardianToolScreen ui;private TextView status,report,comparison;private Button choose,compare;private EditText expected;
    private String fingerprint;
    private volatile boolean destroyed;
    @Override public void onCreate(Bundle saved){
        super.onCreate(saved);
        ui=new GuardianToolScreen(this,"Guardian · Análise de APK","Triagem local de um APK antes da instalação. Mostra identidade, permissões declaradas e SHA-256. Não detecta todas as ameaças e não substitui um antivírus.");
        choose=ui.button(ui.body,"Selecionar APK",true,this::pick);
        ui.button(ui.body,"ⓘ O que a análise verifica",false,()->GuardianSafetyDialog.explain(this,GuardianSafety.Operation.ANTIVIRUS));
        status=ui.text("Nenhum arquivo analisado.",14,false);ui.body.addView(status);
        LinearLayout card=ui.card(ui.body);report=ui.text("",14,false);report.setTextIsSelectable(true);card.addView(report);
        expected=new EditText(this);expected.setSingleLine(true);expected.setTextColor(ui.foreground);expected.setHintTextColor(ui.muted);
        expected.setHint("SHA-256 oficial (opcional)");expected.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);card.addView(expected);
        compare=ui.button(card,"Comparar hash informado",false,this::compare);compare.setEnabled(false);
        comparison=ui.text("",14,true);card.addView(comparison);
    }
    private void pick(){
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try{startActivityForResult(i,PICK);}catch(RuntimeException e){status.setText("Seletor indisponível.");}
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request!=PICK||result!=RESULT_OK||data==null||data.getData()==null)return;
        fingerprint=null;report.setText("");comparison.setText("");choose.setEnabled(false);compare.setEnabled(false);status.setText("Analisando localmente…");
        Uri uri=data.getData();worker.execute(()->inspect(uri));
    }
    private void inspect(Uri uri){
        File temp=null;String hash=null;String summary;StringBuilder details=new StringBuilder();
        try{
            temp=File.createTempFile("guardian_apk_",".apk",getCacheDir());
            MessageDigest digest=MessageDigest.getInstance("SHA-256");long size=0;
            try(InputStream in=getContentResolver().openInputStream(uri);OutputStream out=new FileOutputStream(temp)){
                if(in==null)throw new IOException("Arquivo indisponível");
                byte[] buf=new byte[65536];
                for(int n;(n=in.read(buf))!=-1;){
                    if(destroyed||Thread.currentThread().isInterrupted())return;
                    size+=n;if(size>GuardianApkInspection.MAX_BYTES)throw new IOException("Limite de 128 MiB excedido");
                    if(n>0){digest.update(buf,0,n);out.write(buf,0,n);}
                }
            }
            hash=GuardianApkInspection.hex(digest.digest());details.append("SHA-256\n").append(hash).append("\n\n");
            PackageInfo info=getPackageManager().getPackageArchiveInfo(temp.getAbsolutePath(),PackageManager.GET_PERMISSIONS|PackageManager.GET_SIGNING_CERTIFICATES);
            if(info==null){
                summary="Formato não reconhecido como APK. Não instale sem verificar a origem.";
            }else{
                details.append("Pacote: ").append(info.packageName).append("\nVersão: ").append(info.versionName).append("\nCódigo: ").append(info.getLongVersionCode()).append("\n");
                String[] permissions=info.requestedPermissions;details.append("Permissões declaradas: ").append(permissions==null?0:permissions.length).append("\n\n");
                List<String> indicators=GuardianApkInspection.indicators(permissions);
                details.append("Permissões sensíveis para revisar: ").append(indicators.size()).append("\n");
                for(String item:indicators)details.append("• ").append(item).append('\n');
                if(info.signingInfo!=null){
                    Signature[] signatures=info.signingInfo.getApkContentsSigners();
                    if(signatures!=null)for(Signature s:signatures)details.append("\nImpressão do certificado (SHA-256):\n").append(GuardianApkInspection.hex(MessageDigest.getInstance("SHA-256").digest(s.toByteArray()))).append('\n');
                }
                details.append("\nUma permissão declarada não demonstra abuso nem que ela foi concedida. O certificado não comprova que o fornecedor seja confiável.");
                summary="Metadados analisados. Resultado sem veredito de malware.";
            }
        }catch(Exception e){summary="Análise incompleta ou arquivo acima do limite. Nenhum APK foi executado.";}
        finally{if(temp!=null&&!temp.delete())android.util.Log.w("GuardianApk","Temporary cache file could not be removed");}
        final String result=summary,fp=hash,body=details.toString();
        runOnUiThread(()->{if(destroyed)return;fingerprint=fp;status.setText(result);report.setText(body);choose.setEnabled(true);compare.setEnabled(fp!=null);});
    }
    private void compare(){
        String value=expected.getText().toString();
        if(!GuardianApkInspection.validHash(value)){comparison.setText("Informe um SHA-256 de 64 caracteres hexadecimais.");return;}
        comparison.setText(GuardianApkInspection.matches(fingerprint,value)?"Hash igual ao informado. Isso não garante segurança.":"Hash diferente do informado. Verifique a origem antes de instalar.");
    }
    @Override protected void onDestroy(){destroyed=true;worker.shutdownNow();super.onDestroy();}
}
