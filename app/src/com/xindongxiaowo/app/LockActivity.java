package com.xindongxiaowo.app;
import android.app.*; import android.content.*; import android.graphics.*; import android.graphics.drawable.*;
import android.os.*; import android.text.*; import android.view.*; import android.widget.*;
// 被锁软件的全屏密码页（参考心动日常启动密码）：输对密码临时解锁30分钟；
// 输错只提示密码不对，可一直试，无冷却。也可以回桌面，或打开心动小窝自己关闭应用锁。
public class LockActivity extends Activity {
  String pkg=""; EditText pinEt; TextView err;
  static final long TEMP_MS=30L*60*1000;
  int dp(int v){return (int)(v*getResources().getDisplayMetrics().density);}
  protected void onCreate(Bundle s){super.onCreate(s);
    pkg=getIntent().getStringExtra("pkg"); if(pkg==null)pkg="";
    String name=UsageHelper.label(this,pkg);
    String hash=Api.sp(this).getString("lock_hash_"+pkg,"");
    LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setGravity(Gravity.CENTER);
    GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xFFFF8FB1,0xFFE8437A});
    root.setBackground(g);root.setPadding(dp(32),dp(32),dp(32),dp(32));
    TextView lock=new TextView(this);lock.setText("🔒");lock.setTextSize(56);lock.setGravity(Gravity.CENTER);root.addView(lock);
    TextView t=new TextView(this);t.setText(name+" 被TA锁住了");t.setTextSize(24);
    t.setTextColor(Color.WHITE);t.setTypeface(Typeface.DEFAULT_BOLD);t.setGravity(Gravity.CENTER);
    t.setPadding(0,dp(14),0,dp(8));root.addView(t);
    TextView sub=new TextView(this);
    sub.setText(hash.isEmpty()
      ?"这是双方同意的应用锁。\n你随时可以在心动小窝里关闭，或在系统设置关掉无障碍。"
      :"输入TA设置的密码，输对可临时使用30分钟。\n也可以在心动小窝里关闭应用锁。");
    sub.setTextSize(15);sub.setTextColor(0xFFFFE3EC);sub.setGravity(Gravity.CENTER);root.addView(sub);
    if(!hash.isEmpty()){
      pinEt=new EditText(this);pinEt.setHint("输入密码（文字/数字）");pinEt.setGravity(Gravity.CENTER);
      pinEt.setTextSize(22);pinEt.setTextColor(0xFF3A2E35);pinEt.setHintTextColor(0xFF9A8A92);
      pinEt.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);
      pinEt.setFilters(new InputFilter[]{new InputFilter.LengthFilter(20)});
      GradientDrawable bg=new GradientDrawable();bg.setColor(Color.WHITE);bg.setCornerRadius(dp(16));
      pinEt.setBackground(bg);pinEt.setPadding(dp(16),dp(14),dp(16),dp(14));
      LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(-1,-2);pp.setMargins(0,dp(20),0,0);
      pinEt.setLayoutParams(pp);root.addView(pinEt);
      err=new TextView(this);err.setText("");err.setTextSize(14);err.setTextColor(Color.WHITE);
      err.setGravity(Gravity.CENTER);err.setPadding(0,dp(8),0,0);root.addView(err);
      Button unlock=btn("密码解锁（30分钟）");unlock.setOnClickListener(v->tryUnlock(hash));root.addView(unlock);
    }
    Button home=btn("回到桌面");home.setOnClickListener(v->goHome());root.addView(home);
    Button open=btn("打开心动小窝（关闭应用锁）");
    open.setOnClickListener(v->{Intent i=new Intent(this,MainActivity.class);
      i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);startActivity(i);finish();});
    root.addView(open);
    setContentView(root);
  }
  void tryUnlock(String hash){
    String pin=pinEt.getText().toString().trim();
    if(!PinHash.valid(pin)){err.setText("密码至少4个字符");return;}
    err.setText("校验中…");
    new Thread(()->{
      boolean ok=PinHash.verify(pin,hash);
      runOnUiThread(()->{
        if(ok){
          Api.sp(this).edit().putLong("temp_unlock_"+pkg,System.currentTimeMillis()+TEMP_MS).apply();
          Toast.makeText(this,"已解锁30分钟",Toast.LENGTH_SHORT).show();
          Intent launch=getPackageManager().getLaunchIntentForPackage(pkg);
          if(launch!=null){launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);startActivity(launch);}
          else goHome();
          finish();
        }else{
          pinEt.setText("");
          err.setText("密码不对");
        }
      });
    }).start();
  }
  Button btn(String t){Button b=new Button(this);b.setText(t);b.setTextSize(16);b.setTextColor(0xFFE8437A);
    b.setTypeface(Typeface.DEFAULT_BOLD);
    GradientDrawable bg=new GradientDrawable();bg.setColor(Color.WHITE);bg.setCornerRadius(dp(16));b.setBackground(bg);
    b.setPadding(dp(16),dp(14),dp(16),dp(14));
    LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,dp(14),0,0);b.setLayoutParams(p);return b;}
  void goHome(){Intent i=new Intent(Intent.ACTION_MAIN);i.addCategory(Intent.CATEGORY_HOME);
    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);startActivity(i);finish();}
  public void onBackPressed(){goHome();}
}
