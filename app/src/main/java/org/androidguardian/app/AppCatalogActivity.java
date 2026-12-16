package org.androidguardian.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.*;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Full-screen Guardian catalog; each accessibility operation stays in Android's consent UI. */
public final class AppCatalogActivity extends Activity {
    static final String EXTRA_QUERY="guardian_app_query";
    static final String EXTRA_ACCESSIBILITY="guardian_accessibility_catalog";
    private int GREEN=0xff62f3a3, SUB=0xffb8ccc2, DARK=0xff08130f, BORDER=0xff355d49, FG=Color.WHITE, CARD=0xff142a22, ACTIVE=0xff234736;
    private boolean violet,light;
    private GuardianAppOperation op;
    private Set<String> allowed=Collections.emptySet();
    private boolean selecting(){return op!=null;}
    private void openOperation(GuardianAppOperation mode){
        startActivity(new Intent(this,AppCatalogActivity.class).putExtra("operation",mode.name()));
    }
    private void quickPanel(LinearLayout root){
        LinearLayout box=vertical();box.setPadding(dp(10),dp(8),dp(10),dp(10));box.setBackground(panel(CARD,BORDER,22));
        box.addView(text("Ações rápidas",16,FG,true));
        LinearLayout row=null;
        for(GuardianAppOperation mode:GuardianAppOperation.values()){
            if(mode.ordinal()%2==0){row=new LinearLayout(this);line(box,row,7);}
            Button key=control(mode.title);key.setTextSize(12);key.setMinWidth(0);key.setMinimumWidth(0);key.setMinHeight(dp(62));
            int color=(mode==GuardianAppOperation.DATA||mode==GuardianAppOperation.UNINSTALL)?(light?0xffa52132:0xffffa6a6):mode==GuardianAppOperation.STOP?(light?0xff805100:0xffffd788):GREEN;
            GuardianGlyph icon=new GuardianGlyph(mode.icon,color);icon.setBounds(0,0,dp(22),dp(22));
            key.setCompoundDrawables(null,icon,null,null);key.setCompoundDrawablePadding(dp(4));key.setPadding(dp(2),dp(6),dp(2),dp(6));
            key.setOnClickListener(v->openOperation(mode));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-1,1);if(row.getChildCount()>0)lp.setMarginStart(dp(5));row.addView(key,lp);
        }
        line(root,box,8);
    }
    private CacheBatchController cache;
    private Button review,cancelBatch;
    private TextView selectionInfo;
    private String operationStatus="";
    private void theme(){
        int appearance=getSharedPreferences("guardian_ui",MODE_PRIVATE).getInt("appearance",0);
        light=appearance==2;violet=appearance==3;
        if(GuardianPanel.index(appearance)==0){DARK=0xff00170f;CARD=0xff153b30;ACTIVE=0xff205744;BORDER=0xff479b80;GREEN=0xff6bffb2;}
        else if(GuardianPanel.index(appearance)==1){DARK=0xff031327;CARD=0xff18334c;ACTIVE=0xff244e70;BORDER=0xff4c90b9;GREEN=0xff72dcff;}
        else if(GuardianPanel.index(appearance)==2){DARK=0xff100921;CARD=0xff30234c;ACTIVE=0xff473165;BORDER=0xff8c6bb9;GREEN=0xffd4afff;}
        else if(violet){GREEN=0xffc5a4ff;SUB=0xffd1c6e7;DARK=0xff100c21;BORDER=0xff594779;CARD=0xff211735;ACTIVE=0xff392657;}
        else if(light){GREEN=0xff07683d;SUB=0xff40594b;DARK=0xffeaf4ef;BORDER=0xffa2c7b1;CARD=0xfff9fffb;ACTIVE=0xffd7f1e2;FG=0xff11261c;}
        else if(appearance==1){DARK=0xff080b0c;BORDER=0xff465556;CARD=0xff1d2425;ACTIVE=0xff303c3d;}
    }
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final AppInventoryModel model=new AppInventoryModel();
    private final List<AppCatalogData.App> visible=new ArrayList<>();
    private AppCatalogData data;
    private AppInventory.IconLoader icons;
    private boolean accessibility, destroyed, loading;
    private int generation, category;
    private EditText search;
    private TextView count;
    private CheckBox subset;
    private Button mark, clear;
    private final Button[] tabs=new Button[4];
    private ListView list;
    private BaseAdapter adapter;
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private GradientDrawable panel(int fill,int border,int radius){
        GradientDrawable d=new GradientDrawable();
        if(!light && radius>0){int highlight=android.graphics.Color.rgb(Math.min(255,Color.red(fill)+22),Math.min(255,Color.green(fill)+22),Math.min(255,Color.blue(fill)+22));d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{highlight,fill});}else d.setColor(fill);d.setCornerRadius(dp(radius));
        if(border!=0)d.setStroke(dp(1),border);return d;
    }
    private TextView text(String value,int size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(color);
        if(bold)t.setTypeface(null,Typeface.BOLD);return t;
    }
    private LinearLayout vertical(){LinearLayout v=new LinearLayout(this);v.setOrientation(LinearLayout.VERTICAL);return v;}
    private Button control(String label){
        Button b=new Button(this);b.setText(label);b.setAllCaps(false);b.setTextSize(14);b.setTextColor(FG);
        b.setMinHeight(dp(44));b.setMinimumHeight(dp(44));b.setPadding(dp(8),dp(6),dp(8),dp(6));
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x3362f3a3),panel(CARD,BORDER,14),null));return b;
    }
    private void line(LinearLayout parent,View child,int top){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(top);parent.addView(child,p);
    }
    @Override public void onCreate(Bundle saved){
        theme();
        if(light)setTheme(android.R.style.Theme_Material_Light_NoActionBar);
        super.onCreate(saved);
        // No cache controller is created in Lite.
        accessibility=true; // Lite: authorization catalog only.
        if(!accessibility)op=GuardianAppOperation.from(getIntent().getStringExtra("operation"));
        if(saved!=null){
            category=Math.max(0,Math.min(accessibility?2:3,saved.getInt("category",0)));
            setCategory(category);
            ArrayList<String> selected=saved.getStringArrayList("selection");
            if(selected!=null)model.markAll(selected);
        }
        icons=new AppInventory.IconLoader(this,48);
        LinearLayout root=vertical();root.setBackground(violet?GuardianStyle.violetBackdrop():panel(DARK,0,0));
        root.setOnApplyWindowInsetsListener((v,i)->{
            android.graphics.Insets b=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            android.graphics.Insets ime=i.getInsets(WindowInsets.Type.ime());
            v.setPadding(b.left+dp(16),b.top+dp(10),b.right+dp(16),Math.max(b.bottom,ime.bottom)+dp(8));return i;
        });
        LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);
        Button back=control("‹");back.setContentDescription("Voltar");back.setTextSize(24);
        back.setOnClickListener(v->finish());top.addView(back,new LinearLayout.LayoutParams(dp(44),dp(48)));
        LinearLayout heading=vertical();heading.setPadding(dp(12),0,0,0);
        heading.addView(text(accessibility?"Autorizações":selecting()?op.title:"Guardian Manager",23,FG,true));
        heading.addView(text(accessibility?"Serviços de acessibilidade":selecting()?"Somente apps elegíveis do perfil principal":"Aplicativos deste perfil",14,GREEN,false));
        top.addView(heading,new LinearLayout.LayoutParams(0,-2,1));line(root,top,0);
        search=new EditText(this);search.setSingleLine();search.setHint("Buscar aplicativo ou pacote");
        search.setTextColor(FG);search.setHintTextColor(SUB);search.setTextSize(15);
        search.setBackground(panel(CARD,BORDER,14));search.setPadding(dp(14),dp(8),dp(14),dp(8));
        search.setMinHeight(dp(46));line(root,search,12);
        LinearLayout categories=new LinearLayout(this);
        String[] names={"Todos","Instalados","Sistema","Desativados"};
        for(int n=0;n<(accessibility?3:4);n++){
            final int choice=n;Button b=control(names[n]);tabs[n]=b;b.setTextSize(12);b.setMinWidth(0);b.setMinimumWidth(0);b.setPadding(0,dp(4),0,dp(4));
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);if(n>0)p.setMarginStart(dp(6));
            categories.addView(b,p);b.setOnClickListener(v->{setCategory(choice);refresh();});
        }
        if(!selecting())line(root,categories,10);
        if(!accessibility&&!selecting())quickPanel(root);
        if(selecting()){
            LinearLayout actions=new LinearLayout(this);
            mark=control("Selecionar visíveis");clear=control("Desmarcar todos");
            LinearLayout.LayoutParams p1=new LinearLayout.LayoutParams(0,-2,1);
            LinearLayout.LayoutParams p2=new LinearLayout.LayoutParams(0,-2,1);p2.setMarginStart(dp(6));
            actions.addView(mark,p1);actions.addView(clear,p2);line(root,actions,8);
            mark.setOnClickListener(v->{List<String> pkgs=visiblePackages();if(model.allMarked(pkgs))model.unmarkAll(pkgs);else model.markAll(pkgs);refresh();});
            clear.setOnClickListener(v->{model.clear();refresh();});
        }
        subset=new CheckBox(this);subset.setText(accessibility?"Somente aplicativos com serviço":"Somente marcados");subset.setTextColor(FG);subset.setTextSize(14);
        subset.setChecked(saved==null||saved.getBoolean("subset",true));
        if(accessibility||selecting())line(root,subset,4);
        if(!accessibility)model.setMarkedOnly(subset.isChecked());
        subset.setOnCheckedChangeListener((v,checked)->{if(!accessibility)model.setMarkedOnly(checked);refresh();});
        count=text("Consultando aplicativos…",13,SUB,false);line(root,count,3);
        list=new ListView(this);list.setDivider(null);list.setItemsCanFocus(true);list.setClipToPadding(false);list.setPadding(0,dp(6),0,0);
        adapter=new BaseAdapter(){
            @Override public int getCount(){return visible.size();}
            @Override public Object getItem(int position){return visible.get(position);}
            @Override public long getItemId(int position){return position;}
            @Override public View getView(int position,View old,ViewGroup parent){
                CardRow row=old instanceof CardRow?(CardRow)old:new CardRow();
                row.bind(visible.get(position));return row;
            }
        };
        list.setAdapter(adapter);
        root.addView(list,new LinearLayout.LayoutParams(-1,0,1));
        if(selecting()){
            LinearLayout footer=vertical();footer.setPadding(dp(10),dp(8),dp(10),dp(8));footer.setBackground(panel(CARD,BORDER,20));
            selectionInfo=text("0 selecionados",14,FG,true);footer.addView(selectionInfo);
            review=control("Revisar · "+op.title);GuardianStyle.primary(review,false);line(footer,review,4);review.setOnClickListener(v->reviewSelection());
            cancelBatch=control("Interromper lote");cancelBatch.setVisibility(View.GONE);line(footer,cancelBatch,4);
            cancelBatch.setOnClickListener(v->{cache.cancel();operationStatus="Lote interrompido; o último resultado pode ser desconhecido. Confira os aplicativos.";refresh();});
            line(root,footer,5);
        }
        setContentView(root);root.requestApplyInsets();
        if(android.animation.ValueAnimator.areAnimatorsEnabled()){root.setTranslationY(dp(14));root.setAlpha(.6f);root.animate().alpha(1).translationY(0).setDuration(240).start();}
        android.view.WindowInsetsController bars=getWindow().getInsetsController();if(bars!=null){
            int flags=WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS|WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
            bars.setSystemBarsAppearance(light?flags:0,flags);
        }
        root.setFocusableInTouchMode(true);root.requestFocus();
        if(saved!=null)search.setText(saved.getString("query",""));
        else if(getIntent().hasExtra(EXTRA_QUERY))search.setText(getIntent().getStringExtra(EXTRA_QUERY));
        search.addTextChangedListener(new TextWatcher(){
            @Override public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            @Override public void onTextChanged(CharSequence s,int start,int before,int count){refresh();}
            @Override public void afterTextChanged(Editable s){}
        });
        refresh();
    }
    @Override protected void onResume(){
        super.onResume();load();
    }
    @Override protected void onSaveInstanceState(Bundle out){
        super.onSaveInstanceState(out);out.putInt("category",category);out.putBoolean("subset",subset.isChecked());
        out.putString("query",search.getText().toString());out.putStringArrayList("selection",new ArrayList<>(model.markedPackages()));
    }
    @Override protected void onStop(){
        if(cache!=null&&cache.active()){
            cache.cancel();operationStatus="Lote interrompido ao sair da tela. Confira o último aplicativo.";refresh();
        }
        super.onStop();
    }
    @Override protected void onDestroy(){
        destroyed=true;generation++;if(cache!=null)cache.close();worker.shutdownNow();if(icons!=null)icons.close();super.onDestroy();
    }
    private void setCategory(int choice){
        category=choice;model.setCategory(choice==1?AppInventoryModel.Category.USER:choice==2?AppInventoryModel.Category.SYSTEM:AppInventoryModel.Category.ALL);
    }
    private void load(){
        final int request=++generation;loading=true;refresh();
        worker.execute(()->{
            AppCatalogData snapshot;
            try{snapshot=AppCatalogData.read(getApplicationContext(),accessibility);}
            catch(RuntimeException e){snapshot=new AppCatalogData(Collections.emptyList(),false,false);}
            final AppCatalogData value=snapshot;
            Set<String> safe=new HashSet<>();
            if(selecting()&&android.os.Process.myUserHandle().equals(android.os.UserHandle.getUserHandleForUid(0))){
                for(AppCatalogData.App item:value.apps){
                    if(destroyed||Thread.currentThread().isInterrupted())return;
                    if(op.canSelect(autoEligible(item.entry),item.entry.enabled))safe.add(item.entry.pkg);
                }
            }
            runOnUiThread(()->{
                if(destroyed || request!=generation)return;
                allowed=safe;data=value;loading=false;if(value.inventoryKnown){List<String> available=new ArrayList<>();for(AppCatalogData.App a:value.apps)available.add(a.entry.pkg);model.retain(selecting()?allowed:available);}refresh();
            });
        });
    }
    private void refresh(){
        if(adapter==null)return;
        String query=search.getText().toString();visible.clear();
        int users=0,systems=0,disabled=0,serviceApps=0,enabledApps=0;
        if(data!=null)for(AppCatalogData.App app:data.apps){
            if(selecting()&&!allowed.contains(app.entry.pkg))continue;
            if(!app.entry.enabled)disabled++;
            if(app.entry.system)systems++;else users++;
            if(app.hasServices())serviceApps++;
            if(app.hasEnabled())enabledApps++;
            if(accessibility && subset.isChecked() && !app.hasServices())continue;
            if(category==3&&app.entry.enabled)continue;
            if(model.matches(app.searchName(),app.entry.pkg,app.entry.system,query))visible.add(app);
        }
        int[] totals={users+systems,users,systems,disabled};String[] names={"Todos","Instalados","Sistema","Desativados"};
        for(int i=0;i<tabs.length;i++){
            if(tabs[i]==null)continue;
            tabs[i].setText(names[i]+(data==null?"":"\n"+totals[i]));
            tabs[i].setTextColor(i==category?GREEN:SUB);
            tabs[i].setBackground(new RippleDrawable(ColorStateList.valueOf(0x3362f3a3),panel(i==category?ACTIVE:CARD,i==category?GREEN:BORDER,14),null));
        }
        String status=data==null?"Consultando aplicativos…":visible.size()+" de "+(users+systems)+" aplicativos visíveis";
        if(data!=null && accessibility)status+=" · "+serviceApps+" com serviço, "+enabledApps+" autorizados\nInterruptor: autorização no Android. Marcação: vigilância do serviço.";
        if(data!=null && selecting())status+=" · "+model.markedCount()+" marcados";
        if(data!=null && !data.inventoryKnown)status+="\nInventário parcial ou indisponível.";
        if(data!=null && accessibility && !data.accessibilityKnown)status+="\nConsulta de serviços indisponível ou parcial.";
        if(loading && data!=null)status+="\nAtualizando…";
        if(data!=null && !loading && visible.isEmpty())status+="\nNenhum aplicativo corresponde ao filtro.";
        count.setText(status);
        if(mark!=null){
            boolean busy=cache.active();
            mark.setText(model.allMarked(visiblePackages())?"Desmarcar visíveis":"Selecionar visíveis");
            mark.setEnabled(!busy&&!loading&&!visible.isEmpty());clear.setEnabled(!busy&&model.markedCount()>0);
            int markedVisible=0;for(AppCatalogData.App a:visible)if(model.isMarked(a.entry.pkg))markedVisible++;
            selectionInfo.setText(model.markedCount()+" selecionados · "+(model.markedCount()-markedVisible)+" fora do filtro"+(operationStatus.isEmpty()?"":"\n"+operationStatus));
            review.setEnabled(!busy&&!loading&&model.markedCount()>0);cancelBatch.setVisibility(busy?View.VISIBLE:View.GONE);cancelBatch.setEnabled(busy);
        }
        adapter.notifyDataSetChanged();
    }
    private final class CardRow extends LinearLayout{
        final LinearLayout card,header,body;
        final ImageView image;final TextView name,meta,pkg;final CheckBox chosen;
        CardRow(){
            super(AppCatalogActivity.this);setOrientation(VERTICAL);setPadding(0,0,0,dp(9));
            card=vertical();card.setPadding(dp(13),dp(12),dp(13),dp(12));addView(card,new LayoutParams(-1,-2));
            header=new LinearLayout(AppCatalogActivity.this);header.setGravity(Gravity.CENTER_VERTICAL);
            image=new ImageView(AppCatalogActivity.this);image.setScaleType(ImageView.ScaleType.FIT_CENTER);
            image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            header.addView(image,new LayoutParams(dp(48),dp(48)));
            LinearLayout labels=vertical();labels.setPadding(dp(12),0,dp(6),0);
            name=text("",17,FG,true);meta=text("",13,GREEN,false);pkg=text("",12,SUB,false);
            labels.addView(name);labels.addView(meta);labels.addView(pkg);header.addView(labels,new LayoutParams(0,-2,1));
            chosen=new CheckBox(AppCatalogActivity.this);chosen.setButtonDrawable(R.drawable.guardian_selection_box);chosen.setButtonTintList(null);
            header.addView(chosen,new LayoutParams(dp(48),dp(48)));
            card.addView(header,new LayoutParams(-1,-2));body=vertical();card.addView(body,new LayoutParams(-1,-2));
        }
        void bind(AppCatalogData.App app){
            AppInventory.Entry e=app.entry;
            boolean active=accessibility?app.hasEnabled():model.isMarked(e.pkg);
            card.setBackground(panel(active?ACTIVE:CARD,active?GREEN:BORDER,18));
            name.setText(e.name);meta.setText(e.system?"Aplicativo do sistema":"Instalado pelo usuário");pkg.setText(e.pkg);
            icons.bind(image,e.pkg);
            body.removeAllViews();
            chosen.setOnCheckedChangeListener(null);
            chosen.setVisibility(selecting()?VISIBLE:GONE);
            if(!accessibility){
                chosen.setChecked(model.isMarked(e.pkg));chosen.setEnabled(!cache.active()&&!loading);chosen.setContentDescription("Marcar "+e.name+" ("+e.pkg+")");
                chosen.setOnCheckedChangeListener((v,c)->{model.mark(e.pkg,c);refresh();});
                meta.setText(!e.enabled?"Desativado":e.system?"Sistema":"Usuário");
                header.setOnClickListener(v->{if(cache.active()||loading)return;if(selecting())chosen.performClick();else openAppSettings(e.pkg);});
            }else{
                header.setOnClickListener(null);header.setClickable(false);
                if(app.services.isEmpty()){
                    TextView note=text(data!=null&&data.accessibilityKnown?"Sem serviço de acessibilidade identificado":"Serviço de acessibilidade não verificado",13,SUB,false);
                    line(body,note,8);
                }else for(AppCatalogData.Service service:app.services){
                    LinearLayout row=new LinearLayout(AppCatalogActivity.this);row.setGravity(Gravity.CENTER_VERTICAL);
                    LinearLayout details=vertical();
                    details.addView(text(service.label,14,FG,true));
                    String status=service.state==AccessibilityAuthorizationModel.State.ENABLED?"Autorizado"
                        :service.state==AccessibilityAuthorizationModel.State.DISABLED?"Desativado":"Autorização desconhecida";
                    details.addView(text(status,13,service.state==AccessibilityAuthorizationModel.State.ENABLED?GREEN:SUB,false));
                    row.addView(details,new LayoutParams(0,-2,1));
                    if(service.state==AccessibilityAuthorizationModel.State.UNKNOWN){
                        Button review=control("Revisar");review.setOnClickListener(v->confirmService(e,service));row.addView(review,new LayoutParams(-2,-2));
                    }else{
                        Switch toggle=new Switch(AppCatalogActivity.this);toggle.setChecked(service.state==AccessibilityAuthorizationModel.State.ENABLED);
                        toggle.setContentDescription("Autorização: "+e.name+" · "+service.label);
                        toggle.setMinHeight(dp(48));toggle.setOnClickListener(v->{
                            // Never show an unconfirmed change as successful.
                            toggle.setChecked(service.state==AccessibilityAuthorizationModel.State.ENABLED);
                            confirmService(e,service);
                        });row.addView(toggle,new LayoutParams(-2,dp(48)));
                    }
                    View divider=new View(AppCatalogActivity.this);divider.setBackgroundColor(BORDER);
                    LinearLayout.LayoutParams sep=new LinearLayout.LayoutParams(-1,dp(1));sep.topMargin=dp(8);body.addView(divider,sep);
                    line(body,row,3);
                    CheckBox watch=new CheckBox(AppCatalogActivity.this);
                    boolean watched=PermissionSelection.read(AppCatalogActivity.this).contains(service.component);
                    watch.setText("Vigiar este serviço");watch.setTextColor(FG);
                    watch.setButtonTintList(ColorStateList.valueOf(GREEN));
                    watch.setMinHeight(dp(48));watch.setChecked(watched);
                    watch.setEnabled(watched||service.state==AccessibilityAuthorizationModel.State.ENABLED);
                    watch.setOnCheckedChangeListener((v,checked)->{
                        if(PermissionSelection.set(AppCatalogActivity.this,service.component,checked)){
                            GuardianMonitorService.onPermissionSelectionChanged();
                        }else{
                            Toast.makeText(AppCatalogActivity.this,"Não foi possível salvar a seleção.",Toast.LENGTH_LONG).show();
                            refresh();
                        }
                    });
                    line(body,watch,0);
                }
            }
        }
    }
    private List<String> visiblePackages(){List<String> values=new ArrayList<>();for(AppCatalogData.App a:visible)values.add(a.entry.pkg);return values;}
    private boolean autoEligible(AppInventory.Entry e){
        if(!CacheBatchPolicy.eligible(e.pkg,e.system))return false;
        try{
            android.content.pm.ResolveInfo home=getPackageManager().resolveActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),android.content.pm.PackageManager.MATCH_DEFAULT_ONLY);
            if(home!=null&&home.activityInfo!=null&&e.pkg.equals(home.activityInfo.packageName))return false;
        }catch(RuntimeException ignored){return false;}
        // Conservatively exclude apps exposing sensitive services, including disabled ones.
        try{
            android.content.pm.PackageInfo pi=getPackageManager().getPackageInfo(e.pkg,android.content.pm.PackageManager.GET_SERVICES|android.content.pm.PackageManager.GET_RECEIVERS);
            if(pi.services!=null)for(android.content.pm.ServiceInfo svc:pi.services)if(Arrays.asList("android.permission.BIND_ACCESSIBILITY_SERVICE","android.permission.BIND_NOTIFICATION_LISTENER_SERVICE","android.permission.BIND_INPUT_METHOD","android.permission.BIND_VPN_SERVICE").contains(svc.permission))return false;
            if(pi.receivers!=null)for(android.content.pm.ActivityInfo receiver:pi.receivers)if("android.permission.BIND_DEVICE_ADMIN".equals(receiver.permission))return false;
            android.telecom.TelecomManager tel=getSystemService(android.telecom.TelecomManager.class);
            if(tel!=null&&e.pkg.equals(tel.getDefaultDialerPackage()))return false;
            if(e.pkg.equals(android.provider.Telephony.Sms.getDefaultSmsPackage(this)))return false;
            return true;
        }catch(RuntimeException|android.content.pm.PackageManager.NameNotFoundException error){return false;}
    }
    private void reviewSelection(){
        if(data==null||loading||cache.active())return;
        final List<AppInventory.Entry> targets=new ArrayList<>();
        final List<String> auto=new ArrayList<>(), autoNames=new ArrayList<>();
        for(AppCatalogData.App a:data.apps)if(model.isMarked(a.entry.pkg)&&allowed.contains(a.entry.pkg)){
            targets.add(a.entry);if(op.allowsBatch()){auto.add(a.entry.pkg);autoNames.add(a.entry.name+" ("+a.entry.pkg+")");}
        }
        if(targets.isEmpty())return;
        String[] labels=new String[targets.size()];
        for(int i=0;i<targets.size();i++){AppInventory.Entry e=targets.get(i);labels[i]=e.name+" · "+(op.allowsBatch()?"Revisão individual":"Confirmar no Android")+"\n"+e.pkg;}
        AlertDialog.Builder dialog=new AlertDialog.Builder(this).setTitle(op.title+" · "+targets.size()+" marcados")
            .setItems(labels,(d,n)->{AppInventory.Entry item=targets.get(n);GuardianSafetyDialog.confirm(this,op.safety,item.name+" ("+item.pkg+")",()->{if(allowed.contains(item.pkg)&&autoEligible(item)){operationStatus="Confira no Android: "+item.name;if(op==GuardianAppOperation.UNINSTALL){refresh();openUninstall(item);}
                else{model.mark(item.pkg,false);refresh();openAppSettings(item.pkg);}}});})
            .setNegativeButton("Voltar",null);
        if(!auto.isEmpty())dialog.setPositiveButton(op.title+" via Shizuku ("+auto.size()+")",(d,n)->{
            if(GuardianCopy.Lang.from(getSharedPreferences("guardian_ui",MODE_PRIVATE).getString("language",null))!=GuardianCopy.Lang.PT&&GuardianCopy.Lang.from(getSharedPreferences("guardian_ui",MODE_PRIVATE).getString("language",null))!=GuardianCopy.Lang.PTPT){
                Toast.makeText(this,"Batch actions require Portuguese safety guidance in this version.",Toast.LENGTH_LONG).show();return;
            }
            ShizukuUsage.State state=ShizukuUsage.state(this);
            if(state==ShizukuUsage.State.NEEDS_PERMISSION){
                new AlertDialog.Builder(this).setTitle("Autorizar Shizuku?").setMessage("Após autorizar, abra novamente a revisão e confirme. Nenhuma ação será executada agora.").setNegativeButton("Cancelar",null).setPositiveButton("Autorizar",(x,y)->{try{rikka.shizuku.Shizuku.requestPermission(49);}catch(RuntimeException e){Toast.makeText(this,"Autorização indisponível.",Toast.LENGTH_SHORT).show();}}).show();return;
            }
            if(state!=ShizukuUsage.State.AUTHORIZED){Toast.makeText(this,state.label+" · use a revisão manual.",Toast.LENGTH_LONG).show();return;}
            GuardianSafetyDialog.confirm(this,op==GuardianAppOperation.STOP?GuardianSafety.Operation.STOP:GuardianSafety.Operation.BATCH_CACHE,String.join("\n",autoNames)+"\n\n"+(targets.size()-auto.size())+" excluído(s) do lote automático.",()->{
                if(destroyed||cache.active()||ShizukuUsage.state(this)!=ShizukuUsage.State.AUTHORIZED)return;
                operationStatus=op.title+" · iniciando…";
                cache.start(new ArrayList<>(auto),op==GuardianAppOperation.STOP?BatteryControlService.STOP:BatteryControlService.CACHE_ONLY,message->{operationStatus=message;refresh();},report->{if(destroyed)return;operationStatus="Lote finalizado. Confira o relatório.";refresh();new AlertDialog.Builder(this).setTitle("Resultado · "+op.title).setMessage(report).setPositiveButton("Fechar",null).show();});
                refresh();
            });
        });
        dialog.show();
    }
    private void openUninstall(AppInventory.Entry item){
        // Recheck the live system flags and sensitive roles immediately before handing off.
        try{
            android.content.pm.ApplicationInfo info=getPackageManager().getApplicationInfo(item.pkg,0);
            boolean system=(info.flags&(android.content.pm.ApplicationInfo.FLAG_SYSTEM|android.content.pm.ApplicationInfo.FLAG_UPDATED_SYSTEM_APP))!=0;
            if(!android.os.Process.myUserHandle().equals(android.os.UserHandle.getUserHandleForUid(0))
                ||!autoEligible(new AppInventory.Entry(item.name,item.pkg,system,info.enabled))){
                Toast.makeText(this,"Aplicativo protegido ou não elegível.",Toast.LENGTH_LONG).show();return;
            }
            startActivity(new Intent(Intent.ACTION_DELETE,Uri.fromParts("package",item.pkg,null)));
            operationStatus="Solicitação aberta no Android. Cancele ou confirme; a lista será atualizada ao retornar.";
        }catch(android.content.pm.PackageManager.NameNotFoundException|RuntimeException e){
            operationStatus="Desinstalação indisponível. Nenhuma exclusão confirmada.";refresh();
        }
    }
    private void openAppSettings(String pkg){
        try{startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.fromParts("package",pkg,null)));}
        catch(RuntimeException e){Toast.makeText(this,"Configurações indisponíveis.",Toast.LENGTH_SHORT).show();}
    }
    private void confirmService(AppInventory.Entry app,AppCatalogData.Service service){
        String verb=service.state==AccessibilityAuthorizationModel.State.ENABLED?"Desativar":service.state==AccessibilityAuthorizationModel.State.DISABLED?"Ativar":"Revisar";
        new AlertDialog.Builder(this).setTitle(verb+" autorização?")
            .setMessage(app.name+"\n"+service.label+"\n\nO Android confirma a mudança. Serviços de acessibilidade podem acessar conteúdo da tela e realizar ações. Autorize apenas aplicativos confiáveis.")
            .setNegativeButton("Cancelar",null).setPositiveButton("Abrir configurações",(d,w)->openServiceSettings(service.component)).show();
    }
    private void openServiceSettings(String component){
        // AOSP's optional detail action may not exist or may be restricted by the manufacturer.
        try{
            Intent detail=new Intent("android.settings.ACCESSIBILITY_DETAILS_SETTINGS")
                .setPackage("com.android.settings").putExtra("android.intent.extra.COMPONENT_NAME",component);
            startActivity(detail);return;
        }catch(RuntimeException ignored){}
        try{
            startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
            Toast.makeText(this,"Selecione o serviço na lista de acessibilidade.",Toast.LENGTH_LONG).show();
        }catch(RuntimeException e){Toast.makeText(this,"Configurações de acessibilidade indisponíveis.",Toast.LENGTH_LONG).show();}
    }
}
