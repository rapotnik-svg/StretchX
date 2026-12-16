package io.stretchx;
import android.view.*;
import java.lang.reflect.Method;
import java.io.*;
public class Bridge extends IBridge.Stub {
 private int screen=-1;
 private Object manager;
 private Method inject, setDisplay;
 public String launch(int id){
  if(id<=0)return "Недопустимый дисплей";
  try{
   Class<?> c=Class.forName("android.hardware.input.InputManagerGlobal");
   manager=c.getMethod("getInstance").invoke(null);
   inject=c.getMethod("injectInputEvent",InputEvent.class,int.class);
   setDisplay=InputEvent.class.getMethod("setDisplayId",int.class);
   Process p=new ProcessBuilder("/system/bin/am","start","--display",Integer.toString(id),"-a","android.intent.action.MAIN","-c","android.intent.category.LAUNCHER","-p","com.mojang.minecraftpe").redirectErrorStream(true).start();
   BufferedReader reader=new BufferedReader(new InputStreamReader(p.getInputStream()));
   StringBuilder out=new StringBuilder();
   for(String line;(line=reader.readLine())!=null;)out.append(line).append(" ");
   if(p.waitFor()!=0||out.toString().matches(".*(Error|Exception|Warning).*"))return out.toString();
   screen=id; return null;
  }catch(Exception e){return e.toString();}
 }
 public String touch(MotionEvent e){
  if(screen<=0)return "Нет дисплея";
  try{
   setDisplay.invoke(e,screen);
   return Boolean.TRUE.equals(inject.invoke(manager,e,0))?null:"Android отклонил касание";
  }catch(Exception ex){return ex.toString();}
 }
 public void destroy(){System.exit(0);}
}
