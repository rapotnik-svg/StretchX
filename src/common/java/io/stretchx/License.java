package io.stretchx;
import java.security.*;
import java.security.spec.*;
import java.util.Base64;
import java.nio.charset.StandardCharsets;
final class License {
 static final String PUB="MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAEPNg7wYeGW36jL18VXdCVdplYkVw753wMyxMwc9DGs84T37bIFx93utcfroPmawT3CpYLexfEBhe0kV+6z2TUoQ==";
 static byte[] bytes(String s){return s.getBytes(StandardCharsets.US_ASCII);}
 static long check(String token,String device) throws Exception {
  String[] p=token.trim().split("\\.",-1);
  if(p.length!=6||!p[0].equals("FS1"))throw new Exception("Неверный формат");
  Signature sig=Signature.getInstance("SHA256withECDSA");
  sig.initVerify(KeyFactory.getInstance("EC").generatePublic(new X509EncodedKeySpec(Base64.getDecoder().decode(PUB))));
  sig.update(bytes(String.join(".",java.util.Arrays.copyOf(p,5))));
  if(!sig.verify(Base64.getUrlDecoder().decode(p[5])))throw new Exception("Неверная подпись");
  if(!p[1].equals(device))throw new Exception("Ключ другого устройства");
  long start=Long.parseLong(p[2]),end=Long.parseLong(p[3]),now=System.currentTimeMillis()/1000;
  if(now<start-300)throw new Exception("Проверь время на телефоне");
  if(end!=0&&now>=end)throw new Exception("Срок ключа истёк");
  return end;
 }
}
