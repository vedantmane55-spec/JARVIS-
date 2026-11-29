package in.vedyya.ultron;
import android.content.Context;
import org.json.*;
import javax.net.ssl.HttpsURLConnection;
import java.net.URL;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

final class GeminiAnswers {
    private String model="";
    private final List<JSONObject> history=new ArrayList<>();
    static JSONObject turn(String role,String text) throws JSONException{
        return new JSONObject().put("role",role).put("parts",new JSONArray().put(new JSONObject().put("text",text)));
    }
    static JSONObject body(List<JSONObject> history,String question,String language)throws JSONException{
        JSONArray contents=new JSONArray(history).put(turn("user",question));
        return new JSONObject().put("contents",contents).put("systemInstruction",new JSONObject().put("parts",new JSONArray().put(new JSONObject().put("text","You are Ultron, a spoken assistant. Answer the question directly in simple "+language+" unless the user requests another language. Use natural sentences for speech. For follow-ups, use the conversation. Be clear when unsure or when current information needs verification. You have no connected actions in this conversation."))));
    }
    static String extract(JSONObject response) throws JSONException{
        JSONArray parts=response.getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts");
        StringBuilder text=new StringBuilder();
        for(int i=0;i<parts.length();i++){JSONObject part=parts.getJSONObject(i);if(!part.optBoolean("thought"))text.append(part.optString("text",""));}
        return text.toString().trim();
    }
    JSONObject request(String path,String key,JSONObject body)throws Exception{
        HttpsURLConnection conn=(HttpsURLConnection)new URL("https://generativelanguage.googleapis.com/v1beta/"+path).openConnection();
        try{conn.setInstanceFollowRedirects(false);conn.setConnectTimeout(6000);conn.setReadTimeout(18000);
            conn.setRequestProperty("x-goog-api-key",key);
            if(body!=null){conn.setRequestMethod("POST");conn.setDoOutput(true);conn.setRequestProperty("Content-Type","application/json");try(OutputStream out=conn.getOutputStream()){out.write(body.toString().getBytes(StandardCharsets.UTF_8));}}
            int code=conn.getResponseCode();
            if(code!=200)throw new IOException("HTTP "+code);
            try(Scanner s=new Scanner(conn.getInputStream(),"UTF-8")){return new JSONObject(s.useDelimiter("\\A").next());}
        }finally{conn.disconnect();}
    }
    synchronized String answer(Context c,String question,String language){
        try{
            String key=AiKey.read(c);
            if(key.isEmpty())return "Open Ultron and save your Gemini key under AI answers.";
            if(model.isEmpty()){
                JSONArray models=request("models?pageSize=100",key,null).getJSONArray("models");
                List<String> candidates=new ArrayList<>();
                for(int i=0;i<models.length();i++){JSONObject m=models.getJSONObject(i);String id=m.getString("name");
                    if(id.matches("models/gemini-[0-9.]+-flash")&&m.optString("supportedGenerationMethods").contains("generateContent"))candidates.add(id);}
                if(candidates.isEmpty())return "No compatible Gemini Flash model is available for this key.";
                Collections.sort(candidates);model=candidates.get(candidates.size()-1);
            }
            String reply=extract(request(model+":generateContent",key,body(history,question,language)));
            if(reply.isEmpty())return "No spoken answer was returned. Try rephrasing the question.";
            history.add(turn("user",question));history.add(turn("model",reply));while(history.size()>6)history.remove(0);
            return reply;
        }catch(IOException e){
            if("HTTP 429".equals(e.getMessage()))return "Gemini quota reached. Try again later.";
            if("HTTP 403".equals(e.getMessage())||"HTTP 400".equals(e.getMessage()))return "Check your Gemini API key and access.";
            model="";return "Could not reach Gemini. Check your internet connection and try again.";
        }catch(Exception e){return "Could not get an AI answer. Check your Gemini key and try again.";}
    }
}
