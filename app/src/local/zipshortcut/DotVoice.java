package local.nelphone;

import android.app.Activity;
import android.content.*;
import android.os.Bundle;
import android.util.Log;
import org.json.*;
import java.util.UUID;

/** One explicitly requested AutoInput Actions v2 sequence. */
final class DotVoice {
    private static final String PKG="com.joaomgcd.autoinput";
    static void request(Context ctx) {
        try {
            JSONObject options=new JSONObject().put("checkMs","250").put("separator",",").put("withCoordinates",false);
            JSONObject guard=new JSONObject().put("notInAutoInput",true).put("notInTasker",true);
            JSONObject params=new JSONObject().put("_additionalOptions",options)
                .put("_whenToPerformAction",guard).put("_action",
                  "waitForElement(text,Abrir las opciones del asistente)\nclick(text,Llamar)");
            Bundle b=new Bundle();
            b.putString("parameters",params.toString());
            b.putString("plugintypeid",PKG+".intent.IntentActionv2");
            b.putString("plugininstanceid",UUID.randomUUID().toString());
            Intent i=new Intent("com.twofortyfouram.locale.intent.action.FIRE_SETTING")
                .setClassName(PKG,PKG+".broadcastreceiver.BroadcastReceiverFire")
                .putExtra("com.twofortyfouram.locale.intent.extra.BUNDLE",b)
                .putExtra("net.dinglisch.android.tasker.extras.REQUESTED_TIMEOUT",6000)
                .addFlags(Intent.FLAG_RECEIVER_FOREGROUND);
            ctx.sendOrderedBroadcast(i,null,new BroadcastReceiver(){
                public void onReceive(Context c,Intent intent) {
                    Log.i("NelVoice","AutoInput result "+getResultCode());
                }
            },null,Activity.RESULT_CANCELED,null,null);
        } catch(JSONException | SecurityException ex) { Log.w("NelVoice","AutoInput unavailable"); }
    }
}
