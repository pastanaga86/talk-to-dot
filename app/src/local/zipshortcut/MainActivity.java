package local.nelphone;

import android.app.AlertDialog;
import android.content.*;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.text.TextUtils;
import android.view.*;
import android.widget.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class MainActivity extends PanelActivity {
    static final String OPEN_DOT="local.nelphone.OPEN_DOT";
    private static final String CHAT="com.openai.chatgpt";
    static final int SKY=0xff86d8ff, LILAC=0xffc7a6ff, CORAL=0xffff8978, MINT=0xff80ebcb;
    private static final int INK=0xff080c12, CARD=0xff141922, LINE=0xff293240, SOFT=0xffacb9cc;
    private static final Locale ES=new Locale("es","ES");
    private static final ZoneId MADRID=ZoneId.of("Europe/Madrid");
    private static final LocalTime[] HOURS={LocalTime.of(8,0),LocalTime.of(14,0),LocalTime.of(21,30)};
    private static final String[] ROUTINES={"Plan del día","Revisión","Balance"};
    private final Handler ui=new Handler(Looper.getMainLooper());
    private WidgetSlots slots;
    private SharedPreferences prefs;
    private boolean wide,awake;
    private static final int TODAY=2;
    private int page, gap;
    private final BroadcastReceiver screenOff=new BroadcastReceiver() {
        @Override public void onReceive(Context context,Intent intent) {
            if(Intent.ACTION_SCREEN_OFF.equals(intent.getAction())) {
                page=TODAY;
                if(hasWindowFocus()) render();
            }
        }
    };
    private long deadline, remaining;
    private float downX,downY;
    private TextView battery, time, date, upcoming, routine, focus, focusHint;
    private boolean volumeHeld;
    private boolean dotOpened;

    @Override public boolean onKeyDown(int key,KeyEvent e) {
        if(key!=KeyEvent.KEYCODE_VOLUME_UP) return super.onKeyDown(key,e);
        if(e.getRepeatCount()==0) {
            volumeHeld=true;
            dotOpened=false;
            e.startTracking();
        }
        return true;
    }
    @Override public boolean onKeyLongPress(int key,KeyEvent e) {
        if(key!=KeyEvent.KEYCODE_VOLUME_UP || !volumeHeld) return super.onKeyLongPress(key,e);
        if(!dotOpened) {
            dotOpened=true;
            getWindow().getDecorView().performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            openDot(true);
        }
        return true;
    }
    @Override public boolean onKeyUp(int key,KeyEvent e) {
        if(key!=KeyEvent.KEYCODE_VOLUME_UP) return super.onKeyUp(key,e);
        if(volumeHeld && !dotOpened && !e.isCanceled()) {
            getSystemService(android.media.AudioManager.class).adjustVolume(
                android.media.AudioManager.ADJUST_RAISE,android.media.AudioManager.FLAG_SHOW_UI);
        }
        volumeHeld=false;
        return true;
    }
    private final Runnable ticker=new Runnable() {
        public void run() {
            refresh();
            ui.postDelayed(this,1000-System.currentTimeMillis()%1000);
        }
    };
    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        slots=new WidgetSlots(this);
        prefs=getSharedPreferences("desk",0);
        page=b==null ? TODAY : b.getInt("page",TODAY);
        IntentFilter filter=new IntentFilter(Intent.ACTION_SCREEN_OFF);
        if(Build.VERSION.SDK_INT>=33) registerReceiver(screenOff,filter,Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(screenOff,filter);
        awake=prefs.getBoolean("awake",false);
        deadline=prefs.getLong("end",0);
        remaining=prefs.getLong("remaining",1500000);
        getWindow().getDecorView().setBackgroundColor(INK);
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR);
        if(b==null && OPEN_DOT.equals(getIntent().getAction())) openDot();
    }
    @Override protected void onDestroy() {
        unregisterReceiver(screenOff);
        super.onDestroy();
    }
    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if(Intent.ACTION_MAIN.equals(intent.getAction())) page=TODAY;
        if(OPEN_DOT.equals(intent.getAction())) openDot();
    }
    @Override protected void onSaveInstanceState(Bundle out) {
        out.putInt("page",page);
        super.onSaveInstanceState(out);
    }
    @Override protected void onStart() { super.onStart(); slots.start(); }
    @Override protected void onStop() { slots.stop(); super.onStop(); }
    @Override protected void onActivityResult(int request,int result,Intent data) {
        super.onActivityResult(request,result,data);
        slots.result(request,result);
    }
    @Override protected void onResume() {
        super.onResume();
        render();
        ui.post(ticker);
    }
    @Override protected void onPause() { ui.removeCallbacks(ticker); volumeHeld=false; super.onPause(); }
    @Override public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if(hasFocus) getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY|View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION);
    }
    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        if(event.getActionMasked()==MotionEvent.ACTION_DOWN) { downX=event.getX(); downY=event.getY(); }
        if(event.getActionMasked()==MotionEvent.ACTION_UP && page!=2) {
            float dx=event.getX()-downX, dy=event.getY()-downY;
            if(Math.abs(dx)>dp(65) && Math.abs(dx)>2*Math.abs(dy)) {
                event.setAction(MotionEvent.ACTION_CANCEL);
                super.dispatchTouchEvent(event);
                select((page+(dx<0?1:2))%3);
                return true;
            }
        }
        return super.dispatchTouchEvent(event);
    }
    private void select(int p) {
        page=p;
        render();
    }
    LinearLayout stack(boolean horizontal) {
        LinearLayout l=new LinearLayout(this);
        l.setOrientation(horizontal?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);
        return l;
    }
    private void flex(LinearLayout parent,View child,float weight,int space) {
        boolean h=parent.getOrientation()==LinearLayout.HORIZONTAL;
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(h?0:-1,h?-1:0,weight);
        if(h) lp.leftMargin=space; else lp.topMargin=space;
        parent.addView(child,lp);
    }
    private TextView line(String str,int size,int color,boolean bold) {
        TextView t=text(str,size,color,bold);
        t.setSingleLine();
        t.setEllipsize(TextUtils.TruncateAt.END);
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setIncludeFontPadding(false);
        t.setAutoSizeTextTypeUniformWithConfiguration(Math.min(size,11),size,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        return t;
    }
    private TextView cap(String s,int color) {
        TextView t=line(s,12,color,true);
        t.setLetterSpacing(.10f);
        return t;
    }
    private LinearLayout card(int color) {
        LinearLayout box=stack(false);
        box.setBackground(surface(color,LINE));
        box.setGravity(Gravity.CENTER_VERTICAL);
        int px=dp(wide?14:16);
        box.setPadding(px,dp(9),px,dp(9));
        box.setForeground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x24ffffff),null,surface(Color.WHITE,0)));
        return box;
    }
    void render() {
        wide=getResources().getConfiguration().orientation==Configuration.ORIENTATION_LANDSCAPE;
        gap=dp(10);
        LinearLayout root=stack(false);
        root.setBackgroundColor(INK);
        int side=dp(wide?24:16);
        root.setPadding(side,dp(wide?2:24),side,dp(5));
        root.setKeepScreenOn(awake);
        LinearLayout head=stack(true);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView brand=cap("●  NELPHONE",SKY);
        flex(head,brand,1,0);
        battery=line("",13,SOFT,false);
        head.addView(battery);
        TextView light=line(awake?"Fijo ✓":"Fijar",14,awake?MINT:TEXT,true);
        light.setContentDescription("Mantener pantalla encendida");
        light.setGravity(Gravity.CENTER);
        light.setOnClickListener(v->{
            awake=!awake;
            prefs.edit().putBoolean("awake",awake).apply();
            Toast.makeText(this,awake?"Pantalla encendida mientras ves el panel":"Apagado normal de la pantalla",Toast.LENGTH_SHORT).show();
            render();
        });
        head.addView(light,dp(70),-1);
        TextView settings=line("⚙",25,TEXT,false);
        settings.setGravity(Gravity.CENTER);
        settings.setContentDescription("Personalizar Nelphone");
        settings.setOnClickListener(v->startActivity(new Intent(this,SettingsActivity.class)));
        head.addView(settings,dp(44),-1);
        root.addView(head,-1,dp(46));
        LinearLayout content=stack(page==2 && wide);
        flex(root,content,1,0);
        if(page==0) home(content);
        if(page==1) prompts(content);
        if(page==2) {
            flex(content,slots.panel(0),1,0);
            flex(content,slots.panel(1),1,gap);
        }
        LinearLayout tabs=stack(true);
        tabs.setGravity(Gravity.CENTER);
        String[] labels={"Panel","Consultas","Hoy"};
        for(int i=0;i<3;i++) {
            int p=(i+TODAY)%3;
            TextView t=line((p==page?"●  ":"")+labels[p],14,p==page?SKY:SOFT,p==page);
            t.setSelected(p==page);
            t.setGravity(Gravity.CENTER);
            t.setOnClickListener(v->select(p));
            flex(tabs,t,1,0);
        }
        root.addView(tabs,-1,dp(46));
        setContentView(root);
        refresh();
    }
    private void home(LinearLayout content) {
        LinearLayout hero=stack(wide);
        flex(content,hero,wide?1.32f:1.12f,0);
        LinearLayout clock=stack(false);
        clock.setPadding(dp(6),0,0,dp(6));
        time=line("",wide?90:86,TEXT,false);
        time.setTypeface(Typeface.create("sans-serif-light",Typeface.NORMAL));
        time.setLetterSpacing(-.045f);
        time.setGravity(wide?Gravity.CENTER_VERTICAL:Gravity.CENTER);
        date=line("",19,SOFT,false);
        if(!wide) date.setGravity(Gravity.CENTER);
        flex(clock,time,3,0);
        flex(clock,date,1,0);
        flex(hero,clock,wide?.92f:.82f,0);

        FrameLayout tile=new FrameLayout(this);
        GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff132439,0xff17203a,0xff241a39});
        bg.setCornerRadius(dp(22));
        bg.setStroke(dp(1),0xff334463);
        tile.setBackground(bg);
        tile.setClipToOutline(true);
        tile.setForeground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x22ffffff),null,null));
        tile.addView(new OrbView(this));
        LinearLayout copy=stack(false);
        copy.setPadding(dp(20),dp(15),0,dp(15));
        copy.setGravity(Gravity.CENTER_VERTICAL);
        flex(copy,cap("CHATGPT",SKY),1,0);
        String name=DotSettings.name(this);
        flex(copy,line(name.isEmpty()?"Dot":name,39,TEXT,true),2,0);
        flex(copy,line("Abrir chat  ↗",16,0xffb3dcff,true),1,dp(6));
        tile.addView(copy,new FrameLayout.LayoutParams(dp(145),-1));
        tile.setContentDescription("Abrir Dot en ChatGPT");
        tile.setOnClickListener(v->openDot());
        flex(hero,tile,1,gap);
        LinearLayout grid=stack(wide);
        flex(content,grid,1,gap);
        LinearLayout left=stack(true),right=stack(true);
        flex(grid,left,1,0); flex(grid,right,1,gap);

        LinearLayout next=card(CARD);
        flex(next,cap("PRÓXIMA RUTINA",LILAC),1,0);
        upcoming=line("",30,TEXT,true);
        routine=line("",14,SOFT,false);
        flex(next,upcoming,1.8f,0);
        flex(next,routine,1,0);
        next.setOnClickListener(v->new AlertDialog.Builder(this).setTitle("Rutinas de Dot")
                .setMessage("08:00   Plan del día\n14:00   Revisión de prioridades\n21:30   Balance y plan de mañana\n\nHora de Madrid. El panel calcula la próxima hora con este horario local. Consulta los resúmenes en Dot.")
                .setPositiveButton("Abrir Dot",(d,i)->openDot()).setNegativeButton("Cerrar",null).show());
        flex(left,next,1,0);
        LinearLayout timer=card(CARD);
        flex(timer,cap("ENFOQUE",MINT),1,0);
        focus=line("",30,TEXT,true);
        focusHint=line("",14,SOFT,false);
        flex(timer,focus,1.8f,0);
        flex(timer,focusHint,1,0);
        timer.setOnClickListener(v->toggleTimer());
        timer.setOnLongClickListener(v->{
            new AlertDialog.Builder(this).setTitle("Reiniciar enfoque")
                    .setItems(new String[]{"15 minutos","25 minutos","45 minutos","60 minutos"},(d,i)->{
                        remaining=new int[]{15,25,45,60}[i]*60000L;
                        deadline=0; saveTimer(); refresh();
                    }).show();
            return true;
        });
        flex(left,timer,1,gap);
        link(right,"TAREAS","Todoist",CORAL,"com.todoist","https://app.todoist.com/app/today",0);
        link(right,"AGENDA","Calendario",SKY,"com.google.android.calendar","https://calendar.google.com/calendar/u/0/r/day",gap);
    }
    private void link(LinearLayout row,String tag,String title,int color,String pkg,String url,int margin) {
        LinearLayout link=card(CARD);
        flex(link,cap(tag,color),1,0);
        flex(link,line(title,23,TEXT,true),1.8f,0);
        boolean installed=getPackageManager().getLaunchIntentForPackage(pkg)!=null;
        flex(link,line(installed?"Abrir app  ↗":"Abrir web  ↗",14,SOFT,false),1,0);
        link.setOnClickListener(v->{
            Intent i=getPackageManager().getLaunchIntentForPackage(pkg);
            if(i==null) browse(url); else startActivity(i);
        });
        flex(row,link,1,margin);
    }
    private void saveTimer() {
        prefs.edit().putLong("end",deadline).putLong("remaining",remaining).apply();
    }
    private void toggleTimer() {
        long now=System.currentTimeMillis();
        if(deadline>now) {
            remaining=deadline-now;
            deadline=0;
        } else {
            if(deadline!=0) remaining=1500000;
            deadline=now+remaining;
        }
        saveTimer(); refresh();
    }
    private void refresh() {
        if(battery==null) return;
        BatteryManager bm=getSystemService(BatteryManager.class);
        int level=bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
        battery.setText((bm.isCharging()?"⚡ ":"")+level+" %");
        if(page!=0) return;
        ZonedDateTime now=ZonedDateTime.now(MADRID);
        time.setText(now.format(DateTimeFormatter.ofPattern("HH:mm")));
        String day=now.format(DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM",ES));
        date.setText(Character.toUpperCase(day.charAt(0))+day.substring(1));
        int index=0;
        while(index<HOURS.length && !now.toLocalTime().isBefore(HOURS[index])) index++;
        boolean tomorrow=index==HOURS.length;
        if(tomorrow) index=0;
        upcoming.setText(HOURS[index].toString());
        routine.setText((tomorrow?"Mañana · ":"")+ROUTINES[index]);
        long seconds=(Math.max(0,deadline==0?remaining:deadline-System.currentTimeMillis())+999)/1000;
        focus.setText(String.format(ES,"%02d:%02d",seconds/60,seconds%60));
        focusHint.setText(seconds==0?"Fin · Reiniciar":deadline==0?"▶  Empezar":"Ⅱ  Pausar");
    }

    private void prompts(LinearLayout content) {
        String[][] items={
            {"Plan del día","Consulta Todoist y Google Calendar. ¿Cuál es mi siguiente cita, por dónde empiezo y cuáles son mis tres prioridades de hoy?"},
            {"Reajustar","Revisa lo que queda hoy en Todoist y Google Calendar. ¿Qué cabe todavía? Propón cambios sin mover nada."},
            {"Cerrar el día","Haz balance del día y prepara el primer paso de mañana con Todoist y Google Calendar."},
            {"Hueco libre","Según mi agenda, ¿cuánto tiempo libre tengo ahora? Elige una tarea de Todoist que quepa y deja margen."},
            {"Próxima cita","Mira mi próxima cita en Google Calendar y busca tareas relacionadas en Todoist. ¿Qué tengo que preparar?"},
            {"Esta semana","Cruza Todoist y Google Calendar para los próximos siete días. Señala plazos en riesgo y propone huecos para trabajar."}
        };
        TextView hint=line("Toca para copiar y abrir Dot. Pega y envía en el chat.",15,SOFT,false);
        hint.setGravity(Gravity.CENTER);
        content.addView(hint,-1,dp(36));
        int cols=wide?3:2;
        LinearLayout row=null;
        for(int i=0;i<items.length;i++) {
            if(i%cols==0) {
                row=stack(true);
                flex(content,row,1,i==0?0:gap);
            }
            String[] entry=items[i];
            LinearLayout q=card(CARD);
            flex(q,cap(String.format(ES,"%02d   ↗",i+1),new int[]{SKY,MINT,LILAC}[i%3]),1,0);
            flex(q,line(entry[0],21,TEXT,true),1.6f,0);
            q.setOnClickListener(v->{
                getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText(entry[0],entry[1]));
                openDot();
            });
            flex(row,q,1,i%cols==0?0:gap);
        }
    }
    private void browse(String url) {
        try { startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url))); }
        catch (ActivityNotFoundException e) {
            Toast.makeText(this,"No se encontró una aplicación para abrir el enlace.",Toast.LENGTH_LONG).show();
        }
    }
    private void openDot() { openDot(false); }
    private void openDot(boolean call) {
        Intent dots=new Intent(Intent.ACTION_VIEW, Uri.parse("https://chatgpt.com/dots")).setPackage(CHAT);
        try {
            startActivity(dots);
            if(call) DotVoice.request(getApplicationContext());
        } catch (ActivityNotFoundException e) {
            Intent chat=getPackageManager().getLaunchIntentForPackage(CHAT);
            if (chat!=null) {
                startActivity(chat);
                Toast.makeText(this,"Abre Dots en ChatGPT.",Toast.LENGTH_LONG).show();
            } else {
                browse("https://play.google.com/store/apps/details?id=com.openai.chatgpt");
            }
        }
    }
}
