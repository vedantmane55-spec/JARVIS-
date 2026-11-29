package in.vedyya.ultron;
import android.app.*;
import android.content.*;
import android.media.*;
import android.net.Uri;
import android.os.*;
import java.io.*;
import java.util.*;
public class Wake extends Service {
    volatile boolean active;
    Thread thread;
    VoiceCommand commands;
    PowerManager.WakeLock cpu;
    NotificationManager notices;
    static final String SERVICE="wake-service", ALERT="wake-detected";
    void status(String s){getSharedPreferences("wake",0).edit().putString("status",s).apply();}
    @Override public void onCreate(){super.onCreate();commands=new VoiceCommand(this);
        cpu=getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"Ultron:voice-listener");
        notices=getSystemService(NotificationManager.class);
        notices.createNotificationChannel(new NotificationChannel(SERVICE,"Wake listener",NotificationManager.IMPORTANCE_LOW));
        notices.createNotificationChannel(new NotificationChannel(ALERT,"Wake phrase detected",NotificationManager.IMPORTANCE_HIGH));}
    @Override public int onStartCommand(Intent intent,int flags,int id){
        PendingIntent home=PendingIntent.getActivity(this,0,new Intent(this,Home.class),PendingIntent.FLAG_IMMUTABLE);
        startForeground(1,new Notification.Builder(this,SERVICE).setContentTitle("Ultron microphone active").setSmallIcon(android.R.drawable.ic_btn_speak_now).setContentIntent(home).setOngoing(true).build());
        if(thread!=null&&thread.isAlive()){status("Stop listening before starting another session.");return START_NOT_STICKY;}
        if(!cpu.isHeld())cpu.acquire();
        active=true;boolean train=intent!=null&&"train".equals(intent.getAction());
        thread=new Thread(()->listen(train,id));thread.start();return START_NOT_STICKY;
    }
    void listen(boolean train,int id){
        AudioRecord mic=null;
        try{
            List<double[]> template=new ArrayList<>();
            if(!train){try(DataInputStream in=new DataInputStream(openFileInput("phrase"))){int count=in.readInt();
                for(int i=0;i<count;i++){double[] frame=new double[Phrase.frequencies.length];for(int k=0;k<frame.length;k++)frame[k]=in.readDouble();template.add(frame);}
            }}
            int buffer=AudioRecord.getMinBufferSize(16000,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT);
            mic=new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION,16000,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT,Math.max(buffer,3200));
            mic.startRecording();status(train?"Say Hey Ultron once, then pause.":"Listening for your phrase.");
            short[] samples=new short[320];List<double[]> segment=new ArrayList<>();int quiet=0;long start=SystemClock.elapsedRealtime(),last=0;double noise=90;
            while(active){
                if(train&&SystemClock.elapsedRealtime()-start>15000){status("No clear phrase. Tap Record to retry.");break;}
                int filled=0;while(active&&filled<samples.length){int n=mic.read(samples,filled,samples.length-filled);if(n<=0)throw new IOException("Microphone unavailable");filled+=n;}
                if(!active)break;
                double energy=0;for(short s:samples)energy+=(double)s*s;
                double rms=Math.sqrt(energy/samples.length);boolean voiced=rms>Math.max(140,noise*2.5);
                if(!voiced&&segment.isEmpty()){noise=.97*noise+.03*rms;continue;}
                quiet=voiced?0:quiet+1;segment.add(Phrase.features(samples));
                if(quiet<12&&segment.size()<130)continue;
                if(quiet>0)segment.subList(Math.max(0,segment.size()-quiet),segment.size()).clear();
                if(segment.size()>=15&&segment.size()<=110){
                    if(train){
                        try(DataOutputStream out=new DataOutputStream(openFileOutput("phrase",MODE_PRIVATE))){out.writeInt(segment.size());for(double[] frame:segment)for(double v:frame)out.writeDouble(v);}
                        status("Phrase saved. Tap Start listening.");break;
                    }
                    if(SystemClock.elapsedRealtime()-last>4000&&Phrase.matches(segment,template)){mic.stop();
                        commands.capture();
                        if(!active)break;
                        mic.startRecording();last=SystemClock.elapsedRealtime();}
                }segment.clear();quiet=0;
            }
        }catch(FileNotFoundException e){status("Record your wake phrase first.");}
         catch(Exception e){status("Listener stopped: "+e.getMessage());}
        finally{if(mic!=null){try{mic.stop();}catch(Exception ignored){}mic.release();}stopSelfResult(id);}
    }
    void alert(){
        Intent open=new Intent(Intent.ACTION_VIEW,Uri.parse("https://vedyya-ultron.robustdecor17.chatgpt.site/"));
        PendingIntent tap=PendingIntent.getActivity(this,1,open,PendingIntent.FLAG_IMMUTABLE);
        notices.notify(2,new Notification.Builder(this,ALERT).setSmallIcon(android.R.drawable.ic_btn_speak_now).setContentTitle("Hey Ultron").setContentText("Tap to open your assistant").setAutoCancel(true).setContentIntent(tap).build());
    }
    @Override public void onDestroy(){active=false;commands.close();if(cpu.isHeld())cpu.release();super.onDestroy();}
    public IBinder onBind(Intent i){return null;}
}
