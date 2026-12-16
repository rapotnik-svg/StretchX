package io.stretchx;
import android.app.Activity;
import android.content.*;
import android.graphics.*;
import android.hardware.display.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import rikka.shizuku.Shizuku;
import java.util.concurrent.*;
public class Main extends Activity {
 FrameLayout root;
 TextView status,label;
 SeekBar slider;
 int percent=130;
 VirtualDisplay display;
 Surface surface;
 TextureView game;
 IBridge bridge;
 boolean bound;
 final ExecutorService queue=Executors.newSingleThreadExecutor();
 Shizuku.UserServiceArgs args;
 final Shizuku.OnRequestPermissionResultListener permission=(code,result)->{
  if(result==0)connect(); else status.setText("Нет разрешения Shizuku");
 };
 final ServiceConnection connection=new ServiceConnection(){
  public void onServiceConnected(ComponentName n,IBinder b){
   bridge=IBridge.Stub.asInterface(b);
   if(!isFinishing()&&!isDestroyed()) startGame();
  }
  public void onServiceDisconnected(ComponentName n){
   bound=false;bridge=null;stopGame("Связь с Shizuku потеряна");
  }
 };
 int dp(int d){return Math.round(d*getResources().getDisplayMetrics().density);}
 Button button(String text,Runnable action){
  Button b=new Button(this);b.setText(text);b.setAllCaps(false);
  b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff6642ba));
  b.setOnClickListener(v->action.run());return b;
 }
 TextView line(LinearLayout box,String s,int size){
  TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(0xffe6dcff);box.addView(v);return v;
 }
 public void onCreate(Bundle state){
  super.onCreate(state);
  root=new FrameLayout(this);setContentView(root);root.setBackgroundColor(0xff141124);
  getWindow().getInsetsController().setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
  getWindow().getInsetsController().hide(WindowInsets.Type.systemBars());
  ScrollView scroll=new ScrollView(this);root.addView(scroll);
  LinearLayout box=new LinearLayout(this);scroll.addView(box);box.setOrientation(1);
  box.setPadding(dp(36),dp(14),dp(36),dp(10));
  line(box,"StretchX   /   Bedrock",26);
  label=line(box,"Ширина   130%",18);
  slider=new SeekBar(this);slider.setMax(100);slider.setProgress(30);
  slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar s,int p,boolean user){percent=100+p;label.setText("Ширина   "+percent+"%");}
   public void onStartTrackingTouch(SeekBar s){}
   public void onStopTrackingTouch(SeekBar s){}
  });
  box.addView(slider,-1,dp(44));
  LinearLayout row=new LinearLayout(this);box.addView(row);
  for(int[] pair:new int[][]{{4,3},{5,4},{1,1},{16,10}}){
   row.addView(button(pair[0]+":"+pair[1],()->{
    percent=Math.round(100f*root.getWidth()*pair[1]/root.getHeight()/pair[0]);
    slider.setMax(Math.max(100,percent-100));slider.setProgress(percent-100);
   }),new LinearLayout.LayoutParams(0,-2,1));
  }
  box.addView(button("Запустить Minecraft",this::connect));
  status=line(box,"Запусти Shizuku и закрой Minecraft перед тестом.",14);
  args=new Shizuku.UserServiceArgs(new ComponentName(this,Bridge.class)).daemon(false).processNameSuffix("game").version(1);
  Shizuku.addRequestPermissionResultListener(permission);
 }
 void connect(){
  try{
   if(!Shizuku.pingBinder()){status.setText("Сначала запусти Shizuku");return;}
   if(Shizuku.checkSelfPermission()!=0){Shizuku.requestPermission(1);return;}
   if(bridge!=null){startGame();return;}
   if(!bound){status.setText("Подключение…");Shizuku.bindUserService(args,connection);bound=true;}
  }catch(Exception e){status.setText(e.toString());}
 }
 void startGame(){
  if(game!=null)return;
  TextureView view=new TextureView(this);game=view;
  view.setSurfaceTextureListener(new TextureView.SurfaceTextureListener(){
   public void onSurfaceTextureAvailable(SurfaceTexture t,int w,int h){
    int width=Math.round(w*100f/percent);
    try{
     t.setDefaultBufferSize(width,h);surface=new Surface(t);
     display=getSystemService(DisplayManager.class).createVirtualDisplay("StretchX",width,h,getResources().getDisplayMetrics().densityDpi,surface,DisplayManager.VIRTUAL_DISPLAY_FLAG_PUBLIC|DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY);
     if(display==null)throw new IllegalStateException("Дисплей недоступен");
     int id=display.getDisplay().getDisplayId();
     IBridge service=bridge;
     queue.execute(()->{
      try{report(view,service.launch(id));}catch(Exception e){report(view,e.toString());}
     });
     view.setOnTouchListener((v,event)->{
      MotionEvent copy=MotionEvent.obtain(event);
      Matrix m=new Matrix();m.setScale((float)width/v.getWidth(),(float)h/v.getHeight());copy.transform(m);
      queue.execute(()->{
       try{report(view,service.touch(copy));}catch(Exception e){report(view,e.toString());}finally{copy.recycle();}
      });return true;
     });
    }catch(Exception e){view.post(()->report(view,e.toString()));}
   }
   public void onSurfaceTextureSizeChanged(SurfaceTexture t,int w,int h){}
   public void onSurfaceTextureUpdated(SurfaceTexture t){}
   public boolean onSurfaceTextureDestroyed(SurfaceTexture t){return true;}
  });
  root.addView(view);root.addView(button("×",()->stopGame("Сеанс завершён")),new FrameLayout.LayoutParams(dp(48),dp(48),Gravity.END|Gravity.TOP));
 }
 void report(TextureView v,String error){
  if(error!=null)runOnUiThread(()->{if(game==v)stopGame(error);});
 }
 void stopGame(String message){
  game=null;
  if(display!=null){display.release();display=null;}
  if(surface!=null){surface.release();surface=null;}
  while(root.getChildCount()>1)root.removeViewAt(1);
  status.setText(message);
 }
 protected void onStop(){stopGame("Сеанс остановлен");super.onStop();}
 protected void onDestroy(){
  Shizuku.removeRequestPermissionResultListener(permission);
  if(bound)try{Shizuku.unbindUserService(args,connection,true);}catch(Exception ignored){}
  queue.shutdown();super.onDestroy();
 }
}
