package in.vedyya.ultron;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.widget.Toast;

public final class BrowserSync extends Service {
    private TaskServer server;
    private final LocalBinder binder=new LocalBinder();
    public final class LocalBinder extends Binder { BrowserSync service(){return BrowserSync.this;} }
    static void open(Activity a){
        Intent i=new Intent(a,BrowserSync.class);
        a.startForegroundService(i);
        ServiceConnection conn=new ServiceConnection(){
            public void onServiceConnected(ComponentName name,IBinder token){
                BrowserSync s=((LocalBinder)token).service();
                new Thread(()->{
                    String address=null;
                    try{address=s.startServer();}catch(Exception ignored){}
                    final String url=address;
                    a.runOnUiThread(()->{
                        try{
                            if(!a.isFinishing()&&!a.isDestroyed()){
                                if(url==null){Toast.makeText(a,"Could not start browser sync. Try opening it again.",Toast.LENGTH_LONG).show();return;}
                                Intent open=new Intent(Intent.ACTION_VIEW,Uri.parse(url));
                                try{open.setPackage("com.android.chrome");a.startActivity(open);}
                                catch(ActivityNotFoundException e){open.setPackage(null);a.startActivity(open);}
                            }
                        }finally{a.unbindService(this);}
                    });
                }).start();
            }
            public void onServiceDisconnected(ComponentName name){}
        };
        a.bindService(i,conn,BIND_AUTO_CREATE);
    }
    synchronized String startServer() throws java.io.IOException{
        if(server==null){
            TaskServer fresh=new TaskServer(this);fresh.start(5000,false);server=fresh;
        }
        return server.address();
    }
    public void onCreate(){
        super.onCreate();
        NotificationManager nm=getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("browser-sync","Chrome task sync",NotificationManager.IMPORTANCE_LOW));
        PendingIntent home=PendingIntent.getActivity(this,22,new Intent(this,Home.class),PendingIntent.FLAG_IMMUTABLE);
        PendingIntent stop=PendingIntent.getService(this,24,new Intent(this,BrowserSync.class).setAction("stop"),PendingIntent.FLAG_IMMUTABLE);
        startForeground(12,new Notification.Builder(this,"browser-sync").setSmallIcon(android.R.drawable.ic_popup_sync).setContentTitle("Ultron browser sync").setContentText("Sharing tasks with your local browser tab").setContentIntent(home).addAction(0,"Stop",stop).build());
    }
    public int onStartCommand(Intent i,int flags,int id){if(i!=null&&"stop".equals(i.getAction()))stopSelf();return START_NOT_STICKY;}
    public IBinder onBind(Intent i){return binder;}
    public synchronized void onDestroy(){if(server!=null){server.stop();server=null;}super.onDestroy();}
}
