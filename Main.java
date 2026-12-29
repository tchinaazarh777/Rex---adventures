package com.mirex.rex;
import android.app.Activity;
import android.content.*;
import android.graphics.*;
import android.media.*;
import android.os.*;
import android.view.*;
import java.util.*;

public class Main extends Activity {
  Game g;
  public void onCreate(Bundle b){ super.onCreate(b); g=new Game(this); setContentView(g); setVolumeControlStream(AudioManager.STREAM_MUSIC); getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); }
  protected void onPause(){ super.onPause(); g.pause(); }
  public void onWindowFocusChanged(boolean f){ super.onWindowFocusChanged(f); if(f) g.setSystemUiVisibility(5894); else g.pause(); }

  static class O { float x,y,v,min,max; int type,hp,stun,kind; float home; boolean gone; O(int type,float x,float y){this.type=type;this.x=x;this.y=y;} }

  static class Game extends View {
    static final int S=54,TITLE=0,PLAY=1,PAUSE=2,DONE=3,DEAD=4,SHOP=5,COIN=0,RING=1,ENEMY=2,BOSS=3;
    static final String[] LEVELS={"08290:36140","0419:8065037210","03589:216472:530","049:738612:5637420"}, WORLD={"Brick Kingdom","Green Jungle","Our Village","Night Cave"};
    static final String[] ITEM={"Gold shirt","Green cap","Extra health","Fast healing","Sharp-eyed bird","Swift monkey","Jump shoes"};
    static final int[] PRICE={40,30,80,70,50,60,90};
    final Paint p=new Paint(1); final SharedPreferences sv; final SoundPool sp; final int[] snd=new int[4];
    char[][] map; int cols; ArrayList<O> objs=new ArrayList<O>();
    int state=TITLE,back=TITLE,level,coins,owned,frame,rings,quiet,safe,face=1,birdWait,monkWait,atk,still,combo,comboT,land,coyote,rope,lives,shootWait,foeN; float vx,fly,run,mrun,msp,mrunX; boolean jumped,held,shoot,dirHeld; float hang,energy; int roll,freeze,sand,clock; ArrayList<float[]> traps=new ArrayList<float[]>(),barrels=new ArrayList<float[]>(),axes=new ArrayList<float[]>(),walls=new ArrayList<float[]>(),plates=new ArrayList<float[]>(); ArrayList<float[]> stones=new ArrayList<float[]>(),ropes=new ArrayList<float[]>();
    float W=1100,x,y,vy,hp,cam,cx,bx,by,mx,my,scale=1; boolean ground,left,right,jump; O prey;
    float[][] trail=new float[30][2];

    Game(Context c){ super(c); sv=c.getSharedPreferences("rex",0); level=sv.getInt("level",0); coins=sv.getInt("coins",0); owned=sv.getInt("owned",0);
      sp=new SoundPool.Builder().setMaxStreams(4).build(); String[] n={"shot","boom","skill","pick"};
      for(int i=0;i<4;i++) snd[i]=sp.load(c,getResources().getIdentifier(n[i],"raw",c.getPackageName()),1); }
    void play(int i){ sp.play(snd[i],.6f,.6f,1,0,1); }
    void save(){ sv.edit().putInt("level",level).putInt("coins",coins).putInt("owned",owned).apply(); }
    boolean has(int i){ return (owned&(1<<i))!=0; }
    float max(){ return has(2)?125:100; }
    void pause(){ if(state==PLAY) state=PAUSE; left=right=jump=shoot=false; invalidate(); }

    void add(int t,int c,int r){ objs.add(new O(t,c*S+S/2,r*S+S/2)); }
    void solid(int c,int r,int w){ for(int i=0;i<w;i++) map[r][c+i]='#'; }
    void load(){
      String s=LEVELS[level%4]; cols=s.length()*10+10; map=new char[10][cols]; objs.clear(); rings=0;
      stones.clear(); ropes.clear(); traps.clear(); barrels.clear(); axes.clear(); walls.clear(); plates.clear(); hang=0; roll=freeze=0; sand=1; energy=90; foeN=0; lives=3; rope=-1; vx=fly=0; combo=comboT=land=0; for(char[] row:map) Arrays.fill(row,' ');
      solid(0,8,cols); solid(0,9,cols); for(int r=0;r<8;r++){ solid(0,r,1); solid(cols-1,r,1); }
      for(int k=0;k<s.length();k++){ int c=k*10+6, t=s.charAt(k)-'0';
        if(t==0){ for(int i=2;i<8;i+=2) add(COIN,c+i,6); if(k>0){ enemy(c+6,c+2,c+9); add(RING,c+4,5); } }
        if(t==1){ map[7][c+4]=map[7][c+5]='^'; add(COIN,c+4,5); add(COIN,c+5,5); add(RING,c+8,6); }
        if(t==2){ for(int i=3;i<6;i++) map[8][c+i]=map[9][c+i]='~'; add(RING,c+4,5); enemy(c+8,c+7,c+9); }
        if(t==3){ map[7][c+2]='S'; solid(c+4,4,4); add(RING,c+6,3); add(COIN,c+4,3); add(COIN,c+5,3); add(COIN,c+7,3); enemy(c+7,c+3,c+9); }
        if(t==4){ for(int i=0;i<3;i++) for(int j=0;j<=i;j++){ map[7-j][c+2+i]='#'; map[7-j][c+7-i]='#'; } add(RING,c+4,3); add(COIN,c+5,4); }
        if(t==6){ for(int i=3;i<8;i++) map[8][c+i]=map[9][c+i]='~'; ropes.add(new float[]{(c+5.5f)*S,30,330,1,k}); add(RING,c+5,6); }
        if(t==7){ solid(c+4,3,4); ropes.add(new float[]{(c+3.4f)*S,70,360,0,k}); add(RING,c+6,2); add(COIN,c+5,2); add(COIN,c+7,2); enemy(c+7,c+1,c+9); }
        if(t==8){ traps.add(new float[]{0,(c+3.5f)*S,k*37}); traps.add(new float[]{1,(c+7.5f)*S,k*11}); barrels.add(new float[]{(c+1)*S,k%2}); add(RING,c+5,6); }
        if(t==9){ for(int i=2;i<9;i++) map[7][c+i]='^'; walls.add(new float[]{(c+1)*S,(c+10)*S}); add(RING,c+5,4); add(COIN,c+3,5); add(COIN,c+7,5); }
        if(t==10){ solid(c+2,5,2); for(int r=0;r<8;r++) map[r][c+8]='#'; plates.add(new float[]{(c+3)*S,5*S,(c+8),0}); barrels.add(new float[]{(c+6)*S,1}); add(RING,c+2,4); }
        if(t==5){ solid(c+2,6,2); solid(c+6,4,2); map[7][c+5]=map[7][c+6]='^'; add(COIN,c+2,5); add(COIN,c+3,5); add(RING,c+7,3); }
      }
      if(level%2==1){ enemy(cols-8,cols-10,cols-5); O o=objs.get(objs.size()-1); o.type=BOSS; o.hp=8; o.kind=3; o.v=1.4f; }
      atk=still=0; for(O o:objs) if(o.type==RING) rings++;
      x=cx=2*S; y=8*S; vy=0; hp=max(); cam=0; safe=60; prey=null; left=right=jump=false;
      for(float[] t:trail){ t[0]=x; t[1]=y; } bx=mx=x; by=y-100; my=y; state=PLAY; }
    boolean bossAlive(){ for(O o:objs) if(o.type==BOSS&&!o.gone) return true; return false; }
    void strike(O o){ if(o.stun>0) return; if(o.type==BOSS&&--o.hp>0){ o.stun=30; play(1); return; } o.gone=true; coins+=o.type==BOSS?25:2; play(1); }
    void enemy(int c,int a,int b){ O o=new O(ENEMY,c*S,8*S); o.kind=(foeN++ + level)%5; o.v=(o.kind==0?1.1f:o.kind==2?2.2f:1.6f)+level*.2f; o.min=a*S+24; o.max=b*S+24; o.hp=o.kind==3||o.kind==4?3:o.kind==0?2:1; o.home=o.x; objs.add(o); }
    float[] tip(float[] r,float d){ float a=r[3]==1?.6f*(float)Math.sin(clock*.035f+r[4]):0; return new float[]{r[0]+(float)Math.sin(a)*d,r[1]+(float)Math.cos(a)*d}; }
    void hit(){ if(rope>=0||atk>6) return; combo=comboT>0?combo%3+1:1; comboT=36; atk=16; play(0); }
    void roll(){ if(roll==0&&rope<0){ if(hang>0){ hang=0; y+=6; shootWait=20; } else if(ground){ roll=24; play(0); } } }
    void timeStop(){ if(sand>0&&freeze==0){ sand--; freeze=300; play(2); } }
    void smash(float[] b){ barrels.remove(b); play(1); if(b[1]==0) hp=Math.min(max(),hp+40); else sand=Math.min(3,sand+1); coins+=3; }
    float crush(float[] t){ int q=(clock+(int)t[2])%150; return q<80?110:q<92?110+(q-80)*26.8f:q<120?432:432-(q-120)*10.7f; }
    void sling(){ if(shootWait==0){ shootWait=35; stones.add(new float[]{x+face*20,y-48,face*13,-2}); play(0); } }
    char at(float px,float py){ int c=(int)(px/S), r=(int)Math.floor(py/S); if(c<0||c>=cols) return '#'; return r<0||r>9?' ':map[r][c]; }
    boolean blocked(float px,float py){ float tall=roll>0?38:65; for(float a=-17;a<=17;a+=17) for(float b=1;b<=65;b+=16) if(b<=tall&&at(px+a,py-b)=='#') return true; return false; }
    void hurt(float d){ if(safe>0) return; hp-=d; safe=50; quiet=0; play(1); if(hp<=0){ hp=0; state=DEAD; save(); } }

    void step(){
      frame++; quiet++; if(safe>0) safe--; if(quiet>120) hp=Math.min(max(),hp+(has(3)?.25f:.1f));
      float want=(right?5.5f:0)-(left?5.5f:0); if(want!=0) face=want>0?1:-1;
      boolean press=jump&&!held; held=jump; if(comboT>0) comboT--; if(land>0) land--; if(shootWait>0) shootWait--; if(shoot) sling();
      if(atk>0) atk--; still=want==0&&ground&&rope<0?still+1:0;
      if(freeze>0) freeze--; else clock++;
      if(ground) energy=Math.min(90,energy+1);
      if(hang>0){ vx=vy=fly=0; ground=false; y=hang+70; if(press){ y=hang; x+=face*34; hang=0; land=12; ground=true; } }
      else if(rope>=0){ float[] r=ropes.get(rope); vx=fly=0; ground=false; vy=0;
        if(r[3]==1){ float[] q=tip(r,r[2]); x=q[0]; y=q[1]+55; if(press){ rope=-1; vy=-12; fly=vx=face*8; safe=Math.max(safe,8); birdWait=10; shootWait=20; } }
        else { x=r[0]; if(jump){ y=Math.max(150,y-3.5f); run+=4; } if(want!=0&&!dirHeld){ rope=-1; vx=want; vy=-6; shootWait=20; } } }
      else {
        vx+=(want+fly-vx)*(ground?.25f:.14f); if(roll>0){ roll--; vx=face*8; if(roll==0&&blocked(x,y)) roll=2; }
        if(!blocked(x+vx,y)) x+=vx; else vx=fly=0;
        coyote=ground?6:coyote-1;
        if(press&&coyote>0){ vy=has(6)?-16.5f:-15; coyote=0; jumped=true; play(0); }
        if(jumped&&!jump&&vy<-6){ vy*=.6f; jumped=false; }
        vy=Math.min(14,vy+(vy>0?.9f:.72f)); boolean was=ground; float fall=vy; ground=false;
        for(float[] w:walls) if(x>w[0]&&x<w[1]&&jump&&!was&&vy>=0&&y<425&&y>250&&energy>0){ vy=fall=0; energy--; run+=Math.abs(vx); }
        int n=(int)Math.abs(vy)+1; float d=vy/n;
        for(int i=0;i<n;i++){ if(blocked(x,y+d)){ if(vy>0){ y=(float)Math.floor((y+d-1)/S)*S; ground=true; fly=0; if(!was&&fall>6) land=9; } vy=0; break; } y+=d; }
        if(ground) run+=Math.abs(vx);
        if(!ground&&vy>0&&shootWait==0&&roll==0){ float ax=x+face*24, h=y-70; if(at(ax,h+14)=='#'&&at(ax,h-14)!='#'&&at(x,h-14)!='#'){ hang=(float)Math.floor((h+14)/S)*S; y=hang+70; } }
        if(!ground&&shootWait==0) for(int i=0;i<ropes.size();i++){ float[] r=ropes.get(i); for(float u=.45f;u<=1;u+=.11f){ float[] q=tip(r,r[2]*u); if(Math.hypot(q[0]-x,q[1]-(y-50))<34){ rope=i; jumped=false; } } }
      }
      dirHeld=want!=0;
      char here=at(x,y-4);
      if(here=='S'&&vy>=0){ jumped=false; vy=-21; play(2); }
      if(here=='^') hurt(20);
      if(here=='~'||y>560){ safe=0; hurt(25); x=cx; y=8*S; vy=vx=fly=0; rope=-1; safe=60; }
      int col=(int)(x/S); if(ground&&col>=6&&(col-6)%10<2) cx=x;
      cam=Math.max(0,Math.min(cols*S-W,x-W*.38f));
      for(int i=29;i>0;i--){ trail[i][0]=trail[i-1][0]; trail[i][1]=trail[i-1][1]; } trail[0][0]=x; trail[0][1]=y;
      // bird fetches coins
      if(birdWait>0) birdWait--; O coin=null;
      if(birdWait==0) for(O o:objs) if(!o.gone&&o.type==COIN&&Math.hypot(o.x-x,o.y-y)<(has(4)?360:200)){ coin=o; break; }
      boolean perch=still>150&&coin==null; float tx=coin!=null?coin.x:perch?x-face*19:x-face*50, ty=coin!=null?coin.y:perch?y-52:y-108+(float)Math.sin(frame*.12)*8;
      bx+=(tx-bx)*.14f; by+=(ty-by)*.14f;
      if(coin!=null&&Math.hypot(bx-coin.x,by-coin.y)<20){ got(coin); birdWait=30; }
      // monkey chases enemies
      if(monkWait>0) monkWait--;
      if(prey==null&&monkWait==0) for(O o:objs) if(!o.gone&&o.type==ENEMY&&Math.abs(o.x-x)<230&&Math.abs(o.y-y)<120){ prey=o; break; }
      if(prey!=null&&prey.gone) prey=null;
      if(prey!=null){ mx+=Math.max(-9,Math.min(9,prey.x-mx)); my+=(prey.y-my)*.15f; if(Math.abs(mx-prey.x)<20){ strike(prey); prey=null; monkWait=has(5)?150:330; } }
      else { mx+=(trail[24][0]-face*30-mx)*.2f; my+=(trail[24][1]-my)*.3f; }
      msp=Math.abs(mx-mrunX); mrun+=msp; mrunX=mx;
      for(int i=stones.size()-1;i>=0;i--){ float[] t=stones.get(i); t[0]+=t[2]; t[1]+=t[3]; t[3]+=.25f; boolean used=at(t[0],t[1])=='#';
        for(O o:objs) if(!used&&!o.gone&&o.type>=ENEMY&&Math.abs(o.x-t[0])<(o.type==BOSS?60:30)&&t[1]<o.y+6&&t[1]>o.y-(o.type==BOSS?90:48)){ strike(o); used=true; }
        if(used||t[1]>560) stones.remove(i); }
      for(float[] t:traps){ if(freeze>0) break; if(t[0]==0){ if(Math.abs(x-t[1])<38&&crush(t)>y-60) hurt(35); }
        else { double an=.9*Math.sin(clock*.045+t[2]); if(roll==0&&Math.hypot(t[1]+Math.sin(an)*270-x,130+Math.cos(an)*270-(y-33))<40) hurt(25); } }
      for(float[] g:plates) if(g[3]==0&&Math.abs(x-g[0])<50&&Math.abs(y-g[1])<8){ g[3]=1; for(int r=0;r<8;r++) map[r][(int)g[2]]=' '; play(2); }
      for(int i=barrels.size()-1;i>=0;i--){ float[] b=barrels.get(i); if(atk>4&&atk<13&&Math.abs(b[0]+0-x-face*30)<45&&y>370) smash(b); }
      for(int i=axes.size()-1;i>=0;i--){ float[] t=axes.get(i); if(freeze==0) t[0]+=t[2];
        if(atk>4&&Math.abs(t[0]-x-face*34)<34&&Math.abs(t[1]-y+35)<50){ t[2]=face*11; t[3]=1; }
        if(t[3]==1) for(O o:objs) if(!o.gone&&o.type>=ENEMY&&Math.abs(o.x-t[0])<30){ strike(o); t[1]=999; }
        if(t[3]==0&&roll==0&&freeze==0&&Math.abs(t[0]-x)<18&&t[1]>y-66&&t[1]<y){ hurt(22); t[1]=999; }
        if(t[1]>900||Math.abs(t[0]-x)>900) axes.remove(i); }
      for(O o:objs){ if(o.gone) continue;
        if(o.type>=ENEMY){ boolean big=o.type==BOSS; float wide=big?62:34, tall=big?84:o.kind==0?30:44; if(o.stun>0) o.stun--;
          float gap=x-o.x; boolean close=Math.abs(gap)<260&&Math.abs(y-8*S)<90;
          if(freeze>0){} else if(!big&&o.kind==4){ o.v=Math.copySign(.01f,gap); if(Math.abs(gap)<520&&clock%95==0) axes.add(new float[]{o.x,o.y-30,Math.signum(gap)*7,0}); }
          else if(!big&&o.kind==1){ o.y+=((Math.abs(gap)<130?8*S:170)-o.y)*(Math.abs(gap)<130?.07f:.03f); }
          else { float k=1; if((big||o.kind==3||o.kind==0)&&close&&(frame/50)%2==0){ o.v=Math.copySign(o.v,gap); k=big||o.kind==3?3:2.3f; }
            o.x+=o.v*k; if(o.x>o.max){ o.x=o.max; o.v=-Math.abs(o.v); } if(o.x<o.min){ o.x=o.min; o.v=Math.abs(o.v); }
            if(o.kind==2&&!big) o.y+=((Math.abs(gap)<230?y-10:240+(float)Math.sin(frame*.08+o.home)*50)-o.y)*.035f; }
          float ahead=(o.x-x)*face, reach=combo==2?62:combo==3?70:44; if(atk>4&&atk<13&&(combo==3?Math.abs(ahead)<wide+reach:ahead>-10&&ahead<wide+reach)&&o.y>y-90&&o.y-tall<y) strike(o);
          if(!o.gone&&Math.abs(o.x-x)<wide&&y>o.y-tall&&y-66<o.y){ if(vy>2){ vy=-12; jumped=false; strike(o); } else if(o.stun==0&&freeze==0&&roll==0) hurt(big?30:o.kind==3?26:20); } }
        else if(Math.abs(o.x-x)<34&&o.y>y-80&&o.y<y+8) got(o); }
      if(x>(cols-4)*S&&rings==0&&!bossAlive()){ level++; coins+=20; state=DONE; play(2); save(); }
    }
    void got(O o){ o.gone=true; play(3); if(o.type==COIN) coins++; else { rings--; coins+=3; } }

    void rect(Canvas c,int col,float a,float b,float w,float h){ p.setColor(col); c.drawRect(a,b,a+w,b+h,p); }
    void dot(Canvas c,int col,float a,float b,float r){ p.setColor(col); c.drawCircle(a,b,r,p); }
    void tri(Canvas c,int col,float a,float b,float d,float e,float f,float g){ Path q=new Path(); q.moveTo(a,b); q.lineTo(d,e); q.lineTo(f,g); q.close(); p.setColor(col); c.drawPath(q,p); }
    void text(Canvas c,String s,float a,float b,float size,int col){ p.setColor(col); p.setTextSize(size); c.drawText(s,a,b,p); }
    void button(Canvas c,String s,float a,float b,float w){ p.setColor(0xbb14233c); c.drawRoundRect(a-w/2,b-34,a+w/2,b+34,18,18,p); text(c,s,a,b+10,28,-1); }

    void oval(Canvas c,int col,float a,float b,float rx,float ry){ p.setColor(0xff2a1a2e); c.drawOval(a-rx-2.5f,b-ry-2.5f,a+rx+2.5f,b+ry+2.5f,p); p.setColor(col); c.drawOval(a-rx,b-ry,a+rx,b+ry,p); }
    void limb(Canvas c,int col,float a,float b,float d,float e,float w){ p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeWidth(w+4); p.setColor(0xff2a1a2e); c.drawLine(a,b,d,e,p); p.setStrokeWidth(w); p.setColor(col); c.drawLine(a,b,d,e,p); }
    void eye(Canvas c,int iris,float a,float b,float r){ dot(c,-1,a,b,r); dot(c,iris,a+face,b+.5f,r*.75f); dot(c,0xff101030,a+face,b+1,r*.45f); dot(c,-1,a+face-r*.2f,b-r*.3f,r*.25f); }

    float[] bone(Canvas c,int col,float a,float b,double ang,float len,float w){ float d=a+face*(float)Math.sin(ang)*len, e=b+(float)Math.cos(ang)*len; limb(c,col,a,b,d,e,w); return new float[]{d,e}; }
    void leg(Canvas c,float a,float b,double th,double bend,int up,int low,int shoe){ float[] k=bone(c,up,a,b,th,17,10), ft=bone(c,low,k[0],k[1],th-bend,17,7); oval(c,shoe,ft[0]+face*4,ft[1],9,4.5f); }
    void arm(Canvas c,float a,float b,double sh,double el,int sleeve,int skin){ float[] e=bone(c,sleeve,a,b,sh,13,8), h=bone(c,skin,e[0],e[1],sh+el,13,6); dot(c,skin,h[0],h[1],4.5f); }
    void boy(Canvas c,float a,float b){
      int f=face, skin=0xffd99a6c, sk2=0xffb87c54, den=has(0)?0xffe0a010:0xff355681, den2=has(0)?0xffb07c08:0xff263f62, cap=has(1)?0xff20a060:0xffd8382a, shirt=0xffe8e8e0;
      double ph=run/20, t1,t2,k1,k2,a1,a2,e1=.35,e2=.35, lean=0; boolean moving=ground&&Math.abs(vx)>.6f;
      if(rope>=0){ double cl=Math.sin(run/10); t1=.9+cl*.4; k1=1.8; t2=.5-cl*.4; k2=1.4; a1=2.8+cl*.25; a2=2.8-cl*.25; }
      else if(!ground){ boolean upw=vy<0; t1=upw?1.25:.55; k1=upw?1.8:.5; t2=upw?-.45:-.15; k2=upw?.9:.35; a1=upw?2.4:1.9; a2=upw?-.9:-2.0; lean=.12; }
      else if(moving){ t1=Math.sin(ph)*.85; t2=-t1; k1=.15+Math.max(0,Math.cos(ph))*1.7; k2=.15+Math.max(0,-Math.cos(ph))*1.7; a1=-t1; a2=t1; e1=e2=1.4; lean=.22; }
      else { double cr=land/9.0; t1=.12+cr*.9; k1=.1+cr*1.8; t2=-.12+cr*.5; k2=.05+cr*1.4; a1=.15; a2=-.15; }
      if(state==DONE){ a1=2.7; a2=-2.7; }
      if(atk>0){ if(!ground||combo==2){ t1=1.65; k1=.05; a1=-.9; a2=1.2; lean=-.2; } else if(combo==3){ a1=1.6; a2=-1.6; e1=e2=0; } else { a1=1.6; e1=0; a2=-.7; e2=2; lean=.25; } }
      float drop=(float)(34-Math.max(17*Math.cos(t1)+17*Math.cos(t1-k1),17*Math.cos(t2)+17*Math.cos(t2-k2))), hy=b-37+Math.max(0,Math.min(14,drop));
      if(!ground&&rope<0) hy=b-37;
      float sx=a+f*(float)Math.sin(lean)*22, sy=hy-23;
      arm(c,sx-f*4,sy+4,a2,e2,0xffc8c8c0,sk2); leg(c,a-f*3,hy,t2,k2,den2,den2,0xffa02818);
      oval(c,0xff7a4a24,sx-f*11,sy+9,8,12);
      limb(c,shirt,a,hy-4,sx,sy+3,19); limb(c,den,a,hy,a+(sx-a)*.45f,hy-10,19); limb(c,den,a+(sx-a)*.4f,hy-9,sx+f*3,sy+3,3);
      leg(c,a+f*3,hy,t1,k1,den,den,0xffd8382a);
      float nx=sx+f*2, ny=sy-14; oval(c,skin,nx,ny,12.5f,13.5f);
      p2(c,0xff33200f,nx,ny); p.setColor(cap); c.drawArc(nx-14,ny-18,nx+14,ny+6,180,180,true,p); oval(c,cap,nx-f*15,ny-6,7,3);
      eye(c,0xff5a3414,nx+f*3,ny,3.6f); eye(c,0xff5a3414,nx+f*10,ny,2.8f); limb(c,sk2,nx+f*11,ny+2,nx+f*13,ny+5,2); limb(c,safe>20?0xff601010:0xff8a3a30,nx+f*4,ny+9,nx+f*9,ny+(safe>20?10:8),2);
      arm(c,sx+f*2,sy+4,a1,e1,shirt,skin);
      if(atk>0){ float hx=a+f*24, h2=b-44, ex=hx+f*(combo==2?30:34), ey=h2+(atk-9)*3; limb(c,0xffd8a860,hx,h2,ex,ey,6); limb(c,0xff6a4020,hx+f*4,h2-8,hx+f*4,h2+8,4); }
      if(atk>4){ p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(7); p.setColor(combo==3?0xccffe060:0xaaffffff); float r=combo==3?58:42; c.drawArc(a-r,b-42-r,a+r,b-42+r,combo==3?frame*40:f>0?-45:135,combo==3?300:90,false,p); p.setStyle(Paint.Style.FILL); } }
    void p2(Canvas c,int col,float a,float b){ p.setColor(col); c.drawArc(a-14,b-15,a+14,b+9,180,180,true,p); c.drawRect(face>0?a-14:a+6,b-4,face>0?a-6:a+14,b+4,p); }

    void monkey(Canvas c,float a,float b){ int f=face, br=0xff7a4520, dk=0xff5a3014, pe=0xffdcae84; boolean move=msp>1.2f; double q=mrun/16, g=move?Math.sin(q):0;
      float bob=move?(float)Math.abs(Math.cos(q))*7:(float)Math.sin(frame*.07), by0=b-24-bob;
      p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(6); p.setColor(br); Path t=new Path(); t.moveTo(a-f*14,by0+4); t.cubicTo(a-f*40,by0+8,a-f*46,by0-30-(float)g*8,a-f*26,by0-24); c.drawPath(t,p); p.setStyle(Paint.Style.FILL);
      for(int i=0;i<2;i++){ int col=i==0?dk:br; double z=i==0?-g:g;
        float[] k=bone(c,col,a-f*11,by0+2,move?z*.9:.9,13,8), ft=bone(c,col,k[0],k[1],move?z*.9-.5-Math.max(0,z):-.9,13,5); oval(c,pe,ft[0]+f*3,ft[1],6,3);
        float[] e=bone(c,col,a+f*12,by0-2,move?-z*.8+.2:.15,14,7), h=bone(c,col,e[0],e[1],move?-z*.8+.5+Math.max(0,-z):.1,13,5); oval(c,pe,h[0]+f*2,h[1],5,3);
        if(i==0){ limb(c,br,a-f*9,by0+1,a+f*9,by0-4,20); oval(c,pe,a+f*2,by0+2,9,6); } }
      float hx=a+f*19, hy=by0-17; oval(c,br,hx-f*10,hy-1,5,6); oval(c,br,hx,hy,13,13); oval(c,pe,hx+f*3,hy+1,9,9); eye(c,0xff4a2a10,hx+f*1,hy-3,3.2f); eye(c,0xff4a2a10,hx+f*8,hy-3,2.8f); oval(c,0xffe8c09a,hx+f*6,hy+6,7,5); limb(c,0xff601810,hx+f*3,hy+8,hx+f*10,hy+7,1.5f); }

    void bird(Canvas c,float a,float b){ int f=face; boolean sit=still>150; float w=sit?.1f:(float)Math.sin(frame*.6f);
      for(int i=-1;i<2;i++) limb(c,0xff2a68b8,a-f*9,b+3,a-f*25,b+6+i*5,4);
      tri(c,0xff2a68b8,a-f*2,b-3,a-f*20,b-6-w*20,a+f*5,b+2);
      oval(c,0xff3f98d8,a,b,13,10); oval(c,0xfff0e8d8,a+f*3,b+4,9,5); oval(c,0xff4aa8e8,a+f*9,b-8,9,8.5f);
      eye(c,0xff201830,a+f*11,b-10,3.2f); tri(c,0xffe89020,a+f*16,b-10,a+f*26,b-7,a+f*16,b-4);
      for(int i=0;i<3;i++) limb(c,i==1?0xff62b8f0:0xff2f7cc8,a-f*i*3,b-2+i,a-f*(13+i*3),b-2-w*(17-i*3)+i*4,5);
      limb(c,0xffc87820,a,b+10,a,b+14,2); limb(c,0xffc87820,a+f*5,b+9,a+f*5,b+13,2); }

    void foe(Canvas c,O o){ int d=o.v>0?1:-1; float a=o.x, b=o.y; double w=Math.sin(frame*.3+o.home); boolean big=o.type==BOSS;
      if(!big&&o.kind==4){ limb(c,0xff4a3040,a-8,b-20,a-10,b-3,9); limb(c,0xff4a3040,a+8,b-20,a+10,b-3,9); oval(c,0xff8a8a98,a,b-34,15,18); oval(c,0xffd09060,a,b-58,11,11); oval(c,0xff606070,a,b-66,13,7); dot(c,0xffff3020,a+d*5,b-58,2.5f);
        limb(c,0xff7a5030,a+d*14,b-34,a+d*26,b-62,4); oval(c,0xffd0d8e0,a+d*27,b-60,8,11); }
      else if(big||o.kind==3){ float k=big?2:1; int fur=big?0xff4a2c28:0xff6a4a38;
        for(int i=-1;i<2;i+=2){ limb(c,fur,a+i*14*k,b-14*k,a+i*14*k+(float)w*7*i*k,b-2,6*k); }
        oval(c,fur,a,b-23*k,25*k,16*k); for(int i=-3;i<3;i++) tri(c,0xff2a1a14,a+i*7*k,b-36*k,a+i*7*k+3*k,b-46*k,a+i*7*k+7*k,b-36*k);
        oval(c,fur,a+d*22*k,b-20*k,13*k,12*k); oval(c,0xffc08878,a+d*33*k,b-16*k,6*k,6*k); dot(c,0xffff3020,a+d*23*k,b-25*k,2.8f*k);
        tri(c,0xfff8f0d8,a+d*27*k,b-13*k,a+d*35*k,b-27*k,a+d*31*k,b-11*k); }
      else if(o.kind==0){ for(int i=6;i>=0;i--) oval(c,i%2==0?0xff4a8a28:0xffb8b830,a-d*i*9,b-7-(float)Math.sin(frame*.25+i)*4,7-i*.5f,6-i*.4f);
        limb(c,0xff4a8a28,a,b-8,a+d*8,b-24,9); oval(c,0xff5a9a30,a+d*12,b-26,9,7); dot(c,0xffffe000,a+d*14,b-28,2.5f); if(frame%40<14) limb(c,0xffe02040,a+d*20,b-24,a+d*30,b-22,1.5f); }
      else if(o.kind==1){ p.setStrokeWidth(2); p.setColor(0xccffffff); c.drawLine(a,0,a,b-24,p);
        for(int i=-1;i<2;i+=2) for(int j=0;j<4;j++){ float kx=a+i*(17+j*3), ky=b-34+j*7+(float)w*3; limb(c,0xff201418,a+i*8,b-20,kx,ky,2); limb(c,0xff201418,kx,ky,kx+i*7,ky+13,2); }
        oval(c,0xff2a1a20,a,b-25,13,14); oval(c,0xff3a2430,a,b-10,9,8); oval(c,0xffd02030,a,b-27,4,6); dot(c,0xffff4040,a-4,b-11,2); dot(c,0xffff4040,a+4,b-11,2); }
      else { float fl=(float)Math.sin(frame*.45+o.home)*18; for(int i=-1;i<2;i+=2){ Path q=new Path(); q.moveTo(a,b-24); q.lineTo(a+i*22,b-32-fl); q.lineTo(a+i*40,b-18-fl*.6f); q.lineTo(a+i*26,b-20-fl*.3f); q.lineTo(a+i*16,b-10); q.close(); p.setColor(0xff3a2848); c.drawPath(q,p); }
        oval(c,0xff4a3458,a,b-20,9,11); tri(c,0xff4a3458,a-8,b-27,a-6,b-40,a-1,b-29); tri(c,0xff4a3458,a+8,b-27,a+6,b-40,a+1,b-29); dot(c,0xffffd020,a-3,b-23,2); dot(c,0xffffd020,a+3,b-23,2); }
      if(o.hp>1){ rect(c,0xaa000000,a-22,b-(big?108:58),44,6); rect(c,0xffff3040,a-22,b-(big?108:58),44f*o.hp/(big?8:3),6); } }

    void tree(Canvas c,float a){ limb(c,0xff7a4a30,a+110,450,a+90,330,42); limb(c,0xff7a4a30,a+90,330,a+120,180,34); limb(c,0xff9a6840,a+100,400,a+88,340,8);
      int[] g={0xff2e8a50,0xff48b050,0xff78cc50}; for(int i=0;i<3;i++){ dot(c,g[i],a+55+i*8,170-i*28,62-i*10); dot(c,g[i],a+125+i*4,140-i*26,70-i*12); dot(c,g[i],a+180-i*9,180-i*26,52-i*8); } }

    void world(Canvas c){ int w=level%4;
      int[] hi={0xff58b8f0,0xff1878e8,0xffff9060,0xff100c28}, lo={0xffd8f4ff,0xffa0f0d8,0xffffe0a0,0xff3a2868}, top={0xffe85a18,0xff6fd030,0xff8fc040,0xff8a70c0}, soil={0xff9a2410,0xff23501c,0xffa0532a,0xff2c2448};
      p.setShader(new LinearGradient(0,0,0,440,hi[w],lo[w],Shader.TileMode.CLAMP)); c.drawRect(0,0,W,540,p); p.setShader(null);
      for(int i=-1;i<W/300+2;i++){ float a=i*300-cam*.15f%300; if(w<3){ dot(c,0xeeffffff,a+60,90,26); dot(c,0xeeffffff,a+95,80,36); dot(c,0xeeffffff,a+135,95,26); dot(c,w==0?0xff90c8d8:w==1?0xff58c8a8:0xffd89870,a+150,520,200); } else { dot(c,-1,a+150,120,3); dot(c,-1,a+40,230,2); dot(c,-1,a+250,60,2); } }
      for(int i=-1;i<W/320+2;i++){ float a=i*320-cam*.4f%320;
        if(w==1) tree(c,a);
        else if(w==2){ rect(c,0xffc07848,a+60,330,120,102); tri(c,0xff8a6428,a+35,336,a+120,250,a+205,336); rect(c,0xff5a3018,a+100,372,36,60); rect(c,0xffffe080,a+146,360,22,22); limb(c,0xff7a4a30,a+260,430,a+260,300,14); dot(c,0xff48a048,a+260,290,48); }
        else if(w==0){ rect(c,0xffb8a098,a+70,240,90,200); for(int k=0;k<4;k++) rect(c,0xffb8a098,a+70+k*24,222,16,20); rect(c,0xff604850,a+102,290,26,42); tri(c,0xffd04030,a+180,300,a+215,220,a+250,300); rect(c,0xffc8b0a8,a+188,300,54,140); }
        else { tri(c,0xff241c48,a,0,a+60,190,a+120,0); tri(c,0xff60e0e8,a+200,440,a+216,370,a+232,440); tri(c,0xffc060f0,a+228,440,a+244,395,a+258,440); } }
      c.save(); c.translate(-cam,0);
      for(int k=(int)(cam/S);k<Math.min(cols,(int)((cam+W)/S)+1);k++){ float a=k*S;
        if(k%7==3&&map[7][k]==' '){ rect(c,0xff6a3a20,a+24,385,6,47); float fl=(float)Math.sin(frame*.4+k)*4; dot(c,0x44ffa030,a+27,374,22+fl); oval(c,0xffff8020,a+27,376,7,11+fl); oval(c,0xffffe060,a+27,380,3,5); }
        for(int r=0;r<10;r++){ float b=r*S; char t=map[r][k];
        if(t=='#'){ rect(c,soil[w],a,b,S,S); dot(c,0x33000000,a+15,b+35,7); dot(c,0x22ffffff,a+40,b+22,4);
          if(w==0||w==3){ rect(c,top[w],a+3,b+3,S-6,S/2-5); rect(c,top[w],a+3,b+S/2+2,S/2-5,S/2-5); }
          if(r>0&&map[r-1][k]!='#'){ rect(c,top[w],a,b,S,13); for(int i=0;i<3;i++) dot(c,top[w],a+9+i*18,b+12,9); rect(c,0x66ffffff,a,b+1,S,4); } }
        if(t=='^') for(int i=0;i<3;i++) tri(c,0xffd8e0e8,a+i*18,b+S,a+i*18+9,b+14,a+i*18+18,b+S);
        if(t=='~'){ rect(c,0xcc2088e8,a,b+8,S,S-8); dot(c,0xffa0e0ff,a+(frame+k*9)%S,b+11,5); }
        if(t=='S') for(int i=0;i<4;i++) rect(c,i==0?0xffe03030:0xff707880,a+6,b+22+i*9,S-12,5); } }
      for(float[] wl:walls){ for(float a=wl[0]+S;a<wl[1]-S;a+=S) for(int r=4;r<8;r++){ rect(c,0xaa7a5a48,a+2,r*S+2,S-4,S-4); rect(c,0x55ffe0a0,a+8,r*S+24,S-16,4); } }
      float ex=(cols-3)*S; boolean open=rings==0&&!bossAlive(); oval(c,open?0xff30d070:0xff706058,ex+30,8*S-52,30,50); text(c,open?"GO":"LOCK",ex+30,8*S-45,20,-1);
      O near=null; boolean danger=false;
      for(O o:objs){ if(o.gone) continue;
        if(o.type==RING&&(near==null||Math.abs(o.x-x)<Math.abs(near.x-x))) near=o;
        if(o.type>=ENEMY&&Math.abs(o.x-x)<420) danger=true;
        if(o.type==COIN){ float r=13*(.35f+.65f*Math.abs((float)Math.cos(frame*.08+o.x))); oval(c,0xffffd030,o.x,o.y,r,13); rect(c,0xfffff0a0,o.x-2,o.y-7,4,14); }
        else if(o.type==RING){ p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(10); p.setColor(0xffc07000); c.drawOval(o.x-16,o.y-29,o.x+16,o.y+29,p); p.setStrokeWidth(5); p.setColor(0xffffe040); c.drawOval(o.x-16,o.y-29,o.x+16,o.y+29,p); p.setStyle(Paint.Style.FILL); }
        else foe(c,o); }
      for(float[] r:ropes){ float[] q=tip(r,r[2]); limb(c,0xffb08850,r[0],r[1],q[0],q[1],6); for(float u=.1f;u<1;u+=.11f){ float[] m=tip(r,r[2]*u); dot(c,0xff7a5830,m[0],m[1],4); } dot(c,0xff5a3a20,r[0],r[1],9); }
      for(float[] g:plates){ rect(c,g[3]==0?0xffe03030:0xff30d060,g[0]-30,g[1]-6,60,6); if(g[3]==0) for(int i=0;i<4;i++) rect(c,0xff404858,g[2]*S+5+i*13,0,6,432); }
      for(float[] b:barrels){ oval(c,0xff9a5a28,b[0],410,18,22); rect(c,0xff505058,b[0]-19,398,38,5); rect(c,0xff505058,b[0]-19,418,38,5); dot(c,b[1]==0?0xffff3040:0xffffd040,b[0],410,6); }
      for(float[] t:traps){ if(t[0]==0){ float h=crush(t); limb(c,0xff707888,t[1],0,t[1],h-40,14); oval(c,0xff505868,t[1],h-24,34,24); }
        else { double an=.9*Math.sin(clock*.045+t[2]); float bx2=t[1]+(float)Math.sin(an)*270, by2=130+(float)Math.cos(an)*270; limb(c,0xff807060,t[1],130,bx2,by2,5); oval(c,0xffd8e0ea,bx2,by2,30,14); dot(c,0xff606878,bx2,by2,6); } }
      for(float[] t:axes){ limb(c,0xff7a5030,t[0],t[1]-12,t[0],t[1]+12,4); oval(c,0xffd0d8e0,t[0],t[1]-8,9,7); }
      for(float[] t:stones){ oval(c,0xff909098,t[0],t[1],6,6); }
      monkey(c,mx,my); if(safe%10<6){ c.save(); if(roll>0){ c.rotate(face*(24-roll)*15,x,y-20); c.scale(.65f,.65f,x,y-20); boy(c,x,y+14); } else boy(c,x,y); c.restore(); } bird(c,bx,by);
      if(danger) text(c,"!",bx,by-28,34,0xffff2020);
      if(near!=null&&Math.abs(near.x-x)>W*.6f) text(c,near.x>x?"ring ▶":"◀ ring",bx,by-52,22,-1);
      c.restore(); }
    protected void onDraw(Canvas c){
      if(state==PLAY) step(); else frame++;
      scale=getHeight()/540f; W=getWidth()/scale; c.save(); c.scale(scale,scale); p.setTextAlign(Paint.Align.CENTER); p.setTypeface(Typeface.DEFAULT_BOLD);
      if(state==TITLE||state==SHOP){ c.drawColor(0xff1d3a63); text(c,state==SHOP?"SHOP":"REX'S ADVENTURE",W/2,75,54,0xffffd040); text(c,"Coins: "+coins,W/2,120,28,-1);
        if(state==SHOP){ for(int i=0;i<7;i++) button(c,ITEM[i]+(has(i)?"  ✓":"  "+PRICE[i]),W*(i%2==0?.28f:.72f),175+i/2*70,W*.4f); button(c,"BACK",W/2,480,220); }
        else { boy(c,W/2,320); monkey(c,W/2-80,320); bird(c,W/2+70,240); button(c,"PLAY  (level "+(level+1)+")",W*.35f,420,320); button(c,"SHOP",W*.68f,420,220); } }
      else { world(c);
        p.setColor(0xaa000000); c.drawRect(18,16,324,46,p); rect(c,hp>40?0xff30d060:0xffff4030,21,19,300*hp/max(),24); text(c,"HP "+(int)hp,171,39,22,-1);
        text(c,"Rings left: "+rings,W*.5f,40,26,0xff102040); text(c,"Coins: "+coins,W-110,40,26,0xff102040); text(c,WORLD[level%4],W*.5f,72,20,0xff102040);
        if(state==PLAY){ button(c,"◀",80,480,110); button(c,"▶",210,480,110); button(c,"JUMP",W-95,480,140); button(c,"HIT",W-242,480,120); button(c,"SLING",W-376,480,120); text(c,"♥ "+lives,370,40,28,0xffc01030); button(c,"II",W-50,90,60); button(c,"ROLL",W-95,400,140); button(c,"TIME "+sand,W-242,400,130); if(energy<90){ rect(c,0xaa000000,20,54,184,12); rect(c,0xff40c0ff,22,56,2*energy,8); } if(freeze>0){ rect(c,0x33ffc040,0,0,W,540); } }
        else { String t=state==PAUSE?"Paused":state==DONE?"Level complete!":"Rex needs another try"; p.setColor(0xcc000000); c.drawRect(0,150,W,390,p); text(c,t,W/2,220,48,-1);
          button(c,state==PAUSE?"RESUME":state==DONE?"NEXT":"RETRY",W*.35f,320,220); button(c,"SHOP",W*.65f,320,220); } }
      c.restore(); postInvalidateDelayed(state==PLAY?16:50);
    }
    public boolean onTouchEvent(MotionEvent e){
      int a=e.getActionMasked(), i=e.getActionIndex();
      if(state==PLAY){ left=right=jump=shoot=false;
        for(int k=0;k<e.getPointerCount();k++){ if((a==1||a==3||a==6)&&k==i) continue; float px=e.getX(k)/scale;
          if(e.getY(k)/scale<140){ if(a==0&&px>W-100) pause(); } else if(e.getY(k)/scale>365&&e.getY(k)/scale<440&&px>W-305){ if((a==0||a==5)&&k==i){ if(px>W-170) roll(); else timeStop(); } } else if(px<145) left=true; else if(px<300) right=true; else if(px>W-175) jump=true; else if(px>W-305){ if((a==0||a==5)&&k==i) hit(); } else if(px>W-440) shoot=true; }
        return true; }
      if(a!=0) return true; float px=e.getX()/scale, py=e.getY()/scale;
      if(state==TITLE){ if(py>370){ if(px<W*.53f) load(); else { back=TITLE; state=SHOP; } } }
      else if(state==SHOP){ if(py>445) state=back; else if(py>140&&py<420){ int n=(int)((py-140)/70)*2+(px<W/2?0:1); if(n<7&&!has(n)&&coins>=PRICE[n]){ coins-=PRICE[n]; owned|=1<<n; play(3); save(); } } }
      else if(py>280&&py<360){ if(px>W/2){ back=state; state=SHOP; } else if(state==PAUSE) state=PLAY; else if(state==DEAD&&lives>1){ lives--; x=cx; y=8*S; vx=vy=fly=0; rope=-1; hp=max(); safe=90; stones.clear(); axes.clear(); hang=0; roll=0; state=PLAY; } else load(); }
      return true; }
  }
}
