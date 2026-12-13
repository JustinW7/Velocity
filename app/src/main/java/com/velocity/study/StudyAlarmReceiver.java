package com.velocity.study;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.Vibrator;
import android.os.VibrationEffect;

/** One alarm per practice timer; stored separately from WebView data. */
public class StudyAlarmReceiver extends BroadcastReceiver {
 private static final String PREF="velocity_study_alarms";
 private static boolean valid(String key){return key!=null&&key.matches("(daily|mock):(QA|DILR|VARC)");}
 private static SharedPreferences prefs(Context c){return c.getSharedPreferences(PREF,Context.MODE_PRIVATE);}
 private static PendingIntent intent(Context c,String key,long end,boolean vibrate){Intent i=new Intent(c,StudyAlarmReceiver.class).setAction("com.velocity.study.ALARM."+key).putExtra("key",key).putExtra("end",end).putExtra("vibrate",vibrate);return PendingIntent.getBroadcast(c,key.hashCode(),i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);}
 static synchronized void schedule(Context c,String key,long end,boolean vibrate){
  if(!valid(key))return;SharedPreferences p=prefs(c);AlarmManager a=(AlarmManager)c.getSystemService(Context.ALARM_SERVICE);if(a==null)return;
  long prior=p.getLong(key,0);boolean old=p.getBoolean(key+".v",false);boolean exact=Build.VERSION.SDK_INT<31||a.canScheduleExactAlarms();
  if(end==prior&&old==vibrate&&p.getBoolean(key+".exact",false)==exact)return;
  PendingIntent pi=intent(c,key,end,vibrate);a.cancel(pi);p.edit().putLong(key,end).putBoolean(key+".v",vibrate).putBoolean(key+".exact",exact).commit();
  if(end<=0||p.getLong(key+".fired",0)==end)return;
  try{if(exact)a.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,end,pi);else a.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,end,pi);}catch(SecurityException e){a.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,end,pi);}
 }
 static synchronized boolean claim(Context c,String key,long end){if(!valid(key)||end<=0||end>System.currentTimeMillis()+1000)return false;SharedPreferences p=prefs(c);if(p.getLong(key+".fired",0)==end)return false;p.edit().putLong(key+".fired",end).commit();return true;}
 static void fire(Context c,String key,long end,boolean vibrate){if(claim(c,key,end))new Handler(Looper.getMainLooper()).post(()->sound(c.getApplicationContext(),vibrate,null));}
 @Override public void onReceive(Context c,Intent i){String key=i.getStringExtra("key");long end=i.getLongExtra("end",0);if(!valid(key)||prefs(c).getLong(key,0)!=end||!claim(c,key,end))return;PendingResult pending=goAsync();sound(c.getApplicationContext(),i.getBooleanExtra("vibrate",false),pending);}
 private static void sound(Context c,boolean vibrate,PendingResult pending){
  Ringtone ring=null;try{if(vibrate){Vibrator v=(Vibrator)c.getSystemService(Context.VIBRATOR_SERVICE);if(v!=null&&v.hasVibrator()){if(Build.VERSION.SDK_INT>=26)v.vibrate(VibrationEffect.createOneShot(10000,VibrationEffect.DEFAULT_AMPLITUDE));else v.vibrate(10000);}}else{ring=RingtoneManager.getRingtone(c,RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM));if(ring!=null){ring.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());if(Build.VERSION.SDK_INT>=28)ring.setLooping(true);ring.play();}}}catch(Exception ignored){}
  final Ringtone r=ring;new Handler(Looper.getMainLooper()).postDelayed(()->{try{if(r!=null)r.stop();}finally{if(pending!=null)pending.finish();}},9500);
 }
}
