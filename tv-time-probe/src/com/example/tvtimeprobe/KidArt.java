package com.example.tvtimeprobe;

import android.graphics.*;

/** Small native illustrations: scalable on this TV, no font-dependent emoji or image downloads. */
public final class KidArt {
    public static final int INK=Color.rgb(91,68,54),CREAM=Color.rgb(255,248,234),MINT=Color.rgb(108,173,147),CORAL=Color.rgb(225,133,108);
    private static Paint paint(int color) {Paint p=new Paint(3);p.setColor(color);return p;}
    public static void oval(Canvas c,float x,float y,float w,float h,int color) {c.drawOval(new RectF(x,y,x+w,y+h),paint(color));}
    public static void round(Canvas c,float x,float y,float w,float h,float radius,int color) {c.drawRoundRect(new RectF(x,y,x+w,y+h),radius,radius,paint(color));}
    public static void text(Canvas c,String value,float x,float y,float size,int color,boolean bold,boolean center) {
        Paint p=paint(color);p.setTextSize(size);p.setTypeface(bold?Typeface.create("sans-serif",Typeface.BOLD):Typeface.create("sans-serif",Typeface.NORMAL));
        p.setTextAlign(center?Paint.Align.CENTER:Paint.Align.LEFT);c.drawText(value,x,y,p);
    }
    public static void line(Canvas c,float x,float y,float xx,float yy,float width,int color) {
        Paint p=paint(color);p.setStrokeWidth(width);p.setStrokeCap(Paint.Cap.ROUND);c.drawLine(x,y,xx,yy,p);
    }
    private static void curve(Canvas c,float x,float y,float xx,float yy,float midx,float midy,float width,int color) {
        Paint p=paint(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(width);p.setStrokeCap(Paint.Cap.ROUND);
        Path path=new Path();path.moveTo(x,y);path.quadTo(midx,midy,xx,yy);c.drawPath(path,p);
    }
    public static void bunny(Canvas c,float x,float y,float scale,boolean sleepy,float breathe) {
        c.save();c.translate(x,y+breathe);c.scale(scale,scale);
        int white=Color.rgb(255,253,246),pink=Color.rgb(246,190,176);
        oval(c,-59,89,124,18,Color.rgb(220,224,193));
        // Stretching arms, outlined so the gesture reads from across the room.
        line(c,-27,48,-76,15,24,INK);line(c,-27,48,-76,15,18,white);
        line(c,27,48,76,15,24,INK);line(c,27,48,76,15,18,white);
        oval(c,-42,18,84,88,INK);oval(c,-39,21,78,82,white);
        oval(c,-45,86,43,19,INK);oval(c,-42,88,38,14,white);
        oval(c,4,86,43,19,INK);oval(c,6,88,38,14,white);
        c.save();c.rotate(-12,-25,-29);oval(c,-42,-124,32,104,INK);oval(c,-39,-121,26,99,white);oval(c,-34,-112,16,70,pink);c.restore();
        c.save();c.rotate(12,25,-29);oval(c,10,-124,32,104,INK);oval(c,13,-121,26,99,white);oval(c,18,-112,16,70,pink);c.restore();
        oval(c,-60,-61,120,104,INK);oval(c,-57,-58,114,98,white);
        oval(c,-42,0,23,13,pink);oval(c,20,0,23,13,pink);
        if(sleepy) {
            curve(c,-33,-8,-14,-8,-24,2,3,INK);curve(c,14,-8,33,-8,24,2,3,INK);
        } else {oval(c,-27,-13,6,9,INK);oval(c,21,-13,6,9,INK);}
        oval(c,-4,-1,8,6,CORAL);curve(c,-10,11,0,10,-5,17,2,INK);curve(c,0,10,10,11,5,17,2,INK);
        oval(c,-16,49,32,29,Color.rgb(245,232,207));
        c.restore();
    }
    public static void star(Canvas c,float x,float y,float radius,float fill) {
        Path path=new Path();for(int i=0;i<10;i++) {
            double angle=-Math.PI/2+i*Math.PI/5;float r=i%2==0?radius:radius*.47f;
            float px=x+(float)Math.cos(angle)*r,py=y+(float)Math.sin(angle)*r;
            if(i==0)path.moveTo(px,py);else path.lineTo(px,py);
        }
        path.close();c.drawPath(path,paint(Color.rgb(224,218,203)));
        c.save();c.clipRect(x-radius,y-radius,x-radius+2*radius*KidTimeModel.clamp(fill),y+radius);
        c.drawPath(path,paint(Color.rgb(237,177,74)));c.restore();
    }
    public static void flower(Canvas c,float x,float y,float open) {
        line(c,x,y,x,y+20,3,MINT);oval(c,x,y+7,11,6,MINT);
        float r=4+7*open;
        for(int i=0;i<5;i++) {
            double a=-Math.PI/2+i*2*Math.PI/5;float dx=(float)Math.cos(a)*r,dy=(float)Math.sin(a)*r;
            oval(c,x+dx-r*.65f,y+dy-r*.65f,r*1.3f,r*1.3f,open>.1f?Color.rgb(244,186,150):Color.rgb(217,225,197));
        }
        oval(c,x-4,y-4,8,8,Color.rgb(234,178,71));
    }
    public static void water(Canvas c,float x,float y) {
        round(c,x-15,y-13,30,33,6,Color.rgb(150,199,215));
        round(c,x-11,y-3,22,18,4,Color.rgb(106,169,195));
        Paint p=paint(Color.rgb(150,199,215));p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(4);
        c.drawArc(new RectF(x+9,y-8,x+25,y+12),-90,180,false,p);
    }
    public static void stretch(Canvas c,float x,float y) {
        oval(c,x-6,y-21,12,12,CORAL);line(c,x,y-5,x,y+12,5,CORAL);
        line(c,x,y-3,x-17,y-14,5,CORAL);line(c,x,y-3,x+17,y-14,5,CORAL);
        line(c,x,y+12,x-12,y+24,5,CORAL);line(c,x,y+12,x+12,y+24,5,CORAL);
    }
    public static void ball(Canvas c,float x,float y) {
        oval(c,x-18,y-18,36,36,Color.rgb(239,177,89));
        curve(c,x-16,y-8,x+17,y+9,x+2,y-2,3,Color.rgb(255,244,211));
        curve(c,x-8,y+16,x+8,y-16,x-3,y-1,3,Color.rgb(255,244,211));
    }
    public static void sleepingTv(Canvas c,float x,float y) {
        round(c,x,y,110,70,13,Color.rgb(108,151,137));round(c,x+7,y+7,96,51,9,Color.rgb(218,237,215));
        curve(c,x+22,y+28,x+38,y+28,x+30,y+36,3,INK);curve(c,x+68,y+28,x+84,y+28,x+76,y+36,3,INK);
        line(c,x+40,y+78,x+70,y+78,5,Color.rgb(108,151,137));line(c,x+55,y+70,x+55,y+78,5,Color.rgb(108,151,137));
        text(c,"z z",x+115,y+13,17,Color.rgb(108,151,137),true,false);
    }
}
