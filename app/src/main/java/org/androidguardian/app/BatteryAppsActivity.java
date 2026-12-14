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
    private static final int GREEN=0xff45df89, BG=0xff101713, CARD=0xff1c2520, SUB=0xffb8ccc2;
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
        if(!closed){cancelOperation(); status.setText("Shizuku desconectado. Operações interrompidas; confira o estado dos aplicativos."); loadLocal();}
    });
    private static final class Entry {
        String name,pkg; int uid; boolean enabled, protectedApp; Double cpu;
    }
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        icons=new AppInventory.IconLoader(this,40);
        Shizuku.addRequestPermissionResultListener(permission);
        Shizuku.addBinderDeadListener(dead);
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(12),dp(8),dp(12),dp(8));root.setBackgroundColor(BG);
        root.setOnApplyWindowInsetsListener((v,insets)->{
            android.graphics.Insets b=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            v.setPadding(b.left+dp(12),b.top+dp(8),b.right+dp(12),b.bottom+dp(8));return insets;
        });setContentView(root);root.requestApplyInsets();
        LinearLayout heading=new LinearLayout(this);heading.setGravity(Gravity.CENTER_VERTICAL);
        Button back=new Button(this);back.setText("‹");back.setContentDescription("Voltar");back.setOnClickListener(v->finish());heading.addView(back,new LinearLayout.LayoutParams(dp(48),dp(48)));
        TextView title=label("Guardian Battery",23,GREEN,true);heading.addView(title,new LinearLayout.LayoutParams(0,-2,1));root.addView(heading);
        LinearLayout hero=new LinearLayout(this);hero.setOrientation(LinearLayout.VERTICAL);hero.setPadding(dp(12),dp(8),dp(12),dp(8));hero.setBackground(card());root.addView(hero);
        Intent battery=null;try{battery=registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED),RECEIVER_NOT_EXPORTED);}catch(RuntimeException ignored){}
        Integer level=battery==null?null:BatteryMetrics.percent(battery.getIntExtra(BatteryManager.EXTRA_LEVEL,-1),battery.getIntExtra(BatteryManager.EXTRA_SCALE,-1));
        int temp=battery==null?Integer.MIN_VALUE:battery.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,Integer.MIN_VALUE);
        int st=battery==null?-1:battery.getIntExtra(BatteryManager.EXTRA_STATUS,-1);
        hero.addView(label((level==null?"—":level+"%")+"   ·   "+(temp==Integer.MIN_VALUE?"—":String.format(Locale.getDefault(),"%.1f °C",temp/10.0)),28,GREEN,true));
        hero.addView(label(st==BatteryManager.BATTERY_STATUS_CHARGING?"Carregando":st==BatteryManager.BATTERY_STATUS_DISCHARGING?"Descarregando":"Estado da bateria",14,SUB,false));
        button(hero,"Leituras detalhadas",()->BatteryDashboard.show(this));
        root.addView(label("Consumo por aplicativo",19,Color.WHITE,true));
        status=label("Carregando aplicativos…",12,SUB,false);root.addView(status);
        refresh=button(root,"Atualizar / autorizar Shizuku",this::load);
        search=new EditText(this);search.setSingleLine(true);search.setTextColor(Color.WHITE);search.setHintTextColor(SUB);search.setHint("Pesquisar aplicativo");root.addView(search,new LinearLayout.LayoutParams(-1,dp(46)));
        search.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int a,int c,int n){}
            public void onTextChanged(CharSequence s,int a,int b,int c){filter();}
            public void afterTextChanged(Editable e){}
        });
        LinearLayout selection=new LinearLayout(this);selection.setGravity(Gravity.CENTER_VERTICAL);root.addView(selection);
        count=label("0 selecionados",14,SUB,true);selection.addView(count,new LinearLayout.LayoutParams(0,-2,1));
        all=button(selection,"Selecionar visíveis",()->{
            boolean every=true; for(Entry e:filtered)if(!e.protectedApp && !selected.contains(e.pkg))every=false;
            for(Entry e:filtered)if(!e.protectedApp){if(every)selected.remove(e.pkg);else selected.add(e.pkg);}
            adapter.notifyDataSetChanged();updateButtons();
        });
        grid=new GridView(this);grid.setNumColumns(2);grid.setHorizontalSpacing(dp(8));grid.setVerticalSpacing(dp(8));grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        adapter=new Adapter();grid.setAdapter(adapter);root.addView(grid,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout actions=new LinearLayout(this);root.addView(actions);
        stop=weighted(actions,"Parar",()->confirm(BatteryControlService.STOP));
        disable=weighted(actions,"Desabilitar",()->confirm(BatteryControlService.DISABLE));
        enable=weighted(actions,"Habilitar",()->confirm(BatteryControlService.ENABLE));
        root.addView(label("Apps essenciais e serviços especiais são protegidos. Parar e desabilitar podem interromper notificações.",11,SUB,false));
        load();
    }
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private GradientDrawable card(){GradientDrawable d=new GradientDrawable();d.setColor(CARD);d.setCornerRadius(dp(14));d.setStroke(dp(1),0xff31463b);return d;}
    private TextView label(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(null,Typeface.BOLD);return t;}
    private Button button(LinearLayout l,String s,Runnable r){Button b=new Button(this);b.setAllCaps(false);b.setText(s);b.setTextSize(12);b.setOnClickListener(v->r.run());l.addView(b,new LinearLayout.LayoutParams(l.getOrientation()==LinearLayout.VERTICAL?-1:-2,dp(42)));return b;}
    private Button weighted(LinearLayout l,String s,Runnable r){Button b=button(l,s,r);b.setLayoutParams(new LinearLayout.LayoutParams(0,dp(46),1));return b;}
    private void load(){
        if(active||closed)return;
        usage=new BatteryUsage();loadLocal();
        ShizukuUsage.State s=ShizukuUsage.state(this);
        if(s==ShizukuUsage.State.NEEDS_PERMISSION){
            status.setText("Autorize o Shizuku para consultar o consumo.");
            try{Shizuku.requestPermission(46);}catch(RuntimeException e){status.setText("Não foi possível solicitar autorização.");}
            return;
        }
        if(s!=ShizukuUsage.State.AUTHORIZED){status.setText(s.label+" · consumo indisponível.");return;}
        status.setText("Consultando estimativas via Shizuku…");
        operate(remote->{String value=remote.readBattery();return value;}, result->{
            usage=BatteryUsage.decode(result);loadLocal();
            status.setText(usage.available && denominator>0?"% = participação no CPU estimado dos apps listados, em bateria, no período do Android. "+(usage.wifiInvalid?"Wi-Fi inválido detectado; não incluído.":"Não representa consumo total."):"Estimativa indisponível neste relatório do Android.");
        });
    }
    private boolean protectedApp(ApplicationInfo app) {
        if(app.packageName.equals(getPackageName()) || app.packageName.equals("com.google.android.projection.gearhead") ||
            app.packageName.toLowerCase(Locale.ROOT).contains("shizuku") || app.packageName.equals("com.google.android.gms"))return true;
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
        for(ApplicationInfo ai:pm.getInstalledApplications(0))uidCount.merge(ai.uid,1,Integer::sum);
        for(ApplicationInfo ai:pm.getInstalledApplications(0)){
            if((ai.flags&(ApplicationInfo.FLAG_SYSTEM|ApplicationInfo.FLAG_UPDATED_SYSTEM_APP))!=0)continue;
            Entry e=new Entry();e.pkg=ai.packageName;e.uid=ai.uid;e.enabled=ai.enabled;e.name=ai.packageName;try{e.name=ai.loadLabel(pm).toString();}catch(RuntimeException ignored){}
            e.protectedApp=protectedApp(ai);e.cpu=uidCount.getOrDefault(e.uid,0)==1?usage.cpu.get(e.uid):null;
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
        for(Entry e:apps)if(e.name.toLowerCase(Locale.ROOT).contains(q)||e.pkg.toLowerCase(Locale.ROOT).contains(q))filtered.add(e);
        adapter.notifyDataSetChanged();updateButtons();
    }
    private void updateButtons(){
        count.setText(selected.size()+" selecionados");all.setEnabled(!active&&!filtered.isEmpty());refresh.setEnabled(!active);
        boolean can= !active && !selected.isEmpty() && ShizukuUsage.state(this)==ShizukuUsage.State.AUTHORIZED;
        boolean hasEnabled=false,hasDisabled=false;
        for(Entry e:apps)if(selected.contains(e.pkg)){if(e.enabled)hasEnabled=true;else hasDisabled=true;}
        stop.setEnabled(can&&hasEnabled);disable.setEnabled(can&&hasEnabled);enable.setEnabled(can&&hasDisabled);
    }
    private void confirm(int action){
        List<String> pkgs=new ArrayList<>();List<String> names=new ArrayList<>();
        for(Entry e:apps)if(selected.contains(e.pkg)&&!e.protectedApp&&e.enabled==(action!=BatteryControlService.ENABLE)){pkgs.add(e.pkg);names.add(e.name);}
        if(pkgs.isEmpty())return;
        String title=action==BatteryControlService.STOP?"Forçar parada":action==BatteryControlService.DISABLE?"Desabilitar":"Habilitar";
        new AlertDialog.Builder(this).setTitle(title+" ("+pkgs.size()+")")
            .setMessage(String.join(", ",names)+"\n\n"+(action==BatteryControlService.DISABLE?"Apps ficam indisponíveis até serem habilitados novamente; notificações e widgets podem parar.":action==BatteryControlService.STOP?"As atividades e notificações podem parar; abrir o app novamente poderá retomá-las.":"Os apps voltarão a ficar disponíveis."))
            .setNegativeButton("Cancelar",null).setPositiveButton("Confirmar",(d,w)->{
                if(ShizukuUsage.state(this)!=ShizukuUsage.State.AUTHORIZED)return;
                List<String> checked=new ArrayList<>();
                for(String pkg:pkgs)try{if(!protectedApp(getPackageManager().getApplicationInfo(pkg,0)))checked.add(pkg);}catch(PackageManager.NameNotFoundException ignored){}
                status.setText("Executando "+title+" via Shizuku…");
                operate(remote->{StringBuilder out=new StringBuilder();for(String pkg:checked){
                    if(Thread.currentThread().isInterrupted()||ShizukuUsage.state(this)!=ShizukuUsage.State.AUTHORIZED)break;
                    out.append(pkg).append(": ").append(remote.control(pkg,action)).append('\n');
                }return out.toString();},result->{
                    selected.clear();loadLocal();status.setText("Operação concluída; estado atualizado. Atualize o consumo após um período de uso.");
                    new AlertDialog.Builder(this).setTitle("Resultado").setMessage(result.isEmpty()?"Sem confirmação; confira as configurações.":result).setPositiveButton("Fechar",null).show();
                });
            }).show();
    }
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
            CheckBox check=new CheckBox(BatteryAppsActivity.this);check.setContentDescription("Selecionar "+e.name);check.setChecked(selected.contains(e.pkg));check.setEnabled(!e.protectedApp&&!active);
            check.setOnCheckedChangeListener((b,c)->{if(c)selected.add(e.pkg);else selected.remove(e.pkg);updateButtons();});top.addView(check);
            TextView name=label(e.name,14,Color.WHITE,true);name.setMaxLines(2);name.setMinLines(2);box.addView(name);
            Double share=BatteryUsage.share(e.cpu,denominator);int color=share==null?SUB:share>=20?0xffff6666:share>=8?0xffffcb59:GREEN;
            box.addView(label(share==null?"—":String.format(Locale.getDefault(),"%.1f%%",share),23,color,true));
            ProgressBar bar=new ProgressBar(BatteryAppsActivity.this,null,android.R.attr.progressBarStyleHorizontal);bar.setMax(1000);bar.setProgress(share==null?0:(int)Math.round(share*10));bar.setProgressTintList(ColorStateList.valueOf(color));box.addView(bar,new LinearLayout.LayoutParams(-1,dp(8)));
            box.addView(label(e.protectedApp?"Protegido":!e.enabled?"Desabilitado":share==null?"Sem estimativa":share>=20?"Alto":share>=8?"Moderado":"Baixo",12,SUB,false));
            return box;
        }
    }
}
