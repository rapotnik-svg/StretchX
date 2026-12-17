package io.feser.hold;
import android.app.Activity;
import android.content.Intent;
public final class GameWindowFactory extends androidx.core.app.CoreComponentFactory {
 @Override public Activity instantiateActivity(ClassLoader loader,String name,Intent intent) throws InstantiationException,IllegalAccessException,ClassNotFoundException{
  if(name.equals("com.mojang.minecraftpe.MainActivity"))return new HoldActivity();
  return super.instantiateActivity(loader,name,intent);
 }
}
