package com.xhamiaikra.watch;
import androidx.annotation.NonNull;
import androidx.wear.watchface.complications.data.*;
import androidx.wear.watchface.complications.datasource.*;
import org.json.*; import java.io.*; import java.text.*; import java.util.*;
public class NextPrayerService extends ComplicationDataSourceService {
  JSONObject data;
  String[] names={"Sabahu","Lindja e diellit","Dreka","Ikindia","Akshami","Jacia"};
  public void onCreate(){ super.onCreate(); try{ InputStream in=getAssets().open("kohet.json"); byte[] b=new byte[in.available()]; in.read(b); data=new JSONObject(new String(b,"UTF-8")); }catch(Exception e){ data=new JSONObject(); } }
  String[] timesFor(Calendar cal){ String key=new SimpleDateFormat("MM-dd",Locale.US).format(cal.getTime()); JSONArray a=data.optJSONArray(key); if(a==null)a=data.optJSONArray("02-28"); String[] t=new String[6]; for(int i=0;i<6;i++)t[i]=a!=null?a.optString(i,"--:--"):"--:--"; return t; }
  Calendar at(Calendar base,String hm){ Calendar c=(Calendar)base.clone(); String[] s=hm.split(":"); c.set(Calendar.HOUR_OF_DAY,Integer.parseInt(s[0])); c.set(Calendar.MINUTE,Integer.parseInt(s[1])); c.set(Calendar.SECOND,0); return c; }
  ComplicationData build(){
    Calendar now=Calendar.getInstance(); String[] t=timesFor(now); int idx=-1; Calendar target=null; Calendar day=(Calendar)now.clone();
    for(int i=0;i<6;i++){ Calendar c=at(now,t[i]); if(c.after(now)){ idx=i; target=c; break; } }
    if(idx<0){ day.add(Calendar.DAY_OF_YEAR,1); idx=0; target=at(day,timesFor(day)[0]); }
    String name=(idx==2&&day.get(Calendar.DAY_OF_WEEK)==Calendar.FRIDAY)?"Xhumaja":names[idx];
    long mins=Math.max(0,(target.getTimeInMillis()-now.getTimeInMillis())/60000);
    String text=name+" "+new SimpleDateFormat("HH:mm",Locale.US).format(target.getTime());
    String title="pas "+(mins/60)+":"+String.format(Locale.US,"%02d",mins%60);
    return new ShortTextComplicationData.Builder(
      new PlainComplicationText.Builder(text).build(),
      new PlainComplicationText.Builder(text+" "+title).build())
      .setTitle(new PlainComplicationText.Builder(title).build()).build();
  }
  public ComplicationData getPreviewData(@NonNull ComplicationType type){ return build(); }
  public void onComplicationRequest(@NonNull ComplicationRequest request,@NonNull ComplicationRequestListener listener){ try{ listener.onComplicationData(build()); }catch(Exception e){} }
  }
