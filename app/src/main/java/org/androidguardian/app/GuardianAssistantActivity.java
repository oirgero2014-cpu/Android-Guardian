package org.androidguardian.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.InputType;
import android.view.Gravity;
import android.view.WindowInsets;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Monochrome chat, separate from the approved home and AutoCAR. */
public final class GuardianAssistantActivity extends Activity {
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final java.util.ArrayList<JSONObject> history=new java.util.ArrayList<>();
    private LinearLayout messages;private ScrollView scroll;private EditText input;
    private TextView status;private Button send;private SharedPreferences prefs;
    private String token="";private boolean busy,closed,consented;
    private int dp(int n){return NxGlass.dp(this,n);}
    private GradientDrawable surface(boolean light,int radius){
        GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,light?new int[]{0xff4a5058,0xff25282d,0xff353a42}:new int[]{0xff24272c,0xff090a0c,0xff1b1e22});
        g.setCornerRadius(dp(radius));g.setStroke(dp(1),light?0xffeeeeee:0xff697079);return g;
    }
    private TextView text(LinearLayout parent,String value,int size,boolean bold){
        TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(Color.WHITE);t.setPadding(0,dp(5),0,dp(5));
        if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);parent.addView(t,-1,-2);return t;
    }
    private Button button(LinearLayout parent,String label,Runnable action){
        Button b=new Button(this);b.setText(label);b.setAllCaps(false);b.setTextColor(Color.WHITE);b.setMinHeight(dp(48));b.setBackgroundTintList(null);
        b.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x44ffffff),surface(true,16),null));
        b.setOnClickListener(v->action.run());LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(6);parent.addView(b,p);return b;
    }
    @Override protected void onCreate(Bundle saved){
        super.onCreate(saved);prefs=getSharedPreferences("guardian_assistant",MODE_PRIVATE);
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff050608,0xff191b1f,0xff000000}));
        root.setOnApplyWindowInsetsListener((v,i)->{android.graphics.Insets bars=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());android.graphics.Insets ime=i.getInsets(WindowInsets.Type.ime());v.setPadding(bars.left+dp(12),bars.top+dp(6),bars.right+dp(12),Math.max(bars.bottom,ime.bottom)+dp(6));return i;});
        button(root,"‹  Android Guardian",this::finish);
        text(root,"Assistente Guardian",25,true);
        status=text(root,"",13,false);
        LinearLayout tools=new LinearLayout(this);tools.setOrientation(LinearLayout.HORIZONTAL);root.addView(tools,-1,-2);
        Button config=button(tools,"Conectar IA",this::configure);config.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
        Button nav=button(tools,"Abrir painel",this::suggestPanels);nav.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
        scroll=new ScrollView(this);scroll.setFillViewport(true);messages=new LinearLayout(this);messages.setOrientation(LinearLayout.VERTICAL);scroll.addView(messages);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        bubble("Guardian","Olá! Pergunte sobre as funções, benefícios, riscos ou como investigar uma falha. Não altero configurações nem acesso seus dados automaticamente.");
        input=new EditText(this);input.setTextColor(Color.WHITE);input.setHintTextColor(0xffb9bec6);input.setHint("Pergunte ao Guardian…");input.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE);input.setMaxLines(4);input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(GuardianAssistantPolicy.MAX_MESSAGE)});input.setPadding(dp(12),dp(8),dp(12),dp(8));input.setBackground(surface(false,18));root.addView(input,-1,-2);
        send=button(root,"Enviar",this::submit);
        refreshStatus();setContentView(root);root.requestApplyInsets();
    }
    private void refreshStatus(){status.setText(prefs.getString("endpoint","").isEmpty()?"Ajuda local por regras • IA online não configurada":"Servidor configurado • conexão ainda depende de teste");}
    private void bubble(String who,String msg){
        LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);card.setPadding(dp(12),dp(8),dp(12),dp(8));card.setBackground(surface(who.equals("Você"),18));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,dp(6),0,dp(6));messages.addView(card,p);
        text(card,who,13,true);text(card,msg,16,false).setTextIsSelectable(true);
        scroll.post(()->scroll.fullScroll(ScrollView.FOCUS_DOWN));
    }
    private void configure(){
        if(busy){Toast.makeText(this,"Aguarde a resposta atual.",Toast.LENGTH_SHORT).show();return;}
        LinearLayout fields=new LinearLayout(this);fields.setOrientation(LinearLayout.VERTICAL);fields.setPadding(dp(18),dp(8),dp(18),dp(8));
        text(fields,"Use somente o servidor HTTPS de confiança do Guardian. Nunca cole uma chave de API de provedor.",14,false);
        EditText endpoint=new EditText(this);endpoint.setHint("URL HTTPS do endpoint");endpoint.setSingleLine(true);endpoint.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI);endpoint.setText(prefs.getString("endpoint",""));fields.addView(endpoint);
        Spinner protocol=new Spinner(this);String[] labels={"API Guardian (answer)","Chat Completions","Responses"};ArrayAdapter<String> a=new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,labels);protocol.setAdapter(a);protocol.setSelection(prefs.getInt("protocol",0));fields.addView(protocol);
        EditText model=new EditText(this);model.setHint("Modelo (se exigido pelo servidor)");model.setSingleLine(true);model.setText(prefs.getString("model",""));fields.addView(model);
        EditText key=new EditText(this);key.setHint("Token de sessão do servidor (opcional)");key.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);fields.addView(key);
        AlertDialog d=new AlertDialog.Builder(this).setTitle("Conectar serviço de IA").setView(fields).setNegativeButton("Cancelar",null).setPositiveButton("Salvar",null).create();
        d.setOnShowListener(v->d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(b->{
            String url=GuardianAssistantPolicy.validateEndpoint(endpoint.getText().toString());
            if(url==null){endpoint.setError("Informe um endpoint HTTPS válido do seu servidor.");return;}
            String session=key.getText().toString().trim();if(session.contains("\n")||session.contains("\r")){key.setError("Token inválido");return;}
            if(protocol.getSelectedItemPosition()!=0&&model.getText().toString().trim().isEmpty()){model.setError("Informe o modelo do servidor");return;}
            prefs.edit().putString("endpoint",url).putInt("protocol",protocol.getSelectedItemPosition()).putString("model",model.getText().toString().trim()).apply();
            token=session;history.clear();consented=false;refreshStatus();d.dismiss();
        }));d.show();
    }
    private void suggestPanels(){
        new AlertDialog.Builder(this).setTitle("Abrir painel do Guardian?")
            .setItems(new String[]{"Guardian Watch — acessibilidade, Shizuku e ADB","AutoCAR — áudio e volume"},(d,i)->new AlertDialog.Builder(this)
                .setTitle("Confirmar abertura").setMessage("Somente abre o painel. Nenhuma autorização será alterada.")
                .setNegativeButton("Cancelar",null).setPositiveButton("Abrir",(x,y)->{
                    Intent intent=i==0?new Intent(this,MainActivity.class).setAction(MainActivity.OPEN_WATCH):new Intent(this,CarMicActivity.class);
                    startActivity(intent);
                }).show()).setNegativeButton("Cancelar",null).show();
    }
    private void submit(){
        if(busy)return;String msg=input.getText().toString().trim();if(!GuardianAssistantPolicy.validMessage(msg))return;
        String endpoint=prefs.getString("endpoint","");
        if(endpoint.isEmpty()){input.setText("");bubble("Você",msg);bubble("Ajuda local",GuardianAssistantPolicy.help(msg));return;}
        if(!consented){new AlertDialog.Builder(this).setTitle("Enviar conversa ao servidor?")
            .setMessage("As mensagens digitadas nesta conversa serão enviadas ao endereço HTTPS configurado. Não serão enviados automaticamente apps, logs, permissões, microfone nem conta Google. Não inclua senhas ou dados pessoais.")
            .setNegativeButton("Cancelar",null).setPositiveButton("Autorizar envio",(d,w)->{consented=true;submit();}).show();return;}
        input.setText("");bubble("Você",msg);
        try{history.add(new JSONObject().put("role","user").put("content",msg));while(history.size()>GuardianAssistantPolicy.MAX_HISTORY)history.remove(0);}catch(Exception ignored){return;}
        JSONArray request=new JSONArray();for(JSONObject item:history)request.put(item);
        String protocol=new String[]{"guardian","chat","responses"}[Math.max(0,Math.min(2,prefs.getInt("protocol",0)))];
        String model=prefs.getString("model",""),session=token;
        busy=true;send.setEnabled(false);status.setText("Consultando servidor de IA…");
        worker.execute(()->{
            String answer;try{answer=GuardianAssistantClient.ask(endpoint,protocol,model,session,request);}
            catch(Exception e){runOnUiThread(()->{if(closed)return;busy=false;send.setEnabled(true);status.setText("IA online indisponível • confirme endereço, modelo e autorização");bubble("Guardian","Não consegui obter uma resposta do servidor. Não houve correção automática.");});return;}
            runOnUiThread(()->{if(closed)return;busy=false;send.setEnabled(true);status.setText("IA online • resposta recebida");
                try{history.add(new JSONObject().put("role","assistant").put("content",answer));}catch(Exception ignored){}
                bubble("IA Guardian",answer);
            });
        });
    }
    @Override protected void onDestroy(){closed=true;worker.shutdownNow();token="";history.clear();super.onDestroy();}
}
