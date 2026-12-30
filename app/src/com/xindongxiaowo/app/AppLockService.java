package com.xindongxiaowo.app;
import android.accessibilityservice.*; import android.content.*; import android.graphics.Path;
import android.view.accessibility.*; import android.util.DisplayMetrics; import android.view.WindowManager;
import java.util.*;
// 应用锁+远程控制：本人开启无障碍后生效。
// 应用锁：被锁软件打开时弹全屏提示页，不拦截解锁、不隐藏、不防卸载。
// 远程控制：仅在本机同意投屏期间（streaming 标记由 MainActivity 维护），执行对方发来的点按/滑动/全局动作；
// 关无障碍或停投屏后立即失效。本人可在系统设置随时关闭无障碍。
public class AppLockService extends AccessibilityService {
  static AppLockService instance;
  long lastLaunch=0; String lastPkg="";
  public void onServiceConnected(){instance=this;}
  public boolean onUnbind(Intent i){if(instance==this)instance=null;return super.onUnbind(i);}
  public void onDestroy(){if(instance==this)instance=null;super.onDestroy();}
  int[] screenSize(){
    try{WindowManager wm=(WindowManager)getSystemService(WINDOW_SERVICE);
      DisplayMetrics dm=new DisplayMetrics(); wm.getDefaultDisplay().getRealMetrics(dm);
      return new int[]{dm.widthPixels,dm.heightPixels};
    }catch(Exception e){DisplayMetrics dm=getResources().getDisplayMetrics();
      return new int[]{dm.widthPixels,dm.heightPixels};}
  }
  // 坐标为 0~1 归一化，按本机真实屏幕尺寸换算
  boolean gesture(float x1,float y1,float x2,float y2,long dur){
    int[] s=screenSize();
    Path path=new Path();
    path.moveTo(clamp(x1)*s[0],clamp(y1)*s[1]);
    if(x2>=0)path.lineTo(clamp(x2)*s[0],clamp(y2)*s[1]);
    GestureDescription g=new GestureDescription.Builder()
      .addStroke(new GestureDescription.StrokeDescription(path,0,Math.max(50,Math.min(dur,1500)))).build();
    return dispatchGesture(g,null,null);
  }
  float clamp(float v){return Math.max(0f,Math.min(1f,v));}
  boolean tap(float x,float y){return gesture(x,y,-1,-1,80);}
  boolean swipe(float x1,float y1,float x2,float y2,long dur){return gesture(x1,y1,x2,y2,dur);}
  boolean global(String act){
    if("back".equals(act))return performGlobalAction(GLOBAL_ACTION_BACK);
    if("home".equals(act))return performGlobalAction(GLOBAL_ACTION_HOME);
    if("recents".equals(act))return performGlobalAction(GLOBAL_ACTION_RECENTS);
    return false;
  }
  public void onAccessibilityEvent(AccessibilityEvent e){
    if(e.getEventType()!=AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED)return;
    CharSequence p=e.getPackageName(); if(p==null)return;
    String pkg=p.toString();
    if(pkg.equals(getPackageName()))return;
    Set<String> locked=Api.sp(this).getStringSet("locked_apps",new HashSet<>());
    if(!locked.contains(pkg))return;
    long now=System.currentTimeMillis();
    if(now<Api.sp(this).getLong("temp_unlock_"+pkg,0))return;
    if(pkg.equals(lastPkg)&&now-lastLaunch<2000)return;
    lastPkg=pkg; lastLaunch=now;
    Intent i=new Intent(this,LockActivity.class);
    i.putExtra("pkg",pkg);
    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
    startActivity(i);
  }
  public void onInterrupt(){}
}
