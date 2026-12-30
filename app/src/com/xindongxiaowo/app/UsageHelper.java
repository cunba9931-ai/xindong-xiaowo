package com.xindongxiaowo.app;
import android.app.*; import android.app.usage.*; import android.content.*; import android.content.pm.*;
import android.os.*; import org.json.*; import java.util.*;
// 今日各应用前台时长 + 正在使用的软件。需用户在系统设置开启「使用情况访问权限」。
public class UsageHelper {
  static JSONObject cache=null; static long cacheAt=0; static boolean cacheGranted=false;
  static boolean has(Context c){
    try{
      AppOpsManager ops=(AppOpsManager)c.getSystemService(Context.APP_OPS_SERVICE);
      int mode=ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,android.os.Process.myUid(),c.getPackageName());
      return mode==AppOpsManager.MODE_ALLOWED;
    }catch(Exception e){return false;}
  }
  static JSONArray appsCache=null; static long appsCacheAt=0;
  // 已装软件列表（有桌面图标、可打开的），名称+包名。对方开启同步且未关闭共享开关才上报。
  static synchronized JSONArray installedApps(Context c){
    long now=System.currentTimeMillis();
    if(appsCache!=null&&now-appsCacheAt<600000)return appsCache;
    JSONArray arr=new JSONArray();
    try{
      PackageManager pm=c.getPackageManager();
      Intent main=new Intent(Intent.ACTION_MAIN); main.addCategory(Intent.CATEGORY_LAUNCHER);
      List<ResolveInfo> list=pm.queryIntentActivities(main,0);
      Map<String,String> byPkg=new HashMap<>();
      if(list!=null)for(ResolveInfo ri:list){
        if(ri.activityInfo==null)continue;
        String pkg=ri.activityInfo.packageName;
        if(pkg==null||pkg.equals(c.getPackageName()))continue;
        String name=ri.loadLabel(pm)==null?pkg:ri.loadLabel(pm).toString().trim();
        if(name.isEmpty())name=pkg;
        if(!byPkg.containsKey(pkg))byPkg.put(pkg,name);
      }
      List<Map.Entry<String,String>> es=new ArrayList<>(byPkg.entrySet());
      Collections.sort(es,(a,b)->a.getValue().compareToIgnoreCase(b.getValue()));
      for(Map.Entry<String,String> e:es){
        JSONObject o=new JSONObject(); o.put("name",e.getValue()); o.put("pkg",e.getKey()); arr.put(o);
      }
    }catch(Exception e){}
    appsCache=arr; appsCacheAt=now; return arr;
  }
  static String label(Context c,String pkg){
    try{PackageManager pm=c.getPackageManager();
      return pm.getApplicationLabel(pm.getApplicationInfo(pkg,0)).toString();
    }catch(Exception e){return pkg;}
  }
  static synchronized JSONObject collect(Context c){
    boolean granted=has(c);
    long now=System.currentTimeMillis();
    if(cache!=null&&granted==cacheGranted&&now-cacheAt<60000)return cache;
    JSONObject out=new JSONObject();
    try{
      out.put("usageGranted",granted);
      out.put("currentApp",""); out.put("currentPkg","");
      out.put("usage",new JSONArray()); out.put("usageUpdated",now);
      if(granted){
        Calendar cal=Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY,0);cal.set(Calendar.MINUTE,0);
        cal.set(Calendar.SECOND,0);cal.set(Calendar.MILLISECOND,0);
        long start=cal.getTimeInMillis();
        UsageStatsManager usm=(UsageStatsManager)c.getSystemService(Context.USAGE_STATS_SERVICE);
        // 今日各应用前台时长
        Map<String,Long> totals=new HashMap<>();
        List<UsageStats> stats=usm.queryUsageStats(UsageStatsManager.INTERVAL_BEST,start,now);
        if(stats!=null)for(UsageStats s:stats){
          long t=s.getTotalTimeInForeground();
          if(t<=0||c.getPackageName().equals(s.getPackageName()))continue;
          Long old=totals.get(s.getPackageName());
          totals.put(s.getPackageName(),(old==null?0:old)+t);
        }
        List<Map.Entry<String,Long>> list=new ArrayList<>(totals.entrySet());
        Collections.sort(list,(a,b)->Long.compare(b.getValue(),a.getValue()));
        JSONArray arr=new JSONArray();
        for(int i=0;i<Math.min(15,list.size());i++){
          JSONObject o=new JSONObject();
          o.put("name",label(c,list.get(i).getKey()));
          o.put("pkg",list.get(i).getKey());
          o.put("ms",list.get(i).getValue());
          arr.put(o);
        }
        out.put("usage",arr);
        // 正在使用的软件：取最近一次切到前台且尚未退到后台的应用
        String current="";
        UsageEvents events=usm.queryEvents(Math.max(start,now-12L*3600*1000),now);
        if(events!=null){
          UsageEvents.Event e=new UsageEvents.Event();
          while(events.hasNextEvent()){
            events.getNextEvent(e);
            int type=e.getEventType();
            if(type==UsageEvents.Event.MOVE_TO_FOREGROUND){
              current=e.getPackageName();
            }else if(type==UsageEvents.Event.MOVE_TO_BACKGROUND
                ||type==23){ // ACTIVITY_STOPPED
              if(e.getPackageName().equals(current))current="";
            }
          }
        }
        if(current!=null&&!current.isEmpty()&&!c.getPackageName().equals(current)){
          out.put("currentPkg",current);
          out.put("currentApp",label(c,current));
        }
      }
    }catch(Exception e){}
    cache=out;cacheAt=now;cacheGranted=granted;
    return out;
  }
}
