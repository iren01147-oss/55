package com.featherfrenzy.game;

import android.content.Context;
import android.graphics.*;
import android.view.MotionEvent;
import android.view.View;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

public class GameView extends View {
    private final Paint p = new Paint(3);
    private final Random random = new Random();
    private final List<Block> blocks = new ArrayList<>();
    private final List<Pig> pigs = new ArrayList<>();
    private final List<Particle> particles = new ArrayList<>();
    private final float W=900, H=520, ground=454;
    private float birdX=155, birdY=354, vx, vy, pullX, pullY;
    private boolean dragging=false, flying=false, launched=false, won=false, lost=false;
    private int level=1, score=0, shots=0, stars=0;
    private long lastFrame=0;
    private final RectF playButton=new RectF(340,350,560,420);
    private final RectF restartButton=new RectF(748,24,866,72);
    private final String[] levelNames={"THE GREEN HILLS","SUNSET OUTPOST","CLOUDTOP FORT"};
    private final int[] skyTop={Color.rgb(91,190,235),Color.rgb(247,153,105),Color.rgb(91,139,198)};
    private final int[] skyBottom={Color.rgb(210,241,245),Color.rgb(255,218,155),Color.rgb(204,218,241)};

    public GameView(Context c){super(c);setLayerType(View.LAYER_TYPE_SOFTWARE,null);}

    private void resetLevel(){
        blocks.clear(); pigs.clear(); particles.clear();
        birdX=155; birdY=354; vx=vy=0; flying=launched=dragging=won=lost=false; shots=0;
        float base=ground;
        if(level==1){
            blocks.add(new Block(620,base-76,38,76)); blocks.add(new Block(738,base-76,38,76));
            blocks.add(new Block(620,base-116,156,22)); blocks.add(new Block(672,base-155,48,48));
            pigs.add(new Pig(690,base-25)); pigs.add(new Pig(756,base-25));
        } else if(level==2){
            blocks.add(new Block(590,base-65,34,65)); blocks.add(new Block(700,base-65,34,65));
            blocks.add(new Block(590,base-105,144,20)); blocks.add(new Block(635,base-145,52,42));
            blocks.add(new Block(780,base-50,32,50)); pigs.add(new Pig(646,base-25)); pigs.add(new Pig(752,base-25)); pigs.add(new Pig(805,base-25));
        } else {
            blocks.add(new Block(585,base-85,32,85)); blocks.add(new Block(710,base-85,32,85));
            blocks.add(new Block(585,base-125,157,20)); blocks.add(new Block(638,base-165,48,42));
            blocks.add(new Block(770,base-45,32,45)); blocks.add(new Block(802,base-90,32,45));
            pigs.add(new Pig(665,base-25)); pigs.add(new Pig(760,base-25)); pigs.add(new Pig(820,base-25));
        }
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas){
        super.onDraw(canvas);
        float sx=getWidth()/W, sy=getHeight()/H;
        canvas.save(); canvas.scale(sx,sy);
        drawWorld(canvas);
        if(!launched && !won && !lost) drawBird(canvas,dragging?pullX:birdX,dragging?pullY:birdY,true);
        if(flying) drawBird(canvas,birdX,birdY,false);
        for(Block b:blocks) drawBlock(canvas,b);
        for(Pig pig:pigs) drawPig(canvas,pig);
        for(Particle pt:particles) drawParticle(canvas,pt);
        if(dragging){p.setColor(0x99FFFFFF);p.setStrokeWidth(2);p.setPathEffect(new DashPathEffect(new float[]{8,8},0));canvas.drawLine(birdX,birdY,birdX+(birdX-pullX)*3,birdY+(birdY-pullY)*3,p);p.setPathEffect(null);}
        drawHud(canvas);
        if(!launched && !won && !lost) drawAimHint(canvas);
        if(won||lost) drawEndCard(canvas);
        canvas.restore();
        long now=System.currentTimeMillis(); float dt=lastFrame==0?1:Math.min(2.2f,(now-lastFrame)/16.67f); lastFrame=now;
        if(flying) update(dt);
        if(!particles.isEmpty()){Iterator<Particle> it=particles.iterator();while(it.hasNext()){Particle a=it.next();a.x+=a.vx*dt;a.y+=a.vy*dt;a.vy+=.12f*dt;a.life-=dt;if(a.life<=0)it.remove();}}
        if(flying||!particles.isEmpty()) postInvalidateDelayed(16);
    }

