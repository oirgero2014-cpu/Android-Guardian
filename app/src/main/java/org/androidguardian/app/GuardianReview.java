package org.androidguardian.app;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.net.Uri;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

/** Foreground, user-initiated inspection of permission declarations and grant flags. No package data leaves the device. */
final class GuardianReview {
    private final Activity host;
    private final TextView status;
    private final Button start,details;
    private final Dial dial;
    private final ImageView currentIcon;
    private final AppInventory.IconLoader icons;
    private final int accentColor,foreground,muted;
    private ReviewPhase phase=ReviewPhase.READY;
    private AlertDialog reportDialog;
    private final ArrayList<Finding> results=new ArrayList<>();
    private Future<?> job;
    private final ExecutorService executor=Executors.newSingleThreadExecutor();
    private int token;
    private String lastQuery="";
    private PermissionReviewModel.Filter reportFilter=PermissionReviewModel.Filter.ALL;
    private static final class Finding {
        final String label,pkg,description,searchText,name;
        final int granted,declared,unknown,denied;
        final boolean system;
        Finding(String name,String pkg,PermissionReviewModel model,boolean system){
            this.name=name;granted=model.granted;declared=model.declaredOnly;unknown=model.unknown;denied=model.denied;this.system=system;
            label=name+" · "+granted+" concedida(s)";this.pkg=pkg;
            searchText=name+" "+String.join(" ",model.lines);
            description=pkg+"\n"+(system?"Sistema":"Instalado pelo usuário")+"\n\n"+granted+" concedidas · "+denied+" não concedidas · "+declared+" declarações a verificar · "+unknown+" desconhecidas\n\n"+String.join("\n\n",model.lines)+"\n\nO Android informa o estado da permissão na consulta, não seu uso atual. Acessos especiais e permissões de mídia selecionada exigem revisão nas configurações. Esse relatório não é um veredito de segurança.";
        }
    }
    GuardianReview(Activity a,LinearLayout parent,int fg,int sub,int accent,int blue){
        host=a;accentColor=accent;foreground=fg;muted=sub;
        icons=new AppInventory.IconLoader(host,44);
        LinearLayout hero=new LinearLayout(a);hero.setGravity(Gravity.CENTER_VERTICAL);
        boolean stacked=a.getResources().getConfiguration().screenWidthDp<350||a.getResources().getConfiguration().fontScale>1.2f;
        hero.setOrientation(stacked?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);
        parent.addView(hero,new LinearLayout.LayoutParams(-1,-2));
        dial=new Dial(a,accent,blue,fg);
        hero.addView(dial,new LinearLayout.LayoutParams(dp(132),dp(132)));
        LinearLayout words=new LinearLayout(a);words.setOrientation(LinearLayout.VERTICAL);words.setPadding(dp(8),0,0,0);
        hero.addView(words,stacked?new LinearLayout.LayoutParams(-1,-2):new LinearLayout.LayoutParams(0,-2,1));
        TextView title=new TextView(a);title.setText("Revisão de permissões");title.setTextColor(fg);title.setTextSize(18);title.setTypeface(Typeface.DEFAULT_BOLD);words.addView(title);
        currentIcon=new ImageView(a);currentIcon.setVisibility(View.GONE);
        currentIcon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        words.addView(currentIcon,new LinearLayout.LayoutParams(dp(36),dp(36)));
        status=new TextView(a);status.setTextColor(sub);status.setTextSize(14);status.setPadding(0,dp(6),0,dp(8));words.addView(status);
        status.setText("Consulta local dos apps instalados neste perfil. Não é um antivírus.");
        start=new Button(a);start.setText(phase.title);start.setAllCaps(false);GuardianStyle.primary(start,false);
        start.setMinHeight(dp(48));parent.addView(start,new LinearLayout.LayoutParams(-1,-2));
        start.setOnClickListener(v->{
            if(phase==ReviewPhase.RUNNING){cancel();return;}
            if(phase==ReviewPhase.COMPLETE){transition(ReviewPhase.REPEAT);report();return;}
            begin();
        });
        details=new Button(a,null,android.R.attr.borderlessButtonStyle);details.setAllCaps(false);details.setTextColor(accent);
        details.setVisibility(View.GONE);details.setOnClickListener(v->report());parent.addView(details,new LinearLayout.LayoutParams(-1,-2));
        transition(ReviewPhase.READY);
    }
    private int dp(int n){return Math.round(n*host.getResources().getDisplayMetrics().density);}
    private void transition(ReviewPhase next){
        phase=next;start.setText(next.title);
        boolean running=next==ReviewPhase.RUNNING;
        GuardianStyle.primary(start,running);
        GuardianGlyph.Kind symbol=running?GuardianGlyph.Kind.STOP:next==ReviewPhase.COMPLETE?GuardianGlyph.Kind.CHECK:next==ReviewPhase.REPEAT?GuardianGlyph.Kind.REFRESH:GuardianGlyph.Kind.SHIELD;
        GuardianGlyph icon=new GuardianGlyph(symbol,start.getCurrentTextColor());icon.setBounds(0,0,dp(22),dp(22));
        start.setCompoundDrawablesRelative(icon,null,null,null);start.setCompoundDrawablePadding(dp(6));
        start.setPadding(dp(16),dp(10),dp(16),dp(10));
        if(!running)currentIcon.setVisibility(View.GONE);
        if(android.animation.ValueAnimator.areAnimatorsEnabled()&&start.isAttachedToWindow()){
            start.animate().cancel();start.setScaleX(.96f);start.setScaleY(.96f);
            start.animate().scaleX(1).scaleY(1).setDuration(180).start();
        }
    }
    private void begin(){
        int session=++token;
        results.clear();details.setVisibility(View.GONE);transition(ReviewPhase.RUNNING);
        dial.set(0);status.setText("Consultando aplicativos visíveis…");
        job=executor.submit(()->{
            try{
                PackageManager pm=host.getPackageManager();
                List<ApplicationInfo> apps=pm.getInstalledApplications(0);
                ArrayList<Finding> matches=new ArrayList<>();int errors=0;
                for(int i=0;i<apps.size();i++){
                    if(Thread.currentThread().isInterrupted())return;
                    ApplicationInfo app=apps.get(i);
                    try{
                        PackageInfo info=pm.getPackageInfo(app.packageName,PackageManager.GET_PERMISSIONS);
                        PermissionReviewModel entries=new PermissionReviewModel(info.requestedPermissions,info.requestedPermissionsFlags,PackageInfo.REQUESTED_PERMISSION_GRANTED);
                        if(!entries.lines.isEmpty()){
                            String title=app.packageName;
                            try{title=app.loadLabel(pm).toString();}catch(RuntimeException ignored){}
                            matches.add(new Finding(title,app.packageName,entries,(app.flags&(ApplicationInfo.FLAG_SYSTEM|ApplicationInfo.FLAG_UPDATED_SYSTEM_APP))!=0));
                        }
                    }catch(PackageManager.NameNotFoundException|RuntimeException e){errors++;}
                    final int count=i+1;
                    if(count==1||count%8==0||count==apps.size()){
                        String title=app.packageName;
                        try{title=app.loadLabel(pm).toString();}catch(RuntimeException ignored){}
                        final String display=title;
                        post(session,()->{
                        icons.bind(currentIcon,app.packageName);currentIcon.setVisibility(View.VISIBLE);
                        dial.set((int)(100L*count/apps.size()));
                        status.setText(count+" de "+apps.size()+" processados\n"+display);
                    });}
                }
                matches.sort((a,b)->a.label.compareToIgnoreCase(b.label));
                final int skipped=errors;
                post(session,()->{
                    job=null;results.addAll(matches);transition(ReviewPhase.finished(apps.size(),skipped));
                    dial.set(apps.isEmpty()?-1:100);
                    status.setText(apps.isEmpty()?"Nenhum app visível.":(apps.size()-skipped)+" analisados · "+skipped+" indisponíveis.\n"+results.size()+" com permissões sensíveis declaradas. Isso não indica vírus.");
                    if(!apps.isEmpty())status.append("\nConsulta às "+android.text.format.DateFormat.getTimeFormat(host).format(new java.util.Date())+". Repita após alterações.");
                    if(phase==ReviewPhase.COMPLETE){
                        int grantedApps=0,declaredApps=0,unknownApps=0;
                        for(Finding f:results){if(f.granted>0)grantedApps++;if(f.declared>0)declaredApps++;if(f.unknown>0)unknownApps++;}
                        status.append("\n"+grantedApps+" apps com concessões; "+declaredApps+" com declarações a verificar; "+unknownApps+" com estado indisponível.");
                        details.setText("Abrir relatório ("+results.size()+")");details.setVisibility(View.VISIBLE);
                    }
                });
            }catch(RuntimeException ex){post(session,()->{cancel();status.setText("Consulta indisponível. Tente novamente.");});}
        });
    }
    private void post(int session,Runnable update){
        host.runOnUiThread(()->{if(token==session&&!host.isDestroyed()&&!host.isFinishing())update.run();});
    }
    private void cancel(){
        token++;if(job!=null)job.cancel(true);job=null;
        dial.set(-1);transition(ReviewPhase.REPEAT);status.setText("Consulta interrompida. Nenhuma permissão alterada.");
    }
    void close(){
        token++;if(job!=null)job.cancel(true);
        if(reportDialog!=null)reportDialog.dismiss();
        icons.close();executor.shutdownNow();
    }
    private final class ReportRow extends LinearLayout {
        final ImageView logo;
        final TextView title,identifier,grants;
        ReportRow(){
            super(host);setGravity(Gravity.CENTER_VERTICAL);setPadding(dp(4),dp(10),dp(4),dp(10));
            logo=new ImageView(host);logo.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            addView(logo,new LayoutParams(dp(42),dp(42)));
            LinearLayout labels=new LinearLayout(host);labels.setOrientation(VERTICAL);labels.setPadding(dp(12),0,0,0);
            addView(labels,new LayoutParams(0,-2,1));
            title=new TextView(host);title.setTypeface(Typeface.DEFAULT_BOLD);title.setTextColor(foreground);title.setTextSize(16);labels.addView(title);
            identifier=new TextView(host);identifier.setTextColor(muted);identifier.setTextSize(12);identifier.setSingleLine(true);
            identifier.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);labels.addView(identifier);
            grants=new TextView(host);grants.setTextSize(13);labels.addView(grants);
        }
        void bind(Finding f){
            icons.bind(logo,f.pkg);title.setText(f.name);identifier.setText(f.pkg);
            grants.setText((f.system?"Sistema":"Instalado")+" · "+f.granted+" concedida(s)\n"+f.declared+" a verificar · "+f.unknown+" indisponível(is)");
            grants.setTextColor(f.granted>0?accentColor:muted);
        }
    }
    private void report(){
        if(reportDialog!=null&&reportDialog.isShowing())return;
        details.setVisibility(View.VISIBLE);
        if(results.isEmpty()){
            new AlertDialog.Builder(host).setTitle("Resumo da verificação").setMessage(status.getText()+"\nNenhuma das permissões pesquisadas foi encontrada nos apps analisados. Isso não é um veredito de segurança.").setPositiveButton("Fechar",null).show();return;
        }
        LinearLayout box=new LinearLayout(host);box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18),dp(6),dp(18),0);
        EditText search=new EditText(host);search.setHint("App, pacote ou permissão");search.setSingleLine();search.setText(lastQuery);box.addView(search);
        Spinner filterMode=new Spinner(host);filterMode.setContentDescription("Filtrar relatório");
        PermissionReviewModel.Filter[] modes=PermissionReviewModel.Filter.values();
        String[] modesText=new String[modes.length];for(int i=0;i<modes.length;i++)modesText[i]=modes[i].label;
        ArrayAdapter<String> filters=new ArrayAdapter<>(host,android.R.layout.simple_spinner_item,modesText);
        filters.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        filterMode.setAdapter(filters);filterMode.setSelection(reportFilter.ordinal());box.addView(filterMode,new LinearLayout.LayoutParams(-1,dp(46)));
        TextView count=new TextView(host);count.setPadding(0,dp(5),0,dp(5));box.addView(count);
        ListView list=new ListView(host);box.addView(list,new LinearLayout.LayoutParams(-1,dp(300)));
        ArrayList<Finding> visible=new ArrayList<>();
        BaseAdapter labels=new BaseAdapter(){
            public int getCount(){return visible.size();}
            public Finding getItem(int i){return visible.get(i);}
            public long getItemId(int i){return i;}
            public View getView(int i,View recycled,ViewGroup parent){
                ReportRow row=recycled instanceof ReportRow?(ReportRow)recycled:new ReportRow();
                row.bind(getItem(i));return row;
            }
        };
        list.setAdapter(labels);
        Runnable filter=()->{
            lastQuery=search.getText().toString();int index=filterMode.getSelectedItemPosition();reportFilter=index>=0&&index<modes.length?modes[index]:PermissionReviewModel.Filter.ALL;
            visible.clear();
            for(Finding f:results){
                if(!PermissionReviewModel.matches(reportFilter,f.system,f.granted,f.declared,f.unknown))continue;
                if(!QuickAccessModel.matches(f.searchText,f.pkg,lastQuery))continue;
                visible.add(f);
            }
            labels.notifyDataSetChanged();count.setText(visible.isEmpty()?"Nenhum resultado":visible.size()+" de "+results.size()+" aplicativos");
        };
        search.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){filter.run();}
            public void afterTextChanged(android.text.Editable s){}
        });
        filterMode.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
            public void onItemSelected(AdapterView<?> p,View v,int i,long id){filter.run();}
            public void onNothingSelected(AdapterView<?> p){}
        });
        filter.run();
        AlertDialog dialog=new AlertDialog.Builder(host).setTitle("Permissões analisadas").setView(box).setNegativeButton("Fechar",null).create();
        list.setOnItemClickListener((parent,v,i,id)->{
            Finding item=visible.get(i);
            new AlertDialog.Builder(host).setTitle(item.label).setMessage(item.description)
                .setNegativeButton("Voltar",null).setPositiveButton("Ver no Android",(x,n)->{
                    try{host.startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.fromParts("package",item.pkg,null)));}
                    catch(RuntimeException e){Toast.makeText(host,"Configurações indisponíveis.",Toast.LENGTH_SHORT).show();}
                }).show();
        });
        reportDialog=dialog;
        dialog.setOnDismissListener(d->reportDialog=null);
        dialog.show();
    }
    private static final class Dial extends View{
        private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int accent,blue,fg;
        private final GuardianGlyph shield;
        private int percent=-1;
        Dial(Activity a,int accent,int blue,int fg){
            super(a);this.accent=accent;this.blue=blue;this.fg=fg;
            shield=new GuardianGlyph(GuardianGlyph.Kind.SHIELD,accent);shield.setBounds(43,24,77,58);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }
        void set(int value){percent=value;invalidate();}
        @Override protected void onDraw(Canvas c){
            float s=Math.min(getWidth(),getHeight())/120f;c.save();c.scale(s,s);
            paint.setStyle(Paint.Style.STROKE);paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setColor(blue);paint.setAlpha(70);paint.setStrokeWidth(5);c.drawCircle(60,60,50,paint);
            paint.setColor(accent);paint.setStrokeWidth(1.6f);
            for(int i=0;i<36;i++){c.drawLine(60,2,60,5,paint);c.rotate(10,60,60);}
            paint.setStrokeWidth(5);paint.setShader(new LinearGradient(10,10,110,110,accent,blue,Shader.TileMode.CLAMP));
            c.drawArc(10,10,110,110,-90,percent<0?85:percent*3.6f,false,paint);paint.setShader(null);
            shield.draw(c);paint.setStyle(Paint.Style.FILL);paint.setColor(fg);paint.setTextAlign(Paint.Align.CENTER);
            paint.setTextSize(percent<0?12:21);paint.setTypeface(Typeface.DEFAULT_BOLD);c.drawText(percent<0?"GUARDIAN":percent+"%",60,80,paint);c.restore();
        }
    }
}
