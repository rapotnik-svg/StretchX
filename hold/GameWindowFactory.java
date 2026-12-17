package io.feser.hold;
import android.app.Activity;
import android.content.Intent;
public final class GameWindowFactory extends androidx.core.app.CoreComponentFactory {
 @Override public Activity instantiateActivity(ClassLoader loader,String name,Intent intent) throws InstantiationException,IllegalAccessException,ClassNotFoundException{
  if(name.equals("com.mojang.minecraftpe.MainActivity"))return new HoldActivity();
  Activity a=super.instantiateActivity(loader,name,intent);
  if(name.equals("net.atlasclient.atlaspe.StartActivity")){
   new android.os.Handler(android.os.Looper.getMainLooper()).post(()->{
    if(!a.isDestroyed()&&!a.isFinishing()&&a.getWindow()!=null)new HoldModule(a,()->{},true);
   });
  }
  return a;
 }
}

