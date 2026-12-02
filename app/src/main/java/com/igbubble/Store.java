package com.igbubble;
import android.content.*; import org.json.*;
class Store {
  static synchronized void add(Context c,String f,String t){
    SharedPreferences p=c.getSharedPreferences("s",0);
    try{
      JSONArray a=new JSONArray(p.getString("m","[]"));
      if(a.length()>0){ JSONObject l=a.getJSONObject(a.length()-1);
        if(l.optString("f").equals(f)&&l.optString("t").equals(t)) return; }
      JSONObject o=new JSONObject(); o.put("f",f); o.put("t",t); o.put("w",System.currentTimeMillis()); a.put(o);
      JSONArray n=new JSONArray();
      for(int i=Math.max(0,a.length()-20);i<a.length();i++) n.put(a.get(i));
      p.edit().putString("m",n.toString()).putInt("u",p.getInt("u",0)+1).apply();
    }catch(Exception e){}
  }
  static JSONArray all(Context c){ try{return new JSONArray(c.getSharedPreferences("s",0).getString("m","[]"));}catch(Exception e){return new JSONArray();} }
  static int unread(Context c){ return c.getSharedPreferences("s",0).getInt("u",0); }
  static void clear(Context c){ c.getSharedPreferences("s",0).edit().putInt("u",0).apply(); }
}
