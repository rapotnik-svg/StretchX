package io.stretchx;
import android.content.*;
import android.widget.*;
import android.security.keystore.*;
import java.security.*;
import java.security.spec.*;
import java.util.*;
import java.io.*;
public class Issuer extends Base {
 TextView status,out; EditText device; RadioGroup periods;
 static final String A="feser_owner";
 KeyStore store() throws Exception{KeyStore k=KeyStore.getInstance("AndroidKeyStore");k.load(null);return k;}
 protected void onCreate(android.os.Bundle b){
  super.onCreate(b);layout("Feser Keys");
  status=label("Загрузи личный файл подписи один раз. Никому его не отправляй.",16);
  try{if(store().containsAlias(A))status.setText("Подпись подключена");}catch(Exception ignored){}
  button("Импорт подписи",()->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE),42));
  device=input("Код устройства из Stretch");
  label("Срок с момента выпуска",16);periods=new RadioGroup(this);add(periods);
  int i=1;for(String s:new String[]{"Сутки","Неделя","Месяц · 30 дней","Навсегда"}){
   RadioButton r=new RadioButton(this);r.setId(i++);r.setText(s);r.setTextSize(17);r.setTextColor(-1);periods.addView(r);
  }periods.check(1);
  button("Выпустить ключ",this::issue);out=label("",15);button("Скопировать ключ",()->copy(out.getText().toString()));
 }
 protected void onActivityResult(int request,int result,Intent data){
  super.onActivityResult(request,result,data);
  if(result!=RESULT_OK||request!=42||data==null)return;
  try(InputStream in=getContentResolver().openInputStream(data.getData())){
   String text=new String(in.readNBytes(4096),java.nio.charset.StandardCharsets.US_ASCII).trim();
   PrivateKey key=KeyFactory.getInstance("EC").generatePrivate(new PKCS8EncodedKeySpec(Base64.getDecoder().decode(text)));
   Signature test=Signature.getInstance("SHA256withECDSA");test.initSign(key);test.update((byte)7);byte[] proof=test.sign();
   PublicKey pub=KeyFactory.getInstance("EC").generatePublic(new X509EncodedKeySpec(Base64.getDecoder().decode(License.PUB)));
   test.initVerify(pub);test.update((byte)7);if(!test.verify(proof))throw new Exception();
   java.security.cert.Certificate cert=java.security.cert.CertificateFactory.getInstance("X.509").generateCertificate(new ByteArrayInputStream(Base64.getDecoder().decode("MIIBGTCBv6ADAgECAgEqMAoGCCqGSM49BAMCMBUxEzARBgNVBAMMCkZlc2VyIEtleXMwIBcNMjUwMTAxMDAwMDAwWhgPMjEwMDAxMDEwMDAwMDBaMBUxEzARBgNVBAMMCkZlc2VyIEtleXMwWTATBgcqhkjOPQIBBggqhkjOPQMBBwNCAAQ82DvBh4ZbfqMvXxVd0JV2mViRXDvnfAzLEzBz0MazzhPftsgXH3e61x+ug+ZrBPcKlgt7F8QGF7SRX7rPZNShMAoGCCqGSM49BAMCA0kAMEYCIQD6kub+D2h2jxGW/AG0sKkTawMoGsj6R0Ci4n4kbRbJuQIhANxwrrI8h0l5hcF/DKYZpI0s4J2pfsJ+n4jloS64HkhX")));
   store().setEntry(A,new KeyStore.PrivateKeyEntry(key,new java.security.cert.Certificate[]{cert}),new KeyProtection.Builder(KeyProperties.PURPOSE_SIGN).setDigests(KeyProperties.DIGEST_SHA256).build());
   status.setText("Подпись подключена");
  }catch(Exception e){status.setText("Импорт не удался. Выбери Feser-private.key. "+e.getClass().getSimpleName());}
 }
 void issue(){
  out.setText("");String id=device.getText().toString().trim().toUpperCase(Locale.ROOT);
  if(!id.matches("[A-F0-9]{16}")){status.setText("Вставь 16 символов кода устройства");return;}
  try{
   int days=new int[]{1,7,30,0}[periods.getCheckedRadioButtonId()-1];long start=System.currentTimeMillis()/1000,end=days==0?0:start+86400L*days;
   String raw="FS1."+id+"."+start+"."+end+"."+Long.toHexString(new SecureRandom().nextLong());
   Signature sig=Signature.getInstance("SHA256withECDSA");sig.initSign((PrivateKey)store().getKey(A,null));sig.update(License.bytes(raw));
   String key=raw+"."+Base64.getUrlEncoder().withoutPadding().encodeToString(sig.sign());License.check(key,id);
   status.setText(end==0?"Бессрочный ключ":"До "+java.text.DateFormat.getDateTimeInstance().format(new Date(end*1000)));
   out.setText(key);
  }catch(Exception e){status.setText("Проверь импорт подписи. "+e.getClass().getSimpleName());}
 }
}
