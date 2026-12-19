package local.nelphone;

import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.view.*;
import android.widget.*;

final class WidgetSlots {
    private static final int PICK=191, CONFIG=192;
    private final MainActivity owner;
    private final AppWidgetHost host;
    private final AppWidgetManager manager;
    private final SharedPreferences prefs;

    WidgetSlots(MainActivity activity) {
        owner=activity;
        host=new AppWidgetHost(owner,734);
        manager=AppWidgetManager.getInstance(owner);
        prefs=owner.getSharedPreferences("widgets",0);
    }
    void start() { host.startListening(); }
    void stop() { host.stopListening(); }

    void pick(int slot) {
        discard();
        int id=host.allocateAppWidgetId();
        prefs.edit().putInt("pending",id).putInt("slot",slot).apply();
        Intent intent=new Intent(AppWidgetManager.ACTION_APPWIDGET_PICK);
        intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id);
        try { owner.startActivityForResult(intent,PICK); }
        catch (ActivityNotFoundException | SecurityException ex) { failed(); }
    }
    private void discard() {
        int id=prefs.getInt("pending",-1);
        if(id!=-1) host.deleteAppWidgetId(id);
        prefs.edit().remove("pending").remove("slot").apply();
    }
    private void failed() {
        discard();
        Toast.makeText(owner,"Android no pudo añadir ese widget.",Toast.LENGTH_LONG).show();
    }
    void result(int request,int result) {
        if(request!=PICK && request!=CONFIG) return;
        int id=prefs.getInt("pending",-1), slot=prefs.getInt("slot",-1);
        if(id<0 || slot<0) return;
        if(result!=Activity.RESULT_OK) { discard(); return; }
        AppWidgetProviderInfo info=manager.getAppWidgetInfo(id);
        if(info==null) { failed(); return; }
        if(request==PICK && info.configure!=null) {
            try { host.startAppWidgetConfigureActivityForResult(owner,id,0,CONFIG,null); }
            catch (ActivityNotFoundException | SecurityException ex) { failed(); }
            return;
        }
        int old=prefs.getInt("id"+slot,-1);
        prefs.edit().putInt("id"+slot,id).remove("pending").remove("slot").apply();
        if(old!=-1 && old!=id) host.deleteAppWidgetId(old);
    }
    View panel(int slot) {
        int id=prefs.getInt("id"+slot,-1);
        AppWidgetProviderInfo info=id<0?null:manager.getAppWidgetInfo(id);
        LinearLayout box=owner.stack(false);
        box.setBackground(owner.surface(0xff141922,0xff293240));
        int pad=owner.dp(10);
        box.setPadding(pad,pad,pad,pad);
        if (info==null) {
            box.setGravity(Gravity.CENTER);
            box.addView(owner.text("＋",32,MainActivity.SKY,false));
            box.addView(owner.text("Añadir widget",18,PanelActivity.TEXT,true));
            TextView detail=owner.text("Elige una app instalada",14,PanelActivity.MUTED,false);
            box.addView(detail);
            box.setOnClickListener(v -> pick(slot));
        } else {
            Button edit=owner.button("Cambiar o quitar widget",false);
            edit.setOnClickListener(v -> new AlertDialog.Builder(owner)
                    .setItems(new String[]{"Cambiar widget","Quitar del panel"},(d,i)-> {
                        if(i==0) pick(slot);
                        else {
                            prefs.edit().remove("id"+slot).apply();
                            host.deleteAppWidgetId(id);
                            owner.render();
                        }
                    }).show());
            box.addView(edit,new LinearLayout.LayoutParams(-1,owner.dp(44)));
            AppWidgetHostView widget=host.createView(owner,id,info);
            widget.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
                if(r-l==or-ol && b-t==ob-ot) return;
                float density=owner.getResources().getDisplayMetrics().density;
                int w=(int)((r-l)/density), h=(int)((b-t)/density);
                if(w>0 && h>0) widget.updateAppWidgetSize(null,w,h,w,h);
            });
            box.addView(widget,new LinearLayout.LayoutParams(-1,0,1));
        }
        return box;
    }
}
