package in.vedyya.ultron;
import android.app.*;
import android.content.*;
import android.os.*;
import android.speech.tts.*;
import java.util.*;
import java.text.DateFormat;
public class ReadAloud extends Service {
    TextToSpeech voice; PowerManager.WakeLock lock;Handler main=new Handler(Looper.getMainLooper());
    Notification.Builder notice(String line){return new Notification.Builder(this,"briefing").setSmallIcon(android.R.drawable.ic_lock_idle_alarm).setContentTitle("Ultron morning briefing").setContentText(line);}
    public void onCreate(){super.onCreate();getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel("briefing","Spoken briefing",NotificationManager.IMPORTANCE_LOW));}
    public int onStartCommand(Intent i,int flags,int id){
        startForeground(7,notice("Reading your daily briefing").build());
        if(voice!=null)return START_NOT_STICKY;
        lock=getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"Ultron:briefing");lock.acquire(180000);
        main.postDelayed(()->stopSelf(),175000);
        voice=new TextToSpeech(this,result->main.post(()->read(result)));return START_NOT_STICKY;
    }
    void read(int result){
        if(voice==null)return;
        if(result!=TextToSpeech.SUCCESS){failed("Speech engine unavailable");return;}
        int lang=Morning.prefs(this).getInt("language",0);
        Locale locale=new Locale(new String[]{"en","mr","hi"}[lang],"IN");
        if(voice.setLanguage(locale)<0){failed("Install the selected voice in Android speech settings");return;}
        String tasks=(Tasks.pending(this)+" "+Morning.prefs(this).getString("text","")).trim();
        String words=new String[]{"Good morning. ","शुभ सकाळ. ","सुप्रभात। "}[lang]+DateFormat.getDateInstance(DateFormat.FULL,locale).format(new Date())+". "+(tasks.isEmpty()?new String[]{"No tasks saved.","आज कोणतेही काम नोंदवलेले नाही.","आज कोई काम दर्ज नहीं है।"}[lang]:tasks);
        voice.setOnUtteranceProgressListener(new UtteranceProgressListener(){public void onStart(String id){}public void onDone(String id){if(id.equals("last"))stopSelf();}public void onError(String id){main.post(()->failed("Speech playback failed"));}});
        for(int offset=0;offset<words.length();){
            int end=Math.min(words.length(),offset+3000);
            if(end<words.length()&&Character.isHighSurrogate(words.charAt(end-1)))end--;
            if(voice.speak(words.substring(offset,end),TextToSpeech.QUEUE_ADD,null,end==words.length()?"last":"part"+offset)==TextToSpeech.ERROR){failed("Speech playback failed");return;}offset=end;
        }
    }
    void failed(String text){getSystemService(NotificationManager.class).notify(8,notice(text).build());stopSelf();}
    public void onDestroy(){main.removeCallbacksAndMessages(null);if(voice!=null){voice.stop();voice.shutdown();voice=null;}if(lock!=null&&lock.isHeld())lock.release();super.onDestroy();}
    public IBinder onBind(Intent i){return null;}
}
