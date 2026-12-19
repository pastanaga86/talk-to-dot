package local.nelphone;

import android.app.Activity;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

abstract class PanelActivity extends Activity {
    protected static final int BACKGROUND=0xff101311, PANEL=0xff202621, TEXT=0xfff3f6ef;
    protected static final int MUTED=0xffa6b0a4, ACCENT=0xffc2ed75;
    protected int dp(int value) { return Math.round(value*getResources().getDisplayMetrics().density); }
    protected TextView text(String value,int size,int color,boolean bold) {
        TextView view=new TextView(this);
        view.setText(value); view.setTextSize(size); view.setTextColor(color);
        if (bold) view.setTypeface(null,Typeface.BOLD);
        return view;
    }
    protected GradientDrawable surface(int color,int outline) {
        GradientDrawable drawable=new GradientDrawable();
        drawable.setColor(color); drawable.setCornerRadius(dp(20));
        if (outline!=0) drawable.setStroke(dp(2),outline);
        return drawable;
    }
    protected LinearLayout.LayoutParams spaced(int top) {
        LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-1,-2);
        params.topMargin=top; return params;
    }
    protected Button button(String label,boolean primary) {
        Button button=new Button(this);
        button.setText(label); button.setAllCaps(false); button.setTextSize(16);
        button.setTextColor(primary ? BACKGROUND : TEXT);
        button.setBackground(surface(primary ? ACCENT : PANEL,0));
        button.setMinHeight(dp(52));
        return button;
    }
}
