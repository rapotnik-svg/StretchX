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
   if(out.toString().contains("its current task has been brought to the front")||
      out.toString().contains("intent has been delivered")){
    return attachExisting(id,c.getPackageName());
   }
   if(p.waitFor()!=0||out.toString().matches(".*(Error:|Exception|Permission Denial).*"))
    return "Android отклонил запуск. "+out;
   return null;
  }catch(Exception e){return e.toString();}
 }
 // Only relocate a focused, full-screen, single-app task. Never move home or split screen.
 public String recover(int id,String pkg){
  if(id<=0||screen!=id||pkg==null)return null;
  try{
   Class<?> api=Class.forName("android.app.IActivityTaskManager");
   Object service=Class.forName("android.app.ActivityTaskManager").getMethod("getService").invoke(null);
   Object task=api.getMethod("getFocusedRootTaskInfo").invoke(service);
   if(task==null)return null;
   Class<?> type=task.getClass();
   if(type.getField("displayId").getInt(task)!=0)return null;
   ComponentName top=(ComponentName)type.getField("topActivity").get(task);
   ComponentName base=(ComponentName)type.getField("baseActivity").get(task);
   ComponentName entry=ComponentName.unflattenFromString(pkg);
   if(entry!=null){
    pkg=entry.getPackageName();
    if(top==null||top.equals(entry))return null;
    String activity=top.getClassName().toLowerCase(java.util.Locale.ROOT);
    if(!top.getPackageName().equals("com.mojang.minecraftpe")&&
       !activity.contains("minecraft")&&!activity.contains("gameactivity")&&!activity.contains("nativeactivity"))return null;
   }
   if(top==null||base==null||!pkg.equals(base.getPackageName()))return null;
   if(!pkg.equals(top.getPackageName())&&!((entry!=null||pkg.toLowerCase(java.util.Locale.ROOT).contains("atlas"))&&"com.mojang.minecraftpe".equals(top.getPackageName())))return null;
   int[] children=(int[])type.getField("childTaskIds").get(task);
   if(children==null||children.length!=1)return null;
   Object config=type.getField("configuration").get(task);
   Object window=config.getClass().getField("windowConfiguration").get(config);
   if((int)window.getClass().getMethod("getWindowingMode").invoke(window)!=1 ||
      (int)window.getClass().getMethod("getActivityType").invoke(window)!=1)return null;
   int taskId=type.getField("taskId").getInt(task);
   if(taskId<0)return null;
   api.getMethod("moveRootTaskToDisplay",int.class,int.class).invoke(service,taskId,id);
   return "moved";
  }catch(Exception e){
   return "Не удалось вернуть игру на дисплей StretchX. "+(e.getCause()==null?e:e.getCause());
  }
 }
 // Explicit user action after switching back from a running game.
 public String attachExisting(int id,String pkg){
  if(id<=0||id!=screen||pkg==null)return "Нет дисплея";
  try{
   Class<?> api=Class.forName("android.app.IActivityTaskManager");
   Object service=Class.forName("android.app.ActivityTaskManager").getMethod("getService").invoke(null);
   java.util.List<?> tasks=(java.util.List<?>)api.getMethod("getAllRootTaskInfosOnDisplay",int.class).invoke(service,0);
   String mc="com.mojang.minecraftpe";
   java.util.List<?> already=(java.util.List<?>)api.getMethod("getAllRootTaskInfosOnDisplay",int.class).invoke(service,id);
   for(Object task:already){
    ComponentName top=(ComponentName)task.getClass().getField("topActivity").get(task);
    if(top!=null&&(pkg.equals(top.getPackageName())||mc.equals(top.getPackageName())))return null;
   }
   int choice=-1,priority=0;
   for(Object task:tasks){
    Class<?> t=task.getClass();
    ComponentName top=(ComponentName)t.getField("topActivity").get(task);
    ComponentName base=(ComponentName)t.getField("baseActivity").get(task);
    if(top==null||base==null)continue;
    String a=top.getPackageName(),b=base.getPackageName();
    if(!(a.equals(pkg)||a.equals(mc))||!(b.equals(pkg)||b.equals(mc)))continue;
    int[] children=(int[])t.getField("childTaskIds").get(task);
    if(children==null||children.length!=1)continue;
    Object cfg=t.getField("configuration").get(task);
    Object window=cfg.getClass().getField("windowConfiguration").get(cfg);
    if((int)window.getClass().getMethod("getWindowingMode").invoke(window)!=1 ||
       (int)window.getClass().getMethod("getActivityType").invoke(window)!=1)continue;
    int rank=a.equals(mc)?3:a.equals(pkg)&&!top.equals(base)?2:1;
    if(rank>priority){choice=t.getField("taskId").getInt(task);priority=rank;}
   }
   if(choice<0)return "Не найдено полноэкранное окно Atlas или Minecraft. Запусти игру и вернись через недавние приложения.";
   api.getMethod("moveRootTaskToDisplay",int.class,int.class).invoke(service,choice,id);
   return null;
  }catch(Exception e){return "Подключение окна: "+(e.getCause()==null?e:e.getCause());}
 }
 public String back(int id){
  if(id<=0||id!=screen)return "Сеанс закрыт";
  try{
   Process p=new ProcessBuilder("/system/bin/input","-d",Integer.toString(id),"keyevent","KEYCODE_BACK").redirectErrorStream(true).start();
   if(!p.waitFor(3,java.util.concurrent.TimeUnit.SECONDS)){p.destroy();return "Нет ответа Android";}
   return p.exitValue()==0?null:"Android отклонил возврат";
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
