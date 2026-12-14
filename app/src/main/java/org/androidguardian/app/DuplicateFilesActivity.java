package org.androidguardian.app;

import android.app.Activity;
import android.content.*;
import android.database.Cursor;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

/** Uses the Android picker: no broad storage permission, no upload, no deletion. */
public final class DuplicateFilesActivity extends Activity {
    private static final int PICK=73;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private TextView status,results;
    private Button choose;
    private boolean destroyed;
    @Override public void onCreate(Bundle saved){
        super.onCreate(saved);
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
        root.setBackground(GuardianStyle.backdrop());
        root.setOnApplyWindowInsetsListener((v,i)->{
            android.graphics.Insets b=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            int p=Math.round(16*getResources().getDisplayMetrics().density);
            v.setPadding(b.left+p,b.top+p,b.right+p,b.bottom+p);return i;
        });
        Button back=new Button(this);back.setText("‹ Voltar");back.setOnClickListener(v->finish());root.addView(back);
        TextView title=new TextView(this);title.setText("Fotos e documentos duplicados");title.setTextColor(Color.WHITE);title.setTextSize(24);root.addView(title);
        status=new TextView(this);status.setTextColor(0xffb8ccc2);
        status.setText("Selecione até 80 arquivos no seletor do Android. A comparação é local e somente de leitura. Nenhum arquivo será apagado.");root.addView(status);
        Button help=new Button(this);help.setText("ⓘ Segurança · Verde");help.setOnClickListener(v->GuardianSafetyDialog.explain(this,GuardianSafety.Operation.DUPLICATES));root.addView(help);
        choose=new Button(this);choose.setText("Selecionar fotos e documentos");choose.setOnClickListener(v->pick());root.addView(choose);
        ScrollView scroll=new ScrollView(this);results=new TextView(this);results.setTextColor(Color.WHITE);results.setTextSize(15);results.setTextIsSelectable(true);scroll.addView(results);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));setContentView(root);root.requestApplyInsets();
    }
    private void pick(){
        Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE)
            .putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try{startActivityForResult(intent,PICK);}catch(RuntimeException e){status.setText("Seletor de arquivos indisponível.");}
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request!=PICK||result!=RESULT_OK||data==null)return;
        LinkedHashSet<Uri> chosen=new LinkedHashSet<>();
        if(data.getData()!=null)chosen.add(data.getData());
        ClipData clip=data.getClipData();if(clip!=null)for(int i=0;i<clip.getItemCount();i++)if(clip.getItemAt(i).getUri()!=null)chosen.add(clip.getItemAt(i).getUri());
        if(chosen.size()<2 || chosen.size()>GuardianDuplicateScan.MAX_FILES){status.setText("Selecione entre 2 e 80 arquivos diferentes.");return;}
        choose.setEnabled(false);results.setText("");status.setText("Comparando arquivos…");
        worker.execute(()->scan(chosen));
    }
    private String name(Uri uri){
        try(Cursor c=getContentResolver().query(uri,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){
            if(c!=null&&c.moveToFirst()&&!c.isNull(0))return c.getString(0);
        }catch(RuntimeException ignored){}
        return "Arquivo selecionado";
    }
    private void scan(Set<Uri> selected){
        Map<String,List<String>> groups=new LinkedHashMap<>();
        long total=0;int success=0,skipped=0;
        for(Uri uri:selected){
            if(Thread.currentThread().isInterrupted())return;
            long limit=Math.min(GuardianDuplicateScan.MAX_BYTES_PER_FILE,GuardianDuplicateScan.MAX_TOTAL_BYTES-total);
            if(limit<=0){skipped++;continue;}
            try(InputStream in=getContentResolver().openInputStream(uri)){
                // Charge the full allowance on errors to keep the total I/O bounded.
                GuardianDuplicateScan.Fingerprint fp;
                try{fp=GuardianDuplicateScan.fingerprint(in,limit);}catch(IOException e){total+=limit;throw e;}
                total+=fp.size;success++;
                List<String> group=groups.computeIfAbsent(fp.key(),k->new ArrayList<>());
                group.add(name(uri)+" ("+fp.size+" bytes)");
            }catch(IOException | RuntimeException e){skipped++;}
        }
        List<List<String>> duplicates=GuardianDuplicateScan.duplicates(groups);
        StringBuilder report=new StringBuilder();
        for(int i=0;i<duplicates.size();i++){
            report.append("Grupo ").append(i+1).append(" · conteúdo idêntico\n");
            for(String file:duplicates.get(i))report.append("  • ").append(file).append('\n');
            report.append('\n');
        }
        if(duplicates.isEmpty())report.append("Nenhuma duplicata exata entre os arquivos analisados.");
        final String summary=success+" analisados · "+skipped+" não analisados · "+duplicates.size()+" grupos. Limites: 128 MB por arquivo e 512 MB por consulta. Nenhuma exclusão.";
        runOnUiThread(()->{if(!destroyed){status.setText(summary);results.setText(report.toString());choose.setEnabled(true);}});
    }
    @Override protected void onDestroy(){destroyed=true;worker.shutdownNow();super.onDestroy();}
}
