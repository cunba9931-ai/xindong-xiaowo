package com.xindongxiaowo.app;
import android.util.Base64;
import java.security.*; import javax.crypto.*; import javax.crypto.spec.*;
// 应用锁密码：只存/传加盐PBKDF2哈希，明文密码不进服务器、不落本地。
public class PinHash {
  static final int ITER=60000, KEYLEN=256;
  static byte[] derive(String pin,byte[] salt)throws Exception{
    PBEKeySpec spec=new PBEKeySpec(pin.toCharArray(),salt,ITER,KEYLEN);
    return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
  }
  // 返回 "saltB64:hashB64"
  static String make(String pin){
    try{byte[] salt=new byte[16]; new SecureRandom().nextBytes(salt);
      return Base64.encodeToString(salt,Base64.NO_WRAP)+":"+Base64.encodeToString(derive(pin,salt),Base64.NO_WRAP);
    }catch(Exception e){return "";}
  }
  static boolean verify(String pin,String stored){
    try{if(stored==null||!stored.contains(":"))return false;
      String[] p=stored.split(":");
      byte[] salt=Base64.decode(p[0],Base64.NO_WRAP);
      byte[] want=Base64.decode(p[1],Base64.NO_WRAP);
      return MessageDigest.isEqual(want,derive(pin,salt));
    }catch(Exception e){return false;}
  }
  // 密码可数字+文字混合自定义（如一句话、英文+数字），4-20个字符
  static boolean valid(String pin){return pin!=null&&pin.trim().length()>=4&&pin.trim().length()<=20;}
}
