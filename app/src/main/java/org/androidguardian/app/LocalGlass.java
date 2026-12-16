package org.androidguardian.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;

/** Only decorative regions are sampled. All values and actions are native views. */
final class LocalGlass {
    private final Activity a;
    private final int theme,accent,base;
    final LinearLayout body;
    final TextView title,server,dump,diagnostic;
    private final int amber=0xffffce61;
    LocalGlass(Activity activity){
        a=activity;
        int style=a.getSharedPreferences("guardian_ui",0).getInt("appearance",GuardianPanel.FIRST);
        theme=GuardianPanel.index(GuardianPanel.upgrade(style));
        accent=new int[]{0xff64ffb4,0xff67dfff,0xffdab5ff}[theme];
        base=new int[]{0xff00190f,0xff051529,0xff120b25}[theme];
        LinearLayout root=column();
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{mix(0.13f),base,0xff03060c,base}));
        root.setOnApplyWindowInsetsListener((v,w)->{
            Insets i=w.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
            v.setPadding(i.left+dp(12),i.top+dp(6),i.right+dp(12),i.bottom);return w;
        });
        LinearLayout top=row();
        root.addView(top);
        icon(top,"‹","Voltar",a::finish);
        TextView name=text("Modo independente",20,true);
        name.setGravity(Gravity.CENTER);top.addView(name,weight());
        icon(top,"ⓘ","Sobre o modo independente",()->new AlertDialog.Builder(a)
            .setTitle("Modo independente")
            .setMessage("O Guardian mantém funções básicas sem o Shizuku. DUMP permite ler diagnósticos dos serviços Android. O Guardian limita a consulta à acessibilidade e mantém os dados neste aparelho. A autorização vale para este aplicativo e perfil enquanto o Android a mantiver. Uma leitura válida não garante vigilância contínua em repouso.")
            .setPositiveButton("Fechar",null).show());
        ScrollView scroll=new ScrollView(a);
        body=column();scroll.addView(body);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        a.setContentView(root);root.requestApplyInsets();
        WindowInsetsController controller=a.getWindow().getInsetsController();
        if(controller!=null)controller.setSystemBarsAppearance(0,WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS|WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS);

        Bitmap sheet=BitmapFactory.decodeResource(a.getResources(),new int[]{
            R.drawable.guardian_local_0,R.drawable.guardian_local_1,R.drawable.guardian_local_2}[theme]);
        int[] rect=new int[][]{{0,108,910,398},{450,98,460,389},{0,110,910,303}}[theme];
        ImageView art=new ImageView(a);
        art.setImageBitmap(Bitmap.createBitmap(sheet,rect[0],rect[1],rect[2],rect[3]));
        art.setAdjustViewBounds(true);art.setMaxHeight(dp(190));
        art.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        title=text("",25,true);title.setGravity(Gravity.CENTER);title.setAccessibilityHeading(true);
        if(theme==1){
            LinearLayout hero=row();hero.setBackground(glass(false,20));
            hero.addView(title,weight());hero.addView(art,weight());place(body,hero);
        }else{
            body.addView(art,-1,-2);place(body,title);
        }
        boolean wide=a.getResources().getConfiguration().screenWidthDp>=360 &&
            a.getResources().getConfiguration().fontScale<=1.12f;
        LinearLayout group=theme==0?card(body):body;
        LinearLayout pair=theme==2&&wide?row():group;
        if(pair!=group)place(body,pair);
        server=status(pair,"Shizuku",1,pair!=group);
        dump=status(pair,"Permissão DUMP",2,pair!=group);
        diagnostic=status(group,"Diagnóstico local",3,false);
    }
    private int dp(int n){return Math.round(n*a.getResources().getDisplayMetrics().density);}
    private int mix(float f){return Color.rgb(
        Math.round(Color.red(base)*(1-f)+Color.red(accent)*f),
        Math.round(Color.green(base)*(1-f)+Color.green(accent)*f),
        Math.round(Color.blue(base)*(1-f)+Color.blue(accent)*f));}
    private GradientDrawable glass(boolean bright,int radius){
        int[] colors=bright?new int[]{Color.WHITE,accent,mix(.76f),accent}:
            new int[]{mix(.32f),mix(.1f),base,mix(.18f)};
        GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,colors);
        g.setCornerRadius(dp(radius));g.setStroke(dp(1),bright?Color.WHITE:mix(.56f));return g;
    }
    private LinearLayout column(){LinearLayout l=new LinearLayout(a);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(a);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private LinearLayout.LayoutParams weight(){return new LinearLayout.LayoutParams(0,-2,1);}
    private void place(LinearLayout parent,View child){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,dp(5),0,dp(5));parent.addView(child,p);
    }
    TextView text(String s,int size,boolean bold){
        TextView t=new TextView(a);t.setText(s);t.setTextSize(size);t.setTextColor(bold?Color.WHITE:0xffdce6ef);
        if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);t.setPadding(dp(4),dp(3),dp(4),dp(3));return t;
    }
    private void icon(LinearLayout parent,String glyph,String label,Runnable action){
        Button b=control(glyph,false,action);b.setTextSize(23);b.setPadding(0,0,0,0);
        b.setContentDescription(label);parent.addView(b,dp(48),dp(48));
    }
    private Button control(String label,boolean primary,Runnable action){
        Button b=new Button(a);b.setAllCaps(false);b.setText(label);b.setTextSize(16);
        b.setTypeface(Typeface.DEFAULT_BOLD);b.setMinHeight(dp(50));b.setPadding(dp(14),dp(9),dp(14),dp(9));
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x44ffffff),glass(primary,28),null));
        b.setTextColor(new ColorStateList(new int[][]{{-android.R.attr.state_enabled},{}},
            new int[]{primary?0xff37424c:0xffa9b0bc,primary?0xff060d15:Color.WHITE}));
        b.setOnClickListener(v->action.run());return b;
    }
    Button button(LinearLayout parent,String label,boolean primary,Runnable action){
        Button b=control(label,primary,action);place(parent,b);return b;
    }
    private LinearLayout card(LinearLayout parent){
        LinearLayout l=column();l.setBackground(glass(false,18));l.setPadding(dp(10),dp(7),dp(10),dp(7));place(parent,l);return l;
    }
    private TextView status(LinearLayout parent,String label,int number,boolean paired){
        LinearLayout line=row();
        if(theme!=0)line.setBackground(glass(false,18));
        line.setPadding(dp(7),dp(5),dp(7),dp(5));
        if(paired){
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-1,1);
            if(number==1)p.setMarginEnd(dp(7));parent.addView(line,p);
        }else place(parent,line);
        if(theme==1){
            TextView step=text(String.valueOf(number),18,true);step.setGravity(Gravity.CENTER);
            step.setBackground(glass(false,20));line.addView(step,dp(36),dp(36));
        }
        LinearLayout labels=column();line.addView(labels,weight());
        labels.addView(text(label,16,true));
        TextView value=text("",14,false);labels.addView(value);return value;
    }
    LinearLayout section(String label){
        LinearLayout content=column();
        Button toggle=button(body,label+"   ›",false,()->{});
        toggle.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        toggle.setOnClickListener(v->{
            boolean open=content.getVisibility()!=View.VISIBLE;
            content.setVisibility(open?View.VISIBLE:View.GONE);
            toggle.setText(label+(open?"   ⌄":"   ›"));
            toggle.setStateDescription(open?"Expandido":"Recolhido");
        });
        content.setVisibility(View.GONE);content.setBackground(glass(false,18));
        content.setPadding(dp(10),dp(8),dp(10),dp(8));place(body,content);return content;
    }
    private void value(TextView t,String s,int color){
        String msg="●  "+s;
        if(!msg.contentEquals(t.getText()))t.setText(msg);
        if(t.getCurrentTextColor()!=color)t.setTextColor(color);
    }
    void update(ShizukuUsage.State state,boolean has,boolean enabled){
        boolean ready=state==ShizukuUsage.State.AUTHORIZED;
        String heading=has&&enabled?"Uso local habilitado":ready?"Shizuku autorizado":"Proteção básica";
        if(!heading.contentEquals(title.getText()))title.setText(heading);
        value(server,state==ShizukuUsage.State.NEEDS_PERMISSION?"Conectado · Falta autorizar":state.label,ready?accent:amber);
        value(dump,has?"Concedida":"Não concedida",has?accent:amber);
        int last=LocalDiagnosticAccess.lastReading(a);
        value(diagnostic,!has?"Aguardando permissão":!enabled?"Uso local pausado":LocalDiagnosticAccess.status(a),
            !has||!enabled||last==0?amber:last>0?accent:0xffff9090);
    }
}