    private void drawWorld(Canvas c){
        p.setShader(new LinearGradient(0,0,0,H,skyTop[level-1],skyBottom[level-1],Shader.TileMode.CLAMP));c.drawRect(0,0,W,H,p);p.setShader(null);
        p.setColor(0x55FFFFFF);
        cloud(c,120,90,1);cloud(c,390,135,.75f);cloud(c,740,82,1.15f);
        p.setColor(level==2?0x55B66A4A:0x553B986E);
        c.drawOval(-100,320,330,540,p);c.drawOval(170,340,560,550,p);c.drawOval(480,320,1000,560,p);
        p.setColor(0xFF7AC65A);c.drawRect(0,ground,W,H,p);
        p.setColor(0xFF4D9E48);c.drawRect(0,ground,W,ground+8,p);
        p.setColor(0xFFB87945);c.drawRect(0,ground+8,W,H,p);
        p.setColor(0xFF9A5D37);for(int i=0;i<18;i++)c.drawCircle((i*67)%900,ground+34+(i%3)*25,2,p);
        p.setColor(0xFF397B3B);c.drawCircle(54,ground-7,17,p);c.drawCircle(95,ground-4,12,p);
        p.setColor(0xFF6A4A2E);c.drawRoundRect(133,ground-112,145,ground+3,5,5,p);c.drawRoundRect(163,ground-112,175,ground+3,5,5,p);
        p.setColor(0xFFB68A55);c.drawRoundRect(126,ground-116,182,ground-108,4,4,p);
        p.setColor(0xFF4A3325);c.drawLine(138,ground-112,158,ground-56,p);c.drawLine(170,ground-112,158,ground-56,p);
        p.setColor(0xFF2F7D4D);c.drawCircle(40,ground-24,10,p);c.drawCircle(72,ground-19,8,p);
    }
    private void cloud(Canvas c,float x,float y,float s){c.save();c.translate(x,y);c.scale(s,s);c.drawCircle(0,8,22,p);c.drawCircle(24,0,28,p);c.drawCircle(52,10,20,p);c.drawRoundRect(-8,8,68,29,12,12,p);c.restore();}
    private void drawBlock(Canvas c,Block b){
        p.setColor(b.hp==1?0xFFB97A45:0xFF9D6238);c.drawRoundRect(b.x,b.y,b.x+b.w,b.y+b.h,5,5,p);
        p.setColor(0x55FFE1A3);p.setStrokeWidth(3);c.drawLine(b.x+5,b.y+5,b.x+b.w-5,b.y+5,p);
        p.setColor(0xFF714426);p.setStrokeWidth(2);c.drawLine(b.x+b.w*.25f,b.y+8,b.x+b.w*.25f,b.y+b.h-8,p);c.drawLine(b.x+b.w*.75f,b.y+8,b.x+b.w*.75f,b.y+b.h-8,p);
        p.setColor(0x338B3D20);c.drawRect(b.x,b.y+b.h-5,b.x+b.w,b.y+b.h,p);
    }
    private void drawPig(Canvas c,Pig a){
        if(a.dead)return;
        p.setColor(0xFF4DAD59);c.drawCircle(a.x,a.y,22,p);
        p.setColor(0xFF75D879);c.drawCircle(a.x-7,a.y-8,7,p);
        p.setColor(0xFF398B45);c.drawOval(a.x-12,a.y+3,a.x+12,a.y+17,p);
        p.setColor(Color.WHITE);c.drawCircle(a.x-8,a.y-3,5,p);c.drawCircle(a.x+8,a.y-3,5,p);
        p.setColor(0xFF263A2B);c.drawCircle(a.x-7,a.y-2,2.3f,p);c.drawCircle(a.x+9,a.y-2,2.3f,p);
        p.setColor(0xFF32833D);c.drawOval(a.x-8,a.y+7,a.x-2,a.y+12,p);c.drawOval(a.x+3,a.y+7,a.x+9,a.y+12,p);
    }
    private void drawBird(Canvas c,float x,float y,boolean held){
        p.setColor(0x44000000);c.drawOval(x-20,ground-4,x+20,ground+4,p);
        p.setColor(0xFFE34E48);c.drawCircle(x,y,22,p);
        p.setColor(0xFFFF8971);c.drawCircle(x-7,y-8,8,p);
        p.setColor(0xFFB83238);c.drawOval(x-17,y+7,x+17,y+20,p);
        p.setColor(Color.WHITE);c.drawCircle(x+7,y-5,7,p);
        p.setColor(0xFF252B32);c.drawCircle(x+9,y-5,3,p);
        p.setColor(0xFFFFD05A);Path beak=new Path();beak.moveTo(x+17,y+2);beak.lineTo(x+34,y+8);beak.lineTo(x+17,y+12);beak.close();c.drawPath(beak,p);
        p.setColor(0xFF6E2930);c.drawOval(x-15,y-26,x+4,y-18,p);
        if(held){p.setColor(0xFFFFD6A0);c.drawCircle(x-15,y-13,3,p);}
    }
    private void drawHud(Canvas c){
        p.setColor(0xAA173047);c.drawRoundRect(20,18,360,78,22,22,p);
        p.setColor(Color.WHITE);p.setTypeface(Typeface.create("sans-serif-black",Typeface.BOLD));p.setTextSize(22);c.drawText("FEATHER FRENZY",38,44,p);
        p.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));p.setTextSize(14);p.setColor(0xFFFFD77A);c.drawText(levelNames[level-1]+"  •  LEVEL "+level,40,65,p);
        p.setColor(0xAA173047);c.drawRoundRect(620,18,735,72,18,18,p);p.setColor(Color.WHITE);p.setTextSize(17);c.drawText("★ "+score,643,52,p);
        p.setColor(0xAA173047);c.drawRoundRect(restartButton,18,18,p);p.setColor(Color.WHITE);c.setTextSize(16);c.drawText("↻ RESET",768,53,p);
        p.setTextSize(13);p.setColor(0xDDFFFFFF);c.drawText("BIRDS  "+Math.max(0,3-shots),790,105,p);
    }
    private void drawAimHint(Canvas c){p.setColor(0xDDFFFFFF);p.setTextSize(15);p.setTypeface(Typeface.create("sans-serif-medium",0));c.drawText("PULL BACK  •  RELEASE TO FLY",255,486,p);}
    private void drawEndCard(Canvas c){
        p.setColor(0xAA102334);c.drawRoundRect(245,145,655,390,28,28,p);
        p.setColor(won?0xFFFFD76A:Color.WHITE);p.setTypeface(Typeface.create("sans-serif-black",1));p.setTextSize(34);String title=won?"OUTSTANDING!":"NICE TRY!";c.drawText(title,450-p.measureText(title)/2,205,p);
        p.setColor(Color.WHITE);p.setTypeface(Typeface.create("sans-serif",1));p.setTextSize(18);String sub=won?"All the little troublemakers are gone.":"The fort is still standing. Take another shot.";c.drawText(sub,450-p.measureText(sub)/2,243,p);
        p.setColor(0xFFEF9F42);c.drawRoundRect(playButton,17,17,p);p.setColor(0xFF392B25);p.setTextSize(19);p.setTypeface(Typeface.create("sans-serif-black",1));String label=won?(level<3?"NEXT LEVEL  →":"PLAY AGAIN  ↻"):"TRY AGAIN  ↻";c.drawText(label,450-p.measureText(label)/2,394,p);
        p.setColor(Color.WHITE);p.setTextSize(16);p.setTypeface(Typeface.DEFAULT);String result="SCORE  "+score+"     •     SHOTS  "+shots;c.drawText(result,450-p.measureText(result)/2,285,p);
    }
    private void drawParticle(Canvas c,Particle a){p.setColor(a.color);p.setAlpha((int)(255*Math.max(0,a.life/30f)));c.drawCircle(a.x,a.y,a.size,p);p.setAlpha(255);}
    private void burst(float x,float y,int color,int count){for(int i=0;i<count;i++){double a=random.nextDouble()*Math.PI*2;float speed=1+random.nextFloat()*5;particles.add(new Particle(x,y,(float)Math.cos(a)*speed,(float)Math.sin(a)*speed-2,2+random.nextFloat()*4,25+random.nextInt(20),color));}}
    private void update(float dt){
        birdX+=vx*dt;birdY+=vy*dt;vy+=.34f*dt;vx*=Math.pow(.997,dt);
        if(birdY>ground-22){birdY=ground-22;vy*=-.28f;vx*=.62f;if(Math.abs(vy)<1.1f&&Math.abs(vx)<1.1f)finishShot();}
        if(birdX>W+45||birdY>H+60||birdX<-50)finishShot();
        for(Block b:blocks){if(b.hp<=0)continue;if(birdX+16>b.x&&birdX-16<b.x+b.w&&birdY+16>b.y&&birdY-16<b.y+b.h){
            float impact=(float)Math.hypot(vx,vy);if(impact>1.5f){b.hp--;score+=b.hp==0?80:25;burst(birdX,birdY,0xFFC98C55,9);vx*=.52f;vy*=.55f;if(b.hp<=0)b.gone=true;}else{vx*=.5f;vy=-Math.abs(vy)*.3f;}
        }}
        for(Pig a:pigs){if(!a.dead&&Math.hypot(birdX-a.x,birdY-a.y)<37){a.dead=true;score+=500;burst(a.x,a.y,0xFF78D96B,22);vx*=.75f;vy*=.75f;}}
        for(Iterator<Block> it=blocks.iterator();it.hasNext();)if(it.next().gone)it.remove();
        if(allPigsGone()){won=true;flying=false;stars=Math.max(1,3-shots/2);score+=stars*150;}
        else if(!flying)return;
        invalidate();
    }
    private boolean allPigsGone(){for(Pig a:pigs)if(!a.dead)return false;return true;}
    private void finishShot(){flying=false;launched=true;if(allPigsGone())won=true;else if(shots>=3)lost=true;else{birdX=155;birdY=ground-100;launched=false;}invalidate();}
    @Override public boolean onTouchEvent(MotionEvent e){
        float x=e.getX()*W/getWidth(),y=e.getY()*H/getHeight();
        switch(e.getAction()){
            case MotionEvent.ACTION_DOWN:
                if(won||lost){if(playButton.contains(x,y)){if(won){level=level==3?1:level+1;}resetLevel();}return true;}
                if(restartButton.contains(x,y)){resetLevel();return true;}
                if(!flying&&!launched&&Math.hypot(x-birdX,y-birdY)<65){dragging=true;pullX=x;pullY=y;return true;}return true;
            case MotionEvent.ACTION_MOVE:
                if(dragging){float dx=x-155,dy=y-(ground-100);float d=(float)Math.hypot(dx,dy);if(d>105){dx*=105/d;dy*=105/d;}pullX=155+dx;pullY=ground-100+dy;invalidate();}return true;
            case MotionEvent.ACTION_UP:
                if(dragging){dragging=false;float dx=155-pullX,dy=ground-100-pullY;float power=(float)Math.hypot(dx,dy);if(power>12){vx=dx*.19f;vy=dy*.19f;birdX=155;birdY=ground-100;flying=true;launched=true;shots++;}invalidate();}return true;
        }return true;
    }
    private static class Block{float x,y,w,h;int hp=2;boolean gone=false;Block(float a,float b,float c,float d){x=a;y=b;w=c;h=d;}}
    private static class Pig{float x,y;boolean dead=false;Pig(float a,float b){x=a;y=b;}}
    private static class Particle{float x,y,vx,vy,size,life;int color;Particle(float a,float b,float c,float d,float s,float l,int k){x=a;y=b;vx=c;vy=d;size=s;life=l;color=k;}}
}
