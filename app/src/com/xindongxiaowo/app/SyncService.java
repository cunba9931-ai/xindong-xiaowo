package com.xindongxiaowo.app;
import android.app.*; import android.content.*; import android.location.*; import android.os.*;
import org.json.*;
public class SyncService extends Service {
  Handler h=new Handler(Looper.getMainLooper()); Location loc; int unlocks=0; boolean screenOn=true; String lastAppsKey=null;
  BroadcastReceiver rc=new BroadcastReceiver(){public void onReceive(Context c,Intent i){
    if(Intent.ACTION_USER_PRESENT.equals(i.getAction()))unlocks++;
    screenOn=!Intent.ACTION_SCREEN_OFF.equals(i.getAction());}};
  public IBinder onBind(Intent i){return null;}
  public void onCreate(){super.onCreate();
    NotificationChannel ch=new NotificationChannel("sync","同步",NotificationManager.IMPORTANCE_LOW);
    ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(ch);
    Notification n=new Notification.Builder(this,"sync").setContentTitle("心动小窝同步中")
      .setContentText("位置与状态共享已开启，可在App里关闭").setSmallIcon(android.R.drawable.ic_menu_mylocation).build();
    startForeground(1,n);
    IntentFilter f=new IntentFilter(); f.addAction(Intent.ACTION_USER_PRESENT);
    f.addAction(Intent.ACTION_SCREEN_ON); f.addAction(Intent.ACTION_SCREEN_OFF); registerReceiver(rc,f);
    try{LocationManager lm=(LocationManager)getSystemService(LOCATION_SERVICE);
      lm.requestLocationUpdates(LocationManager.GPS_PROVIDER,30000,20,new LocationListener(){
        public void onLocationChanged(Location l){loc=l;}
        public void onStatusChanged(String p,int s,Bundle b){} public void onProviderEnabled(String p){} public void onProviderDisabled(String p){}});
      loc=lm.getLastKnownLocation(LocationManager.GPS_PROVIDER);
    }catch(Exception e){}
    loop();
  }
  void loop(){h.postDelayed(()->{send();checkControl();loop();},15000); send(); checkControl();}
  // 后台也执行对方的锁屏/锁软件指令（与MainActivity共用去重时间戳）
  void checkControl(){new Thread(()->{try{
    JSONObject r=Api.get(this,"/api/state"); JSONObject ctl=r.optJSONObject("control");
    if(ctl==null||ctl.optBoolean("mine")||!"pending".equals(ctl.optString("state")))return;
    long ts=ctl.optLong("ts");
    if(ts==Api.sp(this).getLong("lastControlTs",0))return;
    Api.sp(this).edit().putLong("lastControlTs",ts).apply();
    String act=ctl.optString("action"),pkg=ctl.optString("pkg");
    if("lock_screen".equals(act)){
      android.app.admin.DevicePolicyManager dpm=(android.app.admin.DevicePolicyManager)getSystemService(DEVICE_POLICY_SERVICE);
      if(dpm.isAdminActive(new ComponentName(this,AdminReceiver.class)))dpm.lockNow();
    }else if("lock_app".equals(act)||"unlock_app".equals(act)){
      java.util.Set<String> set=new java.util.HashSet<>(Api.sp(this).getStringSet("locked_apps",new java.util.HashSet<>()));
      SharedPreferences.Editor ed=Api.sp(this).edit();
      if("lock_app".equals(act)){set.add(pkg);
        ed.putString("lock_hash_"+pkg,ctl.optString("pinHash","")).remove("temp_unlock_"+pkg);}
      else{set.remove(pkg);ed.remove("lock_hash_"+pkg).remove("temp_unlock_"+pkg);}
      ed.putStringSet("locked_apps",set).apply();
    }
    Api.post(this,"/api/control/ack",new JSONObject());
  }catch(Exception e){}}).start();}
  void send(){new Thread(()->{try{
    Intent bi=registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
    int lvl=bi==null?-1:bi.getIntExtra(BatteryManager.EXTRA_LEVEL,-1);
    JSONObject d=new JSONObject(); d.put("battery",lvl); d.put("unlocks",unlocks); d.put("screenOn",screenOn);
    if(loc!=null){d.put("lat",loc.getLatitude()); d.put("lng",loc.getLongitude());}
    try{android.app.admin.DevicePolicyManager dpm=(android.app.admin.DevicePolicyManager)getSystemService(DEVICE_POLICY_SERVICE);
      d.put("deviceAdmin",dpm.isAdminActive(new ComponentName(this,AdminReceiver.class)));
      String en=android.provider.Settings.Secure.getString(getContentResolver(),android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
      d.put("a11y",en!=null&&en.contains(getPackageName()));
      JSONArray la=new JSONArray();
      for(String pk:Api.sp(this).getStringSet("locked_apps",new java.util.HashSet<>()))la.put(pk);
      d.put("lockedApps",la);
    }catch(Exception e){}
    // 已装软件列表：开启同步才上报；可在「我的」关掉共享。列表没变时不重复传，服务器保留上一份。
    try{
      boolean share=Api.sp(this).getBoolean("share_apps",true);
      JSONArray apps=share?UsageHelper.installedApps(this):new JSONArray();
      String key=(share?"1":"0")+":"+apps.toString().hashCode()+":"+apps.length();
      d.put("appsShared",share);
      if(!key.equals(lastAppsKey)){d.put("apps",apps); lastAppsKey=key;}
    }catch(Exception e){}
    JSONObject u=UsageHelper.collect(this);
    java.util.Iterator<String> keys=u.keys();
    while(keys.hasNext()){String k=keys.next(); d.put(k,u.get(k));}
    Api.post(this,"/api/status",d);
  }catch(Exception e){}}).start();}
  public void onDestroy(){try{unregisterReceiver(rc);}catch(Exception e){} super.onDestroy();}
}
