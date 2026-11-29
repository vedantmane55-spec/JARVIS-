package in.vedyya.ultron;
import android.content.Context;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import org.junit.*;
import org.junit.runner.RunWith;
import org.json.*;
import java.net.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class) @Config(sdk=29)
public class BrowserSyncTest {
    Context ctx;TaskServer server;String auth;
    @Before public void start() throws Exception{
        ctx=RuntimeEnvironment.getApplication();server=new TaskServer(ctx);server.start(5000,false);
        auth="Bearer "+server.address().split("#")[1];
    }
    @After public void stop(){server.stop();}
    HttpURLConnection send(String body,String bearer) throws Exception{
        HttpURLConnection h=(HttpURLConnection)new URL(server.origin()+"/tasks").openConnection();
        h.setConnectTimeout(5000);h.setReadTimeout(5000);if(bearer!=null)h.setRequestProperty("Authorization",bearer);
        if(body!=null){h.setDoOutput(true);h.setRequestMethod("POST");h.setRequestProperty("Content-Type","application/json");
            byte[] bytes=body.getBytes(StandardCharsets.UTF_8);h.setFixedLengthStreamingMode(bytes.length);try(OutputStream out=h.getOutputStream()){out.write(bytes);}}
        return h;
    }
    @Test public void writesFromEitherSideReachOtherSide() throws Exception {
        Tasks.add(ctx,"Voice task");
        HttpURLConnection get=send(null,auth);
        try(java.util.Scanner s=new java.util.Scanner(get.getInputStream(),"UTF-8")){assertTrue(s.useDelimiter("\\A").next().contains("Voice task"));}get.disconnect();
        HttpURLConnection add=send("{\"put\":[{\"id\":\"test1\",\"text\":\"Chrome task\",\"done\":false}]}",auth);assertEquals(200,add.getResponseCode());add.disconnect();
        assertTrue(Tasks.pending(ctx).contains("Chrome task"));assertTrue(Tasks.pending(ctx).contains("Voice task"));
        HttpURLConnection complete=send("{\"put\":[{\"id\":\"test1\",\"text\":\"Chrome task\",\"done\":true}]}",auth);assertEquals(200,complete.getResponseCode());complete.disconnect();assertFalse(Tasks.pending(ctx).contains("Chrome task"));
        HttpURLConnection del=send("{\"remove\":[\"test1\"]}",auth);assertEquals(200,del.getResponseCode());del.disconnect();assertEquals(1,Tasks.rows(ctx).length());
    }
    @Test public void chromeTabReadsAndWritesRealTaskStore() throws Exception {
        Tasks.add(ctx,"Added from Android");File script=new File("../chrome-test.cjs");
        if(!script.exists())script=new File("chrome-test.cjs");
        Process proc=new ProcessBuilder("node",script.getCanonicalPath(),server.address()).inheritIO().start();
        try{assertTrue(proc.waitFor(65,java.util.concurrent.TimeUnit.SECONDS));assertEquals(0,proc.exitValue());}finally{proc.destroyForcibly();}
        assertTrue(Tasks.pending(ctx).contains("Added from Chrome"));assertFalse(Tasks.pending(ctx).contains("Added from Android"));
    }
    @Test public void accessRequiresActiveSession() throws Exception{HttpURLConnection h=send(null,"Bearer wrong");assertEquals(403,h.getResponseCode());h.disconnect();}
}
