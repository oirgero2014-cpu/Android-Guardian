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
    private final ArrayList<Finding> results=new ArrayList<>();
    private Future<?> job;
    private final ExecutorService executor=Executors.newSingleThreadExecutor();
    private int token;
    private String lastQuery="";
    private boolean grantedOnly;
    private static final class Finding {
        final String label,pkg,description,searchText;
        final int granted;
        Finding(String name,String pkg,PermissionReviewModel model){
            granted=model.granted;
            label=name+" · "+granted+" concedida(s)";this.pkg=pkg;
            searchText=name+" "+String.join(" ",model.lines);
            description=pkg+"\n\n"+String.join("\n\n",model.lines)+"\n\nUma permissão concedida não comprova uso. Acessos especiais exigem revisão no Android.";
        }
    }
    GuardianReview(Activity a,LinearLayout parent,int fg,int sub,int accent,int blue){
        host=a;
        LinearLayout hero=new LinearLayout(a);hero.setGravity(Gravity.CENTER_VERTICAL);
        boolean stacked=a.getResources().getConfiguration().screenWidthDp<350||a.getResources().getConfiguration().fontScale>1.2f;
        hero.setOrientation(stacked?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);
        parent.addView(hero,new LinearLayout.LayoutParams(-1,-2));
        dial=new Dial(a,accent,blue,fg);
        hero.addView(dial,new LinearLayout.LayoutParams(dp(132),dp(132)));
        LinearLayout words=new LinearLayout(a);words.setOrientation(LinearLayout.VERTICAL);words.setPadding(dp(8),0,0,0);
        hero.addView(words,stacked?new LinearLayout.LayoutParams(-1,-2):new LinearLayout.LayoutParams(0,-2,1));
        TextView title=new TextView(a);title.setText("Revisão de permissões");title.setTextColor(fg);title.setTextSize(18);title.setTypeface(Typeface.DEFAULT_BOLD);words.addView(title);
        status=new TextView(a);status.setTextColor(sub);status.setTextSize(14);status.setPadding(0,dp(6),0,dp(8));words.addView(status);
        status.setText("Consulta local dos apps instalados neste perfil. Não é um antivírus.");
        start=new Button(a);start.setText("Verificar aplicativos");start.setAllCaps(false);GuardianStyle.primary(start,false);
        start.setMinHeight(dp(48));parent.addView(start,new LinearLayout.LayoutParams(-1,-2));
        start.setOnClickListener(v->{if(job==null)begin();else cancel();});
        details=new Button(a,null,android.R.attr.borderlessButtonStyle);details.setAllCaps(false);details.setTextColor(accent);
        details.setVisibility(View.GONE);details.setOnClickListener(v->report());parent.addView(details,new LinearLayout.LayoutParams(-1,-2));
    }
    private int dp(int n){return Math.round(n*host.getResources().getDisplayMetrics().density);}
    private void begin(){
        int session=++token;
        results.clear();details.setVisibility(View.GONE);start.setText("Interromper");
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
                        if(!entries.lines.isEmpty())matches.add(new Finding(app.loadLabel(pm).toString(),app.packageName,entries));
                    }catch(PackageManager.NameNotFoundException|RuntimeException e){errors++;}
                    final int count=i+1;
                    if(count%8==0||count==apps.size())post(session,()->{
                        dial.set((int)(100L*count/apps.size()));
                        status.setText(count+" de "+apps.size()+" processados\n"+app.packageName);
                    });
                }
                matches.sort((a,b)->a.label.compareToIgnoreCase(b.label));
                final int skipped=errors;
                post(session,()->{
                    job=null;start.setText("Verificar novamente");results.addAll(matches);
                    dial.set(apps.isEmpty()?-1:100);
                    status.setText(apps.isEmpty()?"Nenhum app visível.":(apps.size()-skipped)+" analisados · "+skipped+" indisponíveis.\n"+results.size()+" com permissões sensíveis declaradas. Isso não indica vírus.");
                    if(!apps.isEmpty())status.append("\nConsulta às "+android.text.format.DateFormat.getTimeFormat(host).format(new java.util.Date())+". Repita após alterações.");
                    if(!results.isEmpty()){details.setText("Revisar aplicativos ("+results.size()+")");details.setVisibility(View.VISIBLE);}
                });
            }catch(RuntimeException ex){post(session,()->{cancel();status.setText("Consulta indisponível. Tente novamente.");});}
        });
    }
    private void post(int session,Runnable update){
        host.runOnUiThread(()->{if(token==session&&!host.isDestroyed()&&!host.isFinishing())update.run();});
    }
    private void cancel(){
        token++;if(job!=null)job.cancel(true);job=null;
        dial.set(-1);start.setText("Verificar novamente");status.setText("Consulta interrompida. Nenhuma permissão alterada.");
    }
    void close(){cancel();executor.shutdownNow();}
    private void report(){
        LinearLayout box=new LinearLayout(host);box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18),dp(6),dp(18),0);
        EditText search=new EditText(host);search.setHint("App, pacote ou permissão");search.setSingleLine();search.setText(lastQuery);box.addView(search);
        CheckBox only=new CheckBox(host);only.setText("Apps com permissões concedidas na análise");only.setChecked(grantedOnly);box.addView(only);
        TextView count=new TextView(host);count.setPadding(0,dp(5),0,dp(5));box.addView(count);
        ListView list=new ListView(host);box.addView(list,new LinearLayout.LayoutParams(-1,dp(300)));
        ArrayList<Finding> visible=new ArrayList<>();
        ArrayAdapter<String> labels=new ArrayAdapter<>(host,android.R.layout.simple_list_item_1,new ArrayList<String>());
        list.setAdapter(labels);
        Runnable filter=()->{
            lastQuery=search.getText().toString();grantedOnly=only.isChecked();
            visible.clear();labels.setNotifyOnChange(false);labels.clear();
            for(Finding f:results){
                if(grantedOnly&&f.granted==0)continue;
                if(!QuickAccessModel.matches(f.searchText,f.pkg,lastQuery))continue;
                visible.add(f);labels.add(f.label+"\n"+f.pkg);
            }
            labels.notifyDataSetChanged();count.setText(visible.isEmpty()?"Nenhum resultado":visible.size()+" de "+results.size()+" aplicativos");
        };
        search.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){filter.run();}
            public void afterTextChanged(android.text.Editable s){}
        });
        only.setOnCheckedChangeListener((v,c)->filter.run());filter.run();
        AlertDialog dialog=new AlertDialog.Builder(host).setTitle("Permissões analisadas").setView(box).setNegativeButton("Fechar",null).create();
        list.setOnItemClickListener((parent,v,i,id)->{
            Finding item=visible.get(i);
            new AlertDialog.Builder(host).setTitle(item.label).setMessage(item.description)
                .setNegativeButton("Voltar",null).setPositiveButton("Ver no Android",(x,n)->{
                    try{host.startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.fromParts("package",item.pkg,null)));}
                    catch(RuntimeException e){Toast.makeText(host,"Configurações indisponíveis.",Toast.LENGTH_SHORT).show();}
                }).show();
        });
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
