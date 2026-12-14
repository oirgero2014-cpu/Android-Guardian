package org.androidguardian.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.util.*;

/** On-device special-access inventory: watch choices, safe settings links and observed state. */
public final class SpecialAccessActivity extends Activity {
    static final String EXTRA_TYPE="special_access_type";
    private GuardianToolScreen ui;
    private LinearLayout list;
    private TextView summary;
    private SpecialAccessType type=SpecialAccessType.NOTIFICATION;
    private AppInventory.IconLoader icons;
    @Override public void onCreate(Bundle saved){
        super.onCreate(saved);
        type=SpecialAccessType.from(saved==null?getIntent().getStringExtra(EXTRA_TYPE):saved.getString(EXTRA_TYPE));
        ui=new GuardianToolScreen(this,"Vigilância de permissões","Selecione acessos atualmente concedidos que deseja acompanhar. O Guardian não concede, revoga nem lê conteúdo de notificações.");
        icons=new AppInventory.IconLoader(this,40);
        Spinner spinner=new Spinner(this);spinner.setContentDescription("Tipo de permissão especial");
        ArrayAdapter<String> options=new ArrayAdapter<String>(this,android.R.layout.simple_spinner_item,new String[]{SpecialAccessType.NOTIFICATION.title,SpecialAccessType.ADMIN.title}){
            @Override public View getView(int position,View convert,android.view.ViewGroup parent){View v=super.getView(position,convert,parent);if(v instanceof TextView)((TextView)v).setTextColor(ui.foreground);return v;}
        };
        options.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);spinner.setAdapter(options);spinner.setSelection(type.ordinal());ui.body.addView(spinner,new LinearLayout.LayoutParams(-1,ui.dp(48)));
        summary=ui.text("",14,true);ui.body.addView(summary);
        ui.button(ui.body,"Atualizar lista",true,this::refresh);
        ui.button(ui.body,"Abrir configurações do Android",false,this::openSettings);
        ui.button(ui.body,"ⓘ Como funciona a vigilância",false,()->new AlertDialog.Builder(this).setTitle("Acompanhamento local")
            .setMessage("A consulta observa a lista de configuração ou os administradores ativos no perfil atual. Uma autorização presente não comprova funcionamento. O Guardian Watch precisa estar ativo para avisar em segundo plano. Se o Android não fornecer a lista, o estado fica indisponível, sem presumir falha. Nenhum acesso será restaurado automaticamente.")
            .setPositiveButton("Entendi",null).show());
        list=new LinearLayout(this);list.setOrientation(LinearLayout.VERTICAL);ui.body.addView(list);
        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
            public void onItemSelected(AdapterView<?> p,View v,int position,long id){type=SpecialAccessType.values()[position];refresh();}
            public void onNothingSelected(AdapterView<?> p){}
        });
    }
    @Override protected void onResume(){super.onResume();if(list!=null)refresh();}
    @Override protected void onSaveInstanceState(Bundle out){out.putString(EXTRA_TYPE,type.key);super.onSaveInstanceState(out);}
    @Override protected void onDestroy(){if(icons!=null)icons.close();super.onDestroy();}
    private void openSettings(){
        try{startActivity(new Intent(type==SpecialAccessType.NOTIFICATION?Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS:Settings.ACTION_SECURITY_SETTINGS));}
        catch(RuntimeException e){Toast.makeText(this,"Configurações indisponíveis neste aparelho.",Toast.LENGTH_SHORT).show();}
    }
    private void refresh(){
        if(list==null)return;
        Set<String> configured=SpecialAccessData.read(this,type), selected=SpecialAccessData.selected(this,type);
        setSummary(configured,selected);
        list.removeAllViews();
        Set<String> entries=SpecialAccessData.inventory(configured,selected);
        if(entries.isEmpty()){
            list.addView(ui.text(configured==null?"Consulta indisponível. Revise a permissão nas configurações do Android.":"Nenhum acesso deste tipo foi encontrado na consulta.",14,false));return;
        }
        final SpecialAccessType current=type;
        for(String component:entries){
            String pkg=component.substring(0,component.indexOf('/'));
            String name=pkg;try{name=String.valueOf(getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(pkg,0)));}catch(RuntimeException|PackageManager.NameNotFoundException ignored){}
            LinearLayout card=ui.card(list);
            LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);card.addView(row);
            ImageView image=new ImageView(this);image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);row.addView(image,new LinearLayout.LayoutParams(ui.dp(40),ui.dp(40)));icons.bind(image,pkg);
            LinearLayout words=new LinearLayout(this);words.setOrientation(LinearLayout.VERTICAL);words.setPadding(ui.dp(8),0,0,0);row.addView(words,new LinearLayout.LayoutParams(0,-2,1));
            words.addView(ui.text(name,17,true));
            TextView id=ui.text(component,12,false);id.setTextColor(ui.muted);id.setTextIsSelectable(true);words.addView(id);
            SpecialAccessData.State state=SpecialAccessData.state(configured,component);
            TextView stateLabel=ui.text(state==SpecialAccessData.State.PRESENT?"Presente na consulta":state==SpecialAccessData.State.ABSENT?"Ausente na consulta":"Estado indisponível",14,true);
            stateLabel.setTextColor(state==SpecialAccessData.State.PRESENT?ui.green:state==SpecialAccessData.State.ABSENT?(ui.light?0xff9a3326:0xffffa691):ui.muted);card.addView(stateLabel);
            CheckBox watch=new CheckBox(this);watch.setText("Vigiar este acesso");watch.setTextColor(ui.foreground);watch.setMinHeight(ui.dp(48));watch.setButtonTintList(android.content.res.ColorStateList.valueOf(ui.green));
            watch.setChecked(selected.contains(component));watch.setEnabled(state==SpecialAccessData.State.PRESENT||watch.isChecked());card.addView(watch);
            watch.setOnCheckedChangeListener((button,checked)->{
                if(!SpecialAccessData.change(this,current,component,checked)){Toast.makeText(this,"Estado mudou ou não foi possível salvar. Atualize a lista.",Toast.LENGTH_LONG).show();refresh();return;}
                GuardianMonitorService.onSpecialAccessSelectionChanged();
                refresh();
            });
        }
    }
    private void setSummary(Set<String> configured,Set<String> selected){
        summary.setText((configured==null?"Consulta indisponível":configured.size()+" presentes")+" · "+selected.size()+" selecionados\n"+(GuardianMonitorService.active?"Guardian Watch monitorando quando o Android permitir.":"Guardian Watch parado. Inicie-o para receber alertas."));
    }
}
