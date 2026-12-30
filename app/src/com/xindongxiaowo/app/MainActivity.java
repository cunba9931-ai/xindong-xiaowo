package com.xindongxiaowo.app;
import android.app.*; import android.content.*; import android.graphics.*; import android.graphics.drawable.*;
import android.hardware.display.*; import android.location.*; import android.media.*; import android.media.projection.*;
import android.os.*; import android.webkit.*; import android.util.Base64; import android.view.*; import android.widget.*;
import org.json.*; import java.io.*; import java.nio.ByteBuffer;
public class MainActivity extends Activity {
  EditText server,name,code,input,lockPkg,lockPin,appSearch; TextView status,msgs,distTv,locTv,myTv,partnerTv,homeStatus,usageTv,usageHint,lockHint,curAppTv,selAppTv,appListHint;
  LinearLayout appListLayout; Button lockCurBtn;
  JSONArray partnerApps=null; java.util.Set<String> partnerLocked=new java.util.HashSet<>();
  String partnerCurPkg="",partnerCurName=""; boolean partnerScreenOn=false,partnerAppsShared=true,partnerHasApps=false;
  String selPkg="",selName="",lastAppRenderKey="";
  ImageView img,screenImg; TextView screenHint; WebView map; TextView mapTip; double pLat=0,pLng=0; Handler h=new Handler(Looper.getMainLooper());
  MediaProjection proj; VirtualDisplay vd; ImageReader reader; boolean streaming=false, askedScreen=false, viewing=false, frameLoopRunning=false, warnedNoA11y=false;
  long lastRemoteId=0; float touchX=0,touchY=0; long touchT=0;
  FrameLayout content,screenWrap; LinearLayout headView,navView,reqRow,rcRow,fsBar; boolean fullscreen=false; long lastTapT=0; Runnable pendingTap=null; Button[] navBtns=new Button[7]; View[] pages=new View[7];
  static final int PINK=0xFFFF5C8A, DEEP=0xFFE8437A, INK=0xFF3A2E35, MUT=0xFF9A8A92, BG=0xFFFFF5F8;
  SharedPreferences sp(){return Api.sp(this);}
  int dp(int v){return (int)(v*getResources().getDisplayMetrics().density);}
  GradientDrawable grad(int c1,int c2,float r){GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{c1,c2});g.setCornerRadius(dp((int)r));return g;}
  GradientDrawable round(int c,float r){GradientDrawable g=new GradientDrawable();g.setColor(c);g.setCornerRadius(dp((int)r));return g;}
  LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
  LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(0);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
  TextView tv(String t,int sz,int c,boolean b){TextView v=new TextView(this);v.setText(t);v.setTextSize(sz);v.setTextColor(c);if(b)v.setTypeface(Typeface.DEFAULT_BOLD);return v;}
  EditText et(String hint,String val){EditText e=new EditText(this);e.setHint(hint);e.setText(val);e.setTextSize(15);
    e.setBackground(round(0xFFF7EDF1,14));e.setPadding(dp(16),dp(13),dp(16),dp(13));e.setHintTextColor(MUT);e.setTextColor(INK);
    LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,dp(6),0,dp(6));e.setLayoutParams(p);return e;}
  Button btn(String t,View.OnClickListener l){Button b=new Button(this);b.setText(t);b.setTextSize(15);
    b.setTextColor(Color.WHITE);b.setTypeface(Typeface.DEFAULT_BOLD);b.setBackground(grad(0xFFFF7AA2,DEEP,16));
    b.setPadding(dp(12),dp(12),dp(12),dp(12));b.setOnClickListener(l);
    LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,dp(6),0,dp(6));b.setLayoutParams(p);return b;}
  Button ghost(String t,View.OnClickListener l){Button b=btn(t,l);b.setBackground(round(0xFFFFE3EC,16));b.setTextColor(DEEP);return b;}
  LinearLayout card(){LinearLayout c=col();c.setBackground(round(Color.WHITE,22));c.setPadding(dp(18),dp(16),dp(18),dp(16));
    LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,dp(8),0,dp(8));c.setLayoutParams(p);
    c.setElevation(dp(2));return c;}
  TextView avatar(String emoji,int bg){TextView v=tv(emoji,30,Color.WHITE,true);v.setGravity(Gravity.CENTER);
    v.setBackground(round(bg,36));v.setLayoutParams(new LinearLayout.LayoutParams(dp(72),dp(72)));return v;}
  ScrollView page(LinearLayout inner){inner.setPadding(dp(18),dp(14),dp(18),dp(24));
    ScrollView s=new ScrollView(this);s.setBackgroundColor(BG);s.addView(inner);return s;}
  protected void onCreate(Bundle s){super.onCreate(s);
    requestPermissions(new String[]{"android.permission.ACCESS_FINE_LOCATION","android.permission.POST_NOTIFICATIONS"},1);
    LinearLayout root=col();root.setBackgroundColor(BG);
    LinearLayout head=col();head.setBackground(grad(0xFFFF8FB1,DEEP,0));head.setPadding(dp(22),dp(42),dp(22),dp(20));
    head.addView(tv("💗 心动小窝",24,Color.WHITE,true));
    head.addView(tv("双方同意才共享 · 看屏每次都要对方点同意",13,0xFFFFE3EC,false));
    headView=head;root.addView(head);
    content=new FrameLayout(this);root.addView(content,new LinearLayout.LayoutParams(-1,0,1f));
    // 首页
    LinearLayout home=col();
    LinearLayout couple=card();LinearLayout cr=row();cr.setGravity(Gravity.CENTER);
    LinearLayout me=col();me.setGravity(Gravity.CENTER);me.addView(avatar("🧑",0xFFFF8FB1));
    myTv=tv("我",15,INK,true);myTv.setGravity(Gravity.CENTER);me.addView(myTv);
    TextView heart=tv("💞",30,PINK,true);heart.setPadding(dp(14),0,dp(14),0);
    LinearLayout pa=col();pa.setGravity(Gravity.CENTER);pa.addView(avatar("👩",0xFFB388FF));
    partnerTv=tv("TA",15,INK,true);partnerTv.setGravity(Gravity.CENTER);pa.addView(partnerTv);
    cr.addView(me);cr.addView(heart);cr.addView(pa);couple.addView(cr);
    distTv=tv("相距 —",17,DEEP,true);distTv.setGravity(Gravity.CENTER);distTv.setPadding(0,dp(10),0,0);couple.addView(distTv);
    home.addView(couple);
    LinearLayout st=card();st.addView(tv("📱 手机状态",16,INK,true));
    homeStatus=tv("还没配对，去「我的」创建或加入配对",14,MUT,false);homeStatus.setPadding(0,dp(8),0,0);st.addView(homeStatus);
    status=homeStatus;
    usageTv=tv("📊 TA今日应用使用：暂无数据",14,INK,false);usageTv.setPadding(0,dp(10),0,0);st.addView(usageTv);
    st.addView(ghost("打开「使用情况访问权限」设置",v->openUsageSettings()));
    home.addView(st);
    LinearLayout quick=card();quick.addView(tv("✨ 快捷",16,INK,true));
    quick.addView(btn("🖥️ 进入控屏页（看对方屏幕 / 远程控制）",v->showPage(1)));
    quick.addView(btn("🔒 锁对方的屏",v->control("lock_screen","")));
    quick.addView(tv("🔒 锁对方软件",16,INK,true));
    curAppTv=tv("TA正在用：暂无数据（对方开启同步+使用情况访问权限后显示）",14,INK,false);
    curAppTv.setPadding(0,dp(6),0,0);quick.addView(curAppTv);
    lockCurBtn=btn("🔒 一键锁TA正在用的软件",v->{
      if(partnerCurPkg.isEmpty()){toast("还不知道TA正在用哪个软件");return;}
      selectApp(partnerCurName,partnerCurPkg);
      control("lock_app",partnerCurPkg);});
    quick.addView(lockCurBtn);
    appSearch=et("搜索TA的软件，如 微信 / 抖音","");quick.addView(appSearch);
    appSearch.addTextChangedListener(new android.text.TextWatcher(){
      public void beforeTextChanged(CharSequence c,int a,int b,int d){}
      public void onTextChanged(CharSequence c,int a,int b,int d){renderAppList(true);}
      public void afterTextChanged(android.text.Editable e){}});
    appListHint=tv("TA的软件列表：等对方开启同步后显示",13,MUT,false);quick.addView(appListHint);
    appListLayout=col();
    ScrollView appScroll=new ScrollView(this);appScroll.addView(appListLayout);
    appScroll.setBackground(round(0xFFFFF0F5,16));appScroll.setPadding(dp(6),dp(4),dp(6),dp(4));
    appScroll.setNestedScrollingEnabled(false);appScroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
    appScroll.setOnTouchListener((v,e)->{int a=e.getActionMasked();
      if(a==MotionEvent.ACTION_DOWN||a==MotionEvent.ACTION_MOVE){
        if(v.getParent()!=null)v.getParent().requestDisallowInterceptTouchEvent(true);
      }else if(a==MotionEvent.ACTION_UP||a==MotionEvent.ACTION_CANCEL){
        if(v.getParent()!=null)v.getParent().requestDisallowInterceptTouchEvent(false);}
      return false;});
    LinearLayout.LayoutParams asp=new LinearLayout.LayoutParams(-1,dp(320));
    asp.setMargins(0,dp(6),0,dp(6));appScroll.setLayoutParams(asp);quick.addView(appScroll);
    selAppTv=tv("已选：还没选，点上面列表里的软件",14,DEEP,true);quick.addView(selAppTv);
    lockPkg=et("选中后自动填包名（也可手改）","");quick.addView(lockPkg);
    lockPin=et("设置解锁密码（可文字+数字，如 我爱你520）","");
    lockPin.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
    lockPin.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(20)});
    quick.addView(lockPin);
    quick.addView(btn("🔒 锁选中的软件（密码解锁）",v->control("lock_app",lockPkg.getText().toString().trim())));
    quick.addView(ghost("🔓 解锁选中的软件",v->control("unlock_app",lockPkg.getText().toString().trim())));
    quick.addView(tv("点列表选软件、设密码再锁，不用手填包名。对方打开要输对密码才能临时用30分钟；密码只传哈希不传明文。锁屏/锁软件都要对方本人先开启对应权限，对方随时可自己关闭。",13,MUT,false));
    home.addView(quick);pages[0]=page(home);
    // 控屏（单独一页，画面占满剩余宽高，不套 ScrollView）
    LinearLayout ctrl=col();ctrl.setBackgroundColor(BG);ctrl.setPadding(0,0,0,0);
    reqRow=row();reqRow.setPadding(dp(4),dp(4),dp(4),dp(2));
    Button reqBtn=btn("👀 请求看屏",v->api("/api/screen/request",new JSONObject()));
    Button fsBtn=btn("⛶ 全屏看屏",v->enterFullscreen());
    Button stopBtn=ghost("停止",v->{exitFullscreen();viewing=false;showScreenHint(true);stopStream();api("/api/screen/stop",new JSONObject());});
    for(Button b:new Button[]{reqBtn,fsBtn,stopBtn}){b.setTextSize(13);b.setPadding(dp(8),dp(4),dp(8),dp(4));b.setMinHeight(0);b.setMinimumHeight(0);}
    LinearLayout.LayoutParams r1=new LinearLayout.LayoutParams(0,-2,1f);r1.setMargins(dp(2),0,dp(2),0);
    LinearLayout.LayoutParams r2=new LinearLayout.LayoutParams(0,-2,1f);r2.setMargins(dp(2),0,dp(2),0);
    LinearLayout.LayoutParams r3=new LinearLayout.LayoutParams(0,-2,1f);r3.setMargins(dp(2),0,dp(2),0);
    reqRow.addView(reqBtn,r1);reqRow.addView(fsBtn,r2);reqRow.addView(stopBtn,r3);
    ctrl.addView(reqRow);
    screenWrap=new FrameLayout(this);
    screenWrap.setBackgroundColor(0xFFFFE3EC);
    screenImg=new ImageView(this);screenImg.setScaleType(ImageView.ScaleType.FIT_CENTER);
    screenImg.setOnTouchListener((v,e)->onScreenTouch(e));
    screenWrap.addView(screenImg,new FrameLayout.LayoutParams(-1,-1));
    screenHint=tv("等待对方同意投屏，同意后画面显示在这里",16,DEEP,true);
    screenHint.setGravity(Gravity.CENTER);screenHint.setPadding(dp(24),dp(24),dp(24),dp(24));
    screenWrap.addView(screenHint,new FrameLayout.LayoutParams(-1,-1,Gravity.CENTER));
    // 全屏小控制条（双击/点边缘唤出，3秒自动隐藏）
    fsBar=row();fsBar.setBackground(round(0xCC000000,18));fsBar.setPadding(dp(6),dp(4),dp(6),dp(4));
    String[][] fsBtns={{"退出全屏","exit"},{"停止","stop"},{"⬅ 返回","back"},{"🏠 主页","home"}};
    for(String[] fb:fsBtns){final String act=fb[1];
      Button b=new Button(this);b.setText(fb[0]);b.setTextSize(13);b.setTextColor(Color.WHITE);
      b.setMinHeight(0);b.setMinimumHeight(0);b.setBackgroundColor(Color.TRANSPARENT);
      b.setPadding(dp(10),dp(6),dp(10),dp(6));
      b.setOnClickListener(v->{if("exit".equals(act))exitFullscreen();
        else if("stop".equals(act)){exitFullscreen();viewing=false;showScreenHint(true);stopStream();api("/api/screen/stop",new JSONObject());}
        else{sendRemote(act,0,0,0,0,100);showFsBar();}});
      fsBar.addView(b,new LinearLayout.LayoutParams(0,-2,1f));}
    FrameLayout.LayoutParams fbp=new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM);
    fbp.setMargins(dp(10),0,dp(10),dp(14));fsBar.setLayoutParams(fbp);
    fsBar.setVisibility(View.GONE);screenWrap.addView(fsBar);
    LinearLayout.LayoutParams swp=new LinearLayout.LayoutParams(-1,0,1f);
    swp.setMargins(0,0,0,0);screenWrap.setLayoutParams(swp);
    ctrl.addView(screenWrap);
    rcRow=row();rcRow.setPadding(dp(4),dp(2),dp(4),dp(4));
    String[][] rcBtns={{"⬅ 返回","back"},{"🏠 主页","home"},{"🗂 最近任务","recents"}};
    for(String[] rb:rcBtns){final String act=rb[1];
      Button b=new Button(this);b.setText(rb[0]);b.setTextSize(13);b.setTextColor(DEEP);b.setMinHeight(0);b.setMinimumHeight(0);
      b.setTypeface(Typeface.DEFAULT_BOLD);b.setBackground(round(0xFFFFE3EC,14));
      b.setPadding(dp(8),dp(5),dp(8),dp(5));
      b.setOnClickListener(v->sendRemote(act,0,0,0,0,100));
      LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(0,-2,1f);
      bp.setMargins(dp(2),0,dp(2),0);rcRow.addView(b,bp);}
    ctrl.addView(rcRow);
    pages[1]=ctrl;
    // 位置（不套 ScrollView：地图占满剩余空间，触摸不被外层滚动抢走）
    LinearLayout loc=col();loc.setBackgroundColor(BG);loc.setPadding(dp(18),dp(14),dp(18),dp(12));
    loc.addView(tv("📍 我们的地图",18,INK,true));
    mapTip=tv("还没配对或暂无位置，配对并开启同步后显示双方标记和轨迹",14,MUT,false);mapTip.setPadding(0,dp(6),0,dp(8));loc.addView(mapTip);
    map=new WebView(this);map.getSettings().setJavaScriptEnabled(true);map.getSettings().setDomStorageEnabled(true);
    map.getSettings().setSupportZoom(true);map.getSettings().setBuiltInZoomControls(true);
    map.getSettings().setDisplayZoomControls(false);
    map.setWebViewClient(new WebViewClient());
    map.setOverScrollMode(View.OVER_SCROLL_NEVER);
    map.setNestedScrollingEnabled(false);
    map.setVerticalScrollBarEnabled(false);map.setHorizontalScrollBarEnabled(false);
    // 手指落在地图上就禁止父容器拦截，拖动/双指缩放全归地图；抬手再恢复
    map.setOnTouchListener((v,e)->{int a=e.getActionMasked();
      if(a==MotionEvent.ACTION_DOWN||a==MotionEvent.ACTION_POINTER_DOWN||a==MotionEvent.ACTION_MOVE){
        if(v.getParent()!=null)v.getParent().requestDisallowInterceptTouchEvent(true);
      }else if(a==MotionEvent.ACTION_UP||a==MotionEvent.ACTION_CANCEL){
        if(v.getParent()!=null)v.getParent().requestDisallowInterceptTouchEvent(false);
      }
      return false;});
    map.loadDataWithBaseURL("https://www.openstreetmap.org/",MAP_HTML,"text/html","UTF-8",null);
    FrameLayout mapWrap=new FrameLayout(this);mapWrap.setBackground(round(Color.WHITE,22));
    mapWrap.setClipToOutline(true);mapWrap.setElevation(dp(2));
    mapWrap.addView(map,new FrameLayout.LayoutParams(-1,-1));
    LinearLayout.LayoutParams mwp=new LinearLayout.LayoutParams(-1,0,1f);mwp.setMargins(0,dp(4),0,dp(4));
    loc.addView(mapWrap,mwp);
    locTv=tv("暂无位置，配对并开启同步后显示",14,MUT,false);locTv.setPadding(0,dp(6),0,dp(2));loc.addView(locTv);
    loc.addView(btn("开启位置 / 状态同步",v->{saveCfg();startForegroundService(new Intent(this,SyncService.class));toast("同步已开启");}));
    pages[2]=loc;
    // 聊天
    LinearLayout chat=col();LinearLayout cc=card();cc.addView(tv("💬 聊天 / 日记",18,INK,true));
    msgs=tv("还没有消息",14,INK,false);msgs.setPadding(0,dp(10),0,dp(6));cc.addView(msgs);
    input=et("写点什么…","");cc.addView(input);
    cc.addView(btn("发送聊天",v->sendMsg("chat")));cc.addView(ghost("写进日记",v->sendMsg("diary")));
    chat.addView(cc);pages[3]=page(chat);
    // 相册
    LinearLayout alb=col();LinearLayout ac=card();ac.addView(tv("🌸 相册",18,INK,true));
    img=new ImageView(this);img.setAdjustViewBounds(true);img.setPadding(0,dp(10),0,dp(6));ac.addView(img);
    ac.addView(btn("选照片发到相册",v->{Intent i=new Intent(Intent.ACTION_GET_CONTENT);i.setType("image/*");startActivityForResult(i,7);}));
    alb.addView(ac);pages[4]=page(alb);
    // 游戏（本地小游戏合集，不依赖服务器）
    pages[5]=new Games(this).build();
    // 我的
    LinearLayout mine=col();LinearLayout mc=card();mc.addView(tv("⚙️ 配对设置",18,INK,true));
    server=et("服务器地址 https://…",sp().getString("server",""));mc.addView(server);
    name=et("我的名字",sp().getString("name",""));mc.addView(name);
    mc.addView(btn("创建配对（生成6位码）",v->pair(true)));
    code=et("对方给的6位配对码","");mc.addView(code);
    mc.addView(ghost("用配对码加入",v->pair(false)));
    mine.addView(mc);
    LinearLayout tip=card();tip.addView(tv("🔒 隐私",16,INK,true));
    tip.addView(tv("位置、电量、亮屏只在双方配对后共享；远程看屏每次都要对方点同意，投屏期间对方还能点按/滑动控制你的手机（需你开无障碍），停投屏或关无障碍立刻结束。",14,MUT,false));
    usageHint=tv("",14,MUT,false);usageHint.setPadding(0,dp(8),0,0);tip.addView(usageHint);
    tip.addView(ghost("打开「使用情况访问权限」设置",v->openUsageSettings()));
    tip.addView(tv("开启后，对方能看到你今天各软件用了多久、正在用哪个软件；不开启则不共享这一项。",13,MUT,false));
    CheckBox shareApps=new CheckBox(this);
    shareApps.setText("允许对方看到我的软件列表（开启同步后上报，方便TA点选锁软件）");
    shareApps.setTextSize(14);shareApps.setTextColor(INK);
    shareApps.setChecked(sp().getBoolean("share_apps",true));
    shareApps.setOnCheckedChangeListener((b,chk)->{sp().edit().putBoolean("share_apps",chk).apply();
      toast(chk?"已允许共享软件列表，同步后对方能看到":"已关闭，同步后对方看不到你的软件列表");});
    tip.addView(shareApps);
    lockHint=tv("",14,MUT,false);lockHint.setPadding(0,dp(10),0,0);tip.addView(lockHint);
    tip.addView(ghost("激活设备管理器（允许TA锁我的屏）",v->activateAdmin()));
    tip.addView(ghost("打开无障碍设置（允许TA锁软件+投屏时远程控制）",v->openA11y()));
    tip.addView(btn("关闭应用锁（清空我被锁的软件）",v->{
      SharedPreferences.Editor ed=sp().edit();
      for(String k:new java.util.HashSet<>(sp().getAll().keySet()))
        if(k.startsWith("lock_hash_")||k.startsWith("temp_unlock_"))ed.remove(k);
      ed.putStringSet("locked_apps",new java.util.HashSet<>()).apply();refreshMine();toast("应用锁已关闭");}));
    tip.addView(tv("锁屏后你自己正常解锁就行；设备管理器和无障碍都能在系统设置里随时停用。",13,MUT,false));
    mine.addView(tip);pages[6]=page(mine);
    for(View p:pages)content.addView(p);
    // 底部导航
    LinearLayout nav=row();navView=nav;nav.setBackgroundColor(Color.WHITE);nav.setPadding(dp(6),dp(6),dp(6),dp(10));nav.setElevation(dp(6));
    String[] labels={"🏠\n首页","🖥️\n控屏","📍\n位置","💬\n聊天","🌸\n相册","🎮\n游戏","👤\n我的"};
    for(int i=0;i<7;i++){final int idx=i;Button b=new Button(this);b.setText(labels[i]);b.setTextSize(11);
      b.setBackgroundColor(Color.TRANSPARENT);b.setPadding(0,dp(4),0,dp(4));
      b.setOnClickListener(v->showPage(idx));navBtns[i]=b;
      nav.addView(b,new LinearLayout.LayoutParams(0,-2,1f));}
    root.addView(nav);setContentView(root);showPage(0);refreshMine();poll();
  }

  static final String MAP_HTML="<!DOCTYPE html><html><head><meta charset='utf-8'><meta name='viewport' content='width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no'>"
    +"<link rel='stylesheet' href='https://unpkg.com/leaflet@1.9.4/dist/leaflet.css'>"
    +"<script src='https://unpkg.com/leaflet@1.9.4/dist/leaflet.js'></script>"
    +"<style>html,body,#m{height:100%;margin:0;overflow:hidden}#m,.leaflet-container{touch-action:none;-webkit-user-select:none;user-select:none;-webkit-tap-highlight-color:transparent}#tip{position:absolute;z-index:999;left:10px;top:10px;background:#fff;padding:8px 12px;border-radius:12px;font:14px sans-serif;color:#888;pointer-events:none}</style></head>"
    +"<body><div id='tip'>等待位置…</div><div id='m'></div><script>"
    +"var map=L.map('m',{dragging:true,touchZoom:true,doubleClickZoom:true,scrollWheelZoom:true,inertia:true,zoomSnap:0,zoomDelta:0.5,wheelPxPerZoomLevel:80}).setView([35.0,105.0],4);"
    +"setTimeout(function(){map.invalidateSize();},300);window.addEventListener('resize',function(){map.invalidateSize();});"
    +"L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png',{attribution:'© OpenStreetMap'}).addTo(map);"
    +"var me=null,ta=null,line=null;"
    +"function icon(e){return L.divIcon({html:'<div style=\"font-size:30px\">'+e+'</div>',className:'',iconSize:[36,36],iconAnchor:[18,18]});}"
    +"function setPos(a,b,c,d,trail){var pts=[];document.getElementById('tip').style.display='none';"
    +"if(a){if(me)me.setLatLng([a,b]);else me=L.marker([a,b],{icon:icon('🧑')}).addTo(map).bindPopup('我');pts.push([a,b]);}"
    +"if(c){if(ta)ta.setLatLng([c,d]);else ta=L.marker([c,d],{icon:icon('👩')}).addTo(map).bindPopup('TA');pts.push([c,d]);}"
    +"if(trail&&trail.length>1){if(line)line.setLatLngs(trail);else line=L.polyline(trail,{color:'#E8437A',weight:4}).addTo(map);}"
    +"if(pts.length==1)map.setView(pts[0],15);else if(pts.length>1)map.fitBounds(pts,{padding:[40,40]});}"
    +"</script></body></html>";
  void updateMap(){if(map==null)return;double myLat=0,myLng=0;
    try{LocationManager lm=(LocationManager)getSystemService(LOCATION_SERVICE);Location my=null;
      for(String pr:lm.getProviders(true)){Location l=lm.getLastKnownLocation(pr);
        if(l!=null&&(my==null||l.getTime()>my.getTime()))my=l;}
      if(my!=null){myLat=my.getLatitude();myLng=my.getLongitude();}}catch(Exception e){}
    String trail=sp().getString("trail","");StringBuilder tj=new StringBuilder("[");
    if(!trail.isEmpty()){String[] pts=trail.split(";");for(int i=0;i<pts.length;i++){
      String[] xy=pts[i].split(",");if(xy.length==2){if(tj.length()>1)tj.append(",");
      tj.append("[").append(xy[0]).append(",").append(xy[1]).append("]");}}}
    tj.append("]");
    if(pLat==0&&myLat==0){mapTip.setText("还没配对或暂无位置，配对并开启同步后显示双方标记和轨迹");return;}
    mapTip.setText(pLat==0?"已定位到你，等待对方位置…":"粉线是对方轨迹，🧑是你，👩是TA");
    final String js="setPos("+myLat+","+myLng+","+pLat+","+pLng+","+tj+")";
    map.postDelayed(()->map.evaluateJavascript(js,null),600);}
  void showPage(int idx){if(fullscreen&&idx!=1)exitFullscreen();if(headView!=null)headView.setVisibility(idx==1?View.GONE:View.VISIBLE);for(int i=0;i<7;i++){pages[i].setVisibility(i==idx?View.VISIBLE:View.GONE);
    navBtns[i].setTextColor(i==idx?DEEP:MUT);navBtns[i].setTypeface(i==idx?Typeface.DEFAULT_BOLD:Typeface.DEFAULT);}
    if(idx==2&&map!=null)map.postDelayed(()->map.evaluateJavascript("if(window.map)map.invalidateSize();",null),200);}
  void control(String action,String pkg){
    if(!"lock_screen".equals(action)&&pkg.isEmpty()){toast("先在列表里选一个软件");return;}
    String pin=lockPin==null?"":lockPin.getText().toString().trim();
    if("lock_app".equals(action)&&!PinHash.valid(pin)){toast("先设置解锁密码（4-20个字符，可文字+数字）");return;}
    new Thread(()->{try{JSONObject d=new JSONObject();d.put("action",action);d.put("pkg",pkg);
      if("lock_app".equals(action))d.put("pinHash",PinHash.make(pin)); // 只发哈希，明文不出手机
      Api.post(this,"/api/control",d);toast("已发送，等对方手机执行");
    }catch(Exception e){toast("发送失败："+e.getMessage());}}).start();}
  void selectApp(String nm,String pkg){
    selName=nm==null?"":nm; selPkg=pkg==null?"":pkg;
    if(lockPkg!=null)lockPkg.setText(selPkg);
    if(selAppTv!=null)selAppTv.setText("已选："+(selName.isEmpty()?selPkg:selName));
    renderAppList(true);
  }
  void renderAppList(boolean force){
    if(appListLayout==null)return;
    String q=appSearch==null?"":appSearch.getText().toString().trim().toLowerCase();
    String key=q+"|"+selPkg+"|"+partnerLocked+"|"+partnerCurPkg+"|"+partnerHasApps+"|"+partnerAppsShared
      +"|"+(partnerApps==null?-1:partnerApps.length())+"|"+(partnerApps==null?0:partnerApps.toString().hashCode());
    if(!force&&key.equals(lastAppRenderKey))return;
    lastAppRenderKey=key;
    appListLayout.removeAllViews();
    if(!partnerHasApps){
      appListHint.setText(partnerAppsShared
        ?"TA的软件列表：还没同步到。对方装1.8、开启同步后这里会显示"
        :"TA关掉了软件列表共享，看不到TA装了哪些软件");
      return;
    }
    int shown=0;
    for(int i=0;i<partnerApps.length();i++){
      JSONObject o=partnerApps.optJSONObject(i); if(o==null)continue;
      final String nm=o.optString("name"),pkg=o.optString("pkg");
      if(pkg.isEmpty())continue;
      if(!q.isEmpty()&&!nm.toLowerCase().contains(q)&&!pkg.toLowerCase().contains(q))continue;
      shown++;
      boolean locked=partnerLocked.contains(pkg),cur=pkg.equals(partnerCurPkg),sel=pkg.equals(selPkg);
      LinearLayout r=row();
      r.setBackground(round(sel?0xFFFFD3E0:Color.WHITE,12));
      r.setPadding(dp(12),dp(8),dp(8),dp(8));
      LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,-2);rp.setMargins(0,dp(3),0,dp(3));
      r.setLayoutParams(rp);
      TextView t=tv((cur?"▶ 正在用 · ":"")+nm+(locked?"  🔒已锁":"")+"\n"+pkg,13,INK,sel||cur);
      r.addView(t,new LinearLayout.LayoutParams(0,-2,1f));
      Button lb=new Button(this);lb.setText(locked?"解锁":"锁");lb.setTextSize(13);
      lb.setTextColor(locked?DEEP:Color.WHITE);lb.setTypeface(Typeface.DEFAULT_BOLD);
      lb.setBackground(locked?round(0xFFFFE3EC,12):grad(0xFFFF7AA2,DEEP,12));
      lb.setPadding(dp(14),dp(6),dp(14),dp(6));
      lb.setOnClickListener(v->{selectApp(nm,pkg);
        if(locked)control("unlock_app",pkg);
        else if(PinHash.valid(lockPin.getText().toString().trim()))control("lock_app",pkg);
        else toast("已选"+nm+"，在下面设解锁密码再点锁");});
      r.addView(lb);
      r.setOnClickListener(v->selectApp(nm,pkg));
      appListLayout.addView(r);
    }
    appListHint.setText("TA的软件列表：共"+partnerApps.length()+"个"+(q.isEmpty()?"":"，搜到"+shown+"个")
      +"，点一个选中，设密码后锁");
    if(shown==0)appListLayout.addView(tv("没搜到这个软件，换个名字试试",13,MUT,false));
  }
  boolean adminActive(){try{android.app.admin.DevicePolicyManager dpm=
    (android.app.admin.DevicePolicyManager)getSystemService(DEVICE_POLICY_SERVICE);
    return dpm.isAdminActive(new ComponentName(this,AdminReceiver.class));}catch(Exception e){return false;}}
  boolean a11yOn(){try{String en=android.provider.Settings.Secure.getString(getContentResolver(),
    android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
    return en!=null&&en.contains(getPackageName());}catch(Exception e){return false;}}
  void activateAdmin(){try{Intent i=new Intent(android.app.admin.DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN);
    i.putExtra(android.app.admin.DevicePolicyManager.EXTRA_DEVICE_ADMIN,new ComponentName(this,AdminReceiver.class));
    i.putExtra(android.app.admin.DevicePolicyManager.EXTRA_ADD_EXPLANATION,
      "激活后，对方才能远程锁你的屏。锁屏后你自己正常解锁，可随时在此停用。");
    startActivity(i);}catch(Exception e){toast("打不开设备管理器设置");}}
  void openA11y(){try{startActivity(new Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS));}
    catch(Exception e){toast("打不开无障碍设置");}}
  void handleControl(JSONObject r){
    JSONObject ctl=r.optJSONObject("control"); if(ctl==null)return;
    if(ctl.optBoolean("mine")||!"pending".equals(ctl.optString("state")))return;
    long ts=ctl.optLong("ts");
    if(ts==sp().getLong("lastControlTs",0))return;
    sp().edit().putLong("lastControlTs",ts).apply();
    String act=ctl.optString("action"),pkg=ctl.optString("pkg");
    if("lock_screen".equals(act)){
      if(adminActive()){try{((android.app.admin.DevicePolicyManager)
        getSystemService(DEVICE_POLICY_SERVICE)).lockNow();}catch(Exception e){}}
      else toast("对方想锁你的屏，但你还没激活设备管理器");
    }else if("lock_app".equals(act)||"unlock_app".equals(act)){
      java.util.Set<String> set=new java.util.HashSet<>(
        sp().getStringSet("locked_apps",new java.util.HashSet<>()));
      SharedPreferences.Editor ed=sp().edit();
      if("lock_app".equals(act)){set.add(pkg);
        ed.putString("lock_hash_"+pkg,ctl.optString("pinHash","")).remove("temp_unlock_"+pkg);
        toast("TA锁了你的"+UsageHelper.label(this,pkg)+"，打开输密码可临时用30分钟，也可在「我的」关闭");}
      else{set.remove(pkg);ed.remove("lock_hash_"+pkg).remove("temp_unlock_"+pkg);
        toast("TA解锁了你的"+UsageHelper.label(this,pkg));}
      ed.putStringSet("locked_apps",set).apply();refreshMine();
    }
    api("/api/control/ack",new JSONObject());
  }
  void openUsageSettings(){try{startActivity(new Intent(android.provider.Settings.ACTION_USAGE_ACCESS_SETTINGS));}
    catch(Exception e){toast("打不开设置，请到系统设置里搜「使用情况访问权限」");}}
  String fmtDur(long ms){long sec=ms/1000;long hh=sec/3600,mm=(sec%3600)/60;
    if(hh>0)return hh+"小时"+mm+"分"; if(mm>0)return mm+"分"; return sec+"秒";}
  void refreshMine(){try{BatteryManager bm=(BatteryManager)getSystemService(BATTERY_SERVICE);
    int bat=bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
    boolean on=((PowerManager)getSystemService(POWER_SERVICE)).isInteractive();
    String n=sp().getString("name","");myTv.setText((n.isEmpty()?"我":n)+"\n🔋"+bat+"% "+(on?"亮屏":"息屏"));
    if(usageHint!=null)usageHint.setText(UsageHelper.has(this)
      ?"✅ 已开启使用情况访问权限，今日软件时长会同步给对方"
      :"⚠️ 还没开启使用情况访问权限，对方看不到你的软件使用时长");
    if(lockHint!=null){java.util.Set<String> la=sp().getStringSet("locked_apps",new java.util.HashSet<>());
      lockHint.setText("🔒 锁屏权限（设备管理器）："+(adminActive()?"已激活":"未激活")
        +"\n🔒 应用锁/远程控制（无障碍）："+(a11yOn()?"已开启":"未开启")
        +"\n我被锁的软件："+(la.isEmpty()?"无":la.toString()));}
  }catch(Exception e){}}
  void saveCfg(){sp().edit().putString("server",server.getText().toString().trim()).putString("name",name.getText().toString().trim()).apply();refreshMine();}
  void toast(String t){runOnUiThread(()->Toast.makeText(this,t,Toast.LENGTH_LONG).show());}
  void pair(boolean create){saveCfg();new Thread(()->{try{
    JSONObject d=new JSONObject(); d.put("name",name.getText().toString()); d.put("code",code.getText().toString().trim());
    JSONObject r=Api.post(this,create?"/api/create":"/api/join",d);
    if(r.has("token")){sp().edit().putString("token",r.getString("token")).apply();
      toast(create?"配对码："+r.getString("code")+" 发给对方":"配对成功");}
    else toast(r.optString("error","失败"));
  }catch(Exception e){toast("连不上服务器："+e.getMessage());}}).start();}
  void api(String path,JSONObject d){new Thread(()->{try{Api.post(this,path,d);}catch(Exception e){toast(e.getMessage());}}).start();}
  void sendMsg(String kind){String t=input.getText().toString().trim(); if(t.isEmpty())return;
    try{JSONObject d=new JSONObject();d.put("kind",kind);d.put("body",t);api("/api/msg",d);input.setText("");}catch(Exception e){}}
  void poll(){h.postDelayed(this::poll,5000);refreshMine(); if(sp().getString("token","").isEmpty())return;
    new Thread(()->{try{JSONObject r=Api.get(this,"/api/state"); runOnUiThread(()->show(r));}catch(Exception e){}}).start();}
  void show(JSONObject r){try{
    JSONObject p=r.optJSONObject("partner");
    if(p==null){status.setText("对方还没加入，把配对码发给TA");partnerTv.setText("TA");
      partnerApps=null;partnerHasApps=false;partnerCurPkg="";partnerCurName="";partnerLocked=new java.util.HashSet<>();
      if(curAppTv!=null)curAppTv.setText("TA正在用：对方还没加入");
      if(lockCurBtn!=null)lockCurBtn.setEnabled(false);
      renderAppList(false);}
    else{JSONObject st=p.optJSONObject("status"); if(st==null)st=new JSONObject();
      partnerTv.setText(p.optString("name","TA")+"\n🔋"+st.optInt("battery",-1)+"% "+(st.optBoolean("screenOn")?"亮屏":"息屏"));
      status.setText("对方电量 "+st.optInt("battery",-1)+"% · 亮屏 "+(st.optBoolean("screenOn")?"开":"关")
        +" · 解锁 "+st.optInt("unlocks")+"次"
        +"\nTA锁屏权限："+(st.optBoolean("deviceAdmin")?"已激活":"未激活")
        +" · TA应用锁："+(st.optBoolean("a11y")?"已开启":"未开启"));
      if(!st.has("usageGranted")){
        usageTv.setText("📊 TA今日应用使用：暂无数据（对方需更新App并开启同步）");
      }else if(!st.optBoolean("usageGranted")){
        usageTv.setText("📊 TA还没开启「使用情况访问权限」，看不到软件使用时长。让TA在首页点按钮去开启。");
      }else{
        String cur=st.optString("currentApp","");
        StringBuilder ub=new StringBuilder("📊 TA正在用：");
        ub.append(!st.optBoolean("screenOn")?"息屏中":(cur.isEmpty()?"—":cur));
        ub.append("\n今日应用使用时长：");
        JSONArray ua=st.optJSONArray("usage");
        if(ua==null||ua.length()==0)ub.append("\n今天暂无记录");
        else for(int i=0;i<ua.length();i++){JSONObject o=ua.getJSONObject(i);
          ub.append("\n").append(i+1).append(". ").append(o.optString("name"))
            .append("  ").append(fmtDur(o.optLong("ms")));}
        usageTv.setText(ub.toString());
      }
      // 对方软件列表 / 正在用的软件 / 已锁列表
      partnerScreenOn=st.optBoolean("screenOn");
      partnerCurPkg=st.optString("currentPkg","");
      partnerCurName=st.optString("currentApp","");
      partnerAppsShared=st.optBoolean("appsShared",true);
      JSONArray appsArr=st.optJSONArray("apps");
      partnerHasApps=appsArr!=null;
      partnerApps=appsArr;
      partnerLocked=new java.util.HashSet<>();
      JSONArray laArr=st.optJSONArray("lockedApps");
      if(laArr!=null)for(int i=0;i<laArr.length();i++)partnerLocked.add(laArr.optString(i));
      if(curAppTv!=null){
        if(!partnerScreenOn)curAppTv.setText("TA正在用：息屏中");
        else if(!partnerCurName.isEmpty())curAppTv.setText("TA正在用："+partnerCurName);
        else curAppTv.setText("TA正在用：暂无数据（对方开启同步+使用情况访问权限后显示）");
      }
      if(lockCurBtn!=null)lockCurBtn.setEnabled(partnerScreenOn&&!partnerCurPkg.isEmpty());
      renderAppList(false);
      double lat=st.optDouble("lat",0),lng=st.optDouble("lng",0);
      locTv.setText(lat==0&&lng==0?"对方还没上报位置":"纬度 "+lat+"\n经度 "+lng);
      pLat=lat;pLng=lng;
      if(lat!=0){String tr=sp().getString("trail","");String pt=lat+","+lng;
        if(!tr.endsWith(pt)){tr=tr.isEmpty()?pt:tr+";"+pt;String[] a2=tr.split(";");
          if(a2.length>200){StringBuilder sb2=new StringBuilder();
            for(int i=a2.length-200;i<a2.length;i++){if(sb2.length()>0)sb2.append(";");sb2.append(a2[i]);}tr=sb2.toString();}
          sp().edit().putString("trail",tr).apply();}}
      updateMap();
      try{LocationManager lm=(LocationManager)getSystemService(LOCATION_SERVICE);
        Location my=null;for(String pr:lm.getProviders(true)){Location l=lm.getLastKnownLocation(pr);
          if(l!=null&&(my==null||l.getTime()>my.getTime()))my=l;}
        if(my!=null&&lat!=0){float[] d=new float[1];Location.distanceBetween(my.getLatitude(),my.getLongitude(),lat,lng,d);
          distTv.setText(d[0]<1000?"相距 "+Math.round(d[0])+" 米":"相距 "+String.format("%.1f",d[0]/1000)+" 公里");}
      }catch(Exception e){}
    }
    JSONArray a=r.optJSONArray("msgs"); StringBuilder sb=new StringBuilder(); String lastPhoto=null;
    if(a!=null)for(int i=0;i<a.length();i++){JSONObject m=a.getJSONObject(i);
      if("photo".equals(m.optString("kind")))lastPhoto=m.optString("body");
      else sb.append("diary".equals(m.optString("kind"))?"📔 ":"💬 ").append(m.optString("sender")).append("：").append(m.optString("body")).append("\n");}
    msgs.setText(sb.length()==0?"还没有消息":sb.toString());
    if(lastPhoto!=null&&!lastPhoto.isEmpty()){byte[] b=Base64.decode(lastPhoto,0);img.setImageBitmap(BitmapFactory.decodeByteArray(b,0,b.length));}
    handleControl(r);
    JSONObject scr=r.optJSONObject("screen");
    if(scr!=null){
      if(!scr.optBoolean("mine")&&"requested".equals(scr.optString("state"))&&!askedScreen){askedScreen=true;
        new AlertDialog.Builder(this).setTitle("对方请求看你的屏幕").setMessage("同意后对方能看到你的屏幕；你开了无障碍的话，对方还能在画面上点按/滑动控制你的手机。你随时可停止投屏。")
          .setPositiveButton("同意投屏",(d,w)->{api("/api/screen/approve",new JSONObject());startCapture();})
          .setNegativeButton("拒绝",(d,w)->{askedScreen=false;api("/api/screen/stop",new JSONObject());}).show();}
      if(scr.optBoolean("mine")&&"approved".equals(scr.optString("state"))){
        String f=scr.optString("frame"); if(f!=null&&!f.isEmpty()){byte[] b=Base64.decode(f,0);screenImg.setImageBitmap(BitmapFactory.decodeByteArray(b,0,b.length));showScreenHint(false);}
        if(!viewing){viewing=true;toast("对方已同意，在画面上点按/滑动可控制");startFrameLoop();}
      }else if(viewing&&scr.optBoolean("mine")){viewing=false;showScreenHint(true);toast("对方已停止投屏，控制结束");}
    }
  }catch(Exception e){}}
  void enterFullscreen(){if(fullscreen)return;fullscreen=true;
    if(headView!=null)headView.setVisibility(View.GONE);
    if(navView!=null)navView.setVisibility(View.GONE);
    if(reqRow!=null)reqRow.setVisibility(View.GONE);
    if(rcRow!=null)rcRow.setVisibility(View.GONE);
    if(screenWrap!=null)screenWrap.setBackgroundColor(Color.BLACK);
    getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
    getWindow().getDecorView().setSystemUiVisibility(
      View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
      |View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
      |View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
    toast("全屏中：双击画面或点边缘唤出控制条");}
  void exitFullscreen(){if(!fullscreen)return;fullscreen=false;
    if(pendingTap!=null){h.removeCallbacks(pendingTap);pendingTap=null;}
    if(fsBar!=null)fsBar.setVisibility(View.GONE);
    if(screenWrap!=null)screenWrap.setBackgroundColor(0xFFFFE3EC);
    getWindow().clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
    getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
    if(navView!=null)navView.setVisibility(View.VISIBLE);
    if(reqRow!=null)reqRow.setVisibility(View.VISIBLE);
    if(rcRow!=null)rcRow.setVisibility(View.VISIBLE);
    if(headView!=null)headView.setVisibility(View.GONE); // 控屏页本就不显示大标题
  }
  void showFsBar(){if(fsBar==null)return;fsBar.setVisibility(View.VISIBLE);fsBar.bringToFront();
    h.removeCallbacks(fsHide);h.postDelayed(fsHide,3000);}
  final Runnable fsHide=()->{if(fsBar!=null)fsBar.setVisibility(View.GONE);};
  public void onBackPressed(){if(fullscreen){exitFullscreen();return;}super.onBackPressed();}
  void showScreenHint(boolean show){if(screenHint!=null)screenHint.setVisibility(show?View.VISIBLE:View.GONE);
    if(show&&screenImg!=null)screenImg.setImageBitmap(null);}
  // 看屏画面触摸：换算成 0~1 归一化坐标发给对方，点按=短触小位移，滑动=拖动
  boolean onScreenTouch(MotionEvent e){
    if(screenImg.getDrawable()==null){if(e.getActionMasked()==MotionEvent.ACTION_DOWN){if(fullscreen)showFsBar();else toast("还没看到对方画面，先请求看屏并等对方同意");}return true;}
    float[] n=normTouch(e); if(n==null)return true;
    switch(e.getActionMasked()){
      case MotionEvent.ACTION_DOWN:
        touchX=n[0];touchY=n[1];touchT=System.currentTimeMillis();
        if(screenImg.getParent()!=null)screenImg.getParent().requestDisallowInterceptTouchEvent(true);
        return true;
      case MotionEvent.ACTION_UP:{
        long dur=System.currentTimeMillis()-touchT;
        double dist=Math.hypot(n[0]-touchX,n[1]-touchY);
        if(dist<0.03&&dur<500){
          if(fullscreen&&(n[0]<0.05||n[0]>0.95||n[1]<0.04||n[1]>0.96)){showFsBar();} // 点边缘唤出控制条，不误触对方
          else if(fullscreen){
            long now=System.currentTimeMillis();
            if(now-lastTapT<400){ // 双击：取消待发点按，唤出/隐藏控制条
              if(pendingTap!=null)h.removeCallbacks(pendingTap);pendingTap=null;lastTapT=0;
              if(fsBar.getVisibility()==View.VISIBLE)fsBar.setVisibility(View.GONE);else showFsBar();
            }else{lastTapT=now;final float fx=n[0],fy=n[1];
              pendingTap=()->sendRemote("tap",fx,fy,0,0,80);h.postDelayed(pendingTap,400);}
          }
          else sendRemote("tap",n[0],n[1],0,0,80);
        }
        else sendRemote("swipe",touchX,touchY,n[0],n[1],Math.max(120,Math.min(dur,1000)));
        if(screenImg.getParent()!=null)screenImg.getParent().requestDisallowInterceptTouchEvent(false);
        return true;}
      case MotionEvent.ACTION_CANCEL:
        if(screenImg.getParent()!=null)screenImg.getParent().requestDisallowInterceptTouchEvent(false);
        return true;
    }
    return true;
  }
  float[] normTouch(MotionEvent e){
    android.graphics.drawable.Drawable d=screenImg.getDrawable(); if(d==null)return null;
    int vw=screenImg.getWidth(),vh=screenImg.getHeight();
    int iw=d.getIntrinsicWidth(),ih=d.getIntrinsicHeight();
    if(vw==0||vh==0||iw<=0||ih<=0)return null;
    float scale=Math.min((float)vw/iw,(float)vh/ih);
    float dw=iw*scale,dh=ih*scale,left=(vw-dw)/2f,top=(vh-dh)/2f;
    float x=(e.getX()-left)/dw,y=(e.getY()-top)/dh;
    return new float[]{Math.max(0f,Math.min(1f,x)),Math.max(0f,Math.min(1f,y))};
  }
  void sendRemote(String act,float x,float y,float x2,float y2,long dur){
    if(!viewing){toast("对方还没同意投屏，不能控制");return;}
    new Thread(()->{try{JSONObject d=new JSONObject();
      d.put("action",act);d.put("x",x);d.put("y",y);d.put("x2",x2);d.put("y2",y2);d.put("dur",dur);
      JSONObject r=Api.post(this,"/api/remote",d);
      if(r.has("error"))toast(r.optString("error"));
    }catch(Exception ex){toast("控制指令发送失败");}}).start();
  }
  // 看屏时约1秒刷一帧（普通轮询是5秒，控制时太慢）
  void startFrameLoop(){if(frameLoopRunning)return;frameLoopRunning=true;
    new Thread(()->{while(viewing){try{Thread.sleep(800);
      JSONObject r=Api.get(this,"/api/screen/frame");
      if(!"approved".equals(r.optString("state"))||!r.optBoolean("mine")){viewing=false;runOnUiThread(()->showScreenHint(true));break;}
      String f=r.optString("frame");
      if(f!=null&&!f.isEmpty()){byte[] b=Base64.decode(f,0);
        Bitmap bm=BitmapFactory.decodeByteArray(b,0,b.length);
        runOnUiThread(()->{screenImg.setImageBitmap(bm);showScreenHint(false);});}
    }catch(Exception e){}}frameLoopRunning=false;}).start();}
  // 投屏方：拉取并执行对方的控制指令（仅投屏中、无障碍开启时）
  void pollRemote(){try{
    JSONObject r=Api.get(this,"/api/remote?since="+lastRemoteId);
    JSONArray cmds=r.optJSONArray("cmds"); if(cmds==null)return;
    for(int i=0;i<cmds.length();i++){JSONObject c=cmds.getJSONObject(i);
      lastRemoteId=Math.max(lastRemoteId,c.optLong("id"));
      AppLockService svc=AppLockService.instance;
      if(svc==null){if(!warnedNoA11y){warnedNoA11y=true;
        toast("对方在控制，但你没开无障碍，控制不了。去「我的」打开无障碍");}continue;}
      String act=c.optString("action");
      final float x=(float)c.optDouble("x"),y=(float)c.optDouble("y"),
        x2=(float)c.optDouble("x2"),y2=(float)c.optDouble("y2");
      final long dur=c.optLong("dur",300);
      runOnUiThread(()->{try{
        if("tap".equals(act))svc.tap(x,y);
        else if("swipe".equals(act))svc.swipe(x,y,x2,y2,dur);
        else svc.global(act);
      }catch(Exception e){}});
    }
  }catch(Exception e){}}
  void startCapture(){MediaProjectionManager m=(MediaProjectionManager)getSystemService(MEDIA_PROJECTION_SERVICE);
    startActivityForResult(m.createScreenCaptureIntent(),9);}
  protected void onActivityResult(int req,int res,Intent data){super.onActivityResult(req,res,data);
    if(req==7&&res==RESULT_OK&&data!=null){new Thread(()->{try{
      InputStream in=getContentResolver().openInputStream(data.getData());
      Bitmap bm=BitmapFactory.decodeStream(in); Bitmap small=Bitmap.createScaledBitmap(bm,720,720*bm.getHeight()/bm.getWidth(),true);
      ByteArrayOutputStream o=new ByteArrayOutputStream(); small.compress(Bitmap.CompressFormat.JPEG,70,o);
      JSONObject d=new JSONObject();d.put("kind","photo");d.put("body",Base64.encodeToString(o.toByteArray(),Base64.NO_WRAP));Api.post(this,"/api/msg",d);
    }catch(Exception e){toast("照片失败");}}).start();}
    if(req==9){askedScreen=false;
      if(res!=RESULT_OK){api("/api/screen/stop",new JSONObject());toast("你拒绝了投屏");return;}
      MediaProjectionManager m=(MediaProjectionManager)getSystemService(MEDIA_PROJECTION_SERVICE);
      proj=m.getMediaProjection(res,data); streaming=true;
      reader=ImageReader.newInstance(540,960,PixelFormat.RGBA_8888,2);
      vd=proj.createVirtualDisplay("screen",540,960,160,DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,reader.getSurface(),null,null);
      new Thread(this::streamLoop).start(); toast("投屏中，点停止可结束");}
  }
  void streamLoop(){warnedNoA11y=false;while(streaming){try{Thread.sleep(1000);pollRemote(); Image im=reader.acquireLatestImage(); if(im==null)continue;
    Image.Plane pl=im.getPlanes()[0]; ByteBuffer buf=pl.getBuffer(); int w=im.getWidth(),hh=im.getHeight();
    int row=pl.getRowStride(),pix=pl.getPixelStride(); Bitmap bm=Bitmap.createBitmap(row/pix,hh,Bitmap.Config.ARGB_8888);
    bm.copyPixelsFromBuffer(buf); im.close(); Bitmap crop=Bitmap.createBitmap(bm,0,0,w,hh);
    ByteArrayOutputStream o=new ByteArrayOutputStream(); crop.compress(Bitmap.CompressFormat.JPEG,45,o);
    JSONObject d=new JSONObject();d.put("frame",Base64.encodeToString(o.toByteArray(),Base64.NO_WRAP));Api.post(this,"/api/screen/frame",d);
  }catch(Exception e){}}}
  void stopStream(){streaming=false;try{if(vd!=null)vd.release();if(proj!=null)proj.stop();}catch(Exception e){}}
}
