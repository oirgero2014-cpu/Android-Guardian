package org.androidguardian.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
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
    static final String EXTRA_ACCESSIBILITY="guardian_accessibility_catalog"; // compatibility with older intents
    private int GREEN=0xff62f3a3, SUB=0xffb8ccc2, DARK=0xff08130f, BORDER=0xff355d49, FG=Color.WHITE, CARD=0xff142a22, ACTIVE=0xff234736;
    private boolean violet,light;
    private void theme(){
        int appearance=getSharedPreferences("guardian_ui",MODE_PRIVATE).getInt("appearance",0);
        light=appearance==2;violet=appearance==3;
        int nx=GuardianPanel.index(appearance);
        if(nx>=0){DARK=GuardianPanel.base(nx);GREEN=GuardianPanel.accent(nx);CARD=NxGlass.blend(DARK,GREEN,.15f);ACTIVE=NxGlass.blend(DARK,GREEN,.24f);BORDER=NxGlass.blend(DARK,GREEN,.65f);SUB=0xffd4dfec;}
        else if(violet){GREEN=0xffc5a4ff;SUB=0xffd1c6e7;DARK=0xff100c21;BORDER=0xff594779;CARD=0xff211735;ACTIVE=0xff392657;}
        else if(light){GREEN=0xff07683d;SUB=0xff40594b;DARK=0xffeaf4ef;BORDER=0xffa2c7b1;CARD=0xfff9fffb;ACTIVE=0xffd7f1e2;FG=0xff11261c;}
        else if(appearance==1){DARK=0xff080b0c;BORDER=0xff465556;CARD=0xff1d2425;ACTIVE=0xff303c3d;}
    }
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final AppInventoryModel model=new AppInventoryModel();
    private final List<AppCatalogData.App> visible=new ArrayList<>();
    private AppCatalogData data;
    private AppInventory.IconLoader icons;
    private boolean destroyed, loading;
    private int generation, category;
    private EditText search;
    private TextView count;
    private CheckBox subset;
    private final Button[] tabs=new Button[3];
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
        if(saved!=null)setCategory(Math.max(0,Math.min(2,saved.getInt("category",0))));
        icons=new AppInventory.IconLoader(this,48);
        LinearLayout root=vertical();root.setBackground(GuardianPanel.index(getSharedPreferences("guardian_ui",MODE_PRIVATE).getInt("appearance",0))>=0?NxGlass.backdrop(GuardianPanel.index(getSharedPreferences("guardian_ui",MODE_PRIVATE).getInt("appearance",0))):violet?GuardianStyle.violetBackdrop():panel(DARK,0,0));
        root.setOnApplyWindowInsetsListener((v,i)->{
            android.graphics.Insets b=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            android.graphics.Insets ime=i.getInsets(WindowInsets.Type.ime());
            v.setPadding(b.left+dp(16),b.top+dp(10),b.right+dp(16),Math.max(b.bottom,ime.bottom)+dp(8));return i;
        });
        LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);
        Button back=control("‹");back.setContentDescription("Voltar");back.setTextSize(24);
        back.setOnClickListener(v->finish());top.addView(back,new LinearLayout.LayoutParams(dp(44),dp(48)));
        LinearLayout heading=vertical();heading.setPadding(dp(12),0,0,0);
        heading.addView(text("Autorizações",23,FG,true));
        heading.addView(text("Serviços de acessibilidade",14,GREEN,false));
        top.addView(heading,new LinearLayout.LayoutParams(0,-2,1));line(root,top,0);
        search=new EditText(this);search.setSingleLine();search.setHint("Buscar aplicativo ou pacote");
        search.setTextColor(FG);search.setHintTextColor(SUB);search.setTextSize(15);
        search.setBackground(panel(CARD,BORDER,14));search.setPadding(dp(14),dp(8),dp(14),dp(8));
        search.setMinHeight(dp(46));line(root,search,12);
        LinearLayout categories=new LinearLayout(this);
        String[] names={"Todos","Instalados","Sistema"};
        for(int n=0;n<3;n++){
            final int choice=n;Button b=control(names[n]);tabs[n]=b;b.setTextSize(12);b.setMinWidth(0);b.setMinimumWidth(0);b.setPadding(0,dp(4),0,dp(4));
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);if(n>0)p.setMarginStart(dp(6));
            categories.addView(b,p);b.setOnClickListener(v->{setCategory(choice);refresh();});
        }
        line(root,categories,10);
        subset=new CheckBox(this);subset.setText("Somente aplicativos com serviço");subset.setTextColor(FG);subset.setTextSize(14);
        subset.setChecked(saved==null||saved.getBoolean("subset",true));
        line(root,subset,4);
        subset.setOnCheckedChangeListener((v,checked)->refresh());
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
        out.putString("query",search.getText().toString());
    }
    @Override protected void onDestroy(){
        destroyed=true;generation++;worker.shutdownNow();if(icons!=null)icons.close();super.onDestroy();
    }
    private void setCategory(int choice){
        category=choice;model.setCategory(choice==1?AppInventoryModel.Category.USER:choice==2?AppInventoryModel.Category.SYSTEM:AppInventoryModel.Category.ALL);
    }
    private void load(){
        final int request=++generation;loading=true;refresh();
        worker.execute(()->{
            AppCatalogData snapshot;
            try{snapshot=AppCatalogData.read(getApplicationContext(),true);}
            catch(RuntimeException e){snapshot=new AppCatalogData(Collections.emptyList(),false,false);}
            final AppCatalogData value=snapshot;
            runOnUiThread(()->{
                if(destroyed || request!=generation)return;
                data=value;loading=false;refresh();
            });
        });
    }
    private void refresh(){
        if(adapter==null)return;
        String query=search.getText().toString();visible.clear();
        int users=0,systems=0,serviceApps=0,enabledApps=0;
        if(data!=null)for(AppCatalogData.App app:data.apps){
            if(app.entry.system)systems++;else users++;
            if(app.hasServices())serviceApps++;
            if(app.hasEnabled())enabledApps++;
            if(subset.isChecked() && !app.hasServices())continue;
            if(model.matches(app.searchName(),app.entry.pkg,app.entry.system,query))visible.add(app);
        }
        int[] totals={users+systems,users,systems};String[] names={"Todos","Instalados","Sistema"};
        for(int i=0;i<tabs.length;i++){
            if(tabs[i]==null)continue;
            tabs[i].setText(names[i]+(data==null?"":"\n"+totals[i]));
            tabs[i].setTextColor(i==category?GREEN:SUB);
            tabs[i].setBackground(new RippleDrawable(ColorStateList.valueOf(0x3362f3a3),panel(i==category?ACTIVE:CARD,i==category?GREEN:BORDER,14),null));
        }
        String status=data==null?"Consultando aplicativos…":visible.size()+" de "+(users+systems)+" aplicativos visíveis";
        if(data!=null)status+=" · "+serviceApps+" com serviço, "+enabledApps+" autorizados\nInterruptor: autorização no Android. Marcação: vigilância do serviço.";
        if(data!=null && !data.inventoryKnown)status+="\nInventário parcial ou indisponível.";
        if(data!=null && !data.accessibilityKnown)status+="\nConsulta de serviços indisponível ou parcial.";
        if(loading && data!=null)status+="\nAtualizando…";
        if(data!=null && !loading && visible.isEmpty())status+="\nNenhum aplicativo corresponde ao filtro.";
        count.setText(status);
        adapter.notifyDataSetChanged();
    }
    private final class CardRow extends LinearLayout{
        final LinearLayout card,header,body;
        final ImageView image;final TextView name,meta,pkg;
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
            card.addView(header,new LayoutParams(-1,-2));body=vertical();card.addView(body,new LayoutParams(-1,-2));
        }
        void bind(AppCatalogData.App app){
            AppInventory.Entry e=app.entry;
            boolean active=app.hasEnabled();
            card.setBackground(panel(active?ACTIVE:CARD,active?GREEN:BORDER,18));
            name.setText(e.name);meta.setText(e.system?"Aplicativo do sistema":"Instalado pelo usuário");pkg.setText(e.pkg);
            icons.bind(image,e.pkg);
            body.removeAllViews();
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
