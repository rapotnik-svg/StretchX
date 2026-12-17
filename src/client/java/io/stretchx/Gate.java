package io.stretchx;
import android.content.*;
import android.widget.*;
import android.provider.Settings;
import java.security.*;
import java.util.Locale;
public class Gate extends Base{
 static String id(Context c){
  try{
   String a=Settings.Secure.getString(c.getContentResolver(),Settings.Secure.ANDROID_ID);
   if(a==null)throw new IllegalStateException();
   byte[] h=MessageDigest.getInstance("SHA-256").digest(License.bytes("feser-stretch-v1/"+a));
   StringBuilder b=new StringBuilder();for(int i=0;i<8;i++)b.append(String.format(Locale.ROOT,"%02X",h[i]&255));return b.toString();
  }catch(Exception e){throw new IllegalStateException(e);}
 }
 static long valid(Context c)throws Exception{return License.check(c.getSharedPreferences("access",0).getString("token",""),id(c));}
 void go(){startActivity(new Intent(this,Main.class));finish();}
 protected void onCreate(android.os.Bundle b){
  super.onCreate(b);
  try{valid(this);go();return;}catch(Exception ignored){}
  layout("Stretch by feser");label("Отправь код устройства тому, кто выдаёт ключи.",16);
  String code=id(this);label(code,22);button("Скопировать код",()->copy(code));
  EditText key=input("Вставь ключ доступа");TextView msg=label("",15);
  button("Активировать",()->{
   try{String token=key.getText().toString().trim();License.check(token,code);
    getSharedPreferences("access",0).edit().putString("token",token).apply();go();
   }catch(Exception e){msg.setText(e.getMessage()==null?"Ключ не принят":e.getMessage());}
  });
 }
}
