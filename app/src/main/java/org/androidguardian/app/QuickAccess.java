package org.androidguardian.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import java.util.*;

/** User-selected launcher shortcuts, local to this Android profile. No elevated privileges. */
final class QuickAccess {
    private static final String PREFS = "guardian_quick_access";
    static final class Entry {
        final String name, pkg;
        Entry(String name, String pkg) { this.name=name; this.pkg=pkg; }
    }
    static Set<String> selected(Context context) {
        return new LinkedHashSet<>(context.getSharedPreferences(PREFS,Context.MODE_PRIVATE)
            .getStringSet("packages", Collections.emptySet()));
    }
    private static boolean save(Context context, Set<String> selection) {
        return context.getSharedPreferences(PREFS,Context.MODE_PRIVATE).edit().putStringSet("packages",selection).commit();
    }
    static String name(Context context, String pkg) {
        try { return context.getPackageManager().getApplicationLabel(context.getPackageManager().getApplicationInfo(pkg,0)).toString(); }
        catch (PackageManager.NameNotFoundException | RuntimeException e) { return pkg; }
    }
    static List<Entry> saved(Context context) {
        List<Entry> result=new ArrayList<>();
        for(String pkg:selected(context)) result.add(new Entry(name(context,pkg),pkg));
        result.sort(Comparator.comparing((Entry e)->e.name.toLowerCase(Locale.ROOT)).thenComparing(e->e.pkg));
        return result;
    }
    static List<Entry> available(Context context) {
        PackageManager pm=context.getPackageManager();
        Map<String,Entry> map=new LinkedHashMap<>();
        Intent launcher=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        for(ResolveInfo resolve:pm.queryIntentActivities(launcher,0)) {
            if(resolve.activityInfo==null)continue;
            String pkg=resolve.activityInfo.packageName;
            if(pkg.equals(context.getPackageName()) || map.containsKey(pkg))continue;
            if(pm.getLaunchIntentForPackage(pkg)!=null)map.put(pkg,new Entry(name(context,pkg),pkg));
        }
        // Keep unavailable saved shortcuts visible so they can be removed explicitly.
        for(Entry entry:saved(context))map.putIfAbsent(entry.pkg,entry);
        List<Entry> result=new ArrayList<>(map.values());
        result.sort(Comparator.comparing((Entry e)->e.name.toLowerCase(Locale.ROOT)).thenComparing(e->e.pkg));
        return result;
    }
    static boolean launch(Activity activity,String pkg) {
        if(!selected(activity).contains(pkg))return false;
        try {
            Intent intent=activity.getPackageManager().getLaunchIntentForPackage(pkg);
            if(intent==null)throw new IllegalStateException("No launcher activity");
            activity.startActivity(intent);
            return true;
        }catch(RuntimeException e){
            Toast.makeText(activity,"Aplicativo indisponível neste perfil. Você pode remover o atalho.",Toast.LENGTH_LONG).show();
            return false;
        }
    }
    static boolean remove(Context context,String pkg) {
        return save(context,QuickAccessModel.update(selected(context),Collections.singleton(pkg),false));
    }
    private static int dp(Context c,int n){return Math.round(c.getResources().getDisplayMetrics().density*n);}
    private static Drawable icon(Activity activity,String pkg){
        try{return activity.getPackageManager().getApplicationIcon(pkg);}
        catch(PackageManager.NameNotFoundException | RuntimeException ignored){return activity.getDrawable(android.R.drawable.sym_def_app_icon);}
    }
    static void showSelector(Activity activity,List<Entry> all,Runnable changed){
        LinearLayout root=new LinearLayout(activity);root.setOrientation(LinearLayout.VERTICAL);
        int margin=dp(activity,16);root.setPadding(margin,margin,margin,margin);
        TextView explanation=new TextView(activity);
        explanation.setText("Escolha os aplicativos que deseja abrir pelo Guardian. Os atalhos são salvos apenas neste perfil.");
        root.addView(explanation,new LinearLayout.LayoutParams(-1,-2));
        EditText search=new EditText(activity);search.setHint("Buscar nome ou pacote");search.setSingleLine(true);
        root.addView(search,new LinearLayout.LayoutParams(-1,-2));
        LinearLayout actions=new LinearLayout(activity);
        Button select=new Button(activity);select.setAllCaps(false);select.setText("Marcar resultados");
        Button deselect=new Button(activity);deselect.setAllCaps(false);deselect.setText("Desmarcar resultados");
        actions.addView(select,new LinearLayout.LayoutParams(0,-2,1));actions.addView(deselect,new LinearLayout.LayoutParams(0,-2,1));
        root.addView(actions,new LinearLayout.LayoutParams(-1,-2));
        TextView count=new TextView(activity);root.addView(count,new LinearLayout.LayoutParams(-1,-2));
        ListView list=new ListView(activity);root.addView(list,new LinearLayout.LayoutParams(-1,0,1));
        List<Entry> visible=new ArrayList<>();
        Set<String> chosen=selected(activity);
        class SelectionAdapter extends BaseAdapter {
            @Override public int getCount(){return visible.size();}
            @Override public Object getItem(int pos){return visible.get(pos);}
            @Override public long getItemId(int pos){return pos;}
            @Override public View getView(int pos,View old,ViewGroup parent){
                Entry e=visible.get(pos);
                LinearLayout row=new LinearLayout(activity);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(0,dp(activity,5),0,dp(activity,5));
                ImageView image=new ImageView(activity);image.setImageDrawable(icon(activity,e.pkg));image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
                row.addView(image,new LinearLayout.LayoutParams(dp(activity,40),dp(activity,40)));
                CheckBox box=new CheckBox(activity);box.setText(e.name+"\n"+e.pkg);box.setTextSize(14);box.setChecked(chosen.contains(e.pkg));
                box.setPadding(dp(activity,8),0,0,0);row.addView(box,new LinearLayout.LayoutParams(0,-2,1));
                box.setOnCheckedChangeListener((v,checked)->{
                    Set<String> next=QuickAccessModel.update(chosen,Collections.singleton(e.pkg),checked);
                    if(save(activity,next)){chosen.clear();chosen.addAll(next);count.setText(chosen.size()+" selecionados · "+visible.size()+" resultados");}
                    else {Toast.makeText(activity,"Não foi possível salvar.",Toast.LENGTH_SHORT).show();notifyDataSetChanged();}
                });
                return row;
            }
        }
        SelectionAdapter adapter=new SelectionAdapter();list.setAdapter(adapter);
        Runnable refresh=()->{
            visible.clear();
            for(Entry e:all)if(QuickAccessModel.matches(e.name,e.pkg,search.getText().toString()))visible.add(e);
            adapter.notifyDataSetChanged();count.setText(chosen.size()+" selecionados · "+visible.size()+" resultados");
        };
        java.util.function.Consumer<Boolean> bulk=mark->{
            List<String> packages=new ArrayList<>();for(Entry e:visible)packages.add(e.pkg);
            Set<String> next=QuickAccessModel.update(chosen,packages,mark);
            if(save(activity,next)){chosen.clear();chosen.addAll(next);refresh.run();}
            else Toast.makeText(activity,"Não foi possível salvar.",Toast.LENGTH_SHORT).show();
        };
        select.setOnClickListener(v->bulk.accept(true));deselect.setOnClickListener(v->bulk.accept(false));
        search.addTextChangedListener(new TextWatcher(){
            @Override public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            @Override public void onTextChanged(CharSequence s,int start,int before,int count){refresh.run();}
            @Override public void afterTextChanged(Editable e){}
        });
        refresh.run();
        AlertDialog dialog=new AlertDialog.Builder(activity).setTitle("Editar atalhos")
            .setView(root).setPositiveButton("Concluir",null).create();
        dialog.setOnDismissListener(d->changed.run());
        dialog.show();
        if(dialog.getWindow()!=null)dialog.getWindow().setLayout(-1,(int)(activity.getResources().getDisplayMetrics().heightPixels*0.84f));
    }
    static void showAll(Activity activity,Runnable edit){
        List<Entry> entries=saved(activity);
        if(entries.isEmpty()){edit.run();return;}
        String[] labels=new String[entries.size()];
        for(int i=0;i<labels.length;i++)labels[i]=entries.get(i).name;
        new AlertDialog.Builder(activity).setTitle("Abrir aplicativo")
            .setItems(labels,(d,i)->launch(activity,entries.get(i).pkg))
            .setNeutralButton("Editar atalhos",(d,w)->edit.run()).setNegativeButton("Fechar",null).show();
    }
}
