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
 static final int BG=0xff0c1020,CARD=0xff191f35,SOFT=0xff2a3352,INK=0xffecf3f5,
   DIM=0xffb1c2ca,MINT=0xff84e5db;
 FrameLayout root,panel;
 LinearLayout home;
 TextView status,amount,bubble,live;
 SeekBar slider;
 SharedPreferences prefs;
 ComponentName selected;
 int percent,bufferWidth;
 SurfaceView game;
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
  root=new FrameLayout(this);root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff242450,BG,0xff102733}));setContentView(root);immersive();
  args=new Shizuku.UserServiceArgs(new ComponentName(this,Bridge.class)).daemon(false).processNameSuffix("game").version(4);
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
 String key(){return selected==null?"default":"width:"+selected.getPackageName();}
 void setPercent(int n){
  percent=n;prefs.edit().putInt(key(),n).apply();
  if(preview!=null)preview.invalidate();
  run.setText(n==100?"Запустить   •   без растяга":"Запустить   •   "+n+"%");
  amount.setText(n+" %");if(slider.getProgress()!=n-100)slider.setProgress(n-100);
  if(bubble!=null)bubble.setText(n+"%");
  if(live!=null)live.setText(n+" %");
 }
 SeekBar bar(){
  SeekBar s=new SeekBar(this);s.setMax(150);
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
  root.removeAllViews();home=box(false);home.setPadding(dp(24),dp(10),dp(24),dp(10));root.addView(home);
  LinearLayout left=box(true),right=box(true);
  ScrollView a=new ScrollView(this),b=new ScrollView(this);a.addView(left);b.addView(right);
  part(home,a,-2,0);part(home,b,-2,22);
  LinearLayout brand=box(false);
  TextView logo=text("↔",25,BG);logo.setGravity(Gravity.CENTER);logo.setBackground(bg(MINT,12));
  brand.addView(logo,dp(39),dp(39));part(brand,text("StretchX",25,INK),-2,10);
  brand.addView(text("1.3",13,MINT));add(left,brand,44,0);
  atlas=false;
  add(left,text("Приложение",14,DIM),24,10);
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
  run=button("Запустить",true,this::connect);add(left,run,50,14);
  if(atlas)add(left,button("Minecraft напрямую",false,()->{
   Intent mc=getPackageManager().getLaunchIntentForPackage("com.mojang.minecraftpe");
   if(mc==null){error("Установленный Minecraft не найден");return;}
   selected=mc.getComponent();prefs.edit().putString("app",selected.flattenToString()).apply();showHome();connect();
  }),42,7);
  add(left,button("Открыть без растяга",false,()->{
   if(selected==null){choose();return;}
   try{startActivity(intent());}catch(Exception e){error(e.toString());}
  }),44,8);
  status=text("",13,DIM);status.setTextIsSelectable(true);add(left,status,-2,10);
  status.setText(Shizuku.pingBinder()?"Shizuku подключён":"Для растяга запусти Shizuku");
  right.setBackground(bg(CARD,22));right.setPadding(dp(18),dp(16),dp(18),dp(16));
  LinearLayout line=box(false);part(line,text("Ширина",18,INK),-2,0);
  amount=text("",22,MINT);line.addView(amount);add(right,line,36,0);
  preview=new View(this){
   final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
   protected void onDraw(Canvas c){
    float w=getWidth(),h=getHeight(),r=Math.min(h*.29f,w*.077f);
    pen.setStyle(Paint.Style.FILL);pen.setColor(0xff101629);c.drawRoundRect(0,0,w,h,dp(14),dp(14),pen);
    pen.setColor(0xff222e49);pen.setStrokeWidth(1);
    for(int x=0;x<w;x+=dp(14))c.drawLine(x,0,x,h,pen);
    for(int y=0;y<h;y+=dp(14))c.drawLine(0,y,w,y,pen);
    pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(dp(2));pen.setColor(0xffa4afff);
    c.drawCircle(w*.2f,h*.5f,r,pen);
    float rx=r*percent/100f;
    pen.setColor(MINT);c.drawOval(w*.71f-rx,h*.5f-r,w*.71f+rx,h*.5f+r,pen);
    pen.setColor(0x337ce5db);pen.setStyle(Paint.Style.FILL);c.drawOval(w*.71f-rx,h*.5f-r,w*.71f+rx,h*.5f+r,pen);
    pen.setColor(INK);pen.setTextSize(dp(19));c.drawText("→",w*.39f,h*.5f+dp(6),pen);
   }
  };
  preview.setContentDescription("Слева исходный круг, справа пример растяга");add(right,preview,64,5);
  slider=bar();add(right,slider,48,4);setPercent(prefs.getInt(key(),130));
  LinearLayout presets=box(false);
  for(int[] ratio:new int[][]{{16,10},{4,3},{5,4},{1,1}}){
   part(presets,button(ratio[0]+":"+ratio[1],false,()->setPercent(Math.min(250,Math.max(100,
    Math.round(100f*root.getWidth()*ratio[1]/root.getHeight()/ratio[0]))))),44,presets.getChildCount()==0?0:5);
  }
  add(right,presets,44,4);
  LinearLayout quick=box(false);
  for(int n:new int[]{100,130,150})part(quick,button(n+"%",false,()->setPercent(n)),40,n==100?0:6);
  add(right,quick,40,8);
  add(right,text("100% — исходная ширина. В игре «Назад» возвращает скрытую панель.",13,DIM),-2,12);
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
  recoveryCount=0;recoveryError=null;
  SurfaceView view=new SurfaceView(this);game=view;
  view.setSurfaceLifecycle(SurfaceView.SURFACE_LIFECYCLE_FOLLOWS_ATTACHMENT);
  view.getHolder().addCallback(new SurfaceHolder.Callback(){
   public void surfaceCreated(SurfaceHolder holder){
    try{
     if(game!=view)return;
     int w=view.getWidth(),h=view.getHeight();
     bufferWidth=Math.round(w*100f/percent);
     holder.setFixedSize(bufferWidth,h);
     Surface surface=holder.getSurface();
     if(display!=null){
      display.resize(bufferWidth,h,getResources().getDisplayMetrics().densityDpi);
      display.setSurface(surface);return;
     }
     display=getSystemService(DisplayManager.class).createVirtualDisplay("StretchX",bufferWidth,h,
       getResources().getDisplayMetrics().densityDpi,surface,
       DisplayManager.VIRTUAL_DISPLAY_FLAG_PUBLIC|DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY);
     if(display==null)throw new IllegalStateException("Дисплей недоступен");
     int id=display.getDisplay().getDisplayId();
     if(id<=0)throw new IllegalStateException("Нет отдельного дисплея");
     IBridge service=bridge;
     String component=selected.flattenToString();
     boolean launched=false;
     try{
      startActivity(Intent.makeMainActivity(selected).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|(atlas?0:Intent.FLAG_ACTIVITY_MULTIPLE_TASK)),ActivityOptions.makeBasic().setLaunchDisplayId(id).toBundle());
      launched=true;
     }catch(RuntimeException ignored){ /* secondary display may require shell */ }
     String target=launched?null:component;
     queue.execute(()->{
      try{
       String reason=service.launch(id,target);
       if(reason!=null)ui.post(()->{if(game==view)stopGame(reason);});
      }catch(Exception e){ui.post(()->{if(game==view)stopGame(e.toString());});}
     });
     view.setOnTouchListener((v,event)->{
      if(inputFailed)return true;
      MotionEvent copy=MotionEvent.obtain(event);
      Matrix m=new Matrix();m.setScale((float)bufferWidth/v.getWidth(),1f);copy.transform(m);
      queue.execute(()->{
       try{
        String issue=service.touch(copy);if(issue!=null)inputError(view,issue);
       }catch(Exception e){inputError(view,e.toString());}finally{copy.recycle();}
      });return true;
     });
    }catch(Exception e){ui.post(()->{if(game==view)stopGame(e.toString());});}
   }
   public void surfaceChanged(SurfaceHolder holder,int format,int w,int h){
    if(game==view&&display!=null)display.setSurface(holder.getSurface());
   }
   public void surfaceDestroyed(SurfaceHolder holder){
    if(game==view&&display!=null)display.setSurface(null);
   }
  });
  view.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
   if(game==view&&display!=null&&(r-l!=or-ol||b-t!=ob-ot)&&r>l&&b>t)resize(percent);
  });
  root.addView(view);overlay();
 }
 void inputError(SurfaceView view,String reason){
  ui.post(()->{if(game==view&&!inputFailed){inputFailed=true;error("Касания недоступны. "+reason);}});
 }
 void resize(int n){
  if(display==null||game==null)return;
  try{
   int w=Math.round(game.getWidth()*100f/n),h=game.getHeight();
   game.getHolder().setFixedSize(w,h);
   display.resize(w,h,getResources().getDisplayMetrics().densityDpi);
   bufferWidth=w;setPercent(n);
  }catch(Exception e){stopGame(e.toString());}
 }
 void overlay(){
  bubble=button(percent+"%",true,()->{});bubble.setAlpha(.88f);
  bubble.setContentDescription("Настроить растяг");root.addView(bubble,dp(66),dp(44));
  bubble.setX(dp(20));bubble.setY(dp(30));
  panel=new FrameLayout(this);panel.setBackground(bg(0xfa191f35,20));panel.setClickable(true);
  LinearLayout body=box(true);body.setPadding(dp(14),dp(10),dp(14),dp(12));panel.addView(body);
  LinearLayout head=box(false);part(head,text("Ширина",16,INK),-2,0);
  live=text(percent+" %",16,MINT);head.addView(live);
  head.addView(button("×",false,()->panel.setVisibility(View.GONE)),dp(42),dp(40));add(body,head,40,0);
  SeekBar s=bar();s.setProgress(percent-100);add(body,s,48,4);
  LinearLayout row=box(false);
  for(int n:new int[]{-5,0,5}){
   part(row,button(n==0?"100%":n>0?"+5":"−5",false,()->{
    int next=n==0?100:Math.max(100,Math.min(250,percent+n));s.setProgress(next-100);resize(next);
   }),42,n<0?0:6);
  }
  add(body,row,42,0);
  LinearLayout actions=box(false);
  part(actions,button("Скрыть всё",false,()->{
   panel.setVisibility(View.GONE);bubble.setVisibility(View.GONE);
   Toast.makeText(this,"Вернуть панель — жест «Назад»",Toast.LENGTH_SHORT).show();
  }),42,0);
  part(actions,button("Обновить",false,()->{
   if(display==null||game==null)return;
   Surface surface=game.getHolder().getSurface();
   if(surface.isValid()){
    display.setSurface(null);display.setSurface(surface);resize(percent);
   }
  }),42,6);add(body,actions,42,6);
  add(body,button("Завершить сеанс",false,()->stopGame(null)),40,6);
  panel.setVisibility(View.GONE);root.addView(panel,dp(270),-2);
  bubble.setOnClickListener(v->{
   if(panel.getVisibility()==View.VISIBLE){panel.setVisibility(View.GONE);return;}
   panel.setX(Math.max(0,Math.min(root.getWidth()-dp(270),v.getX()<root.getWidth()/2?v.getX()+dp(72):v.getX()-dp(276))));
   panel.setY(Math.max(0,Math.min(root.getHeight()-dp(264),v.getY())));panel.setVisibility(View.VISIBLE);
  });
  bubble.setOnTouchListener(new View.OnTouchListener(){
   float x,y,ox,oy;boolean moved;
   public boolean onTouch(View v,MotionEvent e){
    float dx=e.getRawX()-x,dy=e.getRawY()-y;
    switch(e.getActionMasked()){
     case MotionEvent.ACTION_DOWN:x=e.getRawX();y=e.getRawY();ox=v.getX();oy=v.getY();moved=false;break;
     case MotionEvent.ACTION_MOVE:
      if(Math.hypot(dx,dy)>dp(5))moved=true;
      if(moved){panel.setVisibility(View.GONE);v.setX(Math.max(0,Math.min(root.getWidth()-v.getWidth(),ox+dx)));
       v.setY(Math.max(0,Math.min(root.getHeight()-v.getHeight(),oy+dy)));}break;
     case MotionEvent.ACTION_UP:if(!moved)v.performClick();break;
    }return true;
   }
  });
 }
 void stopGame(String reason){
  game=null;panel=null;bubble=null;live=null;
  if(display!=null){display.release();display=null;}

  while(root.getChildCount()>1)root.removeViewAt(1);
  if(reason!=null)error(reason);
 }
 public void onBackPressed(){
  if(game==null)super.onBackPressed();
  else if(panel.getVisibility()==View.VISIBLE)panel.setVisibility(View.GONE);
  else {bubble.setVisibility(View.VISIBLE);bubble.performClick();}
 }
 protected void onStop(){
  binding=false;
  background=true;
  if(game!=null&&display!=null&&bridge!=null&&!isFinishing()&&!isChangingConfigurations()){
   SurfaceView active=game;
   ui.postDelayed(()->{
    if(!background||game!=active||display==null||bridge==null||recoveryCount>=1)return;
    int id=display.getDisplay().getDisplayId();
    String pkg=selected.getPackageName();boolean allowMinecraft=atlas;
    IBridge service=bridge;
    recoveryCount++;
    queue.execute(()->{
     try{
      String answer=service.recover(id,pkg);
      if(answer==null&&allowMinecraft)answer=service.recover(id,"com.mojang.minecraftpe");
      final String result=answer;
      ui.post(()->{
       if(game!=active||result==null)return;
       if(!"moved".equals(result))recoveryError=result;
      });
     }catch(Exception ignored){}
    });
   },350);
  }
  super.onStop();
 }
 protected void onStart(){
  super.onStart();background=false;immersive();
  if(game!=null&&recoveryError!=null){
   Toast.makeText(this,recoveryError,Toast.LENGTH_LONG).show();recoveryError=null;
  }
 }
 protected void onDestroy(){
  stopGame(null);
  ui.removeCallbacksAndMessages(null);Shizuku.removeRequestPermissionResultListener(permission);
  try{Shizuku.unbindUserService(args,connection,true);}catch(Exception ignored){}
  queue.shutdown();super.onDestroy();
 }
}
