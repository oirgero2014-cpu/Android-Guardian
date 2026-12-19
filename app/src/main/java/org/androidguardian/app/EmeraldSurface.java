package org.androidguardian.app;

import android.graphics.*;
import android.graphics.drawable.Drawable;

/** Scalable light, glass and line art for the universal remote. */
final class EmeraldSurface extends Drawable {
    enum Style { BACK, HEADER, CARD, KEY, TRANSPORT, ACTIVE, ORB, PLAY, COVER, CAR, RADIO, SPEAKER, BOX, SHUFFLE, REPEAT, SOUND, MUTE, EXTRA }
    private final Style style;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final float unit;
    private final int ink;
    private final RectF area = new RectF();
    private Shader fill, edge, flare;
    private float radius;

    EmeraldSurface(android.content.Context c, Style style) { this(c,style,Color.WHITE); }
    EmeraldSurface(android.content.Context c, Style style, int color) {
        this.style=style;
        unit=c.getResources().getDisplayMetrics().density;
        ink=color;
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
    }
    private void line(Canvas c, float... xy) {
        path.reset();
        path.moveTo(xy[0],xy[1]);
        for(int i=2;i<xy.length;i+=2)path.lineTo(xy[i],xy[i+1]);
        c.drawPath(path,p);
    }
    @Override protected void onBoundsChange(Rect b) {
        if(b.isEmpty())return;
        float w=b.width(), h=b.height();
        area.set(0,0,w,h);
        boolean circle=style==Style.ORB||style==Style.TRANSPORT||style==Style.PLAY;
        if(circle){
            float r=Math.min(w,h)*.45f;
            area.set(w/2-r,h/2-r,w/2+r,h/2+r);
            radius=r;
        }else{
            area.inset(1.5f*unit,1.5f*unit);
            radius=unit*(style==Style.CARD?17:style==Style.ACTIVE?14:style==Style.COVER?10:20);
        }
        if(style==Style.BACK){
            fill=new LinearGradient(0,0,0,h,new int[]{0xff02100d,0xff001006,0xff030b0a,0xff001507},
                    null,Shader.TileMode.CLAMP);
            return;
        }
        boolean bright=style==Style.ACTIVE||style==Style.PLAY;
        int top=style==Style.ORB?0xff00d9b0:bright?0xff1ddc49:0xff00a653;
        int middle=style==Style.ORB?0xff004333:bright?0xff006020:0xff003420;
        int bottom=bright?0xff00bd32:0xff006632;
        fill=new LinearGradient(0,area.top,0,area.bottom,new int[]{top,middle,0xff00170e,0xff000b07,bottom},
                new float[]{0,.105f,.38f,.82f,1},Shader.TileMode.CLAMP);
        edge=new LinearGradient(0,0,w,h,new int[]{0xff54ff64,0xff8affdf,0xff00a25b,0xff04ff64,0xff93ffe6},
                null,Shader.TileMode.CLAMP);
        flare=new RadialGradient(w*.48f,area.bottom,w*.45f,new int[]{0xffeeffff,0xff1dff61,0x000aff67},
                new float[]{0,.22f,1},Shader.TileMode.CLAMP);
    }
    @Override public void draw(Canvas c) {
        Rect b=getBounds();
        if(b.isEmpty())return;
        int save=c.save();
        c.translate(b.left,b.top);
        float w=b.width(),h=b.height();
        p.setShader(null);p.setAlpha(255);
        p.setStyle(Paint.Style.FILL);
        if(style==Style.BACK||style==Style.HEADER){
            if(style==Style.BACK){p.setShader(fill);c.drawRect(0,0,w,h,p);p.setShader(null);}
            float y=style==Style.BACK?Math.min(132*unit,h*.22f):h*.87f;
            path.reset();
            if(style==Style.BACK){
                path.moveTo(-w*.1f,y*1.56f);path.cubicTo(w*.08f,y*.93f,w*.18f,y*.67f,w*.41f,y*.67f);
                path.moveTo(w*.94f,y*1.27f);path.cubicTo(w*.98f,y*1.1f,w*.96f,y*1.03f,w*1.10f,y*.66f);
            }else{
                path.moveTo(0,y*.47f);path.cubicTo(w*.06f,y*1.24f,w*.93f,y*1.14f,w,y*.49f);
            }
            p.setStyle(Paint.Style.STROKE);
            for(int i=7;i>=1;i--){
                p.setStrokeWidth(unit*i*i*.40f);
                p.setColor(i==1?0xff70ff9a:i==2?0xcc02e23a:0x1800ef51);
                c.drawPath(path,p);
            }
        }else if(style.ordinal()<Style.COVER.ordinal()){
            p.setStyle(Paint.Style.STROKE);
            for(int i=3;i>=1;i--){
                p.setColor(0x2807ff5e);p.setStrokeWidth(unit*i*2f);
                c.drawRoundRect(area,radius,radius,p);
            }
            p.setAlpha(255);
            p.setStyle(Paint.Style.FILL);p.setShader(fill);
            c.drawRoundRect(area,radius,radius,p);
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(unit*(style==Style.PLAY?1.8f:.9f));
            p.setShader(edge);c.drawRoundRect(area,radius,radius,p);
            p.setShader(flare);p.setStrokeWidth(unit*1.8f);
            c.drawRoundRect(area,radius,radius,p);
        }else{
            c.translate(w/2,h/2);
            float size=Math.min(w,h)/32f;
            c.scale(size,size);c.translate(-16,-16);
            p.setColor(ink);p.setStrokeWidth(2.2f);p.setStyle(Paint.Style.STROKE);
            icon(c);
        }
        p.setShader(null);c.restoreToCount(save);
    }
    private void icon(Canvas c) {
        switch(style){
            case COVER:
                p.setStyle(Paint.Style.FILL);
                p.setShader(new RadialGradient(16,14,17,new int[]{0xffca22fa,0xff3426ad,0xff040820},null,Shader.TileMode.CLAMP));
                c.drawRoundRect(0,0,32,32,5,5,p);p.setShader(null);
                for(int i=2;i<31;i++){
                    float height=(float)(.65+Math.abs(3*Math.sin(i*.95)*Math.sin(i*.24)));
                    p.setStrokeWidth(.6f);p.setColor(Color.HSVToColor(new float[]{222-i*7f,.85f,1f}));
                    c.drawLine(i,22-height,i,22+height,p);
                }
                p.setColor(Color.WHITE);
                c.drawOval(9,15,15,20,p);c.drawOval(17,13,23,18,p);
                p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.7f);
                line(c,14,17,14,9,22,7,22,15);line(c,14,10,22,8);
                break;
            case CAR:
                line(c,3,17,7,9,9,8,23,8,25,9,29,17,29,25,25,25,25,23,7,23,7,25,3,25,3,17,29,17);
                line(c,6,15,2,14);line(c,26,15,30,14);
                line(c,6,20,9,20);line(c,23,20,26,20);break;
            case RADIO:
                c.drawRoundRect(4,10,28,26,3,3,p);line(c,6,10,24,3);
                c.drawCircle(11,18,4,p);line(c,19,16,24,16);line(c,19,21,24,21);break;
            case SPEAKER:
                c.drawRoundRect(7,2,25,30,4,4,p);
                c.drawCircle(16,9,2.8f,p);c.drawCircle(16,21,5,p);break;
            case BOX:
                c.drawRoundRect(1,8,31,24,8,8,p);c.drawCircle(16,16,7,p);
                p.setStrokeWidth(1.35f);line(c,13,13,19,18,16,21,16,11,19,14,13,19);
                c.drawPoint(5,16,p);c.drawPoint(27,16,p);break;
            case SHUFFLE:
                line(c,4,9,10,9,22,23,28,23);line(c,24,19,28,23,24,27);
                line(c,4,23,10,23,13,19);line(c,19,13,22,9,28,9);line(c,24,5,28,9,24,13);break;
            case REPEAT:
                line(c,5,14,5,12,9,8,26,8);line(c,22,4,26,8,22,12);
                line(c,27,18,27,20,23,24,6,24);line(c,10,20,6,24,10,28);break;
            case SOUND: case MUTE: case EXTRA:
                p.setStyle(Paint.Style.FILL);line(c,3,12,9,12,16,5,16,27,9,20,3,20,3,12);
                p.setStyle(Paint.Style.STROKE);
                if(style==Style.MUTE){line(c,20,12,28,20);line(c,28,12,20,20);}
                else if(style==Style.EXTRA){line(c,20,16,30,16);line(c,25,11,25,21);}
                else{c.drawArc(11,9,23,23,-43,86,false,p);c.drawArc(7,4,29,28,-43,86,false,p);}
                break;
            default: break;
        }
    }
    @Override public void setAlpha(int a){p.setAlpha(a);invalidateSelf();}
    @Override public void setColorFilter(ColorFilter filter){p.setColorFilter(filter);invalidateSelf();}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
