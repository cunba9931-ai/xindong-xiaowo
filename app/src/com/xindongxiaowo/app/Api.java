package com.xindongxiaowo.app;
import android.content.*;
import org.json.*;
import java.io.*; import java.net.*;
public class Api {
  static SharedPreferences sp(Context c){return c.getSharedPreferences("cfg",0);}
  static String base(Context c){String s=sp(c).getString("server",""); return s.endsWith("/")?s.substring(0,s.length()-1):s;}
  static JSONObject post(Context c,String path,JSONObject d)throws Exception{return req(c,"POST",path,d);}
  static JSONObject get(Context c,String path)throws Exception{return req(c,"GET",path,null);}
  static JSONObject req(Context c,String m,String path,JSONObject d)throws Exception{
    HttpURLConnection h=(HttpURLConnection)new URL(base(c)+path).openConnection();
    h.setRequestMethod(m); h.setConnectTimeout(8000); h.setReadTimeout(8000);
    String tok=sp(c).getString("token",""); if(!tok.isEmpty())h.setRequestProperty("Authorization","Bearer "+tok);
    if(d!=null){h.setDoOutput(true);h.setRequestProperty("Content-Type","application/json");
      OutputStream o=h.getOutputStream(); o.write(d.toString().getBytes("UTF-8")); o.close();}
    InputStream in=h.getResponseCode()<400?h.getInputStream():h.getErrorStream();
    ByteArrayOutputStream b=new ByteArrayOutputStream(); byte[] buf=new byte[8192]; int n;
    while((n=in.read(buf))>0)b.write(buf,0,n);
    return new JSONObject(b.toString("UTF-8"));
  }
}
