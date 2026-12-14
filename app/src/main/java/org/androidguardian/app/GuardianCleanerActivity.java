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
    private GuardianToolScreen ui;private TextView status,selection,amount,categories,phase;private ProgressBar progress,scanSpinner;private Button pick,remove,finishReview,cacheAction,duplicatesAction;private LinearLayout list;
    private volatile boolean destroyed;
    private LinearLayout filters;
    private EditText query;
    private TextView range;
    private Button previous,next,markPage,clear;
    private final List<Candidate> matches=new ArrayList<>();
    private int page;
    private boolean working;
    private CleanerReviewModel.Filter filter=CleanerReviewModel.Filter.ALL;
    private final List<Button> tabs=new ArrayList<>();
    private static final class Candidate{
        final Uri uri;final String name;final long bytes,modified;
        Candidate(Uri uri,String name,long bytes,long modified){this.uri=uri;this.name=name;this.bytes=bytes;this.modified=modified;}
    }
    @Override public void onCreate(Bundle saved){
        super.onCreate(saved);
        ui=new GuardianToolScreen(this,"Guardian Cleaner","A busca é automática dentro da pasta que você escolher. A exclusão nunca é automática: arquivos temporários e APKs podem ser importantes.");
        LinearLayout summary=ui.card(ui.body);
        phase=ui.text("Pronto para analisar",16,true);phase.setTextColor(ui.green);summary.addView(phase);
        amount=ui.text("—",34,true);summary.addView(amount);
        categories=ui.text("Tamanho dos candidatos na pasta escolhida",14,false);categories.setTextColor(ui.muted);summary.addView(categories);
        scanSpinner=new ProgressBar(this);scanSpinner.setIndeterminate(true);
        scanSpinner.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(ui.green));
        LinearLayout.LayoutParams circle=new LinearLayout.LayoutParams(ui.dp(52),ui.dp(52));circle.gravity=android.view.Gravity.CENTER_HORIZONTAL;circle.topMargin=ui.dp(8);
        scanSpinner.setVisibility(android.view.View.GONE);summary.addView(scanSpinner,circle);
        status=ui.text("Nenhuma pasta selecionada. Não há acesso aos arquivos de outros aplicativos.",14,false);summary.addView(status);
        progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        progress.setMax(100);progress.setProgressTintList(android.content.res.ColorStateList.valueOf(ui.green));progress.setVisibility(android.view.View.GONE);
        summary.addView(progress,new LinearLayout.LayoutParams(-1,ui.dp(12)));
        pick=ui.button(ui.body,"Analisar pasta",true,this::choose);
        cacheAction=ui.button(ui.body,"Cache de aplicativos",false,()->startActivity(new Intent(this,AppCatalogActivity.class).putExtra("operation",GuardianAppOperation.CACHE.name())));
        duplicatesAction=ui.button(ui.body,"Fotos e documentos duplicados",false,()->startActivity(new Intent(this,DuplicateFilesActivity.class)));
        ui.button(ui.body,"ⓘ Guia de segurança",false,()->GuardianSafetyDialog.explain(this,GuardianSafety.Operation.CLEANER));
        filters=new LinearLayout(this);filters.setOrientation(LinearLayout.VERTICAL);ui.body.addView(filters);
        filters.setVisibility(android.view.View.GONE);
        query=new EditText(this);query.setHint("Pesquisar arquivo");query.setSingleLine();query.setTextColor(ui.foreground);query.setHintTextColor(ui.muted);filters.addView(query);
        query.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){page=0;if(list!=null&&!working)renderList();}
            public void afterTextChanged(android.text.Editable s){}
        });
        String[] names={"Todos","Temporários","APKs","Marcados"};
        LinearLayout row=null;
        for(CleanerReviewModel.Filter type:CleanerReviewModel.Filter.values()){
            if(type.ordinal()%2==0)row=pair();
            tabs.add(key(row,names[type.ordinal()],()->{filter=type;page=0;renderList();}));
        }
        range=ui.text("",14,false);filters.addView(range);
        row=pair();previous=key(row,"Anterior",()->{page--;renderList();});next=key(row,"Próxima",()->{page++;renderList();});
        row=pair();markPage=key(row,"Marcar página",()->{
            int start=CleanerReviewModel.first(page,matches.size());
            for(int i=start;i<Math.min(start+CleanerReviewModel.PAGE,matches.size());i++)selected.add(matches.get(i).uri);
            renderList();
        });
        clear=key(row,"Desmarcar tudo",()->{selected.clear();renderList();});
        selection=ui.text("Nenhum arquivo marcado.",14,true);ui.body.addView(selection);
        remove=ui.button(ui.body,"Revisar e excluir selecionados",true,this::confirm);remove.setEnabled(false);
        finishReview=ui.button(ui.body,"Finalizar",false,this::finish);finishReview.setVisibility(android.view.View.GONE);
        list=new LinearLayout(this);list.setOrientation(LinearLayout.VERTICAL);ui.body.addView(list);
    }
    private LinearLayout pair(){
        LinearLayout row=new LinearLayout(this);filters.addView(row,new LinearLayout.LayoutParams(-1,-2));return row;
    }
    private Button key(LinearLayout row,String title,Runnable action){
        Button b=new Button(this);ui.style(b,false);b.setText(title);b.setTextSize(14);b.setOnClickListener(v->action.run());
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.setMargins(ui.dp(2),ui.dp(3),ui.dp(2),ui.dp(3));row.addView(b,p);return b;
    }
    private void choose(){
        Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        try{startActivityForResult(intent,PICK);}catch(RuntimeException e){status.setText("Seletor indisponível.");}
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request!=PICK||result!=RESULT_OK||data==null||data.getData()==null)return;
        Uri tree=data.getData();if(!DocumentsContract.isTreeUri(tree)){status.setText("Pasta não reconhecida.");return;}
        selected.clear();items.clear();list.removeAllViews();selection.setText("Nenhum arquivo marcado.");busy(true);page=0;filter=CleanerReviewModel.Filter.ALL;query.setText("");
        phase.setText("Analisando arquivos");amount.setText("—");categories.setText("Buscando possíveis temporários e APKs");
        finishReview.setVisibility(android.view.View.GONE);scanSpinner.setVisibility(android.view.View.VISIBLE);status.setText("Examinando a pasta selecionada…");
        worker.execute(()->scan(tree));
    }
    private void busy(boolean value){working=value;filters.setVisibility(value||items.isEmpty()?android.view.View.GONE:android.view.View.VISIBLE);pick.setEnabled(!value);cacheAction.setEnabled(!value);duplicatesAction.setEnabled(!value);if(value)remove.setEnabled(false);else {updateSelection();scanSpinner.setVisibility(android.view.View.GONE);progress.setVisibility(android.view.View.GONE);}}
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
                        runOnUiThread(()->{if(!destroyed){amount.setText(android.text.format.Formatter.formatFileSize(this,bytes));status.setText(scanned+" entradas verificadas · "+count+" candidatos");}});
                    }
                }
            }
        }catch(RuntimeException e){error="Não foi possível examinar a pasta. Nenhum arquivo foi excluído.";found.clear();}
        found.sort((a,b)->Long.compare(b.bytes,a.bytes));
        final boolean failed=error!=null,partial=truncated;
        final String summary=failed?error:checked+" entradas examinadas · "+found.size()+" candidatos. "+(partial?"Limite de 500 entradas atingido; resultado parcial. ":"")+"Somente arquivos diretamente nesta pasta. Nenhum arquivo excluído.";
        runOnUiThread(()->{if(destroyed)return;items.clear();items.addAll(found);
            phase.setText(failed?"Análise indisponível":partial?"Análise parcial":"Análise concluída");
            pick.setText("Analisar outra pasta");status.setText(summary);busy(false);renderList();
            if(failed){amount.setText("—");categories.setText("Tamanho indisponível");}
            finishReview.setVisibility(android.view.View.VISIBLE);
        });
    }
    private void renderList(){
        list.removeAllViews();matches.clear();
        String term=query.getText().toString();
        for(Candidate item:items)if(CleanerReviewModel.matches(item.name,selected.contains(item.uri),filter,term))matches.add(item);
        int start=CleanerReviewModel.first(page,matches.size()),end=Math.min(start+CleanerReviewModel.PAGE,matches.size());
        page=start/CleanerReviewModel.PAGE;
        for(int i=0;i<tabs.size();i++){
            Button tab=tabs.get(i);tab.setSelected(i==filter.ordinal());tab.setTextColor(tab.isSelected()?ui.green:ui.muted);
            tab.setTypeface(tab.isSelected()?android.graphics.Typeface.DEFAULT_BOLD:android.graphics.Typeface.DEFAULT);
        }
        range.setText(matches.isEmpty()?"Nenhum resultado":(start+1)+"–"+end+" de "+matches.size()+" · maiores primeiro");
        previous.setEnabled(start>0);next.setEnabled(end<matches.size());markPage.setEnabled(end>start&&filter!=CleanerReviewModel.Filter.SELECTED);
        int apks=0;long apkBytes=0,tempBytes=0;
        for(Candidate item:items){
            if(item.name.toLowerCase(Locale.ROOT).endsWith(".apk")){apks++;apkBytes=saturatedAdd(apkBytes,item.bytes);}
            else tempBytes=saturatedAdd(tempBytes,item.bytes);
        }
        if(!working||!items.isEmpty()){
            amount.setText(android.text.format.Formatter.formatFileSize(this,saturatedAdd(apkBytes,tempBytes)));
            categories.setText("APKs ("+apks+") · "+android.text.format.Formatter.formatFileSize(this,apkBytes)+"\nTemporários ("+(items.size()-apks)+") · "+android.text.format.Formatter.formatFileSize(this,tempBytes));
        }
        for(Candidate item:matches.subList(start,end)){
            LinearLayout card=ui.card(list);CheckBox cb=new CheckBox(this);cb.setButtonDrawable(R.drawable.guardian_selection_box);cb.setButtonTintList(null);cb.setText(item.name);cb.setTextColor(ui.foreground);cb.setChecked(selected.contains(item.uri));card.addView(cb);
            card.addView(ui.text(android.text.format.Formatter.formatFileSize(this,item.bytes)+" · "+(item.name.toLowerCase(Locale.ROOT).endsWith(".apk")?"Instalador APK":"Possível temporário"),14,false));
            cb.setOnCheckedChangeListener((v,checked)->{if(checked)selected.add(item.uri);else selected.remove(item.uri);if(filter==CleanerReviewModel.Filter.SELECTED)renderList();else updateSelection();});
        }
        updateSelection();
    }
    private static long saturatedAdd(long a,long b){return b>0&&a>Long.MAX_VALUE-b?Long.MAX_VALUE:a+Math.max(0,b);}
    private int markedMatches(){
        int count=0;for(Candidate item:matches)if(selected.contains(item.uri))count++;return count;
    }
    private void updateSelection(){
        long bytes=0;for(Candidate item:items)if(selected.contains(item.uri))bytes=saturatedAdd(bytes,item.bytes);
        int count=markedMatches(),hidden=selected.size()-count;
        clear.setEnabled(!selected.isEmpty());
        remove.setEnabled(!working&&CleanerReviewModel.ready(selected.size(),count));
        selection.setText(selected.size()+" marcado(s) no total · "+android.text.format.Formatter.formatFileSize(this,bytes)
            +(hidden>0?"\n"+hidden+" fora do filtro. Apague a busca e toque em Marcados para revisar.":""));
    }
    private void confirm(){
        if(working||!CleanerReviewModel.ready(selected.size(),markedMatches()))return;
        ArrayList<Candidate> batch=new ArrayList<>();for(Candidate i:items)if(selected.contains(i.uri))batch.add(i);
        if(batch.isEmpty())return;
        StringBuilder names=new StringBuilder();
        for(Candidate item:batch)names.append("• ").append(item.name).append(" · ").append(android.text.format.Formatter.formatFileSize(this,item.bytes)).append('\n');
        GuardianSafetyDialog.confirm(this,GuardianSafety.Operation.DELETE_FILES,batch.size()+" arquivo(s):\n"+names,()->{
            if(working||destroyed)return;
            busy(true);list.removeAllViews();finishReview.setVisibility(android.view.View.GONE);
            phase.setText("Excluindo selecionados");amount.setText(android.text.format.Formatter.formatFileSize(this,0));categories.setText("Tamanho dos arquivos com exclusão confirmada");scanSpinner.setVisibility(android.view.View.GONE);
            progress.setIndeterminate(false);progress.setProgress(0);progress.setVisibility(android.view.View.VISIBLE);
            status.setText("0 de "+batch.size()+" processados");worker.execute(()->delete(batch));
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
                if(unchanged(item)&&DocumentsContract.deleteDocument(getContentResolver(),item.uri)){ok++;removed=saturatedAdd(removed,item.bytes);}else failed++;
            }catch(Exception e){failed++;}
            final int done=ok+failed;final long bytes=removed;
            runOnUiThread(()->{if(!destroyed){
                progress.setProgress((int)(100L*done/batch.size()));
                status.setText(done+" de "+batch.size()+" processados");
                amount.setText(android.text.format.Formatter.formatFileSize(this,bytes));
                categories.setText("Tamanho dos arquivos com exclusão confirmada");
            }});
        }
        final int errors=failed;final long totalRemoved=removed;
        String report=ok+" exclusão(ões) confirmada(s) pelo fornecedor · "+failed+" não excluído(s). Examine a pasta novamente.";
        runOnUiThread(()->{if(destroyed)return;items.clear();matches.clear();selected.clear();
            phase.setText(errors==0?"Limpeza concluída":"Limpeza com pendências");
            amount.setText(android.text.format.Formatter.formatFileSize(this,totalRemoved));categories.setText("Tamanho informado dos arquivos excluídos (não espaço livre medido)");
            status.setText(report);busy(false);finishReview.setVisibility(android.view.View.VISIBLE);
        });
    }
    @Override protected void onDestroy(){destroyed=true;worker.shutdownNow();super.onDestroy();}
}
