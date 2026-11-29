package in.vedyya.ultron;

import android.content.Context;
import fi.iki.elonen.NanoHTTPD;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.*;

final class TaskServer extends NanoHTTPD {
    private final Context app;
    private final String key=UUID.randomUUID().toString()+UUID.randomUUID();
    private final String page;
    TaskServer(Context ctx) throws IOException {
        super("127.0.0.1",0);app=ctx.getApplicationContext();
        try(Scanner s=new Scanner(app.getAssets().open("chrome-tasks.html"),"UTF-8")){page=s.useDelimiter("\\A").next();}
    }
    String origin(){return "http://127.0.0.1:"+getListeningPort();}
    String address(){return origin()+"/#"+key;}
    private Response response(Response.Status s,String mime,String value){
        Response r=newFixedLengthResponse(s,mime,value);
        r.addHeader("Cache-Control","no-store");r.addHeader("Referrer-Policy","no-referrer");
        r.addHeader("X-Content-Type-Options","nosniff");r.addHeader("X-Frame-Options","DENY");
        r.addHeader("Content-Security-Policy","default-src 'none'; script-src 'unsafe-inline'; style-src 'unsafe-inline'; connect-src 'self'; frame-ancestors 'none'; base-uri 'none'; form-action 'none'");
        return r;
    }
    private Response fail(Response.Status s){return response(s,"text/plain",s.getDescription());}
    @Override public Response serve(IHTTPSession req){
        Map<String,String> h=req.getHeaders();
        if(!("127.0.0.1:"+getListeningPort()).equals(h.get("host")))return fail(Response.Status.FORBIDDEN);
        if(req.getMethod()==Method.GET&&"/".equals(req.getUri()))return response(Response.Status.OK,"text/html; charset=utf-8",page);
        if(!"/tasks".equals(req.getUri()))return fail(Response.Status.NOT_FOUND);
        if(!("Bearer "+key).equals(h.get("authorization")))return fail(Response.Status.FORBIDDEN);
        String from=h.get("origin");
        if(from!=null&&!origin().equals(from))return fail(Response.Status.FORBIDDEN);
        try{
            JSONObject change=new JSONObject();
            if(req.getMethod()==Method.POST){
                if(!"application/json".equals(h.get("content-type")))return fail(Response.Status.BAD_REQUEST);
                int length=Integer.parseInt(h.get("content-length"));
                if(length<=0||length>65536)return fail(Response.Status.BAD_REQUEST);
                byte[] bytes=new byte[length];new DataInputStream(req.getInputStream()).readFully(bytes);
                change=new JSONObject(new String(bytes,StandardCharsets.UTF_8));
            }else if(req.getMethod()!=Method.GET)return fail(Response.Status.METHOD_NOT_ALLOWED);
            return response(Response.Status.OK,"application/json",Tasks.apply(app,change).toString());
        }catch(Exception e){return fail(Response.Status.BAD_REQUEST);}
    }
}
