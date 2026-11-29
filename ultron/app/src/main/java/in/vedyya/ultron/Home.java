package in.vedyya.ultron;
import android.Manifest;
import android.app.Activity;
import android.os.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.widget.*;
public class Home extends Activity {
    TextView status;
    Handler ui=new Handler(Looper.getMainLooper());
    Runnable refresh=new Runnable(){ public void run(){
        status.setText(getSharedPreferences("wake",0).getString("status","Record your wake phrase first."));
        ui.postDelayed(this,500);
    }};
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        LinearLayout layout=new LinearLayout(this);layout.setOrientation(1);layout.setPadding(32,72,32,32);
        TextView instructions=new TextView(this);instructions.setText("Ultron Wake\n\nRecord “Hey Ultron” in a quiet room. Tap Start, then lock the screen. After the tone, ask a question such as “What is DNS?” or say “read tasks”. Wake matching runs on your phone. Commands use your Android speech provider.");
        layout.addView(instructions);status=new TextView(this);layout.addView(status);
        for(String label:new String[]{"Record wake phrase","Start listening","Stop listening"}){
            Button button=new Button(this);button.setText(label);layout.addView(button);
            button.setOnClickListener(v->{
                if(label.equals("Stop listening")){stopService(new Intent(this,Wake.class));getSharedPreferences("wake",0).edit().putString("status","Listener stopped.").apply();return;}
                if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED ||
                  (Build.VERSION.SDK_INT>=33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)){
                    requestPermissions(Build.VERSION.SDK_INT>=33?new String[]{Manifest.permission.RECORD_AUDIO,Manifest.permission.POST_NOTIFICATIONS}:new String[]{Manifest.permission.RECORD_AUDIO},1);return;
                }
                startForegroundService(new Intent(this,Wake.class).setAction(label.startsWith("Record")?"train":"listen"));
            });
        }
        AiKey.controls(this,layout);
        Button browser=new Button(this);browser.setText("Open synced tasks in Chrome");layout.addView(browser);
        browser.setOnClickListener(v->BrowserSync.open(this));
        Button stopSync=new Button(this);stopSync.setText("Stop browser sync");layout.addView(stopSync);
        stopSync.setOnClickListener(v->stopService(new Intent(this,BrowserSync.class)));
        Morning.controls(this,layout);
        ScrollView scroll=new ScrollView(this);scroll.addView(layout);setContentView(scroll);
    }
    @Override protected void onResume(){super.onResume();ui.post(refresh);}
    @Override protected void onPause(){ui.removeCallbacks(refresh);super.onPause();}
}
