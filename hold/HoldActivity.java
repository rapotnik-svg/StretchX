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
 private SharedPreferences prefs;
 private TextView chip;
 private View ring;
 private int cps,held=-1;
 private boolean enabled,edit,pressed,ignore;
 private float cx,cy;
 private final ArrayList<Integer> active=new ArrayList<>();
 private MotionEvent latest;
 private long since,beat;
 private int dp(int n){return Math.round(getResources().getDisplayMetrics().density*n);}
 private GradientDrawable shape(int color,int border){
  GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(60));d.setStroke(dp(2),border);return d;
 }
 public void onCreate(Bundle b){
  super.onCreate(b);
  prefs=getSharedPreferences("HoldTouch",0);
  cps=prefs.getInt("cps",10);enabled=prefs.getBoolean("enable",false);
  cx=prefs.getFloat("cx",.84f);cy=prefs.getFloat("cy",.64f);
  chip=new TextView(this);chip.setGravity(Gravity.CENTER);chip.setTextSize(13);chip.setTextColor(Color.WHITE);
  ring=new View(this);
  FrameLayout.LayoutParams rp=new FrameLayout.LayoutParams(dp(54),dp(54),Gravity.TOP|Gravity.LEFT);
  addContentView(ring,rp);
  FrameLayout.LayoutParams cp=new FrameLayout.LayoutParams(dp(94),dp(40),Gravity.TOP|Gravity.LEFT);
  cp.leftMargin=dp(18);cp.topMargin=dp(16);addContentView(chip,cp);
  chip.setOnClickListener(v->{if(edit){edit=false;save();paint();}else settings();});
  ((View)ring.getParent()).addOnLayoutChangeListener((v,l,t,r,bottom,ol,ot,or,ob)->place());
  ring.post(this::place);paint();
 }
 private void save(){prefs.edit().putFloat("cx",cx).putFloat("cy",cy).putBoolean("enable",enabled).putInt("cps",cps).apply();}
 private void place(){
  View p=(View)ring.getParent();if(p==null)return;
  ring.setX(cx*p.getWidth()-dp(27));ring.setY(cy*p.getHeight()-dp(27));chip.bringToFront();
 }
 private void paint(){
  chip.setText(edit?"Готово":enabled?"HOLD  "+cps:"HOLD  OFF");
  chip.setBackground(shape(0xdd152124,enabled||edit?0xff86e8c6:0xff839097));
  ring.setVisibility(enabled||edit?View.VISIBLE:View.GONE);
  ring.setBackground(shape(edit?0x674ceccb:0x125ceccc,edit?0xff64ffda:0x8894efdf));
 }
 private void settings(){
  clear();
  LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding(dp(24),dp(6),dp(24),dp(6));
  Switch on=new Switch(this);on.setText("Тапать при удержании");on.setChecked(enabled);box.addView(on);
  TextView label=new TextView(this);box.addView(label);
  SeekBar speed=new SeekBar(this);speed.setMax(29);speed.setProgress(cps-1);label.setText(cps+" CPS");
  speed.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar s,int n,boolean u){label.setText((n+1)+" CPS");}
   public void onStartTrackingTouch(SeekBar s){}
   public void onStopTrackingTouch(SeekBar s){}
  });box.addView(speed);
  TextView hint=new TextView(this);hint.setText("Нажми «Метка», затем коснись центра кнопки удара и нажми «Готово».");box.addView(hint);
  new AlertDialog.Builder(this).setTitle("Hold • удар").setView(box)
    .setNegativeButton("Отмена",null)
    .setNeutralButton("Метка",(d,i)->{edit=true;enabled=true;cps=speed.getProgress()+1;paint();})
    .setPositiveButton("ОК",(d,i)->{enabled=on.isChecked();cps=speed.getProgress()+1;save();paint();}).show();
 }
 private boolean near(float x,float y){
  int[] xy=new int[2];ring.getLocationInWindow(xy);
  return Math.hypot(x-xy[0]-ring.getWidth()*.5f,y-xy[1]-ring.getHeight()*.5f)<=dp(27);
 }
 public boolean onTouchEvent(MotionEvent e){
  if(chip==null||(!edit&&!enabled)||!e.isFromSource(InputDevice.SOURCE_TOUCHSCREEN))return super.onTouchEvent(e);
  int a=e.getActionMasked(),i=e.getActionIndex(),id=e.getPointerId(i);
  if(edit){
   if(a==0||a==2){
    View p=(View)ring.getParent();int[] xy=new int[2];p.getLocationInWindow(xy);
    cx=Math.min(.99f,Math.max(.01f,(e.getX()-xy[0])/p.getWidth()));
    cy=Math.min(.99f,Math.max(.01f,(e.getY()-xy[1])/p.getHeight()));place();
   }
   return true;
  }
  if(a==0){clear();ignore=false;}
  if(ignore)return true;
  if(a==3){clear();return true;}
  if(latest!=null)latest.recycle();latest=MotionEvent.obtain(e);
  if(a==0||a==5){
   if(held<0&&near(e.getX(i),e.getY(i))){held=id;pulse.run();}
   else down(id);
  }else if(a==1||a==6){
   if(id==held)release();else up(id);
   if(a==1)clear();
  }else if(a==2){
   if(held>=0){int k=e.findPointerIndex(held);if(k<0||!near(e.getX(k),e.getY(k)))release();}
   send(2);
  }
  return true;
 }
 private final Runnable pulse=new Runnable(){
  public void run(){
   if(held<0||latest==null||!hasWindowFocus())return;
   long interval=Math.round(1000f/cps);
   if(!pressed){
    beat=SystemClock.uptimeMillis();pressed=true;down(held);
    timer.postDelayed(this,Math.min(32,interval/2));
   }else{
    up(held);pressed=false;
    timer.postDelayed(this,Math.max(3,beat+interval-SystemClock.uptimeMillis()));
   }
  }
 };
 private void down(int id){
  if(active.contains(id))return;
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
   int k=latest.findPointerIndex(active.get(j));if(k<0)return;
   c[j]=new MotionEvent.PointerCoords();p[j]=new MotionEvent.PointerProperties();
   latest.getPointerCoords(k,c[j]);latest.getPointerProperties(k,p[j]);
  }
  MotionEvent m=MotionEvent.obtain(since,SystemClock.uptimeMillis(),action,n,p,c,latest.getMetaState(),latest.getButtonState(),latest.getXPrecision(),latest.getYPrecision(),latest.getDeviceId(),latest.getEdgeFlags(),latest.getSource(),latest.getFlags());
  try{super.onTouchEvent(m);}finally{m.recycle();}
 }
 private void release(){timer.removeCallbacks(pulse);if(pressed)up(held);pressed=false;held=-1;}
 private void clear(){
  timer.removeCallbacks(pulse);send(3);active.clear();held=-1;pressed=false;ignore=true;
  if(latest!=null){latest.recycle();latest=null;}
 }
 public void onWindowFocusChanged(boolean f){if(!f&&timer!=null)clear();super.onWindowFocusChanged(f);}
 public void onPause(){clear();super.onPause();}
}
