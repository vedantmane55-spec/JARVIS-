package in.vedyya.ultron;
import android.app.*;
import android.content.*;
import android.security.keystore.*;
import android.util.Base64;
import android.widget.*;
import java.security.KeyStore;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import java.nio.charset.StandardCharsets;

final class AiKey {
    static final String ALIAS="ultron-voice-gemini";
    static SecretKey secret() throws Exception {
        KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
        if(ks.containsAlias(ALIAS))return (SecretKey)ks.getKey(ALIAS,null);
        KeyGenerator gen=KeyGenerator.getInstance("AES","AndroidKeyStore");
        gen.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());
        return gen.generateKey();
    }
    static String read(Context c) throws Exception {
        SharedPreferences s=c.getSharedPreferences("voiceAi",0);
        if(!s.contains("data"))return "";
        Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE,secret(),new GCMParameterSpec(128,Base64.decode(s.getString("iv",""),Base64.NO_WRAP)));
        return new String(cipher.doFinal(Base64.decode(s.getString("data",""),Base64.NO_WRAP)),StandardCharsets.UTF_8);
    }
    static void controls(Activity a,LinearLayout panel){
        Button b=new Button(a);b.setText("AI answers · Gemini key");panel.addView(b);
        b.setOnClickListener(v->{
            EditText field=new EditText(a);field.setSingleLine(true);field.setInputType(129);field.setHint("Paste Gemini API key");field.setSaveEnabled(false);
            new AlertDialog.Builder(a).setTitle("AI answers").setMessage("Save your key once. General questions and recent follow-ups are sent to Google for spoken answers.")
              .setView(field).setNegativeButton("Cancel",null).setNeutralButton("Remove key",(d,n)->a.getSharedPreferences("voiceAi",0).edit().clear().apply())
              .setPositiveButton("Save",(d,n)->{String value=field.getText().toString().trim();
                if(value.isEmpty())return;
                try{Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.ENCRYPT_MODE,secret());
                    String data=Base64.encodeToString(cipher.doFinal(value.getBytes(StandardCharsets.UTF_8)),Base64.NO_WRAP);
                    a.getSharedPreferences("voiceAi",0).edit().putString("iv",Base64.encodeToString(cipher.getIV(),Base64.NO_WRAP)).putString("data",data).apply();
                    Toast.makeText(a,"AI key saved",Toast.LENGTH_SHORT).show();
                }catch(Exception e){Toast.makeText(a,"Key could not be saved",Toast.LENGTH_LONG).show();}
              }).show();
        });
    }
}
