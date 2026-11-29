package in.vedyya.ultron;

import android.content.*;
import android.os.*;
import android.media.*;
import android.speech.*;
import android.speech.tts.*;
import java.util.*;
import java.util.concurrent.*;

final class VoiceCommand {
    private final GeminiAnswers ai=new GeminiAnswers();
    private final Wake host;
    private final Handler main=new Handler(Looper.getMainLooper());
    private SpeechRecognizer recognizer;
    private TextToSpeech speaker;
    private ToneGenerator tone;
    private CountDownLatch waiting;
    private int session;
    VoiceCommand(Wake host){this.host=host;}
    // The AudioRecord worker pauses until the recognizer and spoken reply release audio.
    void capture() throws InterruptedException {
        CountDownLatch latch=new CountDownLatch(1);
        main.post(()->{
            if(!host.active){latch.countDown();return;}
            waiting=latch;
            int current=++session;
            try{begin(current);}catch(RuntimeException e){host.status("Speech provider unavailable");finish(current);}
        });
        if(!latch.await(120,TimeUnit.SECONDS))main.post(()->{if(waiting==latch)finish(session);});
    }
    private void begin(int current){
        if(!SpeechRecognizer.isRecognitionAvailable(host)){host.status("Enable an Android speech recognition provider.");finish(current);return;}
        host.status("Wake detected. Speak after the tone.");
        recognizer=SpeechRecognizer.createSpeechRecognizer(host);
        recognizer.setRecognitionListener(new RecognitionListener(){
            public void onReadyForSpeech(Bundle b){if(current!=session)return;try{tone=new ToneGenerator(AudioManager.STREAM_MUSIC,65);tone.startTone(ToneGenerator.TONE_PROP_BEEP,100);}catch(RuntimeException ignored){}}
            public void onResults(Bundle b){
                if(current!=session)return;
                ArrayList<String> results=b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if(results==null||results.isEmpty()){finish(current);return;}
                releaseRecognizer();
                String question=results.get(0),local=interpret(question);
                if(local!=null){reply(current,local);return;}
                String language=locale().getDisplayLanguage(Locale.ENGLISH);
                host.status("Thinking…");
                new Thread(()->{
                    String answer=ai.answer(host,question,language);
                    main.post(()->{if(session==current&&host.active)reply(current,answer);});
                },"Ultron answers").start();
            }
            public void onError(int error){if(current==session){host.status("Voice recognition "+error+". Say the wake phrase to retry.");finish(current);}}
            public void onBeginningOfSpeech(){} public void onRmsChanged(float n){} public void onBufferReceived(byte[] b){}
            public void onEndOfSpeech(){} public void onPartialResults(Bundle b){} public void onEvent(int n,Bundle b){}
        });
        Intent listen=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        listen.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        listen.putExtra(RecognizerIntent.EXTRA_LANGUAGE,locale().toLanguageTag());
        recognizer.startListening(listen);
        main.postDelayed(()->{if(session==current&&recognizer!=null)finish(current);},16000);
    }
    private Locale locale(){int idx=Morning.prefs(host).getInt("language",0);return new Locale(new String[]{"en","mr","hi"}[idx],"IN");}
    private String interpret(String heard){
        String q=heard.trim().replaceAll("[.!?।]+$","").trim();
        String lc=q.toLowerCase(Locale.ROOT);
        for(String prefix:new String[]{"add task ","add a task ","task ","काम जोडा ","टास्क जोडा ","नया काम ","टास्क जोड़ो "}){
            if(lc.startsWith(prefix)&&q.length()>prefix.length()){
                try{Tasks.add(host,q.substring(prefix.length()).trim());return "Task saved. "+q.substring(prefix.length());}catch(Exception e){return "Could not save task.";}
            }
        }
        if(lc.matches("(what time is it|what is the time|what.s the time|current time|time|किती वाजले( आहेत)?|कितने बजे हैं)"))return java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT,locale()).format(new Date());
        if(lc.matches("(read( my)? tasks|show( my)? tasks|my tasks|morning briefing|briefing|काम वाच|माझी कामे सांग|मेरे काम बताओ|ब्रीफिंग)")){
            String tasks=(Tasks.pending(host)+" "+Morning.prefs(host).getString("text","")).trim();return tasks.isEmpty()?"All tasks clear.":tasks;
        }
        return null;
    }
    private void reply(int current,String text){
        host.status(text);
        speaker=new TextToSpeech(host,result->main.post(()->{
            if(current!=session||speaker==null)return;
            if(result!=TextToSpeech.SUCCESS){finish(current);return;}
            if(speaker.setLanguage(locale())<0)speaker.setLanguage(Locale.ENGLISH);
            speaker.setOnUtteranceProgressListener(new UtteranceProgressListener(){
                public void onStart(String id){}public void onDone(String id){main.post(()->finish(current));}public void onError(String id){main.post(()->finish(current));}
            });
            int max=Math.min(TextToSpeech.getMaxSpeechInputLength(),text.length());
            if(speaker.speak(text.substring(0,max),TextToSpeech.QUEUE_FLUSH,null,"reply")==TextToSpeech.ERROR)finish(current);
        }));
    }
    private void releaseRecognizer(){if(recognizer!=null){SpeechRecognizer r=recognizer;recognizer=null;r.destroy();}}
    private void finish(int current){
        if(current!=session)return;++session;
        releaseRecognizer();if(speaker!=null){speaker.stop();speaker.shutdown();speaker=null;}
        if(tone!=null){tone.release();tone=null;}
        if(waiting!=null){waiting.countDown();waiting=null;}
    }
    void close(){finish(session);}
}
