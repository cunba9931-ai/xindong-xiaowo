package com.xindongxiaowo.app;
import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.util.*;

// 本地小游戏合集：抓娃娃 / 五子棋 / 扭蛋 / 记忆翻牌 / 掷骰子，不依赖服务器
public class Games {
  static final int PINK=0xFFFF5C8A, DEEP=0xFFE8437A, INK=0xFF3A2E35, MUT=0xFF9A8A92, BG=0xFFFFF5F8;
  final Activity a; final Handler h=new Handler(Looper.getMainLooper());
  final Random rnd=new Random();
  Games(Activity a){this.a=a;}
  int dp(int v){return (int)(v*a.getResources().getDisplayMetrics().density);}
  GradientDrawable grad(int c1,int c2,float r){GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{c1,c2});g.setCornerRadius(dp((int)r));return g;}
  GradientDrawable round(int c,float r){GradientDrawable g=new GradientDrawable();g.setColor(c);g.setCornerRadius(dp((int)r));return g;}
  LinearLayout col(){LinearLayout l=new LinearLayout(a);l.setOrientation(1);return l;}
  LinearLayout row(){LinearLayout l=new LinearLayout(a);l.setOrientation(0);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
  TextView tv(String t,int sz,int c,boolean b){TextView v=new TextView(a);v.setText(t);v.setTextSize(sz);v.setTextColor(c);if(b)v.setTypeface(Typeface.DEFAULT_BOLD);return v;}
  Button btn(String t,View.OnClickListener l){Button b=new Button(a);b.setText(t);b.setTextSize(15);
    b.setTextColor(Color.WHITE);b.setTypeface(Typeface.DEFAULT_BOLD);b.setBackground(grad(0xFFFF7AA2,DEEP,16));
    b.setPadding(dp(12),dp(12),dp(12),dp(12));b.setOnClickListener(l);
    LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,dp(6),0,dp(6));b.setLayoutParams(p);return b;}
  Button ghost(String t,View.OnClickListener l){Button b=btn(t,l);b.setBackground(round(0xFFFFE3EC,16));b.setTextColor(DEEP);return b;}
  LinearLayout card(String title){LinearLayout c=col();c.setBackground(round(Color.WHITE,22));c.setPadding(dp(18),dp(16),dp(18),dp(16));
    LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,dp(8),0,dp(8));c.setLayoutParams(p);
    c.setElevation(dp(2));c.addView(tv(title,18,INK,true));return c;}
  void toast(String t){Toast.makeText(a,t,Toast.LENGTH_SHORT).show();}

  View build(){
    LinearLayout root=col();root.setPadding(dp(18),dp(14),dp(18),dp(24));
    root.addView(tv("🎮 小游戏合集",20,INK,true));
    TextView sub=tv("两个人同屏玩，不用联网、不用服务器",13,MUT,false);
    sub.setPadding(0,dp(4),0,dp(4));root.addView(sub);
    root.addView(milkyFrogCard());
    TextView singleH=tv("👤 单人区",18,DEEP,true);singleH.setPadding(0,dp(10),0,0);root.addView(singleH);
    root.addView(tv("一个人也能玩",12,MUT,false));
    root.addView(beadCard());
    root.addView(memoryCard());
    root.addView(clawCard());
    root.addView(gachaCard());
    root.addView(crossCard());
    root.addView(runnerCard());
    TextView doubleH=tv("👫 双人区",18,DEEP,true);doubleH.setPadding(0,dp(16),0,0);root.addView(doubleH);
    root.addView(tv("两个人同屏一起玩",12,MUT,false));
    root.addView(gomokuCard());
    root.addView(diceCard());
    root.addView(battleCard());
    ScrollView s=new ScrollView(a);s.setBackgroundColor(BG);s.addView(root);return s;
  }

  // ---------- 奶蛙游戏厅（官网合集页，WebView 打开） ----------
  LinearLayout milkyFrogCard(){
    LinearLayout c=card("🐸 【单人为主】奶蛙小游戏大全·76款·单人为主");
    c.addView(tv("奶蛙官网收录的76款小游戏，点进去在线玩；需要联网，个别游戏会跳到作者页面。",13,MUT,false));
    c.addView(btn("进入奶蛙游戏厅 →",v->a.startActivity(new Intent(a,MilkyFrogActivity.class))));
    return c;
  }

  // ---------- 抓娃娃 ----------
  String[] plush={"🧸","🐰","🐱","🐶","🐼","🦊","🐷"};
  TextView[] clawCells=new TextView[7];
  TextView clawInfo; int clawPos=0,clawDir=1,clawScore=0,clawCoins=10; boolean clawBusy=false;
  LinearLayout clawCard(){
    LinearLayout c=card("🧸 【单人】抓娃娃");
    c.addView(tv("爪子自己左右移动，看准时机点「抓！」",13,MUT,false));
    LinearLayout clawRow=row();
    for(int i=0;i<7;i++){TextView t=tv(i==0?"🪝":"",26,INK,true);t.setGravity(Gravity.CENTER);
      clawCells[i]=t;clawRow.addView(t,new LinearLayout.LayoutParams(0,-2,1f));}
    c.addView(clawRow);
    LinearLayout plushRow=row();
    for(int i=0;i<7;i++){TextView t=tv(plush[i],30,INK,false);t.setGravity(Gravity.CENTER);
      t.setBackground(round(0xFFFFF0F5,14));t.setPadding(0,dp(8),0,dp(8));
      LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1f);p.setMargins(dp(2),dp(4),dp(2),dp(4));
      plushRow.addView(t,p);}
    c.addView(plushRow);
    clawInfo=tv("金币 10 · 已抓到 0 只",14,DEEP,true);c.addView(clawInfo);
    c.addView(btn("🪝 抓！",v->grab()));
    c.addView(ghost("补金币（+10）",v->{clawCoins+=10;clawInfo.setText("金币 "+clawCoins+" · 已抓到 "+clawScore+" 只");}));
    h.postDelayed(this::moveClaw,450);
    return c;
  }
  void moveClaw(){
    if(!clawBusy){
      clawCells[clawPos].setText("");
      clawPos+=clawDir;
      if(clawPos>=6){clawPos=6;clawDir=-1;}
      if(clawPos<=0){clawPos=0;clawDir=1;}
      clawCells[clawPos].setText("🪝");
    }
    h.postDelayed(this::moveClaw,450);
  }
  void grab(){
    if(clawBusy)return;
    if(clawCoins<=0){toast("没金币了，点补金币");return;}
    clawBusy=true;clawCoins--;
    String target=plush[clawPos];
    clawCells[clawPos].setText("⬇️");
    h.postDelayed(()->{
      boolean ok=rnd.nextInt(100)<65;
      if(ok){clawScore++;clawCells[clawPos].setText(target);
        toast("抓到了 "+target+" ！");}
      else{clawCells[clawPos].setText("💨");toast("差一点，娃娃掉了…");}
      clawInfo.setText("金币 "+clawCoins+" · 已抓到 "+clawScore+" 只");
      h.postDelayed(()->{clawCells[clawPos].setText("🪝");clawBusy=false;},700);
    },600);
  }

  // ---------- 五子棋 ----------
  static final int N=11;
  int[][] board=new int[N][N]; Button[][] cells=new Button[N][N];
  boolean blackTurn=true,vsAI=true,gameOver=false;
  TextView goInfo; Button modeBtn;
  LinearLayout gomokuCard(){
    LinearLayout c=card("⚫⚪ 【双人】五子棋同屏");
    goInfo=tv("黑棋先下，连成5个赢",13,MUT,false);c.addView(goInfo);
    int screenW=a.getResources().getDisplayMetrics().widthPixels;
    int cell=(screenW-dp(18*2)-dp(18*2))/N;
    GridLayout g=new GridLayout(a);g.setColumnCount(N);g.setRowCount(N);
    g.setBackground(round(0xFFF3D9B8,12));g.setPadding(dp(4),dp(4),dp(4),dp(4));
    for(int y=0;y<N;y++)for(int x=0;x<N;x++){
      final int fx=x,fy=y;Button b=new Button(a);
      b.setText("·");b.setTextSize(14);b.setTextColor(0xFFB08968);
      b.setBackgroundColor(Color.TRANSPARENT);b.setPadding(0,0,0,0);b.setMinWidth(0);b.setMinHeight(0);
      b.setLayoutParams(new GridLayout.LayoutParams(new android.view.ViewGroup.LayoutParams(cell,cell)));
      b.setOnClickListener(v->place(fx,fy));
      cells[y][x]=b;g.addView(b);
    }
    LinearLayout.LayoutParams gp=new LinearLayout.LayoutParams(-2,-2);
    gp.gravity=Gravity.CENTER_HORIZONTAL;gp.setMargins(0,dp(8),0,dp(4));g.setLayoutParams(gp);
    c.addView(g);
    modeBtn=ghost("模式：人机对战（点我换双人）",v->{
      vsAI=!vsAI;modeBtn.setText(vsAI?"模式：人机对战（点我换双人）":"模式：双人同屏（点我换人机）");
      resetGo();});
    c.addView(modeBtn);
    c.addView(btn("重新开局",v->resetGo()));
    return c;
  }
  void resetGo(){
    board=new int[N][N];blackTurn=true;gameOver=false;
    for(int y=0;y<N;y++)for(int x=0;x<N;x++){cells[y][x].setText("·");cells[y][x].setTextColor(0xFFB08968);}
    goInfo.setText(vsAI?"你执黑先下，连成5个赢":"黑棋先下，连成5个赢");
  }
  void place(int x,int y){
    if(gameOver||board[y][x]!=0)return;
    if(vsAI&&!blackTurn)return;
    put(x,y,blackTurn?1:2);
    if(gameOver)return;
    if(vsAI&&!blackTurn)h.postDelayed(this::aiMove,450);
  }
  void put(int x,int y,int who){
    board[y][x]=who;
    cells[y][x].setText(who==1?"⚫":"⚪");cells[y][x].setTextSize(17);
    if(win(x,y,who)){gameOver=true;
      goInfo.setText(who==1?(vsAI?"🎉 你赢了！":"🎉 黑棋赢了！"):(vsAI?"🤖 电脑赢了，再来一局？":"🎉 白棋赢了！"));
      toast(goInfo.getText().toString());return;}
    if(full()){gameOver=true;goInfo.setText("平局！");return;}
    blackTurn=!blackTurn;
    goInfo.setText(vsAI?(blackTurn?"轮到你（黑棋）":"电脑思考中…"):(blackTurn?"轮到黑棋":"轮到白棋"));
  }
  boolean full(){for(int[] r:board)for(int v:r)if(v==0)return false;return true;}
  boolean win(int x,int y,int who){
    int[][] dirs={{1,0},{0,1},{1,1},{1,-1}};
    for(int[] d:dirs){int cnt=1;
      for(int s=1;s<5;s++){int nx=x+d[0]*s,ny=y+d[1]*s;
        if(nx<0||ny<0||nx>=N||ny>=N||board[ny][nx]!=who)break;cnt++;}
      for(int s=1;s<5;s++){int nx=x-d[0]*s,ny=y-d[1]*s;
        if(nx<0||ny<0||nx>=N||ny>=N||board[ny][nx]!=who)break;cnt++;}
      if(cnt>=5)return true;}
    return false;
  }
  int scoreAt(int x,int y,int who){
    if(board[y][x]!=0)return -1;
    board[y][x]=who;boolean w=win(x,y,who);board[y][x]=0;
    if(w)return 100000;
    int[][] dirs={{1,0},{0,1},{1,1},{1,-1}};int best=0;
    for(int[] d:dirs){int cnt=1,open=0;
      for(int s=1;s<5;s++){int nx=x+d[0]*s,ny=y+d[1]*s;
        if(nx<0||ny<0||nx>=N||ny>=N)break;
        if(board[ny][nx]==who)cnt++;else{if(board[ny][nx]==0)open++;break;}}
      for(int s=1;s<5;s++){int nx=x-d[0]*s,ny=y-d[1]*s;
        if(nx<0||ny<0||nx>=N||ny>=N)break;
        if(board[ny][nx]==who)cnt++;else{if(board[ny][nx]==0)open++;break;}}
      int sc=cnt*cnt*10+open*3;if(sc>best)best=sc;}
    return best;
  }
  void aiMove(){
    if(gameOver)return;
    int bx=-1,by=-1,bs=-1;
    for(int y=0;y<N;y++)for(int x=0;x<N;x++){
      if(board[y][x]!=0)continue;
      int s=Math.max(scoreAt(x,y,2),scoreAt(x,y,1)*9/10)+rnd.nextInt(4);
      // 优先下在已有棋子附近，避免满盘乱下
      boolean near=false;
      for(int dy=-1;dy<=1&&!near;dy++)for(int dx=-1;dx<=1;dx++){
        int nx=x+dx,ny=y+dy;
        if(nx>=0&&ny>=0&&nx<N&&ny<N&&board[ny][nx]!=0)near=true;}
      if(!near)s-=50;
      if(s>bs){bs=s;bx=x;by=y;}
    }
    if(bx>=0)put(bx,by,2);
  }

  // ---------- 扭蛋 ----------
  String[][] prizes={
    {"🍬","糖果","普通"},{"🍫","巧克力","普通"},{"🌸","小花","普通"},{"⭐","星星","普通"},
    {"🧸","小熊","稀有"},{"🐰","兔兔","稀有"},{"💎","宝石","稀有"},
    {"👑","皇冠","传说"},{"💍","戒指","传说"}};
  TextView gachaTv,gachaInfo; int gachaCount=0; boolean gachaBusy=false;
  LinearLayout gachaCard(){
    LinearLayout c=card("🎰 【单人】扭蛋机");
    gachaTv=tv("🥚",64,INK,false);gachaTv.setGravity(Gravity.CENTER);
    gachaTv.setPadding(0,dp(10),0,dp(4));c.addView(gachaTv);
    gachaInfo=tv("点一下扭蛋，看看抽到什么",14,MUT,false);
    gachaInfo.setGravity(Gravity.CENTER);c.addView(gachaInfo);
    c.addView(btn("扭一下！",v->rollGacha()));
    return c;
  }
  void rollGacha(){
    if(gachaBusy)return;gachaBusy=true;gachaCount++;
    final int[] step={0};
    Runnable spin=new Runnable(){public void run(){
      if(step[0]<12){gachaTv.setText(prizes[rnd.nextInt(prizes.length)][0]);
        step[0]++;h.postDelayed(this,90);}
      else{
        int r=rnd.nextInt(100);String[] p;
        if(r<65)p=prizes[rnd.nextInt(4)];
        else if(r<92)p=prizes[4+rnd.nextInt(3)];
        else p=prizes[7+rnd.nextInt(2)];
        gachaTv.setText(p[0]);
        gachaInfo.setText("抽到【"+p[2]+"】"+p[1]+" "+p[0]+" · 已扭 "+gachaCount+" 次");
        if("传说".equals(p[2]))toast("🎉 传说！"+p[1]);
        gachaBusy=false;
      }}};
    h.post(spin);
  }

  // ---------- 记忆翻牌 ----------
  String[] memFaces={"🍓","🍓","🐱","🐱","🌙","🌙","💗","💗","🍰","🍰","🎈","🎈"};
  Button[] memBtns=new Button[12];
  int memFirst=-1,memMoves=0,memMatched=0; boolean memBusy=false;
  TextView memInfo;
  LinearLayout memoryCard(){
    LinearLayout c=card("🃏 【单人】翻翻乐配对");
    memInfo=tv("翻开两张一样的就配对成功",13,MUT,false);c.addView(memInfo);
    GridLayout g=new GridLayout(a);g.setColumnCount(4);g.setRowCount(3);
    for(int i=0;i<12;i++){final int idx=i;Button b=new Button(a);
      b.setText("❓");b.setTextSize(26);b.setBackground(round(0xFFFFE3EC,16));
      b.setPadding(0,dp(10),0,dp(10));b.setMinWidth(0);
      GridLayout.LayoutParams p=new GridLayout.LayoutParams(new android.view.ViewGroup.LayoutParams(0,-2));
      p.columnSpec=GridLayout.spec(i%4,1f);p.setMargins(dp(3),dp(3),dp(3),dp(3));
      b.setLayoutParams(p);
      b.setOnClickListener(v->flip(idx));
      memBtns[i]=b;g.addView(b);}
    LinearLayout.LayoutParams gp=new LinearLayout.LayoutParams(-1,-2);
    gp.setMargins(0,dp(8),0,dp(4));g.setLayoutParams(gp);c.addView(g);
    c.addView(btn("洗牌重开",v->resetMem()));
    resetMem();
    return c;
  }
  void resetMem(){
    List<String> l=Arrays.asList(memFaces.clone());Collections.shuffle(l);
    memFaces=l.toArray(new String[0]);
    memFirst=-1;memMoves=0;memMatched=0;memBusy=false;
    for(Button b:memBtns){b.setText("❓");b.setEnabled(true);b.setBackground(round(0xFFFFE3EC,16));}
    memInfo.setText("翻开两张一样的就配对成功");
  }
  void flip(int idx){
    if(memBusy||!memBtns[idx].isEnabled())return;
    if(idx==memFirst)return;
    memBtns[idx].setText(memFaces[idx]);
    memBtns[idx].setBackground(round(Color.WHITE,16));
    if(memFirst<0){memFirst=idx;return;}
    memMoves++;
    final int f=memFirst;memFirst=-1;
    if(memFaces[f].equals(memFaces[idx])){
      memBtns[f].setEnabled(false);memBtns[idx].setEnabled(false);
      memBtns[f].setBackground(round(0xFFDFF5E3,16));memBtns[idx].setBackground(round(0xFFDFF5E3,16));
      memMatched++;
      if(memMatched==6){memInfo.setText("🎉 全部配对！用了 "+memMoves+" 步");
        toast("🎉 翻翻乐完成，"+memMoves+" 步");}
      else memInfo.setText("配对成功！已配 "+memMatched+"/6 · "+memMoves+" 步");
    }else{
      memBusy=true;
      memInfo.setText("不一样，记住位置… · "+memMoves+" 步");
      h.postDelayed(()->{
        memBtns[f].setText("❓");memBtns[idx].setText("❓");
        memBtns[f].setBackground(round(0xFFFFE3EC,16));memBtns[idx].setBackground(round(0xFFFFE3EC,16));
        memBusy=false;
      },800);
    }
  }

  // ---------- 掷骰子 ----------
  String[] diceFaces={"⚀","⚁","⚂","⚃","⚄","⚅"};
  TextView diceMe,diceTa,diceInfo; int diceMeScore=0,diceTaScore=0; boolean diceBusy=false;
  LinearLayout diceCard(){
    LinearLayout c=card("🎲 【双人】骰子比大小");
    LinearLayout r=row();r.setGravity(Gravity.CENTER);
    LinearLayout me=col();me.setGravity(Gravity.CENTER);
    me.addView(tv("🧑 我",14,INK,true));
    diceMe=tv("⚀",64,DEEP,false);diceMe.setGravity(Gravity.CENTER);me.addView(diceMe);
    TextView vs=tv("VS",18,MUT,true);vs.setPadding(dp(20),0,dp(20),0);
    LinearLayout ta=col();ta.setGravity(Gravity.CENTER);
    ta.addView(tv("👩 TA",14,INK,true));
    diceTa=tv("⚀",64,0xFF7E57C2,false);diceTa.setGravity(Gravity.CENTER);ta.addView(diceTa);
    r.addView(me);r.addView(vs);r.addView(ta);c.addView(r);
    diceInfo=tv("比分 0 : 0，点数大的一方得1分",14,MUT,false);
    diceInfo.setGravity(Gravity.CENTER);c.addView(diceInfo);
    c.addView(btn("🎲 一起掷！",v->rollDice()));
    c.addView(ghost("比分清零",v->{diceMeScore=0;diceTaScore=0;
      diceInfo.setText("比分 0 : 0，点数大的一方得1分");}));
    return c;
  }
  void rollDice(){
    if(diceBusy)return;diceBusy=true;
    final int[] step={0};
    Runnable spin=new Runnable(){public void run(){
      if(step[0]<10){
        diceMe.setText(diceFaces[rnd.nextInt(6)]);
        diceTa.setText(diceFaces[rnd.nextInt(6)]);
        step[0]++;h.postDelayed(this,80);
      }else{
        int me=rnd.nextInt(6),ta=rnd.nextInt(6);
        diceMe.setText(diceFaces[me]);diceTa.setText(diceFaces[ta]);
        String msg;
        if(me>ta){diceMeScore++;msg="我赢了这轮！";}
        else if(ta>me){diceTaScore++;msg="TA赢了这轮！";}
        else msg="平局！";
        diceInfo.setText(msg+" 比分 "+diceMeScore+" : "+diceTaScore);
        diceBusy=false;
      }}};
    h.post(spin);
  }

  // ---------- 拼豆像素画 ----------
  static final int BEAD=12;
  int[][] beadGrid=new int[BEAD][BEAD];
  Button[][] beadCells=new Button[BEAD][BEAD];
  int[] beadColors={0xFFFF5C8A,0xFFFFB3C7,0xFFFFD93D,0xFF6BCB77,0xFF4D96FF,0xFF9B5DE5,0xFF3A2E35,0xFFFFFFFF};
  String[] beadNames={"粉","浅粉","黄","绿","蓝","紫","黑","橡皮"};
  int beadSel=0;
  LinearLayout beadCard(){
    LinearLayout c=card("🧩 【单人】拼豆像素画");
    c.addView(tv("选颜色，点格子拼图；可一键套爱心/小猫模板再改",13,MUT,false));
    LinearLayout pal=row();
    for(int i=0;i<beadColors.length;i++){final int idx=i;Button b=new Button(a);
      b.setText(beadNames[i]);b.setTextSize(11);b.setPadding(0,dp(8),0,dp(8));b.setMinWidth(0);
      b.setTextColor(i==7?INK:Color.WHITE);b.setBackground(round(beadColors[i],12));
      LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1f);p.setMargins(dp(2),dp(6),dp(2),dp(6));
      b.setLayoutParams(p);
      b.setOnClickListener(v->{beadSel=idx;toast("选了"+beadNames[idx]);});
      pal.addView(b);}
    c.addView(pal);
    int screenW=a.getResources().getDisplayMetrics().widthPixels;
    int cell=(screenW-dp(18*2)-dp(18*2))/BEAD;
    GridLayout g=new GridLayout(a);g.setColumnCount(BEAD);g.setRowCount(BEAD);
    g.setBackground(round(0xFFF7EDF1,12));g.setPadding(dp(4),dp(4),dp(4),dp(4));
    for(int y=0;y<BEAD;y++)for(int x=0;x<BEAD;x++){
      final int fx=x,fy=y;Button b=new Button(a);
      b.setText("");b.setPadding(0,0,0,0);b.setMinWidth(0);b.setMinHeight(0);
      b.setBackground(round(Color.WHITE,4));
      b.setLayoutParams(new GridLayout.LayoutParams(new android.view.ViewGroup.LayoutParams(cell-4,cell-4)));
      b.setOnClickListener(v->{beadGrid[fy][fx]=beadSel+1;
        b.setBackground(round(beadColors[beadSel],4));});
      beadCells[y][x]=b;g.addView(b);}
    LinearLayout.LayoutParams gp=new LinearLayout.LayoutParams(-2,-2);
    gp.gravity=Gravity.CENTER_HORIZONTAL;gp.setMargins(0,dp(6),0,dp(4));g.setLayoutParams(gp);
    c.addView(g);
    LinearLayout r=row();
    Button heart=ghost("💗 爱心模板",v->beadTemplate(0));
    Button cat=ghost("🐱 小猫模板",v->beadTemplate(1));
    Button clear=ghost("清空",v->beadTemplate(2));
    for(Button b:new Button[]{heart,cat,clear}){
      LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1f);p.setMargins(dp(3),dp(6),dp(3),dp(6));
      b.setLayoutParams(p);r.addView(b);}
    c.addView(r);
    return c;
  }
  void beadTemplate(int kind){
    String[] heart={
      "............","..XX....XX..",".XXXX..XXXX.","XXXXXXXXXXXX",
      "XXXXXXXXXXXX",".XXXXXXXXXX.","..XXXXXXXX..","...XXXXXX...",
      "....XXXX....",".....XX.....","............","............"};
    String[] cat={
      ".XX......XX.",".XXX....XXX.",".XXXXXXXXXX.",".XXXXXXXXXX.",
      ".XX.XXXX.XX.",".XXXXXXXXXX.",".XXX.XX.XXX.","..XXXXXXXX..",
      "...XXXXXX...","....XXXX....","............","............"};
    String[] pat=kind==0?heart:kind==1?cat:null;
    for(int y=0;y<BEAD;y++)for(int x=0;x<BEAD;x++){
      boolean on=pat!=null&&pat[y].charAt(x)=='X';
      beadGrid[y][x]=on?1:0;
      beadCells[y][x].setBackground(round(on?beadColors[kind==1?4:0]:Color.WHITE,4));
    }
    if(kind<2)toast("模板好了，点格子改成你的");
  }

  // ---------- 过马路躲避 ----------
  static final int CW=7,CH=8;
  TextView[][] crossCells=new TextView[CH][CW];
  int px=3,py=CH-1,crossScore=0,crossLives=3,crossTick=0;
  boolean crossRunning=false;
  TextView crossInfo;
  LinearLayout crossCard(){
    LinearLayout c=card("🚗 【单人】过马路躲避");
    crossInfo=tv("躲开车，走到最上面的家得分",13,MUT,false);c.addView(crossInfo);
    GridLayout g=new GridLayout(a);g.setColumnCount(CW);g.setRowCount(CH);
    for(int y=0;y<CH;y++)for(int x=0;x<CW;x++){
      TextView t=tv("",24,INK,false);t.setGravity(Gravity.CENTER);
      t.setPadding(0,dp(4),0,dp(4));
      GridLayout.LayoutParams p=new GridLayout.LayoutParams(new android.view.ViewGroup.LayoutParams(0,-2));
      p.columnSpec=GridLayout.spec(x,1f);p.setMargins(dp(1),dp(1),dp(1),dp(1));
      t.setLayoutParams(p);crossCells[y][x]=t;g.addView(t);}
    LinearLayout.LayoutParams gp=new LinearLayout.LayoutParams(-1,-2);
    gp.setMargins(0,dp(8),0,dp(4));g.setLayoutParams(gp);c.addView(g);
    LinearLayout r=row();
    String[] dirs={"⬅️","⬆️","⬇️","➡️"};
    int[][] dv={{-1,0},{0,-1},{0,1},{1,0}};
    for(int i=0;i<4;i++){final int idx=i;Button b=ghost(dirs[i],v->moveCross(dv[idx][0],dv[idx][1]));
      LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1f);p.setMargins(dp(3),dp(6),dp(3),dp(6));
      b.setLayoutParams(p);r.addView(b);}
    c.addView(r);
    c.addView(btn("开始 / 暂停",v->{crossRunning=!crossRunning;
      if(crossRunning)h.postDelayed(this::tickCross,450);
      crossInfo.setText(crossRunning?"出发！躲开车":"已暂停 · 得分 "+crossScore+" · 命 "+crossLives);}));
    renderCross();
    return c;
  }
  boolean carAt(int x,int y){
    if(y<=0||y>=CH-1)return false;
    int lane=y-1;int dir=lane%2==0?1:-1;
    int pos=((crossTick*(1+lane%2)*dir+lane*3)%(CW+3)+(CW+3))%(CW+3);
    return x==pos||x==pos-3;
  }
  void renderCross(){
    for(int y=0;y<CH;y++)for(int x=0;x<CW;x++){
      TextView t=crossCells[y][x];
      if(x==px&&y==py)t.setText("🐱");
      else if(y==0)t.setText("🏠");
      else if(carAt(x,y))t.setText(y%2==1?"🚗":"🚙");
      else t.setText("");
      t.setBackground(round(y==0?0xFFDFF5E3:y==CH-1?0xFFDFF5E3:0xFF4A4A55,8));
    }
  }
  void moveCross(int dx,int dy){
    if(!crossRunning){toast("先点开始");return;}
    px=Math.max(0,Math.min(CW-1,px+dx));
    py=Math.max(0,Math.min(CH-1,py+dy));
    checkCross();renderCross();
  }
  void tickCross(){
    if(!crossRunning)return;
    crossTick++;checkCross();renderCross();
    h.postDelayed(this::tickCross,450);
  }
  void checkCross(){
    if(py==0){crossScore++;px=3;py=CH-1;
      crossInfo.setText("🎉 到家了！得分 "+crossScore+" · 命 "+crossLives);toast("🎉 过马路成功 +1");return;}
    if(carAt(px,py)){
      crossLives--;px=3;py=CH-1;
      if(crossLives<=0){crossRunning=false;
        crossInfo.setText("💥 没命了，最终得分 "+crossScore+"。点开始重玩");
        crossScore=0;crossLives=3;}
      else crossInfo.setText("💥 撞到了！得分 "+crossScore+" · 命 "+crossLives);
    }
  }

  // ---------- 跑酷简化版 ----------
  static final int RW=3,RH=8;
  TextView[][] runCells=new TextView[RH][RW];
  int runLane=1,runScore=0,runTick=0,jumpLeft=0;
  boolean runRunning=false;
  int[] obstacles=new int[RH]; // 每行障碍所在车道，-1无
  TextView runInfo;
  LinearLayout runnerCard(){
    LinearLayout c=card("🏃 【单人】跑酷");
    runInfo=tv("左右换道躲障碍，跳起来也能越过",13,MUT,false);c.addView(runInfo);
    for(int i=0;i<RH;i++)obstacles[i]=-1;
    GridLayout g=new GridLayout(a);g.setColumnCount(RW);g.setRowCount(RH);
    for(int y=0;y<RH;y++)for(int x=0;x<RW;x++){
      TextView t=tv("",26,INK,false);t.setGravity(Gravity.CENTER);
      t.setPadding(0,dp(3),0,dp(3));
      GridLayout.LayoutParams p=new GridLayout.LayoutParams(new android.view.ViewGroup.LayoutParams(0,-2));
      p.columnSpec=GridLayout.spec(x,1f);p.setMargins(dp(2),dp(1),dp(2),dp(1));
      t.setLayoutParams(p);runCells[y][x]=t;g.addView(t);}
    LinearLayout.LayoutParams gp=new LinearLayout.LayoutParams(-1,-2);
    gp.setMargins(0,dp(8),0,dp(4));g.setLayoutParams(gp);c.addView(g);
    LinearLayout r=row();
    Button left=ghost("⬅️ 左移",v->{if(runLane>0)runLane--;renderRun();});
    Button jump=btn("⬆️ 跳",v->{if(runRunning)jumpLeft=2;renderRun();});
    Button right=ghost("右移 ➡️",v->{if(runLane<RW-1)runLane++;renderRun();});
    for(Button b:new Button[]{left,jump,right}){
      LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1f);p.setMargins(dp(3),dp(6),dp(3),dp(6));
      b.setLayoutParams(p);r.addView(b);}
    c.addView(r);
    c.addView(btn("开始 / 暂停",v->{
      if(!runRunning&&runScore<0)runScore=0;
      runRunning=!runRunning;
      if(runRunning)h.postDelayed(this::tickRun,420);
      runInfo.setText(runRunning?"跑起来！":"已暂停 · 距离 "+Math.max(0,runScore)+" 米");}));
    renderRun();
    return c;
  }
  void renderRun(){
    for(int y=0;y<RH;y++)for(int x=0;x<RW;x++){
      TextView t=runCells[y][x];
      if(y==RH-1&&x==runLane)t.setText(jumpLeft>0?"🐰":"🏃");
      else if(obstacles[y]==x)t.setText("🚧");
      else t.setText("");
      t.setBackground(round(x==1?0xFFFFE3EC:0xFFF7EDF1,8));
    }
  }
  void tickRun(){
    if(!runRunning)return;
    runTick++;runScore+=5;
    for(int y=RH-1;y>0;y--)obstacles[y]=obstacles[y-1];
    obstacles[0]=(runTick%2==0)?rnd.nextInt(RW):-1;
    if(jumpLeft>0)jumpLeft--;
    if(obstacles[RH-1]==runLane&&jumpLeft==0){
      runRunning=false;
      runInfo.setText("💥 撞上了！跑了 "+runScore+" 米。点开始重玩");
      toast("💥 跑酷结束，"+runScore+" 米");
      runScore=0;for(int i=0;i<RH;i++)obstacles[i]=-1;runLane=1;
      renderRun();return;
    }
    runInfo.setText("🏃 距离 "+runScore+" 米"+(jumpLeft>0?" · 跳跃中":""));
    renderRun();
    h.postDelayed(this::tickRun,420);
  }


  // ---------- 翻牌对战（双人） ----------
  String[] batFaces={"🍓","🍓","🐱","🐱","🌙","🌙","💗","💗","🍰","🍰","🎈","🎈"};
  Button[] batBtns=new Button[12];
  int batFirst=-1,batTurn=0,batScore0=0,batScore1=0,batMatched=0;
  boolean batBusy=false;
  TextView batInfo;
  LinearLayout battleCard(){
    LinearLayout c=card("🃏 【双人】翻牌对战");
    batInfo=tv("轮到 🧑 我 翻牌，配对成功得分并继续翻",13,MUT,false);c.addView(batInfo);
    GridLayout g=new GridLayout(a);g.setColumnCount(4);g.setRowCount(3);
    for(int i=0;i<12;i++){final int idx=i;Button b=new Button(a);
      b.setText("❓");b.setTextSize(26);b.setBackground(round(0xFFFFE3EC,16));
      b.setPadding(0,dp(10),0,dp(10));b.setMinWidth(0);
      GridLayout.LayoutParams p=new GridLayout.LayoutParams(new android.view.ViewGroup.LayoutParams(0,-2));
      p.columnSpec=GridLayout.spec(i%4,1f);p.setMargins(dp(3),dp(3),dp(3),dp(3));
      b.setLayoutParams(p);
      b.setOnClickListener(v->flipBattle(idx));
      batBtns[i]=b;g.addView(b);}
    LinearLayout.LayoutParams gp=new LinearLayout.LayoutParams(-1,-2);
    gp.setMargins(0,dp(8),0,dp(4));g.setLayoutParams(gp);c.addView(g);
    c.addView(btn("洗牌重开对战",v->resetBattle()));
    resetBattle();
    return c;
  }
  String batName(){return batTurn==0?"🧑 我":"👩 TA";}
  void resetBattle(){
    List<String> l=Arrays.asList(batFaces.clone());Collections.shuffle(l);
    batFaces=l.toArray(new String[0]);
    batFirst=-1;batTurn=0;batScore0=0;batScore1=0;batMatched=0;batBusy=false;
    for(Button b:batBtns){b.setText("❓");b.setEnabled(true);b.setBackground(round(0xFFFFE3EC,16));}
    batInfo.setText("轮到 🧑 我 翻牌 · 比分 0 : 0");
  }
  void flipBattle(int idx){
    if(batBusy||!batBtns[idx].isEnabled()||idx==batFirst)return;
    batBtns[idx].setText(batFaces[idx]);
    batBtns[idx].setBackground(round(Color.WHITE,16));
    if(batFirst<0){batFirst=idx;return;}
    final int f=batFirst;batFirst=-1;
    if(batFaces[f].equals(batFaces[idx])){
      batBtns[f].setEnabled(false);batBtns[idx].setEnabled(false);
      batBtns[f].setBackground(round(0xFFDFF5E3,16));batBtns[idx].setBackground(round(0xFFDFF5E3,16));
      if(batTurn==0)batScore0++;else batScore1++;
      batMatched++;
      if(batMatched==6){
        String win=batScore0>batScore1?"🎉 🧑 我赢了！":batScore1>batScore0?"🎉 👩 TA赢了！":"🤝 平局！";
        batInfo.setText(win+" 比分 "+batScore0+" : "+batScore1);
        toast(win);
      }else batInfo.setText(batName()+" 配对成功，继续翻 · 比分 "+batScore0+" : "+batScore1);
    }else{
      batBusy=true;
      batInfo.setText("没配上，换人… · 比分 "+batScore0+" : "+batScore1);
      h.postDelayed(()->{
        batBtns[f].setText("❓");batBtns[idx].setText("❓");
        batBtns[f].setBackground(round(0xFFFFE3EC,16));batBtns[idx].setBackground(round(0xFFFFE3EC,16));
        batTurn=1-batTurn;batBusy=false;
        batInfo.setText("轮到 "+batName()+" 翻牌 · 比分 "+batScore0+" : "+batScore1);
      },800);
    }
  }

}
