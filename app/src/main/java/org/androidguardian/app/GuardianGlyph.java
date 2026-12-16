package org.androidguardian.app;

import android.graphics.*;
import android.graphics.drawable.Drawable;

/** Original scalable monochrome UI icons; they remain crisp at Android text/display sizes. */
final class GuardianGlyph extends Drawable {
    enum Kind { HOME, LOCK, APPS, BRUSH, SHIELD, SEARCH, GLOBE, MOON, BATTERY, CPU, TOOLS, REFRESH, HISTORY, STOP, DATA, TRASH, BACK, CHECK, INFO, TERMINAL, EYE, CHART, FORWARD, MEDIA_PREVIOUS, MEDIA_PLAY, MEDIA_PAUSE, MEDIA_NEXT, NX_SHIELD, NX_BELL, NX_PROFILE, NX_GEAR }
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
            case NX_SHIELD: {
                Path q=new Path();q.moveTo(12,2);q.lineTo(21,5);q.lineTo(21,11);q.cubicTo(21,16,17,20,12,22);q.cubicTo(7,20,3,16,3,11);q.lineTo(3,5);q.close();c.drawPath(q,p);break;}
            case NX_BELL: {
                Path q=new Path();q.moveTo(4,17);q.lineTo(6,14);q.lineTo(6,9);q.cubicTo(6,2,18,2,18,9);q.lineTo(18,14);q.lineTo(20,17);q.close();c.drawPath(q,p);
                c.drawArc(10,17,14,22,0,180,false,p);c.drawLine(12,2,12,4,p);break;}
            case NX_PROFILE:
                c.drawCircle(12,12,10,p);c.drawCircle(12,9,3,p);c.drawArc(5,13,19,23,195,150,false,p);break;
            case NX_GEAR:
                Path gear=new Path();for(int i=0;i<40;i++){double a=-Math.PI/2+i*Math.PI/20;float r=i%5==0||i%5==4?8:10;float x=12+(float)Math.cos(a)*r,y=12+(float)Math.sin(a)*r;if(i==0)gear.moveTo(x,y);else gear.lineTo(x,y);}gear.close();c.drawPath(gear,p);c.drawCircle(12,12,3.6f,p);break;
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
            case TERMINAL:
                rect(c,2,3,22,21,3,false);c.drawLine(2,8,22,8,p);path(c,false,6,11,9,14,6,17);c.drawLine(12,17,17,17,p);break;
            case EYE:
                c.drawArc(1,6,23,24,205,130,false,p);c.drawArc(1,0,23,18,25,130,false,p);c.drawCircle(12,12,3,p);break;
            case CHART:
                path(c,false,3,13,9,7,13,11,21,3);path(c,false,16,3,21,3,21,8);c.drawLine(5,17,5,21,p);c.drawLine(12,15,12,21,p);c.drawLine(19,11,19,21,p);break;
            case REFRESH:
                c.drawArc(4,4,20,20,35,295,false,p);path(c,false,20,4,20,10,14,10);break;
            case HISTORY:
                c.drawCircle(12,12,9,p);path(c,false,12,6,12,12,16,14);break;
            case STOP:
                c.drawCircle(12,12,9,p);rect(c,8,8,16,16,1,true);break;
            case DATA:
                c.drawOval(4,3,20,9,p);path(c,false,4,6,4,18);path(c,false,20,6,20,18);
                c.drawArc(4,9,20,15,0,180,false,p);c.drawArc(4,15,20,21,0,180,false,p);break;
            case TRASH:
                path(c,false,7,7,8,21,16,21,17,7);c.drawLine(4,7,20,7,p);path(c,false,9,7,9,4,15,4,15,7);c.drawLine(10,10,10,18,p);c.drawLine(14,10,14,18,p);break;
            case MEDIA_PREVIOUS:
                rect(c,3,4,6,20,1,true);path(c,true,20,4,7,12,20,20);break;
            case MEDIA_PLAY:
                path(c,true,7,3,21,12,7,21);break;
            case MEDIA_PAUSE:
                rect(c,6,4,10,20,1,true);rect(c,14,4,18,20,1,true);break;
            case MEDIA_NEXT:
                path(c,true,4,4,17,12,4,20);rect(c,18,4,21,20,1,true);break;
            case FORWARD: path(c,false,9,5,16,12,9,19);break;
            case BACK:
                path(c,false,14,4,6,12,14,20);c.drawLine(6,12,22,12,p);break;
            case CHECK:
                path(c,false,4,12,9,17,20,6);break;
            case INFO:
                c.drawCircle(12,12,9,p);c.drawLine(12,10,12,17,p);c.drawCircle(12,7,0.5f,p);break;
            case TOOLS:
                path(c,false,3,3,7,3,10,6,7,9,3,7,3,3);c.drawLine(8,8,21,21,p);c.drawLine(3,21,16,8,p);path(c,false,14,4,18,2,18,6,22,6,20,10,16,10,14,8);break;
        }
        c.restoreToCount(save);
    }
    @Override public void setAlpha(int alpha){this.alpha=alpha;invalidateSelf();}
    @Override public void setColorFilter(ColorFilter f){p.setColorFilter(f);invalidateSelf();}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
