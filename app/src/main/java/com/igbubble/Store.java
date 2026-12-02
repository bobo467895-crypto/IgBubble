package com.igbubble;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;

class Store {

  static final String PREF = "igbubble";
  static SharedPreferences p(Context c){ return c.getSharedPreferences(PREF, 0); }

  static File db(Context c){ return new File(c.getFilesDir(), "chats.json"); }

  static synchronized JSONObject all(Context c){
    File f = db(c);
    if (!f.exists()) return new JSONObject();
    try {
      byte[] b = new byte[(int) f.length()];
      FileInputStream in = new FileInputStream(f);
      int r = in.read(b); in.close();
      if (r <= 0) return new JSONObject();
      return new JSONObject(new String(b, "UTF-8"));
    } catch (Exception e) { return new JSONObject(); }
  }

  static synchronized void save(Context c, JSONObject o){
    try {
      FileOutputStream out = new FileOutputStream(db(c));
      out.write(o.toString().getBytes("UTF-8"));
      out.close();
    } catch (Exception e) {}
  }

  static List<String> list(SharedPreferences sp, String key){
    List<String> l = new ArrayList<>();
    try {
      JSONArray a = new JSONArray(sp.getString(key, "[]"));
      for (int i = 0; i < a.length(); i++) {
        String s = a.optString(i, "");
        if (!s.isEmpty() && !l.contains(s)) l.add(s);
      }
    } catch (Exception e) {}
    return l;
  }
  static void list(SharedPreferences sp, String key, List<String> l){
    JSONArray a = new JSONArray();
    for (String s : l) a.put(s);
    sp.edit().putString(key, a.toString()).apply();
  }

  static List<String> people(Context c){ return list(p(c), "people"); }
  static void touch(Context c, String name){
    List<String> l = people(c);
    l.remove(name);
    l.add(0, name);
    list(p(c), "people", l);
  }
  static void untouch(Context c, String name){
    List<String> l = people(c);
    l.remove(name);
    list(p(c), "people", l);
  }

  static List<String> row(Context c){ return list(p(c), "row"); }
  static void setRow(Context c, List<String> l){ list(p(c), "row", l); }
  static String last(Context c){ return p(c).getString("last", null); }
  static void setLast(Context c, String n){
    if (n == null) p(c).edit().remove("last").apply();
    else p(c).edit().putString("last", n).apply();
  }

  static synchronized JSONArray msgs(Context c, String name){
    JSONObject o = all(c).optJSONObject(name);
    JSONArray a = o == null ? null : o.optJSONArray("m");
    return a == null ? new JSONArray() : a;
  }

  static synchronized boolean add(Context c, String name, String text, boolean mine){
    if (text == null || text.trim().isEmpty()) return false;
    try {
      JSONObject db = all(c);
      JSONObject o = db.optJSONObject(name);
      if (o == null) { o = new JSONObject(); db.put(name, o); }
      JSONArray a = o.optJSONArray("m");
      if (a == null) { a = new JSONArray(); o.put("m", a); }

      if (a.length() > 0) {
        JSONObject last = a.optJSONObject(a.length() - 1);
        if (last != null
            && text.equals(last.optString("x"))
            && last.optInt("o") == (mine ? 1 : 0)
            && System.currentTimeMillis() - last.optLong("w") < 4000) return false;
      }

      JSONObject m = new JSONObject();
      m.put("x", text);
      m.put("o", mine ? 1 : 0);
      m.put("w", System.currentTimeMillis());
      a.put(m);
      while (a.length() > 2000) a.remove(0);
      save(c, db);

      List<String> r = row(c);
      if (!r.contains(name)) { r.add(0, name); setRow(c, r); }
      return true;
    } catch (Exception e) { return false; }
  }

  static synchronized void deleteMsg(Context c, String name, int idx){
    try {
      JSONObject db = all(c);
      JSONObject o = db.optJSONObject(name);
      if (o == null) return;
      JSONArray a = o.optJSONArray("m");
      if (a == null || idx < 0 || idx >= a.length()) return;
      a.remove(idx);
      save(c, db);
    } catch (Exception e) {}
  }

  static synchronized void delete(Context c, String name){
    try {
      JSONObject db = all(c);
      db.remove(name);
      save(c, db);
    } catch (Exception e) {}
    untouch(c, name);
    List<String> r = row(c); r.remove(name); setRow(c, r);
    if (name.equals(last(c))) setLast(c, null);
    File f = avatarFile(c, name);
    if (f.exists()) f.delete();
    p(c).edit().remove("t:" + name).apply();
  }

  static synchronized void deleteAll(Context c){
    try { db(c).delete(); } catch (Exception e) {}
    p(c).edit().remove("people").remove("row").remove("last").apply();
    try {
      for (File f : c.getFilesDir().listFiles())
        if (f.getName().startsWith("av_")) f.delete();
    } catch (Exception e) {}
  }

  static File avatarFile(Context c, String name){
    return new File(c.getFilesDir(), "av_" + Integer.toHexString(name.hashCode()) + ".png");
  }

  static Bitmap avatar(Context c, String name){
    File f = avatarFile(c, name);
    if (!f.exists()) return null;
    try {
      byte[] b = new byte[(int) f.length()];
      FileInputStream in = new FileInputStream(f);
      int r = in.read(b); in.close();
      if (r <= 0) return null;
      return BitmapFactory.decodeByteArray(b, 0, b.length);
    } catch (Exception e) { return null; }
  }

  static void saveAvatar(Context c, String name, Bitmap b){
    try {
      FileOutputStream out = new FileOutputStream(avatarFile(c, name));
      b.compress(Bitmap.CompressFormat.PNG, 100, out);
      out.close();
    } catch (Exception e) {}
  }
}
