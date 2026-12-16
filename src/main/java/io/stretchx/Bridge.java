package io.stretchx;
import android.view.*;
import android.content.ComponentName;
import java.lang.reflect.Method;
import java.io.*;

public class Bridge extends IBridge.Stub {
 private int screen=-1;
 private Object manager;
 private Method inject,setDisplay;

 public String launch(int id,String name){
  screen=-1;
  if(id<=0)return "Недопустимый дисплей";
  screen=id;
  if(name==null)return null; // Activity already launched by the foreground host
  try{
   ComponentName c=ComponentName.unflattenFromString(name);
   if(c==null)return "Нет ярлыка";
   Process p=new ProcessBuilder("/system/bin/cmd","activity","start-activity",
     "--user","current","--display",Integer.toString(id),
     "-a","android.intent.action.MAIN","-c","android.intent.category.LAUNCHER",
     "-f","0x10200000","-n",c.flattenToString()).redirectErrorStream(true).start();
   StringBuilder out=new StringBuilder();
   try(BufferedReader r=new BufferedReader(new InputStreamReader(p.getInputStream()))){
    for(String line;(line=r.readLine())!=null;)out.append(line).append(" ");
   }
   if(p.waitFor()!=0||out.toString().matches(".*(Error:|Exception|Permission Denial).*"))
    return "Android отклонил запуск. "+out;
   return null;
  }catch(Exception e){return e.toString();}
 }
 public String touch(MotionEvent e){
  if(screen<=0)return "Нет дисплея";
  try{
   if(inject==null){
    Class<?> c=Class.forName("android.hardware.input.InputManagerGlobal");
    manager=c.getMethod("getInstance").invoke(null);
    setDisplay=InputEvent.class.getMethod("setDisplayId",int.class);
    inject=c.getMethod("injectInputEvent",InputEvent.class,int.class);
   }
   setDisplay.invoke(e,screen);
   return Boolean.TRUE.equals(inject.invoke(manager,e,0))?null:"Android отклонил касание";
  }catch(Exception ex){return String.valueOf(ex.getCause()!=null?ex.getCause():ex);}
 }
 public void destroy(){System.exit(0);}
}
