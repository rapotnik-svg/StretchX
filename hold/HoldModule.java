package io.feser.hold;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;

final class HoldModule {
 private final Activity host;
 private final SharedPreferences prefs;
 private final Runnable cancelTouches;
 private final TextView chip;
 private final View ring;
 private final LinearLayout toolbar;
 private final TextView sizeLabel;
 private final SeekBar size;
 private AlertDialog dialog;
 private boolean enabled,hidden,edit;
 private float cx,cy;
 private int diameter,cps;
 private long lastPress;
 private static final int MINT=0xff87eed0, LIGHT=0xffeef6f7;
 private int dp(int d){return Math.round(host.getResources().getDisplayMetrics().density*d);}
 private GradientDrawable shape(int color,int border,int radius){
  GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));d.setStroke(dp(1),border);return d;
 }
 private TextView text(String title,int sp,int color){
  TextView t=new TextView(host);t.setText(title);t.setTextSize(sp);t.setTextColor(color);t.setGravity(Gravity.CENTER_VERTICAL);return t;
 }
 private TextView button(String title,boolean accent,Runnable click){
  TextView t=text(title,14,accent?0xff12231e:LIGHT);t.setGravity(Gravity.CENTER);
  t.setBackground(shape(accent?MINT:0xff2e3a42,0x337de9cc,13));t.setOnClickListener(v->click.run());return t;
 }
 private FrameLayout.LayoutParams at(int width,int height,int x,int y){
  FrameLayout.LayoutParams params=new FrameLayout.LayoutParams(dp(width),dp(height),Gravity.TOP|Gravity.LEFT);
  params.leftMargin=dp(x);params.topMargin=dp(y);return params;
 }
 private void load(){
  cps=prefs.getInt("cps",10);enabled=prefs.getBoolean("enable",false);
  hidden=prefs.getBoolean("hidden",true);diameter=prefs.getInt("diameter",88);
  cx=prefs.getFloat("cx",.84f);cy=prefs.getFloat("cy",.64f);
 }
 private void save(){
  prefs.edit().putFloat("cx",cx).putFloat("cy",cy).putBoolean("enable",enabled)
    .putInt("diameter",diameter).putInt("cps",cps).putBoolean("hidden",hidden).apply();
 }
 HoldModule(Activity a,Runnable cancel){
  host=a;cancelTouches=cancel;prefs=a.getSharedPreferences("HoldTouch",0);load();
  ring=new View(a){
   final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
   protected void onDraw(Canvas canvas){
    float r=getWidth()/2f;
    p.setStyle(Paint.Style.FILL);p.setColor(0x3374f9d1);canvas.drawCircle(r,r,r-dp(1),p);
    p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(2));p.setColor(MINT);canvas.drawCircle(r,r,r-dp(2),p);
    canvas.drawLine(r-dp(6),r,r+dp(6),r,p);canvas.drawLine(r,r-dp(6),r,r+dp(6),p);
   }
  };
  a.addContentView(ring,at(diameter,diameter,0,0));
  chip=button("",false,this::settings);a.addContentView(chip,at(106,42,18,16));
  toolbar=new LinearLayout(a);toolbar.setGravity(Gravity.CENTER_VERTICAL);toolbar.setPadding(dp(8),dp(5),dp(8),dp(5));
  toolbar.setBackground(shape(0xf517242c,0x4487eed0,16));
  sizeLabel=text("",14,LIGHT);toolbar.addView(sizeLabel,dp(58),dp(44));
  size=new SeekBar(a);size.setMax(148);size.setProgress(diameter-32);
  size.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar s,int v,boolean user){if(user){diameter=v+32;place();}}
   public void onStartTrackingTouch(SeekBar s){}
   public void onStopTrackingTouch(SeekBar s){}
  });
  toolbar.addView(size,new LinearLayout.LayoutParams(0,dp(44),1));
  toolbar.addView(button("Отмена",false,()->finishEdit(false)),dp(72),dp(42));
  toolbar.addView(button("Готово",true,()->finishEdit(true)),dp(76),dp(42));
  a.addContentView(toolbar,at(380,56,12,12));
  ((View)ring.getParent()).addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->place());
  paint();ring.post(this::place);
 }
 private void finishEdit(boolean apply){
  edit=false;if(apply)save();else load();paint();
 }
 private void paint(){
  boolean first=!prefs.contains("hidden");
  chip.setText(enabled?"HOLD  "+cps:"HOLD  OFF");
  chip.setVisibility(!edit&&(!hidden||first)?View.VISIBLE:View.GONE);
  ring.setVisibility(edit||enabled&&!hidden?View.VISIBLE:View.INVISIBLE);
  toolbar.setVisibility(edit?View.VISIBLE:View.GONE);
  size.setProgress(diameter-32);place();
 }
 private void place(){
  View p=(View)ring.getParent();if(p==null)return;
  ViewGroup.LayoutParams lp=ring.getLayoutParams();
  if(lp.width!=dp(diameter)){lp.width=lp.height=dp(diameter);ring.setLayoutParams(lp);}
  ring.setX(cx*p.getWidth()-dp(diameter)*.5f);ring.setY(cy*p.getHeight()-dp(diameter)*.5f);
  sizeLabel.setText(diameter+" dp");
  if(edit){
   int width=Math.min(dp(380),Math.max(dp(268),p.getWidth()-dp(24)));
   ViewGroup.LayoutParams t=toolbar.getLayoutParams();if(t.width!=width){t.width=width;toolbar.setLayoutParams(t);}
   toolbar.setX((p.getWidth()-width)*.5f);
   toolbar.setY(cy<.38f?Math.max(dp(8),p.getHeight()-dp(68)):dp(12));
   toolbar.bringToFront();
  }
 }
 boolean key(KeyEvent event){
  if(event.getKeyCode()!=KeyEvent.KEYCODE_VOLUME_DOWN||event.getAction()!=KeyEvent.ACTION_DOWN||event.getRepeatCount()!=0)return false;
  long now=event.getEventTime();
  if(lastPress!=0&&now-lastPress<500){
   lastPress=0;
   if(edit)finishEdit(false);else settings();
   return true;
  }
  lastPress=now;return false;
 }
 private void settings(){
  if(host.isFinishing()||host.isDestroyed()||(dialog!=null&&dialog.isShowing()))return;
  cancelTouches.run();
  LinearLayout box=new LinearLayout(host);box.setOrientation(1);box.setPadding(dp(18),dp(12),dp(18),dp(12));box.setBackgroundColor(0xff152128);
  box.addView(text("Hold  /  Удар",21,LIGHT),-1,dp(36));
  Switch on=new Switch(host);on.setText("Тапать при удержании");on.setChecked(enabled);on.setTextColor(LIGHT);box.addView(on,-1,dp(44));
  TextView label=text("Скорость   "+cps+" CPS",15,MINT);box.addView(label);
  SeekBar speed=new SeekBar(host);speed.setMax(29);speed.setProgress(cps-1);
  speed.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar s,int n,boolean u){label.setText("Скорость   "+(n+1)+" CPS");}
   public void onStartTrackingTouch(SeekBar s){}
   public void onStopTrackingTouch(SeekBar s){}
  });box.addView(speed,-1,dp(42));
  Switch hide=new Switch(host);hide.setText("Скрыть круг и кнопку HOLD");hide.setTextColor(LIGHT);hide.setChecked(hidden);box.addView(hide,-1,dp(44));
  box.addView(text("Открыть модуль снова — дважды нажми громкость вниз.",13,0xffbfccd1));
  Runnable apply=()->{enabled=on.isChecked();hidden=hide.isChecked();cps=speed.getProgress()+1;};
  LinearLayout actions=new LinearLayout(host);actions.setPadding(0,dp(10),0,0);
  actions.addView(button("Зона и размер",false,()->{
   apply.run();enabled=true;edit=true;dialog.dismiss();paint();
   Toast.makeText(host,"Укажи центр удара. «Готово» включит Hold.",Toast.LENGTH_SHORT).show();
  }),new LinearLayout.LayoutParams(0,dp(44),1));
  actions.addView(button("Сохранить",true,()->{apply.run();save();dialog.dismiss();paint();}),new LinearLayout.LayoutParams(0,dp(44),1));
  box.addView(actions);
  ScrollView scroll=new ScrollView(host);scroll.addView(box);
  dialog=new AlertDialog.Builder(host).setView(scroll).create();dialog.show();
  dialog.getWindow().setLayout(Math.min(dp(430),host.getResources().getDisplayMetrics().widthPixels),-2);
 }
 boolean editing(){return edit;}
 boolean enabled(){return enabled;}
 int speed(){return cps;}
 private final int[] loc=new int[2];
 float x(){View p=(View)ring.getParent();p.getLocationInWindow(loc);return loc[0]+cx*p.getWidth();}
 float y(){View p=(View)ring.getParent();p.getLocationInWindow(loc);return loc[1]+cy*p.getHeight();}
 boolean near(float x,float y){return Math.hypot(x-x(),y-y())<=dp(diameter)*.5f;}
 void move(MotionEvent e){
  View p=(View)ring.getParent();p.getLocationInWindow(loc);
  cx=Math.max(.01f,Math.min(.99f,(e.getX()-loc[0])/p.getWidth()));
  cy=Math.max(.01f,Math.min(.99f,(e.getY()-loc[1])/p.getHeight()));place();
 }
}
