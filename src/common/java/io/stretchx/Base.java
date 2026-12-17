package io.stretchx;
import android.app.*;
import android.content.*;
import android.graphics.drawable.*;
import android.widget.*;
import android.view.*;
class Base extends Activity {
 LinearLayout box;
 int dp(int d){return (int)(d*getResources().getDisplayMetrics().density);}
 void layout(String title){
  ScrollView scroll=new ScrollView(this);scroll.setBackgroundColor(0xff101618);box=new LinearLayout(this);
  box.setOrientation(1);box.setPadding(dp(24),dp(56),dp(24),dp(56));scroll.addView(box);setContentView(scroll);
  label("FESER    /    STRETCH",13);label(title,29);
 }
 void add(View v){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(14);box.addView(v,lp);}
 TextView label(String t,int size){TextView v=new TextView(this);v.setTextColor(size==13?0xffa5f5c2:0xffe6f4f1);v.setTextSize(size);v.setText(t);v.setTextIsSelectable(true);add(v);return v;}
 EditText input(String t){EditText e=new EditText(this);e.setHint(t);e.setHintTextColor(0xffa1afae);e.setTextColor(-1);e.setInputType(0x91);e.setTransformationMethod(null);e.setSingleLine(true);add(e);return e;}
 Button button(String t,Runnable action){Button b=new Button(this);b.setText(t);b.setAllCaps(false);b.setTextColor(0xff112318);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xffa5f5c2));b.setOnClickListener(v->action.run());add(b);return b;}
 void copy(String s){if(s.isEmpty())return;getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("Feser",s));Toast.makeText(this,"Скопировано",0).show();}
}
