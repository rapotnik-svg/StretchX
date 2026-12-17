package io.feser.hold;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.ArrayList;

public class HoldActivity extends com.mojang.minecraftpe.MainActivity {
 private final Handler timer=new Handler(Looper.getMainLooper());
 private HoldModule module;
 private int held=-1;
 private boolean pressed,ignore;
 private final ArrayList<Integer> active=new ArrayList<>();
 private MotionEvent latest;
 private long since,beat;
 public void onCreate(Bundle b){
  super.onCreate(b);module=new HoldModule(this,this::clear);
 }
 private final int[] ids=new int[35];
 public void onResume(){super.onResume();if(module!=null)module.resume();}
 public boolean onTouchEvent(MotionEvent e){
  if(module==null||(!module.editing()&&!module.enabled())||!e.isFromSource(InputDevice.SOURCE_TOUCHSCREEN))return super.onTouchEvent(e);
  int a=e.getActionMasked(),i=e.getActionIndex(),id=e.getPointerId(i);
  if(module.editing()){
   if(a==0||a==2)module.move(e);
   return true;
  }
  if(a==0){clear();ignore=false;}
  if(ignore)return true;
  if(a==3){clear();return true;}
  if(latest!=null)latest.recycle();latest=MotionEvent.obtain(e);
  if(a==0||a==5){
   if(held<0&&module.near(e.getX(i),e.getY(i))){held=id;pulse.run();}
   else down(id);
  }else if(a==1||a==6){
   if(id==held)release();else up(id);
   if(a==1)clear();
  }else if(a==2){
   if(held>=0){int k=e.findPointerIndex(held);if(k<0||!module.near(e.getX(k),e.getY(k)))release();}
   send(2);
  }
  return true;
 }
 private final Runnable pulse=new Runnable(){
  public void run(){
   if(held<0||latest==null||!hasWindowFocus())return;
   long interval=Math.round(1000f/module.speed());
   if(!pressed){
    beat=SystemClock.uptimeMillis();if(active.size()>13){release();return;}pressed=true;down(-1);down(-2);down(-3);
    timer.postDelayed(this,Math.min(32,interval/2));
   }else{
    liftThree();pressed=false;
    timer.postDelayed(this,Math.max(3,beat+interval-SystemClock.uptimeMillis()));
   }
  }
 };
 private void liftThree(){up(-3);up(-2);up(-1);}
 private void down(int id){
  if(active.contains(id)||active.size()>=16)return;
  int used=0;
  for(int other:active)used|=1<<ids[other+3];
  ids[id+3]=Integer.numberOfTrailingZeros(~used);
  if(active.isEmpty())since=SystemClock.uptimeMillis();
  active.add(id);send(active.size()==1?0:5|((active.size()-1)<<8));
 }
 private void up(int id){
  int i=active.indexOf(id);if(i<0)return;
  send(active.size()==1?1:6|(i<<8));active.remove(i);
 }
 private void send(int action){
  int n=active.size();if(n==0||latest==null)return;
  MotionEvent.PointerCoords[] c=new MotionEvent.PointerCoords[n];
  MotionEvent.PointerProperties[] p=new MotionEvent.PointerProperties[n];
  for(int j=0;j<n;j++){
   int logical=active.get(j);int k=latest.findPointerIndex(logical<0?held:logical);if(k<0)return;
   c[j]=new MotionEvent.PointerCoords();p[j]=new MotionEvent.PointerProperties();
   latest.getPointerCoords(k,c[j]);latest.getPointerProperties(k,p[j]);
   p[j].id=ids[logical+3];
   if(logical<0){
    int point=-logical-1;
    c[j].x=module.x()+module.dx(point);c[j].y=module.y()+module.dy(point);
    c[j].pressure=1f;p[j].toolType=MotionEvent.TOOL_TYPE_FINGER;
   }
  }
  MotionEvent m=MotionEvent.obtain(since,SystemClock.uptimeMillis(),action,n,p,c,latest.getMetaState(),latest.getButtonState(),latest.getXPrecision(),latest.getYPrecision(),latest.getDeviceId(),latest.getEdgeFlags(),latest.getSource(),latest.getFlags());
  try{super.onTouchEvent(m);}finally{m.recycle();}
 }
 private void release(){timer.removeCallbacks(pulse);if(pressed)liftThree();pressed=false;held=-1;}
 private void clear(){
  timer.removeCallbacks(pulse);send(3);active.clear();held=-1;pressed=false;ignore=true;
  if(latest!=null){latest.recycle();latest=null;}
 }
 public void onWindowFocusChanged(boolean f){if(!f&&timer!=null)clear();super.onWindowFocusChanged(f);}
 public void onPause(){clear();super.onPause();}
}

