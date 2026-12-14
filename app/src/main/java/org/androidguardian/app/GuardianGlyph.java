package org.androidguardian.app;

import android.graphics.*;
import android.graphics.drawable.Drawable;

/** Original scalable monochrome UI icons; they remain crisp at Android text/display sizes. */
final class GuardianGlyph extends Drawable {
    enum Kind { HOME, LOCK, APPS, BRUSH, SHIELD, SEARCH, GLOBE, MOON, BATTERY, CPU, TOOLS }
    private final Kind kind;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int color;
    private int alpha=255;
    GuardianGlyph(Kind kind,int color){this.kind=kind;this.color=color;}
    private void path(Canvas c,boolean fill,float... xy){
        Path q=new Path();q.moveTo(xy[0],xy[1]);for(int i=2;i<xy.length;i+=2)q.lineTo(xy[i],xy[i+1]);
        if(fill)q.close();p.setStyle(fill?Paint.Style.FILL:Paint.Style.STROKE);c.drawPath(q,p);
    }
    private void rect(Canvas c,float l,float t,float r,float b,float radius,boolean fill){
        p.setStyle(fill?Paint.Style.FILL:Paint.Style.STROKE);c.drawRoundRect(l,t,r,b,radius,radius,p);
    }
    @Override public void draw(Canvas c){
        Rect b=getBounds();int save=c.save();c.translate(b.left,b.top);c.scale(b.width()/24f,b.height()/24f);
        p.setColor(color);p.setAlpha(alpha);p.setStrokeWidth(1.7f);p.setStrokeJoin(Paint.Join.ROUND);p.setStrokeCap(Paint.Cap.ROUND);p.setStyle(Paint.Style.STROKE);
        switch(kind){
            case HOME:
                path(c,true,2,11,12,2,22,11,19,11,19,21,14,21,14,14,10,14,10,21,5,21,5,11);break;
            case LOCK:
                c.drawArc(7.5f,2,16.5f,13,180,180,false,p);rect(c,5,10,19,22,2,true);break;
            case APPS:
                rect(c,3,3,10,10,1.4f,true);rect(c,3,14,10,21,1.4f,true);rect(c,14,14,21,21,1.4f,true);
                path(c,true,17.5f,1.5f,22.5f,6.5f,17.5f,11.5f,12.5f,6.5f);break;
            case BRUSH:
                path(c,true,8,12,13,16,10,21,2,18,5,15);path(c,true,10,10,18.5f,2,21,4.5f,14,13);break;
            case SHIELD: {
                Path q=new Path();q.moveTo(12,2);q.lineTo(21,5);q.lineTo(21,11);q.cubicTo(21,16,17,20,12,22);q.cubicTo(7,20,3,16,3,11);q.lineTo(3,5);q.close();
                p.setStyle(Paint.Style.FILL);c.drawPath(q,p);break;}
            case SEARCH:
                c.drawCircle(10,10,6.4f,p);c.drawLine(15,15,21,21,p);break;
            case GLOBE:
                c.drawCircle(12,12,9,p);c.drawOval(8,3,16,21,p);c.drawLine(3,12,21,12,p);break;
            case MOON: {
                Path q=new Path();q.moveTo(15.5f,3);q.cubicTo(6,-.2f,1,8,4,15);q.cubicTo(7,23,18,23,21,12);q.cubicTo(14,16,8,8,15.5f,3);c.drawPath(q,p);break;}
            case BATTERY:
                rect(c,2,6,20,18,2,false);c.drawLine(22,10,22,14,p);rect(c,5,9,15,15,1,true);break;
            case CPU:
                rect(c,5,5,19,19,2,false);rect(c,9,9,15,15,1,false);
                for(int x=8;x<=16;x+=4){c.drawLine(x,2,x,5,p);c.drawLine(x,19,x,22,p);c.drawLine(2,x,5,x,p);c.drawLine(19,x,22,x,p);}break;
            case TOOLS:
                path(c,false,3,3,7,3,10,6,7,9,3,7,3,3);c.drawLine(8,8,21,21,p);c.drawLine(3,21,16,8,p);path(c,false,14,4,18,2,18,6,22,6,20,10,16,10,14,8);break;
        }
        c.restoreToCount(save);
    }
    @Override public void setAlpha(int alpha){this.alpha=alpha;invalidateSelf();}
    @Override public void setColorFilter(ColorFilter f){p.setColorFilter(f);invalidateSelf();}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
