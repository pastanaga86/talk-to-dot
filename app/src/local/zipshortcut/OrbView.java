package local.nelphone;

import android.content.Context;
import android.graphics.*;
import android.view.View;

// A luminous sphere drawn from latitude rings, with a transparent edge.
final class OrbView extends View {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Bitmap texture;
    OrbView(Context context) {
        super(context);
        int size=640;
        texture=Bitmap.createBitmap(size,size,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(texture);
        c.translate(size/2,size/2);
        p.setShader(new RadialGradient(0,0,320,new int[]{0xff234e86,0x904655ec,0x00447fff},new float[]{0,.55f,1},Shader.TileMode.CLAMP));
        c.drawCircle(0,0,320,p);
        p.setShader(new RadialGradient(50,-65,285,new int[]{0xff162441,0xff152946,0xff3d6c99},null,Shader.TileMode.CLAMP));
        c.drawCircle(0,0,207,p);
        p.setShader(null);
        c.rotate(-29);
        for(int layer=-1;layer<=1;layer+=2) {
            for(int j=-39;j<=39;j++) {
                double phi=j*Math.PI/80, y=Math.sin(phi), r=Math.cos(phi);
                for(int i=0;i<93;i++) {
                    double a=i*Math.PI/93, x=r*Math.cos(a), z=r*Math.sin(a)*layer;
                    double wave=.29*Math.sin(x*3.6+y*2.7+.3)*z;
                    float xx=(float)(x*205), yy=(float)((y+wave)*193);
                    float strength=(float)(.45+.55*Math.pow(Math.sin(y*4+x*2.5),2));
                    p.setColor(Color.rgb((int)(111-48*Math.sin(x*3+y)),(int)(190+60*Math.sin(x*2-y*3)),255));
                    p.setAlpha((int)((layer==1?230:60)*strength));
                    c.drawCircle(xx,yy,(float)(1.25+1.6*strength),p);
                }
            }
        }
        p.setFilterBitmap(true);
        p.setAlpha(255);
    }
    @Override protected void onDraw(Canvas c) {
        float s=Math.min(getHeight()*1.29f,getWidth()*.77f);
        float x=getWidth()*.728f, y=getHeight()*.50f;
        c.drawBitmap(texture,null,new RectF(x-s/2,y-s/2,x+s/2,y+s/2),p);
    }
}
