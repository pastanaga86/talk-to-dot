package local.nelphone;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;

public class SettingsActivity extends PanelActivity {
    private EditText name;
    private ImageView preview;
    private TextView previewName;
    private IconSettings.Choice selected;
    private final List<LinearLayout> tiles=new ArrayList<>();

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        selected=state==null ? IconSettings.current(this) : IconSettings.choice(state.getString("icon"));
        getWindow().getDecorView().setBackgroundColor(BACKGROUND);
        ScrollView scroll=new ScrollView(this);
        scroll.setBackgroundColor(BACKGROUND);
        scroll.setFitsSystemWindows(true);
        LinearLayout content=new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(24),dp(24),dp(24),dp(32));
        content.addView(text("Tu Dot",30,TEXT,true));
        content.addView(text("Personaliza el acceso desde Nelphone.",16,MUTED,false));

        LinearLayout summary=new LinearLayout(this);
        summary.setGravity(Gravity.CENTER_VERTICAL);
        summary.setPadding(dp(16),dp(12),dp(16),dp(12));
        summary.setBackground(surface(PANEL,0));
        preview=new ImageView(this);
        preview.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        summary.addView(preview,new LinearLayout.LayoutParams(dp(76),dp(76)));
        LinearLayout summaryText=new LinearLayout(this);
        summaryText.setOrientation(LinearLayout.VERTICAL);
        summaryText.setPadding(dp(16),0,0,0);
        previewName=text("",22,TEXT,true);
        summaryText.addView(previewName);
        summaryText.addView(text("Nelphone",14,MUTED,false));
        summary.addView(summaryText);
        content.addView(summary,spaced(dp(24)));

        content.addView(text("Apodo opcional",17,TEXT,true),spaced(dp(24)));
        name=new EditText(this);
        name.setContentDescription("Apodo opcional");
        name.setSingleLine(true);
        name.setInputType(InputType.TYPE_CLASS_TEXT);
        name.setTextColor(TEXT);
        name.setHintTextColor(MUTED);
        name.setHint("Dot");
        name.setBackground(surface(PANEL,0));
        name.setBackgroundTintList(ColorStateList.valueOf(PANEL));
        name.setPadding(dp(16),dp(12),dp(16),dp(12));
        name.setText(state==null ? DotSettings.name(this) : state.getString("name",DotSettings.name(this)));
        content.addView(name,spaced(dp(8)));
        content.addView(text("Solo cambia el texto del botón. ChatGPT abre el Dot de tu cuenta.",14,MUTED,false),spaced(dp(8)));
        content.addView(text("Icono de la aplicación",17,TEXT,true),spaced(dp(24)));
        content.addView(text("Elige un personaje para Nelphone.",14,MUTED,false),spaced(dp(4)));

        for (int row=0;row<2;row++) {
            LinearLayout line=new LinearLayout(this);
            for (int col=0;col<3;col++) {
                IconSettings.Choice option=IconSettings.CHOICES[row*3+col];
                LinearLayout tile=new LinearLayout(this);
                tile.setOrientation(LinearLayout.VERTICAL);
                tile.setGravity(Gravity.CENTER);
                tile.setPadding(dp(6),dp(12),dp(6),dp(10));
                tile.setClickable(true); tile.setFocusable(true);
                ImageView image=new ImageView(this);
                image.setImageResource(option.drawable);
                image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
                tile.addView(image,new LinearLayout.LayoutParams(dp(72),dp(72)));
                TextView label=text(option.label,14,TEXT,true);
                label.setGravity(Gravity.CENTER);
                label.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
                tile.addView(label);
                tile.setOnClickListener(v -> { selected=option; updatePreview(); });
                LinearLayout.LayoutParams cell=new LinearLayout.LayoutParams(0,dp(124),1);
                if (col>0) cell.leftMargin=dp(8);
                line.addView(tile,cell);
                tiles.add(tile);
            }
            content.addView(line,spaced(dp(10)));
        }
        content.addView(text("El nuevo icono puede tardar un momento en aparecer.",14,MUTED,false),spaced(dp(12)));
        Button save=button("Guardar cambios",true);
        save.setOnClickListener(v -> { if (saveChanges()) Toast.makeText(this,"Cambios guardados",Toast.LENGTH_SHORT).show(); });
        content.addView(save,spaced(dp(24)));
        Button open=button("Guardar y abrir Dot",false);
        open.setOnClickListener(v -> {
            if (saveChanges()) {
                startActivity(new Intent(this,LauncherActivity.class).setAction(MainActivity.OPEN_DOT));
                finish();
            }
        });
        content.addView(open,spaced(dp(8)));
        name.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s,int start,int count,int after) { }
            @Override public void onTextChanged(CharSequence s,int start,int before,int count) { updatePreview(); }
            @Override public void afterTextChanged(Editable s) { }
        });
        updatePreview();
        scroll.addView(content);
        setContentView(scroll);
    }
    private void updatePreview() {
        preview.setImageResource(selected.drawable);
        String value=name.getText().toString().trim();
        previewName.setText(value.isEmpty() ? "Tu Dot" : value);
        for (int i=0;i<tiles.size();i++) {
            IconSettings.Choice option=IconSettings.CHOICES[i];
            LinearLayout tile=tiles.get(i);
            boolean checked=selected.id.equals(option.id);
            tile.setSelected(checked);
            tile.setBackground(surface(checked ? 0xff293820 : PANEL,checked ? ACCENT : 0));
            tile.setContentDescription(option.label+(checked ? ", seleccionado" : ""));
            ((TextView)tile.getChildAt(1)).setText(option.label+(checked ? " ✓" : ""));
        }
    }
    private boolean saveChanges() {
        try {
            IconSettings.save(this,selected);
        } catch (IllegalArgumentException | SecurityException error) {
            Toast.makeText(this,"No se pudo cambiar el icono. Inténtalo otra vez.",Toast.LENGTH_LONG).show();
            return false;
        }
        DotSettings.save(this,name.getText().toString());
        return true;
    }
    @Override protected void onSaveInstanceState(Bundle state) {
        state.putString("icon",selected.id);
        state.putString("name",name.getText().toString());
        super.onSaveInstanceState(state);
    }
}
