package org.androidguardian.app;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;
import rikka.shizuku.Shizuku;

/** Guardian Battery: ranked installed user apps and explicit, reversible management. */
public final class BatteryAppsActivity extends Activity {
    private int GREEN, SUB, foreground;
    private boolean light, violet;
    private int appearance;
    private BatteryViewPolicy.Filter mode=BatteryViewPolicy.Filter.ALL;
    private TextView summary;
    private Button clear;
    private Spinner filters;
    private long measuredAt;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final Set<String> selected=new LinkedHashSet<>();
    private final List<Entry> apps=new ArrayList<>(), filtered=new ArrayList<>();
    private BatteryUsage usage=new BatteryUsage();
    private TextView status, count;
    private EditText search;
    private Button refresh, all, stop, disable, enable;
    private GridView grid;
    private Adapter adapter;
    private AppInventory.IconLoader icons;
    private boolean active, closed, bound, received;
    private int generation;
    private double denominator;
    private final Shizuku.UserServiceArgs args=new Shizuku.UserServiceArgs(
        new ComponentName(BuildConfig.APPLICATION_ID,BatteryControlService.class.getName()))
        .daemon(false).processNameSuffix("guardian_battery_control").version(1);
    private final Shizuku.OnRequestPermissionResultListener permission=(code,result)->{
        if(code==46 && !closed) main.post(()->{ if(!closed){if(result==PackageManager.PERMISSION_GRANTED)load();else status.setText("Shizuku não autorizado; consumo indisponível.");} });
    };
    private final Shizuku.OnBinderDeadListener dead=()->main.post(()->{
        if(!closed){cancelOperation(); usage=new BatteryUsage(); measuredAt=0; status.setText("Shizuku desconectado. Operações interrompidas; confira o estado dos aplicativos."); loadLocal();}
    });
    private static final class Entry {
        String name,pkg; int uid; boolean enabled, protectedApp; Double cpu;
    }
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        appearance=getSharedPreferences("guardian_ui",MODE_PRIVATE).getInt("appearance",0);
        light=appearance==2; violet=appearance==3;
        GREEN=light?0xff08733f:violet?0xffc5a4ff:0xff62f3a3;
        SUB=light?0xff435e50:violet?0xffd1c6e7:0xffb8ccc2;
        foreground=light?0xff173226:Color.WHITE;
        icons=new AppInventory.IconLoader(this,40);
        Shizuku.addRequestPermissionResultListener(permission);
        Shizuku.addBinderDeadListener(dead);
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(12),dp(8),dp(12),dp(8));
        root.setBackground(violet?GuardianStyle.violetBackdrop():light?new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xfff9fffc,0xffd9eae0}):appearance==1?new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff212a29,0xff080b0c}):GuardianStyle.backdrop());
        root.setOnApplyWindowInsetsListener((v,insets)->{
            android.graphics.Insets b=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
            v.setPadding(b.left+dp(12),b.top+dp(8),b.right+dp(12),b.bottom+dp(8));return insets;
        });setContentView(root);root.requestApplyInsets();
        WindowInsetsController controller=getWindow().getInsetsController();
        if(controller!=null){int flags=WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS|WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;controller.setSystemBarsAppearance(light?flags:0,flags);}
        LinearLayout heading=new LinearLayout(this);heading.setGravity(Gravity.CENTER_VERTICAL);
        Button back=new Button(this);back.setText("‹");back.setContentDescription("Voltar");back.setOnClickListener(v->finish());heading.addView(back,new LinearLayout.LayoutParams(dp(48),dp(48)));
        TextView title=label("Guardian Battery",23,GREEN,true);heading.addView(title,new LinearLayout.LayoutParams(0,-2,1));root.addView(heading);
        LinearLayout hero=new LinearLayout(this);hero.setOrientation(LinearLayout.VERTICAL);hero.setPadding(dp(12),dp(8),dp(12),dp(8));hero.setBackground(card());root.addView(hero);
        Intent battery=null;try{battery=registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED),RECEIVER_NOT_EXPORTED);}catch(RuntimeException ignored){}
        Integer level=battery==null?null:BatteryMetrics.percent(battery.getIntExtra(BatteryManager.EXTRA_LEVEL,-1),battery.getIntExtra(BatteryManager.EXTRA_SCALE,-1));
        int temp=battery==null?Integer.MIN_VALUE:battery.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,Integer.MIN_VALUE);
        int st=battery==null?-1:battery.getIntExtra(BatteryManager.EXTRA_STATUS,-1);
        LinearLayout readings=new LinearLayout(this);readings.setGravity(Gravity.CENTER_VERTICAL);hero.addView(readings);
        LinearLayout values=new LinearLayout(this);values.setOrientation(LinearLayout.VERTICAL);readings.addView(values,new LinearLayout.LayoutParams(0,-2,1));
        values.addView(label((level==null?"—":level+"%")+" · "+(temp==Integer.MIN_VALUE?"—":String.format(Locale.getDefault(),"%.1f °C",temp/10.0)),23,GREEN,true));
        values.addView(label(st==BatteryManager.BATTERY_STATUS_CHARGING?"Carregando":st==BatteryManager.BATTERY_STATUS_DISCHARGING?"Descarregando":"Estado da bateria",12,SUB,false));
        button(readings,"Detalhes",()->BatteryDashboard.show(this));
        root.addView(label("Consumo por aplicativo",19,foreground,true));
        status=label("Carregando aplicativos…",12,SUB,false);root.addView(status);
        summary=label("",13,foreground,true);root.addView(summary);
        refresh=button(root,"Atualizar / autorizar Shizuku",this::load);GuardianStyle.primary(refresh,false);
        search=new EditText(this);search.setSingleLine(true);search.setTextColor(foreground);search.setHintTextColor(SUB);search.setHint("Pesquisar nome ou pacote");root.addView(search,new LinearLayout.LayoutParams(-1,dp(42)));
        filters=new Spinner(this);
        filters.setContentDescription("Filtrar aplicativos por consumo ou estado");
        ArrayAdapter<String> options=new ArrayAdapter<String>(this,android.R.layout.simple_spinner_item,BatteryViewPolicy.labels()){
            @Override public View getView(int p,View row,ViewGroup parent){
                View view=super.getView(p,row,parent);
                if(view instanceof TextView)((TextView)view).setTextColor(foreground);
                return view;
            }
        };
        options.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);filters.setAdapter(options);
        root.addView(filters,new LinearLayout.LayoutParams(-1,dp(42)));
        filters.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
            public void onItemSelected(AdapterView<?> p,View v,int position,long id){mode=BatteryViewPolicy.Filter.values()[position];filter();}
            public void onNothingSelected(AdapterView<?> p){}
        });
        search.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int a,int c,int n){}
            public void onTextChanged(CharSequence s,int a,int b,int c){filter();}
            public void afterTextChanged(Editable e){}
        });
        LinearLayout selection=new LinearLayout(this);selection.setGravity(Gravity.CENTER_VERTICAL);root.addView(selection);
        count=label("0 selecionados",14,SUB,true);selection.addView(count,new LinearLayout.LayoutParams(0,-2,1));
        all=button(selection,"Marcar",()->{
            boolean every=true; for(Entry e:filtered)if(!e.protectedApp && !selected.contains(e.pkg))every=false;
            for(Entry e:filtered)if(!e.protectedApp){if(every)selected.remove(e.pkg);else selected.add(e.pkg);}
            adapter.notifyDataSetChanged();updateButtons();
        });
        clear=button(selection,"Limpar",()->{selected.clear();adapter.notifyDataSetChanged();updateButtons();});
        grid=new GridView(this);grid.setNumColumns(2);grid.setHorizontalSpacing(dp(8));grid.setVerticalSpacing(dp(8));grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        adapter=new Adapter();grid.setAdapter(adapter);root.addView(grid,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout actions=new LinearLayout(this);root.addView(actions);
        stop=weighted(actions,"Parar",()->confirm(BatteryControlService.STOP));
        disable=weighted(actions,"Desabilitar",()->confirm(BatteryControlService.DISABLE));
        enable=weighted(actions,"Habilitar",()->confirm(BatteryControlService.ENABLE));
        root.addView(label("Parar ou desabilitar pode interromper notificações. Nenhum app é alterado automaticamente.",11,SUB,false));
        load();
    }
    @Override protected void onResume(){super.onResume();if(adapter!=null&&!closed&&!active)loadLocal();}
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private GradientDrawable card(){if(violet)return GuardianStyle.violetGlass(this,false);if(!light)return GuardianStyle.glass(this,false);GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xfffaffff,0xffe1f0e7});d.setCornerRadius(dp(18));d.setStroke(dp(1),0xffa2c7b1);return d;}
    private TextView label(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(null,Typeface.BOLD);return t;}
    private Button button(LinearLayout l,String s,Runnable r){Button b=new Button(this);b.setAllCaps(false);b.setText(s);b.setTextSize(12);b.setTextColor(foreground);b.setBackground(card());b.setOnClickListener(v->r.run());l.addView(b,new LinearLayout.LayoutParams(l.getOrientation()==LinearLayout.VERTICAL?-1:-2,dp(42)));return b;}
    private Button weighted(LinearLayout l,String s,Runnable r){Button b=button(l,s,r);b.setLayoutParams(new LinearLayout.LayoutParams(0,dp(46),1));return b;}
    private void load(){
        if(active||closed)return;
        usage=new BatteryUsage();measuredAt=0;loadLocal();
        if(!primaryProfile()){status.setText("Segundo Espaço/perfil secundário: apenas consulta local. Consumo e ações Shizuku indisponíveis.");return;}
        ShizukuUsage.State s=ShizukuUsage.state(this);
        if(s==ShizukuUsage.State.NEEDS_PERMISSION){
            status.setText("Autorize o Shizuku para consultar o consumo.");
            try{Shizuku.requestPermission(46);}catch(RuntimeException e){status.setText("Não foi possível solicitar autorização.");}
            return;
        }
        if(s!=ShizukuUsage.State.AUTHORIZED){status.setText(s.label+" · consumo indisponível.");return;}
        status.setText("Consultando estimativas via Shizuku…");
        operate(remote->{String value=remote.readBattery();return value;}, result->{
            usage=BatteryUsage.decode(result);measuredAt=usage.available?System.currentTimeMillis():0;loadLocal();
            status.setText(usage.available && denominator>0?"CPU estimado dos apps instalados • não é consumo total da bateria. "+(usage.wifiInvalid?"Wi-Fi inválido omitido.":""):"Estimativa indisponível neste relatório do Android.");
        });
    }
    private boolean primaryProfile(){return android.os.Process.myUserHandle().equals(UserHandle.getUserHandleForUid(0));}
    private boolean protectedApp(ApplicationInfo app) {
        if(!primaryProfile()||!CacheBatchPolicy.eligible(app.packageName,(app.flags&(ApplicationInfo.FLAG_SYSTEM|ApplicationInfo.FLAG_UPDATED_SYSTEM_APP))!=0))return true;
        PackageManager pm=getPackageManager();
        try{
            PackageInfo pi=pm.getPackageInfo(app.packageName,PackageManager.GET_SERVICES|PackageManager.GET_RECEIVERS);
            if(pi.services!=null)for(ServiceInfo s:pi.services)if(s.permission!=null &&
                Arrays.asList("android.permission.BIND_ACCESSIBILITY_SERVICE","android.permission.BIND_NOTIFICATION_LISTENER_SERVICE","android.permission.BIND_INPUT_METHOD","android.permission.BIND_VPN_SERVICE").contains(s.permission))return true;
            if(pi.receivers!=null)for(ActivityInfo r:pi.receivers)if("android.permission.BIND_DEVICE_ADMIN".equals(r.permission))return true;
            Intent home=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
            ResolveInfo ri=pm.resolveActivity(home,PackageManager.MATCH_DEFAULT_ONLY);
            if(ri!=null && ri.activityInfo!=null && app.packageName.equals(ri.activityInfo.packageName))return true;
            android.telecom.TelecomManager tel=getSystemService(android.telecom.TelecomManager.class);
            if(tel!=null && app.packageName.equals(tel.getDefaultDialerPackage()))return true;
            if(app.packageName.equals(android.provider.Telephony.Sms.getDefaultSmsPackage(this)))return true;
            return false;
        }catch(RuntimeException|PackageManager.NameNotFoundException e){return true;}
    }
    private void loadLocal(){
        apps.clear();denominator=0;
        PackageManager pm=getPackageManager();
        Map<Integer,Integer> uidCount=new HashMap<>();
        List<ApplicationInfo> installed=pm.getInstalledApplications(0);
        for(ApplicationInfo ai:installed)uidCount.merge(ai.uid,1,Integer::sum);
        for(ApplicationInfo ai:installed){
            if((ai.flags&(ApplicationInfo.FLAG_SYSTEM|ApplicationInfo.FLAG_UPDATED_SYSTEM_APP))!=0)continue;
            Entry e=new Entry();e.pkg=ai.packageName;e.uid=ai.uid;e.enabled=ai.enabled;e.name=ai.packageName;try{e.name=ai.loadLabel(pm).toString();}catch(RuntimeException ignored){}
            e.protectedApp=protectedApp(ai);e.cpu=usage.available && uidCount.getOrDefault(e.uid,0)==1?usage.cpu.get(e.uid):null;
            if(e.cpu!=null && Double.isFinite(e.cpu))denominator+=e.cpu;
            apps.add(e);
        }
        apps.sort(Comparator.<Entry>comparingDouble(e->e.cpu==null || !Double.isFinite(e.cpu)?-1:e.cpu).reversed().thenComparing(e->e.name.toLowerCase(Locale.ROOT)));
        Set<String> eligible=new HashSet<>();for(Entry e:apps)if(!e.protectedApp)eligible.add(e.pkg);
        selected.retainAll(eligible);filter();
    }
    private void filter(){
        if(search==null||adapter==null)return;
        String q=search.getText().toString().toLowerCase(Locale.ROOT).trim();filtered.clear();
        for(Entry e:apps)if((e.name.toLowerCase(Locale.ROOT).contains(q)||e.pkg.toLowerCase(Locale.ROOT).contains(q))&&BatteryViewPolicy.matches(mode,e.enabled,e.protectedApp,BatteryUsage.share(e.cpu,denominator)))filtered.add(e);
        int measured=0;for(Entry e:apps)if(BatteryUsage.share(e.cpu,denominator)!=null)measured++;
        summary.setText(filtered.size()+" de "+apps.size()+" apps · "+measured+" com estimativa"+(measuredAt>0&&measured>0?" · "+android.text.format.DateFormat.getTimeFormat(this).format(new java.util.Date(measuredAt)):""));
        adapter.notifyDataSetChanged();updateButtons();
    }
    private void updateButtons(){
        int hidden=selected.size();boolean anyEligible=false,allMarked=true;
        for(Entry e:filtered){if(selected.contains(e.pkg))hidden--;if(!e.protectedApp){anyEligible=true;if(!selected.contains(e.pkg))allMarked=false;}}
        count.setText(selected.size()+" marcados"+(hidden>0?" ("+hidden+" ocultos)":""));
        all.setText(anyEligible&&allMarked?"Desmarcar":"Marcar");all.setEnabled(!active&&anyEligible);clear.setEnabled(!active&&!selected.isEmpty());refresh.setEnabled(!active);
        filters.setEnabled(!active);search.setEnabled(!active);
        boolean can= primaryProfile() && !active && !selected.isEmpty() && ShizukuUsage.state(this)==ShizukuUsage.State.AUTHORIZED;
        boolean hasEnabled=false,hasDisabled=false;
        for(Entry e:apps)if(selected.contains(e.pkg)){if(e.enabled)hasEnabled=true;else hasDisabled=true;}
        stop.setEnabled(can&&hasEnabled);disable.setEnabled(can&&hasEnabled);enable.setEnabled(can&&hasDisabled);
    }
    private void confirm(int action){
        if(!primaryProfile()||active||closed)return;
        List<String> pkgs=new ArrayList<>();List<String> names=new ArrayList<>();
        for(Entry e:apps)if(selected.contains(e.pkg)&&!e.protectedApp&&e.enabled==(action!=BatteryControlService.ENABLE)){pkgs.add(e.pkg);names.add(e.name);}
        if(pkgs.isEmpty())return;
        String title=action==BatteryControlService.STOP?"Forçar parada":action==BatteryControlService.DISABLE?"Desabilitar":"Habilitar";
        GuardianSafety.Operation op=action==BatteryControlService.STOP?GuardianSafety.Operation.STOP:action==BatteryControlService.DISABLE?GuardianSafety.Operation.DISABLE:GuardianSafety.Operation.ENABLE;
        GuardianSafetyDialog.confirm(this,op,pkgs.size()+" aplicativos: "+String.join(", ",names),()->{
                if(!primaryProfile()||ShizukuUsage.state(this)!=ShizukuUsage.State.AUTHORIZED)return;
                List<String> checked=new ArrayList<>();
                for(String pkg:pkgs)try{ApplicationInfo latest=getPackageManager().getApplicationInfo(pkg,0);if(!protectedApp(latest)&&latest.enabled==(action!=BatteryControlService.ENABLE))checked.add(pkg);}catch(PackageManager.NameNotFoundException ignored){}
                status.setText("Executando "+title+" via Shizuku…");
                operate(remote->{StringBuilder out=new StringBuilder();for(String pkg:checked){
                    if(Thread.currentThread().isInterrupted()||ShizukuUsage.state(this)!=ShizukuUsage.State.AUTHORIZED)break;
                    out.append(pkg).append(": ").append(remote.control(pkg,action)).append('\n');
                }return out.toString();},result->{
                    selected.clear();loadLocal();status.setText("Estado consultado. "+(result.isEmpty()?"Sem confirmação da operação. ":"Confira o resultado individual. ")+"CPU estimado antes da ação; atualize após um período de uso.");
                    new AlertDialog.Builder(this).setTitle("Resultado").setMessage(result.isEmpty()?"Sem confirmação; confira as configurações.":result).setPositiveButton("Fechar",null).show();
                });
            });
    }
    private void details(String pkg){if(active||closed)return;try{startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.fromParts("package",pkg,null)));}catch(ActivityNotFoundException|SecurityException e){Toast.makeText(this,"Configurações indisponíveis.",Toast.LENGTH_SHORT).show();}}
    private interface RemoteCall{String call(IBatteryControl remote)throws Exception;}
    private ServiceConnection connection;
    private Future<?> task;
    private Runnable timeout;
    private void operate(RemoteCall request, Consumer<String> done){
        if(active||closed)return;
        active=true;received=false;int token=++generation;updateButtons();adapter.notifyDataSetChanged();
        connection=new ServiceConnection(){
            public void onServiceConnected(ComponentName n,IBinder binder){
                if(closed||token!=generation||received)return;received=true;
                task=worker.submit(()->{String r="";try{if(ShizukuUsage.state(BatteryAppsActivity.this)==ShizukuUsage.State.AUTHORIZED)r=request.call(IBatteryControl.Stub.asInterface(binder));}catch(Exception ignored){}
                    String output=r==null?"":r;main.post(()->{if(!closed&&token==generation){cancelOperation();done.accept(output);}});});
            }
            public void onServiceDisconnected(ComponentName n){if(!closed&&token==generation){cancelOperation();done.accept("");}}
        };
        timeout=()->{if(!closed&&token==generation){cancelOperation();done.accept("");}};
        main.postDelayed(timeout,60_000);
        try{bound=true;Shizuku.bindUserService(args,connection);}catch(RuntimeException e){cancelOperation();done.accept("");}
    }
    private void cancelOperation(){
        generation++;active=false;received=false;
        if(timeout!=null)main.removeCallbacks(timeout);timeout=null;
        if(task!=null)task.cancel(true);task=null;
        if(bound&&connection!=null)try{Shizuku.unbindUserService(args,connection,true);}catch(RuntimeException ignored){}
        bound=false;connection=null;if(!closed&&refresh!=null){updateButtons();adapter.notifyDataSetChanged();}
    }
    @Override protected void onDestroy(){closed=true;cancelOperation();Shizuku.removeRequestPermissionResultListener(permission);Shizuku.removeBinderDeadListener(dead);worker.shutdownNow();icons.close();super.onDestroy();}
    private final class Adapter extends BaseAdapter {
        public int getCount(){return filtered.size();}
        public Entry getItem(int p){return filtered.get(p);}
        public long getItemId(int p){return p;}
        public View getView(int position,View recycled,android.view.ViewGroup parent){
            Entry e=getItem(position);
            LinearLayout box=new LinearLayout(BatteryAppsActivity.this);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(dp(9),dp(7),dp(9),dp(8));box.setBackground(card());
            LinearLayout top=new LinearLayout(BatteryAppsActivity.this);top.setGravity(Gravity.CENTER_VERTICAL);box.addView(top);
            ImageView icon=new ImageView(BatteryAppsActivity.this);top.addView(icon,new LinearLayout.LayoutParams(dp(38),dp(38)));icons.bind(icon,e.pkg);
            View spacer=new View(BatteryAppsActivity.this);top.addView(spacer,new LinearLayout.LayoutParams(0,1,1));
            CheckBox check=new CheckBox(BatteryAppsActivity.this);check.setContentDescription("Selecionar "+e.name);check.setButtonTintList(ColorStateList.valueOf(GREEN));check.setChecked(selected.contains(e.pkg));check.setEnabled(!e.protectedApp&&!active);
            check.setOnCheckedChangeListener((b,c)->{if(c)selected.add(e.pkg);else selected.remove(e.pkg);updateButtons();});top.addView(check);
            TextView name=label(e.name,14,foreground,true);name.setMaxLines(2);name.setMinLines(2);box.addView(name);
            Double share=BatteryUsage.share(e.cpu,denominator);int color=share==null?SUB:share>=20?(light?0xffb3261e:0xffff8585):share>=8?(light?0xff895b00:0xffffcb59):GREEN;
            box.addView(label(share==null?"—":String.format(Locale.getDefault(),"%.1f%%",share),23,color,true));
            ProgressBar bar=new ProgressBar(BatteryAppsActivity.this,null,android.R.attr.progressBarStyleHorizontal);bar.setMax(1000);bar.setProgress(share==null?0:(int)Math.round(share*10));bar.setProgressTintList(ColorStateList.valueOf(color));box.addView(bar,new LinearLayout.LayoutParams(-1,dp(8)));
            box.addView(label((e.protectedApp?"Protegido · ":"")+(e.enabled?"Habilitado":"Desabilitado"),12,SUB,false));
            box.addView(label(BatteryViewPolicy.shareLabel(share),11,SUB,false));
            Button detail=button(box,"Detalhes",()->details(e.pkg));detail.setEnabled(!active);
            return box;
        }
    }
}
