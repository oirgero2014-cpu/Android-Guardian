package org.androidguardian.app;

import android.app.Activity;
import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.provider.DocumentsContract.Document;
import android.widget.*;
import java.util.*;
import java.util.concurrent.*;

/** User grants one folder; automatic discovery, explicit individual selection and red confirmation. */
public final class GuardianCleanerActivity extends Activity {
    private static final int PICK=81;
    private static final String[] COLUMNS={Document.COLUMN_DOCUMENT_ID,Document.COLUMN_DISPLAY_NAME,Document.COLUMN_MIME_TYPE,Document.COLUMN_SIZE,Document.COLUMN_LAST_MODIFIED,Document.COLUMN_FLAGS};
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final Set<Uri> selected=new LinkedHashSet<>();
    private final List<Candidate> items=new ArrayList<>();
    private GuardianToolScreen ui;private TextView status,selection;private ProgressBar progress;private Button pick,remove;private LinearLayout list;
    private volatile boolean destroyed;
    private static final class Candidate{
        final Uri uri;final String name;final long bytes,modified;
        Candidate(Uri uri,String name,long bytes,long modified){this.uri=uri;this.name=name;this.bytes=bytes;this.modified=modified;}
    }
    @Override public void onCreate(Bundle saved){
        super.onCreate(saved);
        ui=new GuardianToolScreen(this,"Guardian Cleaner","A busca é automática dentro da pasta que você escolher. A exclusão nunca é automática: arquivos temporários e APKs podem ser importantes.");
        ui.button(ui.body,"Cache de aplicativos",false,()->startActivity(new Intent(this,AppCatalogActivity.class).putExtra("operation",GuardianAppOperation.CACHE.name())));
        ui.button(ui.body,"Fotos e documentos duplicados",false,()->startActivity(new Intent(this,DuplicateFilesActivity.class)));
        pick=ui.button(ui.body,"Escolher pasta e examinar",true,this::choose);
        ui.button(ui.body,"ⓘ Guia de segurança",false,()->GuardianSafetyDialog.explain(this,GuardianSafety.Operation.CLEANER));
        status=ui.text("Nenhuma pasta selecionada. Não há acesso aos arquivos de outros aplicativos.",14,false);ui.body.addView(status);
        progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);progress.setIndeterminate(true);
        progress.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(ui.green));progress.setVisibility(android.view.View.GONE);ui.body.addView(progress,new LinearLayout.LayoutParams(-1,ui.dp(12)));
        selection=ui.text("Nenhum arquivo marcado.",14,true);ui.body.addView(selection);
        remove=ui.button(ui.body,"Excluir arquivos marcados",false,this::confirm);remove.setEnabled(false);
        list=new LinearLayout(this);list.setOrientation(LinearLayout.VERTICAL);ui.body.addView(list);
    }
    private void choose(){
        Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        try{startActivityForResult(intent,PICK);}catch(RuntimeException e){status.setText("Seletor indisponível.");}
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request!=PICK||result!=RESULT_OK||data==null||data.getData()==null)return;
        Uri tree=data.getData();if(!DocumentsContract.isTreeUri(tree)){status.setText("Pasta não reconhecida.");return;}
        selected.clear();items.clear();list.removeAllViews();selection.setText("Nenhum arquivo marcado.");busy(true);status.setText("Examinando a pasta selecionada…");
        worker.execute(()->scan(tree));
    }
    private void busy(boolean value){pick.setEnabled(!value);remove.setEnabled(!value&&!selected.isEmpty());progress.setVisibility(value?android.view.View.VISIBLE:android.view.View.GONE);}
    private void scan(Uri tree){
        final ArrayList<Candidate> found=new ArrayList<>();int checked=0;long candidateBytes=0;boolean truncated=false;String error=null;
        try{
            Uri children=DocumentsContract.buildChildDocumentsUriUsingTree(tree,DocumentsContract.getTreeDocumentId(tree));
            try(Cursor c=getContentResolver().query(children,COLUMNS,null,null,null)){
                if(c==null)throw new IllegalStateException("Sem resposta do fornecedor de arquivos");
                Set<String> seen=new HashSet<>();
                while(c.moveToNext()){
                    if(destroyed||Thread.currentThread().isInterrupted())return;
                    if(checked>=GuardianCleanupPolicy.MAX_CHILDREN){truncated=true;break;}
                    checked++;
                    String id=c.getString(0),name=c.getString(1),mime=c.getString(2);
                    long size=c.isNull(3)?-1:c.getLong(3),modified=c.isNull(4)?-1:c.getLong(4),flags=c.getLong(5);
                    if(id!=null&&seen.add(id)&&GuardianCleanupPolicy.candidate(name,Document.MIME_TYPE_DIR.equals(mime),size,modified,(flags&Document.FLAG_SUPPORTS_DELETE)!=0))
                        {found.add(new Candidate(DocumentsContract.buildDocumentUriUsingTree(tree,id),name,size,modified));candidateBytes=saturatedAdd(candidateBytes,size);}
                    if(checked%25==0){final int scanned=checked,count=found.size();final long bytes=candidateBytes;
                        runOnUiThread(()->{if(!destroyed)status.setText("Examinando… "+scanned+" entradas verificadas · "+count+" candidatos · "+android.text.format.Formatter.formatFileSize(this,bytes));});
                    }
                }
            }
        }catch(RuntimeException e){error="Não foi possível examinar a pasta. Nenhum arquivo foi excluído.";found.clear();}
        final String summary=error!=null?error:checked+" entradas examinadas · "+found.size()+" possíveis resíduos/APKs · "+android.text.format.Formatter.formatFileSize(this,candidateBytes)+". "+(truncated?"Limite de 500 entradas atingido; resultado parcial. ":"")+"Somente arquivos diretamente nesta pasta. Nada está marcado.";
        runOnUiThread(()->{if(destroyed)return;items.clear();items.addAll(found);status.setText(summary);renderList();busy(false);});
    }
    private void renderList(){
        list.removeAllViews();
        int apks=0;long apkBytes=0,tempBytes=0;
        for(Candidate item:items){
            if(item.name.toLowerCase(Locale.ROOT).endsWith(".apk")){apks++;apkBytes=saturatedAdd(apkBytes,item.bytes);}
            else tempBytes=saturatedAdd(tempBytes,item.bytes);
        }
        if(!items.isEmpty()){
            LinearLayout totals=ui.card(list);
            totals.addView(ui.text("Instaladores ("+apks+") · "+android.text.format.Formatter.formatFileSize(this,apkBytes),15,true));
            totals.addView(ui.text("Temporários ("+(items.size()-apks)+") · "+android.text.format.Formatter.formatFileSize(this,tempBytes),15,true));
        }
        for(Candidate item:items){
            LinearLayout card=ui.card(list);CheckBox cb=new CheckBox(this);cb.setText(item.name);cb.setTextColor(ui.foreground);cb.setChecked(false);card.addView(cb);
            card.addView(ui.text(android.text.format.Formatter.formatFileSize(this,item.bytes)+" · "+(item.name.toLowerCase(Locale.ROOT).endsWith(".apk")?"Instalador APK":"Possível temporário"),14,false));
            cb.setOnCheckedChangeListener((v,checked)->{if(checked)selected.add(item.uri);else selected.remove(item.uri);remove.setEnabled(!selected.isEmpty());updateSelection();});
        }
    }
    private static long saturatedAdd(long a,long b){return b>0&&a>Long.MAX_VALUE-b?Long.MAX_VALUE:a+Math.max(0,b);}
    private void updateSelection(){long bytes=0;for(Candidate item:items)if(selected.contains(item.uri))bytes=saturatedAdd(bytes,item.bytes);
        selection.setText(selected.size()+" arquivo(s) marcado(s) · "+android.text.format.Formatter.formatFileSize(this,bytes));
    }
    private void confirm(){
        ArrayList<Candidate> batch=new ArrayList<>();for(Candidate i:items)if(selected.contains(i.uri))batch.add(i);
        if(batch.isEmpty())return;
        StringBuilder names=new StringBuilder();
        for(Candidate item:batch)names.append("• ").append(item.name).append('\n');
        GuardianSafetyDialog.confirm(this,GuardianSafety.Operation.DELETE_FILES,batch.size()+" arquivo(s):\n"+names,()->{
            busy(true);list.removeAllViews();status.setText("Excluindo somente os arquivos confirmados…");worker.execute(()->delete(batch));
        });
    }
    private boolean unchanged(Candidate item){
        try(Cursor c=getContentResolver().query(item.uri,COLUMNS,null,null,null)){
            return c!=null&&c.moveToFirst()&&!c.isNull(3)&&!c.isNull(4)
                &&GuardianCleanupPolicy.candidate(c.getString(1),Document.MIME_TYPE_DIR.equals(c.getString(2)),c.getLong(3),c.getLong(4),(c.getLong(5)&Document.FLAG_SUPPORTS_DELETE)!=0)
                &&GuardianCleanupPolicy.same(item.name,item.bytes,item.modified,c.getString(1),c.getLong(3),c.getLong(4));
        }catch(RuntimeException e){return false;}
    }
    private void delete(List<Candidate> batch){
        int ok=0,failed=0;long removed=0;
        for(Candidate item:batch){
            if(destroyed||Thread.currentThread().isInterrupted())return;
            try{
                if(!unchanged(item)){failed++;continue;}
                if(DocumentsContract.deleteDocument(getContentResolver(),item.uri)){ok++;removed=saturatedAdd(removed,item.bytes);}else failed++;
            }catch(Exception e){failed++;}
        }
        String report=ok+" exclusão(ões) confirmada(s) pelo fornecedor · "+failed+" não excluído(s). Tamanho informado: "+android.text.format.Formatter.formatFileSize(this,removed)+". Examine a pasta novamente.";
        runOnUiThread(()->{if(destroyed)return;items.clear();selected.clear();updateSelection();status.setText(report);busy(false);});
    }
    @Override protected void onDestroy(){destroyed=true;worker.shutdownNow();super.onDestroy();}
}
