
package com.xhamiaikra.watch;
import android.app.Activity; import android.content.*; import android.graphics.*; import android.os.*;
import android.view.*; import org.json.*; import java.io.*; import java.text.*; import java.util.*;
public class MainActivity extends Activity {
  WatchView view;
  protected void onCreate(Bundle b){ super.onCreate(b); view=new WatchView(this); setContentView(view); }
  protected void onResume(){ super.onResume(); view.start(); }
  protected void onPause(){ view.stop(); super.onPause(); }

  class WatchView extends View {
    Paint p=new Paint(Paint.ANTI_ALIAS_FLAG); Handler h=new Handler(Looper.getMainLooper());
    JSONObject data; int page=0, lang=0; float downX,downY,scroll=0; int lastHour=-1, dhikrIdx=0; long dhikrUntil=0;
    String[][] names={{"Sabahu","Lindja e diellit","Dreka","Ikindia","Akshami","Jacia"},
      {"Fajr","Soluppgång","Dhuhr","Asr","Maghrib","Isha"},
      {"الفجر","الشروق","الظهر","العصر","المغرب","العشاء"}};
    String[] jumuah={"Xhumaja","Jumuah","الجمعة"};
    String[] nextLbl={"NAMAZI TJETËR","NÄSTA BÖN","الصلاة القادمة"};
    String[] after={"pas","om","بعد"};
    int[] iqamaMin={20,0,15,15,5,15};
    String[][] dhikr={
      {"سُبْحَانَ اللهِ وَبِحَمْدِهِ","SubhanAllahi ue bihamdihi"},
      {"أَسْتَغْفِرُ اللهَ وَأَتُوبُ إِلَيْهِ","Estagfirullahe ue etubu ilejhi"},
      {"لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللهِ","La haule ue la ku-uete il-la bil-lah"},
      {"اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ","Allahumme sal-li ala Muhammed"},
      {"حَسْبُنَا اللهُ وَنِعْمَ الْوَكِيلُ","HasbunAllahu ue ni'mel uekil"},
      {"اللهُ أَكْبَرُ، الْحَمْدُ لِلَّهِ، سُبْحَانَ اللهِ","Allahu Ekber, Elhamdulilah, SubhanAllah"}};
    Runnable tick=new Runnable(){ public void run(){ checkHourly(); invalidate(); h.postDelayed(this,1000);} };
    WatchView(Context c){ super(c); try{ InputStream in=getAssets().open("kohet.json"); byte[] buf=new byte[in.available()]; in.read(buf); data=new JSONObject(new String(buf,"UTF-8")); }catch(Exception e){ data=new JSONObject(); } }
    void start(){ h.removeCallbacks(tick); h.post(tick); }
    void stop(){ h.removeCallbacks(tick); }
    String[] timesFor(Calendar cal){
      String key=new SimpleDateFormat("MM-dd",Locale.US).format(cal.getTime());
      JSONArray a=data.optJSONArray(key); if(a==null) a=data.optJSONArray("02-28");
      String[] t=new String[6]; for(int i=0;i<6;i++) t[i]=a!=null?a.optString(i,"--:--"):"--:--"; return t;
    }
    Calendar at(Calendar base,String hm){ Calendar c=(Calendar)base.clone(); String[] s=hm.split(":"); c.set(Calendar.HOUR_OF_DAY,Integer.parseInt(s[0])); c.set(Calendar.MINUTE,Integer.parseInt(s[1])); c.set(Calendar.SECOND,0); return c; }
    int nextIndex(Calendar now,String[] t){ for(int i=0;i<6;i++) if(at(now,t[i]).after(now)) return i; return -1; }
    String name(int i,Calendar cal){ if(i==2 && cal.get(Calendar.DAY_OF_WEEK)==Calendar.FRIDAY) return jumuah[lang]; return names[lang][i]; }
    String countdown(long ms){ long s=Math.max(0,ms/1000); return String.format(Locale.US,"%d:%02d:%02d",s/3600,(s%3600)/60,s%60); }
    int battery(){ Intent i=registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED)); if(i==null) return -1; int l=i.getIntExtra(BatteryManager.EXTRA_LEVEL,-1),sc=i.getIntExtra(BatteryManager.EXTRA_SCALE,100); return l*100/sc; }
    void vibrate(long ms){ Vibrator v=(Vibrator)getSystemService(VIBRATOR_SERVICE); if(v!=null) v.vibrate(VibrationEffect.createOneShot(ms,VibrationEffect.DEFAULT_AMPLITUDE)); }
    void checkHourly(){
      Calendar now=Calendar.getInstance(); String[] t=timesFor(now);
      if(now.get(Calendar.MINUTE)==0 && now.get(Calendar.SECOND)<2 && lastHour!=now.get(Calendar.HOUR_OF_DAY)){
        lastHour=now.get(Calendar.HOUR_OF_DAY);
        if(now.after(at(now,t[0])) && now.before(at(now,t[5]))){ dhikrUntil=System.currentTimeMillis()+30000; dhikrIdx=(dhikrIdx+1)%dhikr.length; vibrate(200); }
      }
      // 15 min warning
      int ni=nextIndex(now,t); if(ni>=0){ long diff=at(now,t[ni]).getTimeInMillis()-now.getTimeInMillis(); if(diff<15*60*1000 && diff>15*60*1000-2000) vibrate(600); }
    }
    public boolean onTouchEvent(MotionEvent e){
      if(e.getAction()==MotionEvent.ACTION_DOWN){ downX=e.getX(); downY=e.getY(); if(System.currentTimeMillis()<dhikrUntil){ dhikrUntil=0; invalidate(); } }
      if(e.getAction()==MotionEvent.ACTION_MOVE && page==2){ scroll+=downY-e.getY(); downY=e.getY(); invalidate(); }
      if(e.getAction()==MotionEvent.ACTION_UP){
        float dx=e.getX()-downX;
        if(Math.abs(dx)>60){ page=(page+(dx<0?1:2))%3; scroll=0; }
        else if(e.getEventTime()-e.getDownTime()>600){ lang=(lang+1)%3; }
        invalidate();
      }
      return true;
    }
    void text(Canvas c,String s,float x,float y,float size,int color,boolean bold){
      p.setColor(color); p.setTextSize(size); p.setTextAlign(Paint.Align.CENTER);
      p.setTypeface(bold?Typeface.DEFAULT_BOLD:Typeface.DEFAULT);
      // shrink to fit width
      float max=getWidth()*0.82f; while(p.measureText(s)>max && size>10){ size-=2; p.setTextSize(size); }
      c.drawText(s,x,y,p);
    }
    protected void onDraw(Canvas c){
      int W=getWidth(),H=getHeight(); float cx=W/2f,cy=H/2f,R=Math.min(W,H)/2f;
      c.drawColor(Color.rgb(4,20,14));
      // thin compass ring
      p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(R*0.055f); p.setColor(Color.rgb(35,45,40));
      c.drawCircle(cx,cy,R*0.97f,p); p.setStyle(Paint.Style.FILL);
      String[] dirs={"N","NE","E","SE","S","SW","W","NW"};
      for(int i=0;i<72;i++){ double a=Math.toRadians(i*5-90); float r1=R*0.945f,r2=R*(i%6==0?0.995f:0.975f);
        p.setColor(Color.LTGRAY); p.setStrokeWidth(i%6==0?3:1.5f); p.setStyle(Paint.Style.STROKE);
        c.drawLine(cx+(float)Math.cos(a)*r1,cy+(float)Math.sin(a)*r1,cx+(float)Math.cos(a)*r2,cy+(float)Math.sin(a)*r2,p); p.setStyle(Paint.Style.FILL); }
      for(int i=0;i<8;i++){ double a=Math.toRadians(i*45-90);
        text(c,dirs[i],cx+(float)Math.cos(a)*R*0.90f,cy+(float)Math.sin(a)*R*0.90f+R*0.03f,R*(i%2==0?0.075f:0.055f),i==0?Color.rgb(255,140,0):Color.LTGRAY,true); }
      Calendar now=Calendar.getInstance(); String[] t=timesFor(now); int ni=nextIndex(now,t);
      // iqama page: a prayer just entered and iqama not passed
      int iqamaFor=-1; Calendar iqamaAt=null;
      for(int i=0;i<6;i++){ if(i==1) continue; Calendar start=at(now,t[i]); Calendar iq=(Calendar)start.clone(); iq.add(Calendar.MINUTE,iqamaMin[i]);
        if(!now.before(start)&&now.before(iq)){ iqamaFor=i; iqamaAt=iq; } }
      if(System.currentTimeMillis()<dhikrUntil){
        text(c,"Përkujtim dhikri",cx,cy-R*0.42f,R*0.09f,Color.rgb(212,175,55),true);
        text(c,dhikr[dhikrIdx][0],cx,cy-R*0.05f,R*0.13f,Color.WHITE,true);
        text(c,dhikr[dhikrIdx][1],cx,cy+R*0.22f,R*0.085f,Color.rgb(160,220,180),false);
        return;
      }
      if(iqamaFor>=0){
        text(c,name(iqamaFor,now),cx,cy-R*0.38f,R*0.16f,Color.rgb(212,175,55),true);
        text(c,"Ikameti "+new SimpleDateFormat("HH:mm",Locale.US).format(iqamaAt.getTime()),cx,cy-R*0.08f,R*0.13f,Color.WHITE,true);
        text(c,after[lang]+" "+countdown(iqamaAt.getTimeInMillis()-now.getTimeInMillis()),cx,cy+R*0.28f,R*0.20f,Color.rgb(60,220,140),true);
        return;
      }
      if(page==0){
        text(c,"🔋 "+battery()+"%",cx,cy-R*0.62f,R*0.09f,Color.rgb(60,220,140),false);
        text(c,"XHAMIA IKRA",cx,cy-R*0.46f,R*0.10f,Color.rgb(212,175,55),true);
        text(c,new SimpleDateFormat("HH:mm",Locale.US).format(now.getTime()),cx,cy+R*0.10f,R*0.42f,Color.WHITE,true);
        text(c,new SimpleDateFormat("EEEE, d MMMM",lang==1?new Locale("sv"):new Locale("sq")).format(now.getTime()),cx,cy+R*0.28f,R*0.09f,Color.LTGRAY,false);
        Calendar target; int idx; Calendar day=(Calendar)now.clone();
        if(ni>=0){ idx=ni; target=at(now,t[ni]); }
        else { day.add(Calendar.DAY_OF_YEAR,1); idx=0; target=at(day,timesFor(day)[0]); }
        text(c,nextLbl[lang],cx,cy+R*0.44f,R*0.08f,Color.GRAY,true);
        text(c,name(idx,day)+"  "+new SimpleDateFormat("HH:mm",Locale.US).format(target.getTime()),cx,cy+R*0.60f,R*0.12f,Color.rgb(212,175,55),true);
        text(c,after[lang]+" "+countdown(target.getTimeInMillis()-now.getTimeInMillis()),cx,cy+R*0.76f,R*0.12f,Color.rgb(60,220,140),true);
      } else if(page==1){
        text(c,"XHAMIA IKRA",cx,cy-R*0.66f,R*0.09f,Color.rgb(212,175,55),true);
        for(int i=0;i<6;i++){ float y=cy-R*0.42f+i*R*0.19f; boolean isNext=(i==ni);
          text(c,name(i,now)+"   "+t[i],cx,y,R*0.13f,isNext?Color.rgb(60,220,140):Color.WHITE,isNext); }
      } else {
        text(c,new SimpleDateFormat("MMMM yyyy",new Locale("sq")).format(now.getTime()),cx,cy-R*0.66f,R*0.10f,Color.rgb(212,175,55),true);
        Calendar d=(Calendar)now.clone(); d.set(Calendar.DAY_OF_MONTH,1);
        int days=d.getActualMaximum(Calendar.DAY_OF_MONTH);
        for(int dayNum=1;dayNum<=days;dayNum++){ d.set(Calendar.DAY_OF_MONTH,dayNum); String[] tt=timesFor(d);
          float y=cy-R*0.45f+(dayNum-1)*R*0.16f-scroll; if(y<cy-R*0.55f||y>cy+R*0.8f) continue;
          boolean today=dayNum==now.get(Calendar.DAY_OF_MONTH);
          text(c,dayNum+"  "+tt[0]+" "+tt[2]+" "+tt[3]+" "+tt[4]+" "+tt[5],cx,y,R*0.085f,today?Color.rgb(60,220,140):Color.WHITE,today); }
      }
      // page dots
      for(int i=0;i<3;i++){ p.setColor(i==page?Color.rgb(255,140,0):Color.DKGRAY); c.drawCircle(cx+(i-1)*R*0.12f,H-R*0.06f,R*0.03f,p); }
    }
  }
}
