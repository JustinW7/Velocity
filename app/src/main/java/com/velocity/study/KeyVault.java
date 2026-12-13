package com.velocity.study;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import android.webkit.WebView;
import androidx.webkit.WebViewCompat;
import androidx.webkit.WebViewFeature;
import org.json.JSONObject;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.util.Collections;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

final class KeyVault {
    private static final String ORIGIN = "https://appassets.androidplatform.net";
    private static final String ALIAS = "velocity.youtube.key.v1";
    private static final String PREF = "velocity_key_vault";
    private static SecretKey key() throws Exception {
        KeyStore ks = KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);
        if (ks.containsAlias(ALIAS)) return (SecretKey)ks.getKey(ALIAS, null);
        KeyGenerator kg = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        kg.init(new KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256).build());
        return kg.generateKey();
    }
    private static String read(SharedPreferences p) throws Exception {
        String data=p.getString("ciphertext",null), iv=p.getString("iv",null);
        if(data==null && iv==null) return "";
        if(data==null || iv==null) throw new IllegalStateException();
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE,key(),new GCMParameterSpec(128,Base64.decode(iv,Base64.NO_WRAP)));
        return new String(c.doFinal(Base64.decode(data,Base64.NO_WRAP)),StandardCharsets.UTF_8);
    }
    private static void save(SharedPreferences p,String value) throws Exception {
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE,key());
        String data=Base64.encodeToString(c.doFinal(value.getBytes(StandardCharsets.UTF_8)),Base64.NO_WRAP);
        if(!p.edit().putString("ciphertext",data).putString("iv",Base64.encodeToString(c.getIV(),Base64.NO_WRAP)).commit()) throw new IllegalStateException();
    }
    static void install(Context context,WebView web) {
        if(!WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) return;
        SharedPreferences p=context.getSharedPreferences(PREF,Context.MODE_PRIVATE);
        WebViewCompat.addWebMessageListener(web,"VelocityKeyVault",Collections.singleton(ORIGIN),(view,message,sourceOrigin,isMainFrame,reply)->{
            if(!isMainFrame || !ORIGIN.equals(sourceOrigin.toString())) return;
            JSONObject result=new JSONObject();
            try {
                JSONObject request=new JSONObject(message.getData());
                String op=request.getString("op"), value;
                switch(op){
                    case "load": value=read(p); break;
                    case "save": value=request.getString("key").trim(); if(!value.matches("[A-Za-z0-9_-]{1,256}")) throw new IllegalArgumentException(); save(p,value); break;
                    case "remove": if(!p.edit().clear().commit()) throw new IllegalStateException(); value=""; break;
                    default: throw new IllegalArgumentException();
                }
                result.put("ok",true); result.put("op",op); result.put("key",value);
            } catch(Exception e) { try {result.put("ok",false);}catch(Exception ignored){} }
            reply.postMessage(result.toString());
        });
    }
}
