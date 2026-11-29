package in.vedyya.ultron;
import android.app.*;
import android.content.*;
import android.os.*;
import android.net.Uri;
import android.provider.Settings;
import android.widget.*;
import java.util.*;
public class Morning extends BroadcastReceiver {
    static final String RUN="in.vedyya.ultron.MORNING";
    static SharedPreferences prefs(Context c){return c.getSharedPreferences("morning",0);}
    static boolean allowed(Context c){return Build.VERSION.SDK_INT<31||c.getSystemService(AlarmManager.class).canScheduleExactAlarms();}
    static PendingIntent alarm(Context c){return PendingIntent.getBroadcast(c,4,new Intent(c,Morning.class).setAction(RUN),PendingIntent.FLAG_IMMUTABLE);}
    static void schedule(Context c){
        AlarmManager manager=c.getSystemService(AlarmManager.class);manager.cancel(alarm(c));
        SharedPreferences p=prefs(c);if(!p.getBoolean("enabled",false)||!allowed(c))return;
        Calendar when=Calendar.getInstance();when.set(Calendar.HOUR_OF_DAY,p.getInt("hour",8));when.set(Calendar.MINUTE,p.getInt("minute",0));when.set(Calendar.SECOND,0);when.set(Calendar.MILLISECOND,0);
        if(when.getTimeInMillis()<=System.currentTimeMillis())when.add(Calendar.DATE,1);
        manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,when.getTimeInMillis(),alarm(c));
    }
    public void onReceive(Context c,Intent i){
        if(RUN.equals(i.getAction())&&prefs(c).getBoolean("enabled",false))c.startForegroundService(new Intent(c,ReadAloud.class));
        schedule(c);
    }
    static void controls(Activity a,LinearLayout panel){
        SharedPreferences p=prefs(a);TextView title=new TextView(a);title.setText("Morning briefing");title.setTextSize(22);panel.addView(title);
        TextView tip=new TextView(a);tip.setText("Write the tasks you want to hear every morning, or share text from another app. Save a time, then try Read now to check your voice and media volume.");panel.addView(tip);
        EditText message=new EditText(a);message.setHint("Tasks to read aloud");message.setMinLines(2);message.setMaxLines(6);
        String shared=Intent.ACTION_SEND.equals(a.getIntent().getAction())?a.getIntent().getStringExtra(Intent.EXTRA_TEXT):null;
        message.setText(shared==null?p.getString("text",""):shared);panel.addView(message);
        Spinner lang=new Spinner(a);String[] languages={"English (India)","Marathi","Hindi"};lang.setAdapter(new ArrayAdapter<String>(a,android.R.layout.simple_spinner_dropdown_item,languages));lang.setSelection(p.getInt("language",0));panel.addView(lang);
        int[] time={p.getInt("hour",8),p.getInt("minute",0)};Button clock=new Button(a);panel.addView(clock);
        Runnable display=()->clock.setText(String.format(Locale.ROOT,"Daily time · %02d:%02d",time[0],time[1]));display.run();
        clock.setOnClickListener(v->new TimePickerDialog(a,(picker,h,m)->{time[0]=h;time[1]=m;display.run();},time[0],time[1],true).show());
        TextView status=new TextView(a);status.setText(p.getBoolean("enabled",false)?(allowed(a)?"Daily briefing enabled":"Allow exact alarms for the daily briefing"):"Daily briefing off");
        for(String text:new String[]{"Save daily briefing","Read now","Turn off briefing","Open Ultron assistant"}){
            Button b=new Button(a);b.setText(text);panel.addView(b);
            b.setOnClickListener(v->{
                if(text.startsWith("Open")){a.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://vedyya-ultron.robustdecor17.chatgpt.site/")));return;}
                if(text.startsWith("Turn")){p.edit().putBoolean("enabled",false).apply();schedule(a);status.setText("Daily briefing off");return;}
                p.edit().putString("text",message.getText().toString()).putInt("language",lang.getSelectedItemPosition()).apply();
                if(text.equals("Read now")){a.startForegroundService(new Intent(a,ReadAloud.class));return;}
                p.edit().putInt("hour",time[0]).putInt("minute",time[1]).putBoolean("enabled",true).apply();
                if(!allowed(a)){status.setText("Allow Alarms & reminders, then return.");a.startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,Uri.parse("package:"+a.getPackageName())));return;}
                schedule(a);status.setText("Daily briefing saved · "+String.format(Locale.ROOT,"%02d:%02d",time[0],time[1]));
            });
        }panel.addView(status);
    }
}
