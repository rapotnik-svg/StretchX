package io.stretchx;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.hardware.display.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import android.text.*;
import java.util.ArrayList;
import java.util.concurrent.*;
import rikka.shizuku.Shizuku;

public class Main extends Activity {
 static final int BG=0xff101114,CARD=0xff1d2025,SOFT=0xff30343b,INK=0xffecf3f5,
   DIM=0xffb1c2ca,MINT=0xffc2f875;
 FrameLayout root,panel;
 LinearLayout home;
 TextView status,amount,bubble,live;
 SeekBar slider;
 SharedPreferences prefs;
 ComponentName selected;
 TextView full; boolean menuMode,rebound;
 int percent; boolean external,attach; int lastWidth=115;
 StretchView game;
 boolean atlas; View preview; TextView run;
 VirtualDisplay display;
 boolean binding,inputFailed,background;
 int recoveryCount;
 String recoveryError;
 IBridge bridge;
 Shizuku.UserServiceArgs args;
 final ExecutorService queue=Executors.newSingleThreadExecutor();
 final Handler ui=new Handler(Looper.getMainLooper());
 int dp(int d){return Math.round(d*getResources().getDisplayMetrics().density);}
 GradientDrawable bg(int color,int radius){
  GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(radius));return g;
 }
 LinearLayout box(boolean vertical){
  LinearLayout b=new LinearLayout(this);b.setOrientation(vertical?1:0);b.setGravity(Gravity.CENTER_VERTICAL);return b;
 }
 TextView text(String s,int size,int color){
  TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);
  t.setTypeface(Typeface.create("sans-serif-medium",0));return t;
 }
 TextView button(String s,boolean accent,Runnable action){
  TextView b=text(s,15,accent?BG:INK);b.setGravity(Gravity.CENTER);
  b.setBackground(bg(accent?MINT:SOFT,15));b.setOnClickListener(v->action.run());return b;
 }
 void add(LinearLayout b,View v,int h,int gap){
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,h<0?h:dp(h));lp.topMargin=dp(gap);b.addView(v,lp);
 }
 void part(LinearLayout b,View v,int h,int gap){
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,h<0?h:dp(h),1);lp.leftMargin=dp(gap);b.addView(v,lp);
 }
 void immersive(){
  WindowInsetsController c=getWindow().getInsetsController();
  if(c!=null){c.setSystemBarsBehavior(2);c.hide(WindowInsets.Type.systemBars());}
 }
 public void onCreate(Bundle state){
  super.onCreate(state);prefs=getSharedPreferences("stretch",0);
  root=new FrameLayout(this);root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff17191c,BG,0xff121512}));setContentView(root);immersive();
  args=new Shizuku.UserServiceArgs(new ComponentName(this,Bridge.class)).daemon(false).processNameSuffix("game").version(9);
  getOnBackInvokedDispatcher().registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,()->{
   if(game==null)finish();else onBackPressed();
  });
  Shizuku.addRequestPermissionResultListener(permission);
  selected=ComponentName.unflattenFromString(prefs.getString("app",""));
  if(selected==null){
   Intent i=getPackageManager().getLaunchIntentForPackage("com.mojang.minecraftpe");
   if(i!=null)selected=i.getComponent();
  }
  showHome();
 }
 int maxPercent(){
  android.graphics.Rect r=getWindowManager().getCurrentWindowMetrics().getBounds();
  return Math.max(100,Math.min(250,(int)(100f*r.width()/r.height())));
 }
 String key(){return selected==null?"default":"uniform17:"+selected.getPackageName();}
 void setPercent(int n){
  n=Math.min(n,maxPercent());percent=n;prefs.edit().putInt(key(),n).apply();
  if(preview!=null)preview.invalidate();
  run.setText(atlas?"Запустить через Atlas   →":"Запустить   →");
  amount.setText(n+" %");if(slider.getProgress()!=n-100)slider.setProgress(n-100);
  if(bubble!=null)bubble.setText(n+"%");
  if(live!=null)live.setText(n+" %");
 }
 SeekBar bar(){
  SeekBar s=new SeekBar(this);s.setMax(maxPercent()-100);
  android.content.res.ColorStateList tint=android.content.res.ColorStateList.valueOf(MINT);
  s.setProgressTintList(tint);s.setThumbTintList(tint);s.setContentDescription("Ширина изображения");
  s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar b,int v,boolean user){
    if(user){if(b==slider)setPercent(100+v);else live.setText((100+v)+" %");}
   }
   public void onStartTrackingTouch(SeekBar b){}
   public void onStopTrackingTouch(SeekBar b){if(b!=slider)resize(100+b.getProgress());}
  });return s;
 }
 void showHome(){
  attach=false;root.removeAllViews();home=box(false);home.setPadding(dp(24),dp(10),dp(24),dp(10));root.addView(home);
  LinearLayout left=box(true),right=box(true);
  ScrollView a=new ScrollView(this),b=new ScrollView(this);a.addView(left);b.addView(right);
  part(home,a,-2,0);part(home,b,-2,22);
  LinearLayout brand=box(false);
  TextView logo=text("SX",17,BG);logo.setGravity(Gravity.CENTER);logo.setBackground(bg(MINT,12));
  brand.addView(logo,dp(39),dp(39));part(brand,text("Stretch by feser",20,INK),-2,10);
  brand.addView(text("1.8",13,MINT));add(left,brand,44,0);
  atlas=false;
  add(left,text("Выбор игры",14,DIM),24,12);
  LinearLayout pick=box(false);pick.setBackground(bg(CARD,16));pick.setPadding(dp(12),0,dp(14),0);
  try{
   if(selected!=null){
    ActivityInfo info=getPackageManager().getActivityInfo(selected,0);
    atlas=(info.loadLabel(getPackageManager())+" "+info.packageName).toLowerCase(java.util.Locale.ROOT).contains("atlas");
    ImageView icon=new ImageView(this);icon.setImageDrawable(info.loadIcon(getPackageManager()));
    pick.addView(icon,dp(36),dp(36));
    TextView title=text(info.loadLabel(getPackageManager()).toString(),16,INK);
    title.setSingleLine();title.setEllipsize(TextUtils.TruncateAt.END);part(pick,title,-2,10);
   }
  }catch(Exception e){selected=null;}
  if(selected==null)part(pick,text("Выбрать приложение",16,INK),-2,0);
  pick.addView(text("  ›",25,MINT));pick.setOnClickListener(v->choose());add(left,pick,62,4);
  run=button("Запустить",true,()->{attach=false;external=false;connect();});add(left,run,50,14);
  if(atlas)add(left,button("Подключить открытую игру",false,()->{attach=true;external=false;connect();}),46,7);
  if(atlas)add(left,button("Запуск с переносом окна",false,()->{attach=false;external=true;connect();}),44,7);
  if(atlas)add(left,button("Minecraft напрямую",false,()->{
   Intent mc=getPackageManager().getLaunchIntentForPackage("com.mojang.minecraftpe");
   if(mc==null){error("Установленный Minecraft не найден");return;}
   selected=mc.getComponent();prefs.edit().putString("app",selected.flattenToString()).apply();showHome();attach=false;external=false;connect();
  }),42,7);
  add(left,button("Открыть без растяга",false,()->{
   if(selected==null){choose();return;}
   try{startActivity(intent());}catch(Exception e){error(e.toString());}
  }),44,8);
  status=text("",13,DIM);status.setTextIsSelectable(true);add(left,status,-2,10);
  status.setText(Shizuku.pingBinder()?"Shizuku подключён":"Для растяга запусти Shizuku");
  right.setBackground(bg(CARD,22));right.setPadding(dp(18),dp(16),dp(18),dp(16));
  LinearLayout line=box(false);part(line,text("Ширина кадра",17,INK),-2,0);
  amount=text("",26,MINT);line.addView(amount);add(right,line,36,0);
  preview=new View(this){
   final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
   protected void onDraw(Canvas c){
    float w=getWidth(),h=getHeight();
    pen.setColor(0xff111416);c.drawRoundRect(0,0,w,h,dp(14),dp(14),pen);
    pen.setColor(0xff22282a);pen.setStrokeWidth(1);
    for(int x=0;x<w;x+=dp(15))c.drawLine(x,0,x,h,pen);
    for(int y=0;y<h;y+=dp(15))c.drawLine(0,y,w,y,pen);
    float unit=Math.min(h/22,w/72);
    for(int i=0;i<2;i++){
     c.save();c.translate(w*(i==0?.23f:.73f),h*.43f);
     c.scale(unit*(i==0?1f:percent/100f),unit);
     pen.setColor(i==0?DIM:MINT);
     c.drawRect(-2,-8,2,-4,pen);c.drawRect(-2.5f,-3.6f,2.5f,3,pen);
     for(int side:new int[]{-1,1}){
      c.save();c.scale(side,1);c.drawRect(3,-3.6f,4.6f,2,pen);c.drawRect(.3f,3.4f,2.4f,8,pen);c.restore();
     }
     c.restore();
    }
    pen.setTextAlign(Paint.Align.CENTER);pen.setTextSize(dp(11));pen.setColor(DIM);
    c.drawText("100%",w*.23f,h-dp(5),pen);pen.setColor(MINT);c.drawText(percent+"%",w*.73f,h-dp(5),pen);
    pen.setTextSize(dp(19));c.drawText("→",w*.46f,h*.48f,pen);
   }
  };
  preview.setContentDescription("Сравнение ширины силуэта");add(right,preview,104,8);
  slider=bar();add(right,slider,48,4);setPercent(prefs.getInt(key(),115));
  LinearLayout quick=box(false);
  for(int n:new int[]{100,115,125,140})if(n<=maxPercent())part(quick,button(n+"%",false,()->setPercent(n)),40,n==100?0:6);
  add(right,quick,40,8);
  add(right,text("Равномерно по всей ширине. Боковые края обрезаются. «Меню» показывает весь кадр, «Игра» возвращает растяг.",13,DIM),-2,10);
  LinearLayout ratios=box(false);
  for(int[] pair:new int[][]{{16,10},{4,3},{5,4},{1,1}}){
   part(ratios,button(pair[0]+":"+pair[1],false,()->{
    int value=Math.round(100f*root.getWidth()*pair[1]/root.getHeight()/pair[0]);
    if(value<100||value>maxPercent()){Toast.makeText(this,"Формат недоступен при этой ширине",Toast.LENGTH_SHORT).show();return;}
    setPercent(value);
   }),40,ratios.getChildCount()==0?0:6);
  }
  add(right,ratios,40,6);

 }
 void choose(){
  ArrayList<ResolveInfo> apps=new ArrayList<>(getPackageManager().queryIntentActivities(
   new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0));
  apps.removeIf(r->r.activityInfo.packageName.equals(getPackageName()));
  apps.sort(new ResolveInfo.DisplayNameComparator(getPackageManager()));
  Dialog dialog=new Dialog(this);
  LinearLayout body=box(true);body.setBackgroundColor(BG);body.setPadding(dp(16),dp(8),dp(16),dp(8));
  LinearLayout top=box(false);EditText search=new EditText(this);search.setHint("Поиск приложений");search.setSingleLine();
  search.setTextColor(INK);search.setHintTextColor(DIM);part(top,search,50,0);
  top.addView(button("Закрыть",false,dialog::dismiss),dp(96),dp(42));add(body,top,54,0);
  ListView list=new ListView(this);body.addView(list,new LinearLayout.LayoutParams(-1,0,1));
  ArrayList<ResolveInfo> shown=new ArrayList<>(apps);
  BaseAdapter adapter=new BaseAdapter(){
   public int getCount(){return shown.size();}
   public ResolveInfo getItem(int i){return shown.get(i);}
   public long getItemId(int i){return i;}
   public View getView(int i,View old,ViewGroup parent){
    ResolveInfo r=getItem(i);LinearLayout row=box(false);row.setPadding(dp(8),dp(9),dp(8),dp(9));
    ImageView icon=new ImageView(Main.this);icon.setImageDrawable(r.loadIcon(getPackageManager()));row.addView(icon,dp(36),dp(36));
    LinearLayout names=box(true);names.addView(text(r.loadLabel(getPackageManager()).toString(),16,INK));
    names.addView(text(r.activityInfo.packageName,12,DIM));part(row,names,-2,12);return row;
   }
  };
  list.setAdapter(adapter);
  list.setOnItemClickListener((p,v,i,id)->{
   ActivityInfo info=shown.get(i).activityInfo;
   selected=new ComponentName(info.packageName,info.name);
   prefs.edit().putString("app",selected.flattenToString()).apply();dialog.dismiss();showHome();
  });
  search.addTextChangedListener(new TextWatcher(){
   public void beforeTextChanged(CharSequence s,int a,int b,int c){}
   public void onTextChanged(CharSequence s,int a,int b,int c){}
   public void afterTextChanged(Editable s){
    shown.clear();String q=s.toString().trim().toLowerCase();
    for(ResolveInfo r:apps)if((r.loadLabel(getPackageManager())+" "+r.activityInfo.packageName).toLowerCase().contains(q))shown.add(r);
    adapter.notifyDataSetChanged();
   }
  });
  dialog.setContentView(body);dialog.show();dialog.getWindow().setLayout(Math.min(dp(540),root.getWidth()),-1);
 }
 Intent intent(){return Intent.makeMainActivity(selected).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);}
 void error(String msg){status.setTextColor(0xffffb9a7);status.setText(msg);Toast.makeText(this,msg,Toast.LENGTH_LONG).show();}
 final Shizuku.OnRequestPermissionResultListener permission=(code,result)->{
  if(result==0)connect();else error("Разреши доступ в Shizuku → Приложения");
 };
 final ServiceConnection connection=new ServiceConnection(){
  public void onServiceConnected(ComponentName n,IBinder b){
   bridge=IBridge.Stub.asInterface(b);
   if(binding&&!isFinishing()&&!isDestroyed()){binding=false;startGame();}
  }
  public void onServiceDisconnected(ComponentName n){
   binding=false;bridge=null;if(!isDestroyed())stopGame("Связь с Shizuku потеряна");
  }
 };
 void connect(){
  if(selected==null){choose();return;}
  if(binding||game!=null)return;
  try{
   if(!Shizuku.pingBinder()){error("Запусти Shizuku и вернись сюда");return;}
   if(Shizuku.checkSelfPermission()!=0){Shizuku.requestPermission(1);return;}
   if(bridge!=null){startGame();return;}
   binding=true;status.setText("Подключаем Shizuku…");Shizuku.bindUserService(args,connection);
   ui.postDelayed(()->{if(binding){binding=false;error("Shizuku не ответил. Перезапусти службу и повтори запуск.");}},10000);
  }catch(Exception e){binding=false;error(e.toString());}
 }
 void startGame(){
  if(game!=null)return;
  immersive();status.setText("");inputFailed=false;
  recoveryCount=0;recoveryError=null;menuMode=false;rebound=false;handoffStatus="";
  game=new StretchView(this,percent,new StretchView.Listener(){
   public void failed(String reason){if(game!=null)stopGame(reason);}
   public void ready(Surface surface,int w,int h){
    StretchView view=game;
    try{
     if(view==null||view.surface!=surface)return;
     view.diagnose=atlas;view.change(menuMode?100:percent);
     view.size(w,h);
     if(display!=null){
      display.resize(w,h,getResources().getDisplayMetrics().densityDpi);
      display.setSurface(surface);return;
     }
     display=getSystemService(DisplayManager.class).createVirtualDisplay("StretchX",w,h,
       getResources().getDisplayMetrics().densityDpi,surface,
       DisplayManager.VIRTUAL_DISPLAY_FLAG_PUBLIC|DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY);
     if(display==null)throw new IllegalStateException("Дисплей недоступен");
     int id=display.getDisplay().getDisplayId();
     if(id<=0)throw new IllegalStateException("Нет отдельного дисплея");
     IBridge service=bridge;
     String component=selected.flattenToString();
     boolean launched=false;
     try{
      if(attach){launched=true;}else if(external){
       Toast.makeText(Main.this,"Запусти Minecraft через Atlas в течение минуты",Toast.LENGTH_LONG).show();
       startActivity(intent());
      }else if(!atlas)startActivity(Intent.makeMainActivity(selected).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|(atlas?0:Intent.FLAG_ACTIVITY_MULTIPLE_TASK)),ActivityOptions.makeBasic().setLaunchDisplayId(id).toBundle());
      launched=attach||external||!atlas;
     }catch(RuntimeException ignored){if(external)throw ignored;}
     String target=launched?null:component;
     boolean existing=attach;String packageName=selected.getPackageName();
     queue.execute(()->{
      try{
       String launchError=service.launch(id,target);
       String reason=launchError==null&&existing?service.attachExisting(id,packageName):launchError;
       if(reason!=null)ui.post(()->{if(game==view)stopGame(reason);});
      }catch(Exception e){ui.post(()->{if(game==view)stopGame(e.toString());});}
     });
     if(atlas)checkAtlas(view);
     view.setOnTouchListener((v,event)->{
      if(inputFailed)return true;
      MotionEvent copy=view.map(event);
      queue.execute(()->{
       try{
        String issue=service.touch(copy);if(issue!=null)inputError(view,issue);
       }catch(Exception e){inputError(view,e.toString());}finally{copy.recycle();}
      });return true;
     });
    }catch(Exception e){ui.post(()->{if(game==view)stopGame(e.toString());});}
   }
  });
  root.addView(game);overlay();
 }
 int watchId; String handoffStatus;
 void checkAtlas(StretchView view){
  int ticket=++watchId;
  ui.postDelayed(()->{if(ticket==watchId&&game==view&&!background)view.requestRender();},8800);
  ui.postDelayed(()->{
   if(ticket!=watchId||isFinishing()||isDestroyed())return;
   if(game!=view||background||view.closed||!atlas)return;
   long now=android.os.SystemClock.elapsedRealtime();
   if(view.lastLight!=0&&now-view.lastLight<8000){checkAtlas(view);return;}
   if(!rebound&&display!=null&&view.surface!=null&&view.surface.isValid()){
    rebound=true;
    try{
     display.setSurface(null);
     display.setSurface(view.surface);
     view.requestRender();
     IBridge service=bridge;
     int id=display.getDisplay().getDisplayId();
     String pkg=selected.getPackageName();
     queue.execute(()->{
      try{
       String info=service.attachExisting(id,pkg);
       ui.post(()->{if(view==game)handoffStatus=info==null?"Проверено подключение окна.":info;});
      }catch(Exception e){ui.post(()->{if(view==game)handoffStatus=e.toString();});}
     });
     checkAtlas(view);return;
    }catch(RuntimeException ignored){}
   }
   String reason=view.lastFrame==0?"Нет кадров от Android":now-view.lastFrame>8000?
      "Кадры перестали поступать":"Кадры поступают, но центр экрана тёмный";
   String mode=attach?"подключение":external?"перенос":"прямой запуск";
   new AlertDialog.Builder(this).setTitle("Atlas • "+mode)
    .setMessage(reason+". "+handoffStatus+" Если игра загружается, можно подождать.")
    .setPositiveButton("Подождать",(dialog,which)->checkAtlas(view))
    .setNeutralButton("Atlas без растяга",(dialog,which)->{
     if(game!=view)return;
     stopGame(null);
     try{startActivity(intent());}catch(Exception e){error(e.toString());}
    })
    .setNegativeButton("Выйти",(dialog,which)->{if(game==view)stopGame(reason);}).show();
  },10000);
 }
 void inputError(StretchView view,String reason){
  ui.post(()->{if(game==view&&!inputFailed){inputFailed=true;error("Касания недоступны. "+reason);}});
 }
 void showMenu(boolean enabled){
  if(game==null)return;
  menuMode=enabled;
  game.change(enabled?100:percent);
  full.setText(enabled?"Игра":"Меню");
  bubble.setText(enabled?"100%":percent+"%");
  if(panel!=null)panel.setVisibility(View.GONE);
 }
 void positionMenu(){
  if(full==null||bubble==null)return;
  float x=bubble.getX()+dp(70);
  if(x+dp(74)>root.getWidth())x=bubble.getX()-dp(78);
  full.setX(Math.max(0,x));full.setY(bubble.getY());
 }
 void backInGame(){
  if(game==null||display==null||bridge==null)return;
  panel.setVisibility(View.GONE);
  int id=display.getDisplay().getDisplayId();IBridge service=bridge;
  StretchView active=game;
  queue.execute(()->{
   try{
    String issue=service.back(id);
    if(issue!=null)ui.post(()->{if(game==active)error(issue);});
   }catch(Exception e){ui.post(()->{if(game==active)error(e.toString());});}
  });
 }
 void resize(int n){
  if(display==null||game==null)return;
  if(menuMode)showMenu(false);
  if(n==percent||game.getWidth()==0)return;
  n=Math.min(maxPercent(),n);
  if(percent>100)lastWidth=percent;
  game.change(n);setPercent(n);
 }
 void overlay(){
  bubble=button(percent+"%",true,()->{});bubble.setAlpha(.88f);
  bubble.setContentDescription("Настроить растяг");root.addView(bubble,dp(66),dp(44));
  bubble.setX(dp(20));bubble.setY(dp(30));
  full=button("Меню",false,()->showMenu(!menuMode));
  full.setAlpha(.92f);root.addView(full,dp(74),dp(44));positionMenu();
  panel=new FrameLayout(this);panel.setBackground(bg(0xfa1d2025,20));panel.setClickable(true);
  LinearLayout body=box(true);body.setPadding(dp(14),dp(10),dp(14),dp(12));panel.addView(body);
  LinearLayout head=box(false);part(head,text("Ширина",16,INK),-2,0);
  live=text(percent+" %",16,MINT);head.addView(live);
  head.addView(button("×",false,()->panel.setVisibility(View.GONE)),dp(42),dp(40));add(body,head,40,0);
  SeekBar s=bar();s.setProgress(percent-100);add(body,s,48,4);
  LinearLayout row=box(false);
  for(int n:new int[]{-5,0,5}){
   part(row,button(n==0?"100%":n>0?"+5":"−5",false,()->{
    int next=n==0?100:Math.max(100,Math.min(maxPercent(),percent+n));s.setProgress(next-100);resize(next);
   }),42,n<0?0:6);
  }
  add(body,row,42,0);
  LinearLayout actions=box(false);
  part(actions,button("Скрыть всё",false,()->{
   panel.setVisibility(View.GONE);bubble.setVisibility(View.GONE);full.setVisibility(View.GONE);
   Toast.makeText(this,"Вернуть панель — жест «Назад»",Toast.LENGTH_SHORT).show();
  }),42,0);
  part(actions,button("← Назад",false,this::backInGame),42,6);add(body,actions,42,6);
  add(body,button("Завершить сеанс",false,()->stopGame(null)),40,6);
  panel.setVisibility(View.GONE);root.addView(panel,dp(270),-2);
  bubble.setOnClickListener(v->{
   if(panel.getVisibility()==View.VISIBLE){panel.setVisibility(View.GONE);return;}
   panel.bringToFront();
   panel.setX(Math.max(0,Math.min(root.getWidth()-dp(270),v.getX()<root.getWidth()/2?v.getX()+dp(72):v.getX()-dp(276))));
   panel.setY(Math.max(0,Math.min(root.getHeight()-dp(264),v.getY())));panel.setVisibility(View.VISIBLE);
  });
  bubble.setOnTouchListener(new View.OnTouchListener(){
   float x,y,ox,oy;boolean moved;long lastTap;
   final Runnable open=()->{if(bubble!=null)bubble.performClick();};
   public boolean onTouch(View v,MotionEvent e){
    float dx=e.getRawX()-x,dy=e.getRawY()-y;
    switch(e.getActionMasked()){
     case MotionEvent.ACTION_DOWN:x=e.getRawX();y=e.getRawY();ox=v.getX();oy=v.getY();moved=false;break;
     case MotionEvent.ACTION_MOVE:
      if(Math.hypot(dx,dy)>dp(5))moved=true;
      if(moved){panel.setVisibility(View.GONE);v.setX(Math.max(0,Math.min(root.getWidth()-v.getWidth(),ox+dx)));
       v.setY(Math.max(0,Math.min(root.getHeight()-v.getHeight(),oy+dy)));positionMenu();}break;
     case MotionEvent.ACTION_UP:
      if(!moved){
       long now=e.getEventTime();
       if(lastTap!=0&&now-lastTap<280){
        ui.removeCallbacks(open);lastTap=0;panel.setVisibility(View.GONE);
        showMenu(!menuMode);
       }else{lastTap=now;ui.postDelayed(open,280);}
      }break;
    }return true;
   }
  });
 }
 void stopGame(String reason){
  StretchView previous=game;game=null;panel=null;full=null;bubble=null;live=null;
  if(display!=null){display.release();display=null;}

  if(previous!=null)previous.finishSession();
  while(root.getChildCount()>1)root.removeViewAt(1);
  if(reason!=null)error(reason);
 }
 public void onBackPressed(){
  if(game==null)super.onBackPressed();
  else if(panel.getVisibility()==View.VISIBLE)panel.setVisibility(View.GONE);
  else if(bubble.getVisibility()!=View.VISIBLE){
   bubble.setVisibility(View.VISIBLE);full.setVisibility(View.VISIBLE);showMenu(true);
  }else showMenu(!menuMode);
 }
 protected void onStop(){
  binding=false;
  background=true;
  if(game!=null&&display!=null&&bridge!=null&&!isFinishing()&&!isChangingConfigurations()){
   StretchView active=game;
   ui.postDelayed(()->recover(active,external?75:atlas?6:1),450);
  }
  super.onStop();
 }
 void recover(StretchView active,int attempts){
  if(!background||game!=active||display==null||bridge==null||recoveryCount>=1)return;
  int id=display.getDisplay().getDisplayId();
  String pkg=selected.getPackageName(),entry=selected.flattenToString();
  boolean launcher=atlas, follow=external;
  IBridge service=bridge;
  queue.execute(()->{
   try{
    String answer=launcher?service.recover(id,"com.mojang.minecraftpe"):null;
    if(answer==null)answer=service.recover(id,follow?entry:pkg);
    final String result=answer;
    ui.post(()->{
     if(game!=active)return;
     if(result==null&&attempts>1){
      ui.postDelayed(()->recover(active,attempts-1),follow?800:450);return;
     }
     if("moved".equals(result)){
      recoveryCount++;
      if(background)try{
       for(ActivityManager.AppTask task:getSystemService(ActivityManager.class).getAppTasks()){
        if(task.getTaskInfo().taskId==getTaskId()){task.moveToFront();break;}
       }
      }catch(RuntimeException ignored){}
      return;
     }
     if(result!=null)recoveryError=result;
     else if(follow)recoveryError="Minecraft не открылся отдельным окном. Попробуй прямой запуск.";
    });
   }catch(Exception e){ui.post(()->{if(active==game)recoveryError=e.toString();});}
  });
 }
 protected void onStart(){
  super.onStart();
  try{Gate.valid(this);}catch(Exception failed){
   startActivity(new Intent(this,Gate.class));finish();return;
  }
  background=false;immersive();
  if(game!=null&&atlas)checkAtlas(game);
  if(game!=null&&external&&recoveryCount==0){
   StretchView pending=game;
   ui.postDelayed(()->{if(game==pending&&recoveryCount==0&&!background)
     stopGame("Atlas не передал окно игры. Попробуй «Запустить через Atlas» или Minecraft напрямую.");},1200);
  }
  if(game!=null&&recoveryError!=null){
   String failure=recoveryError;recoveryError=null;stopGame(failure);
  }
 }
 protected void onDestroy(){
  stopGame(null);
  ui.removeCallbacksAndMessages(null);Shizuku.removeRequestPermissionResultListener(permission);
  try{Shizuku.unbindUserService(args,connection,true);}catch(Exception ignored){}
  queue.shutdown();super.onDestroy();
 }
}
