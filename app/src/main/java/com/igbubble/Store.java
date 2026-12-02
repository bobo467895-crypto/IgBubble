package com.igbubble;
import android.content.*;
import android.graphics.*;
import org.json.*;
import java.io.*;
import java.util.*;

class Store {
  static final int MAX=50;
  static SharedPreferences p(Context c){ return c.getApplicationContext().getSharedPreferences("s2",0); }
  static String id(String n){ return Integer.toHexString(n.hashCode()); }
  static synchronized JSONObject load(Context c){ try{ return new JSONObject(p(c).getString("d","{}")); }catch(Exception e){ return new JSONObject(); } }

  static synchronized boolean add(Context c,String name,String text,boolean mine){
    try{
      JSONObject d=load(c); JSONObject o=d.optJSONObject(name);
      if(o==null){ o=new JSONObject(); o.put("m",new JSONArray()); }
      JSONArray m=o.getJSONArray("m");
      long now=System.currentTimeMillis();
      if(!mine&&m.length()>0){
        JSONObject l=m.getJSONObject(m.length()-1);
        if(l.optInt("o")==0&&text.equals(l.optString("x"))&&now-l.optLong("w")<60000) return false;
      }
      JSONObject x=new JSONObject(); x.put("o",mine?1:0); x.put("x",text); x.put("w",now); m.put(x);
      if(m.length()>MAX){ JSONArray n=new JSONArray(); for(int i=m.length()-MAX;i<m.length();i++) n.put(m.get(i)); m=n; }
      o.put("m",m); o.put("t",now); d.put(name,o);
      p(c).edit().putString("d",d.toString()).apply();
      return true;
    }catch(Exception e){ return false; }
  }

  static List<String> people(Context c){
    final JSONObject d=load(c); List<String> l=new ArrayList<>();
    Iterator<String> it=d.keys(); while(it.hasNext()) l.add(it.next());
    Collections.sort(l,(a,b)->Long.compare(d.optJSONObject(b).optLong("t"),d.optJSONObject(a).optLong("t")));
    return l;
  }
  static JSONArray msgs(Context c,String name){
    if(name==null) return new JSONArray();
    JSONObject o=load(c).optJSONObject(name);
    return o==null?new JSONArray():o.optJSONArray("m");
  }

  static List<String> row(Context c){
    List<String> l=new ArrayList<>();
    try{ JSONArray a=new JSONArray(p(c).getString("r","[]")); for(int i=0;i<a.length();i++) l.add(a.getString(i)); }catch(Exception e){}
    return l;
  }
  static void setRow(Context c,List<String> l){ p(c).edit().putString("r",new JSONArray(l).toString()).apply(); }
  static String last(Context c){ return p(c).getString("l",null); }
  static void setLast(Context c,String n){ p(c).edit().putString("l",n).apply(); }
  static synchronized void touch(Context c,String name){
    List<String> r=row(c); r.remove(name); r.add(0,name);
    while(r.size()>4) r.remove(r.size()-1);
    p(c).edit().putString("r",new JSONArray(r).toString()).putString("l",name).apply();
  }

  static synchronized void delete(Context c,String name){
    try{
      JSONObject d=load(c); d.remove(name);
      SharedPreferences.Editor ed=p(c).edit().putString("d",d.toString());
      List<String> r=row(c); r.remove(name); ed.putString("r",new JSONArray(r).toString());
      if(name.equals(last(c))) ed.remove("l");
      ed.apply();
      new File(c.getFilesDir(),"av_"+id(name)+".png").delete();
    }catch(Exception e){}
  }
  static void deleteAll(Context c){
    p(c).edit().clear().apply();
    File[] fs=c.getFilesDir().listFiles();
    if(fs!=null) for(File f:fs) if(f.getName().startsWith("av_")) f.delete();
  }

  static void saveAvatar(Context c,String name,Bitmap b){
    try{ FileOutputStream f=new FileOutputStream(new File(c.getFilesDir(),"av_"+id(name)+".png")); b.compress(Bitmap.CompressFormat.PNG,100,f); f.close(); }catch(Exception e){}
  }
  static Bitmap avatar(Context c,String name){
    try{ return BitmapFactory.decodeFile(new File(c.getFilesDir(),"av_"+id(name)+".png").getPath()); }catch(Exception e){ return null; }
  }
}
