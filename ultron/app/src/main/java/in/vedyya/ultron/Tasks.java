package in.vedyya.ultron;

import android.content.Context;
import org.json.*;
import java.util.*;

final class Tasks {
    private Tasks(){}
    static JSONArray rows(Context c) throws JSONException {
        return new JSONArray(c.getSharedPreferences("tasks",0).getString("rows","[]"));
    }
    static void save(Context c,JSONArray rows){
        c.getSharedPreferences("tasks",0).edit().putString("rows",rows.toString()).apply();
    }
    static JSONObject row(String text) throws JSONException {
        return new JSONObject().put("id",UUID.randomUUID().toString()).put("text",text).put("done",false);
    }
    static synchronized void add(Context c,String text) throws JSONException {
        JSONArray a=rows(c);a.put(row(text));save(c,a);
    }
    static synchronized String pending(Context c){
        try {
            JSONArray a=rows(c);StringBuilder result=new StringBuilder();
            for(int i=0;i<a.length();i++){JSONObject r=a.getJSONObject(i);if(!r.optBoolean("done"))result.append(r.getString("text")).append(". ");}
            return result.toString().trim();
        } catch(JSONException e){return "";}
    }
    // Apply only explicit edits. A background voice addition survives an open page's edits.
    static synchronized JSONArray apply(Context c,JSONObject update) throws JSONException {
        LinkedHashMap<String,JSONObject> byId=new LinkedHashMap<>();
        JSONArray current=rows(c);
        for(int i=0;i<current.length();i++){JSONObject r=current.getJSONObject(i);byId.put(r.getString("id"),r);}
        JSONArray removed=update.optJSONArray("remove"),edits=update.optJSONArray("put");
        if(removed!=null)for(int i=0;i<removed.length();i++)byId.remove(removed.getString(i));
        if(edits!=null)for(int i=0;i<edits.length();i++){
            JSONObject r=edits.getJSONObject(i);String id=r.getString("id"),text=r.getString("text");
            if(id.length()<=128&&!text.trim().isEmpty()&&text.length()<=10000)byId.put(id,new JSONObject().put("id",id).put("text",text).put("done",r.optBoolean("done")));
        }
        JSONArray result=new JSONArray(byId.values());if(removed!=null||edits!=null)save(c,result);return result;
    }
}
