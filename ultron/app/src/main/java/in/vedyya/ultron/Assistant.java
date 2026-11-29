package in.vedyya.ultron;

import android.app.*;
import android.os.Bundle;
import android.net.Uri;
import android.webkit.*;
import android.widget.Toast;
import androidx.webkit.*;
import org.json.*;
import java.io.*;
import java.util.*;

public class Assistant extends Activity {
    static final String SITE="https://vedyya-ultron.robustdecor17.chatgpt.site";
    WebView web;
    String injected;
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        web=new WebView(this);setContentView(web);
        WebSettings settings=web.getSettings();settings.setJavaScriptEnabled(true);settings.setDomStorageEnabled(true);settings.setAllowFileAccess(false);settings.setAllowContentAccess(false);
        if(!WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)){
            Toast.makeText(this,"Update Android System WebView to sync tasks.",Toast.LENGTH_LONG).show();finish();return;
        }
        WebViewCompat.addWebMessageListener(web,"UltronTasks",Collections.singleton(SITE),(view,msg,origin,main,reply)->{
            if(!main||!SITE.equals(origin.toString()))return;
            try{reply.postMessage(Tasks.apply(this,new JSONObject(msg.getData())).toString());}
            catch(Exception e){Toast.makeText(this,"Task sync failed",Toast.LENGTH_SHORT).show();}
        });
        try(Scanner input=new Scanner(getAssets().open("sync.js"),"UTF-8")){injected=input.useDelimiter("\\A").next();}
        catch(IOException e){throw new IllegalStateException(e);}
        web.setWebViewClient(new WebViewClient(){
            @Override public void onPageFinished(WebView view,String url){if(SITE.equals(Uri.parse(url).getScheme()+"://"+Uri.parse(url).getAuthority()))view.evaluateJavascript(injected,null);}
        });
        web.loadUrl(SITE+"/");
    }
    @Override public void onBackPressed(){if(web.canGoBack())web.goBack();else super.onBackPressed();}
    @Override public void onDestroy(){web.destroy();super.onDestroy();}
}
