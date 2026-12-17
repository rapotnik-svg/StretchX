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
 private final boolean launcher;
 private int spread;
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
  spread=prefs.getInt("spread",40);cps=prefs.getInt("cps",10);enabled=prefs.getBoolean("enable",false);
  hidden=prefs.getBoolean("hidden",true);diameter=prefs.getInt("diameter",88);
  cx=prefs.getFloat("cx",.84f);cy=prefs.getFloat("cy",.64f);
 }
 private void save(){
  prefs.edit().putInt("spread",spread).putFloat("cx",cx).putFloat("cy",cy).putBoolean("enable",enabled)
    .putInt("diameter",diameter).putInt("cps",cps).putBoolean("hidden",hidden).apply();
 }
 HoldModule(Activity a,Runnable cancel){
  this(a,cancel,false);
 }
 HoldModule(Activity a,Runnable cancel,boolean start){
  launcher=start;host=a;cancelTouches=cancel;prefs=a.getSharedPreferences("HoldTouch",0);load();
  ring=new View(a){
   final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
   protected void onDraw(Canvas canvas){
    float r=getWidth()/2f;
    p.setStyle(Paint.Style.FILL);p.setColor(0x3374f9d1);canvas.drawCircle(r,r,r-dp(1),p);
    p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(2));p.setColor(MINT);canvas.drawCircle(r,r,r-dp(2),p);
    p.setStyle(Paint.Style.FILL);
    for(int i=0;i<3;i++)canvas.drawCircle(r+dx(i),r+dy(i),Math.min(dp(4),radius()*.65f),p);
   }
  };
  a.addContentView(ring,at(diameter,diameter,0,0));
  chip=button("",false,this::settings);FrameLayout.LayoutParams cp=at(launcher?148:106,42,18,16);
  if(launcher){cp.gravity=Gravity.RIGHT|Gravity.TOP;cp.rightMargin=dp(12);cp.topMargin=dp(42);}
  a.addContentView(chip,cp);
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
  chip.setText(launcher?"Модули · Hold ×3":enabled?"HOLD  "+cps:"HOLD  OFF");
  chip.setVisibility(!edit&&(launcher||!hidden||first)?View.VISIBLE:View.GONE);
  ring.setVisibility(!launcher&&(edit||enabled&&!hidden)?View.VISIBLE:View.INVISIBLE);
  toolbar.setVisibility(edit?View.VISIBLE:View.GONE);
  size.setProgress(diameter-32);place();
 }
 private void place(){
  View p=(View)ring.getParent();if(p==null)return;
  ViewGroup.LayoutParams lp=ring.getLayoutParams();
  if(lp.width!=dp(diameter)){lp.width=lp.height=dp(diameter);ring.setLayoutParams(lp);}
  if(p.getWidth()>0&&p.getHeight()>0){
   float mx=Math.min(.5f,dp(diameter)*.5f/p.getWidth()),my=Math.min(.5f,dp(diameter)*.5f/p.getHeight());
   cx=Math.max(mx,Math.min(1-mx,cx));cy=Math.max(my,Math.min(1-my,cy));
  }
  ring.invalidate();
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
 private float radius(){return dp(diameter)*spread/200f;}
 float dx(int i){return (i==0?0:i==1?-.8660254f:.8660254f)*radius();}
 float dy(int i){return (i==0?-1f:.5f)*radius();}
 void resume(){
  if(launcher||edit)return;
  load();
  if(prefs.getBoolean("editNext",false)){
   prefs.edit().remove("editNext").apply();
   edit=true;enabled=true;
   Toast.makeText(host,"Перетащи круг на кнопку удара и нажми «Готово»",Toast.LENGTH_LONG).show();
  }
  paint();
 }
 private void settings(){
  if(host.isFinishing()||host.isDestroyed()||(dialog!=null&&dialog.isShowing()))return;
  cancelTouches.run();if(launcher)load();
  LinearLayout box=new LinearLayout(host);box.setOrientation(1);box.setPadding(dp(18),dp(12),dp(18),dp(12));box.setBackgroundColor(0xff152128);
  box.addView(text("Hold ×3  ·  Три пальца",21,LIGHT),-1,dp(36));
  Switch on=new Switch(host);on.setText("Тапать при удержании");on.setChecked(enabled);on.setTextColor(LIGHT);box.addView(on,-1,dp(44));
  TextView label=text("Скорость   "+cps+" серий/с",15,MINT);box.addView(label);
  SeekBar speed=new SeekBar(host);speed.setMax(29);speed.setProgress(cps-1);
  speed.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar s,int n,boolean u){label.setText("Скорость   "+(n+1)+" серий/с");}
   public void onStartTrackingTouch(SeekBar s){}
   public void onStopTrackingTouch(SeekBar s){}
  });box.addView(speed,-1,dp(42));
  TextView distance=text("Разброс точек   "+spread+" %",15,MINT);box.addView(distance);
  SeekBar spacing=new SeekBar(host);spacing.setMax(65);spacing.setProgress(spread-15);
  spacing.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar s,int n,boolean u){distance.setText("Разброс точек   "+(n+15)+" %");}
   public void onStartTrackingTouch(SeekBar s){}
   public void onStopTrackingTouch(SeekBar s){}
  });box.addView(spacing,-1,dp(42));
  Switch hide=new Switch(host);hide.setText("Скрыть круг и кнопку HOLD");hide.setTextColor(LIGHT);hide.setChecked(hidden);box.addView(hide,-1,dp(44));
  box.addView(text("Настройки доступны на главном экране Atlas. Все три точки должны быть внутри кнопки удара.",13,0xffbfccd1));
  Runnable apply=()->{spread=spacing.getProgress()+15;enabled=on.isChecked();hidden=hide.isChecked();cps=speed.getProgress()+1;};
  LinearLayout actions=new LinearLayout(host);actions.setPadding(0,dp(10),0,0);
  actions.addView(button("Зона и размер",false,()->{
   apply.run();dialog.dismiss();
   if(launcher){
    save();prefs.edit().putBoolean("editNext",true).apply();
    Toast.makeText(host,"Запусти Minecraft для настройки круга",Toast.LENGTH_LONG).show();return;
   }
   enabled=true;edit=true;paint();
   Toast.makeText(host,"Укажи центр удара. «Готово» включит Hold.",Toast.LENGTH_SHORT).show();
  }),new LinearLayout.LayoutParams(0,dp(44),1));
  actions.addView(button("Сохранить",true,()->{apply.run();save();prefs.edit().remove("editNext").apply();dialog.dismiss();paint();}),new LinearLayout.LayoutParams(0,dp(44),1));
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

