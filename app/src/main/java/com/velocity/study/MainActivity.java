package com.velocity.study;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.FrameLayout;
import android.widget.Toast;
import android.webkit.*;
import androidx.webkit.WebViewAssetLoader;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {
 private WebView web;
 private FrameLayout root;
 private View fullscreen;
 private boolean landscapeMode;
 private WebChromeClient.CustomViewCallback callback;
 private ValueCallback<Uri[]> fileCallback;
 private boolean captureBusy;
 private View portraitOverlay;
 private String pendingCsv;
 private String pendingBackup;
 private void orient(boolean landscape){
  landscapeMode=landscape;
  setRequestedOrientation(landscape?ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE:ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
  if(android.os.Build.VERSION.SDK_INT>=30){WindowInsetsController c=getWindow().getInsetsController();if(c!=null){if(landscape){c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);c.hide(WindowInsets.Type.systemBars());}else c.show(WindowInsets.Type.systemBars());}}
  else getWindow().getDecorView().setSystemUiVisibility(landscape?5894:0);
  root.requestApplyInsets();
 }
 private class Controls {
  @JavascriptInterface public void syncStudyAlarm(String key,long end,boolean vibration){StudyAlarmReceiver.schedule(MainActivity.this,key,end,vibration);}
  @JavascriptInterface public void fireStudyAlarm(String key,long end,boolean vibration){StudyAlarmReceiver.fire(MainActivity.this,key,end,vibration);}
  @JavascriptInterface public void openAlarmSettings(){runOnUiThread(()->{if(android.os.Build.VERSION.SDK_INT>=31){android.app.AlarmManager m=(android.app.AlarmManager)getSystemService(ALARM_SERVICE);if(!m.canScheduleExactAlarms()){try{startActivity(new Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,Uri.parse("package:"+getPackageName())));}catch(Exception e){Toast.makeText(MainActivity.this,"Alarm permission settings unavailable",Toast.LENGTH_LONG).show();}return;}}Toast.makeText(MainActivity.this,"Precise alarms enabled",Toast.LENGTH_SHORT).show();});}
  @JavascriptInterface public void adjustMediaVolume(int direction){runOnUiThread(()->{android.media.AudioManager a=(android.media.AudioManager)getSystemService(AUDIO_SERVICE);if(a!=null)a.adjustStreamVolume(android.media.AudioManager.STREAM_MUSIC,direction<0?android.media.AudioManager.ADJUST_LOWER:android.media.AudioManager.ADJUST_RAISE,android.media.AudioManager.FLAG_SHOW_UI);});}
  @JavascriptInterface public void captureRecallFrame(String token,double x,double y,double w,double h,double viewport){runOnUiThread(()->captureRecall(token,x,y,w,h,viewport));}
  @JavascriptInterface public void capturePlayerScreenshot(double x,double y,double w,double h,double viewport){runOnUiThread(()->capturePlayer(x,y,w,h,viewport));}

  @JavascriptInterface public void sendCapturedImage(String data,String text,boolean share){runOnUiThread(()->sendCapturedImageNative(data,text,share));}

  @JavascriptInterface public void copyLink(String url){runOnUiThread(()->{android.content.ClipboardManager c=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);c.setPrimaryClip(android.content.ClipData.newPlainText("Video link",url));});}
  @JavascriptInterface public void shareLink(String url){runOnUiThread(()->{Intent i=new Intent(Intent.ACTION_SEND);i.setType("text/plain");i.putExtra(Intent.EXTRA_TEXT,url);startActivity(Intent.createChooser(i,"Share video"));});}

  @JavascriptInterface public void landscape(){runOnUiThread(()->orient(true));}
  @JavascriptInterface public void portrait(){runOnUiThread(()->{if(fullscreen!=null)exitFullscreen();else orient(false);});}
  @JavascriptInterface public void openVideo(String id,int seconds,boolean app){if(!id.matches("[A-Za-z0-9_-]{11}"))return;runOnUiThread(()->{Uri uri=Uri.parse("https://www.youtube.com/watch?v="+id+"&t="+Math.max(0,seconds));Intent intent=new Intent(Intent.ACTION_VIEW,uri);if(app)intent.setPackage("com.google.android.youtube");else intent.addCategory(Intent.CATEGORY_BROWSABLE);try{if(app)startActivity(intent);else {Intent browser=Intent.makeMainSelectorActivity(Intent.ACTION_MAIN,Intent.CATEGORY_APP_BROWSER);browser.setData(uri);startActivity(browser);}}catch(Exception e){try{startActivity(Intent.createChooser(new Intent(Intent.ACTION_VIEW,uri),"Open video"));}catch(Exception ignored){Toast.makeText(MainActivity.this,"No compatible app installed",Toast.LENGTH_SHORT).show();}}});}
  @JavascriptInterface public void openExternalVideo(String id,int seconds,boolean app,String browser,double speed){
   if(id==null||!id.matches("[A-Za-z0-9_-]{11}"))return;
   runOnUiThread(()->{Uri.Builder b=Uri.parse("https://www.youtube.com/watch").buildUpon().appendQueryParameter("v",id).appendQueryParameter("t",Math.max(0,seconds)+"s");
    if(!app&&"firefox".equals(browser)&&speed>=0.5&&speed<=2)b.appendQueryParameter("velocity_speed",Double.toString(speed));
    Intent i=new Intent(Intent.ACTION_VIEW,b.build());i.addCategory(Intent.CATEGORY_BROWSABLE);
    if(app)i.setPackage("com.google.android.youtube");else if("firefox".equals(browser))i.setPackage("org.mozilla.firefox");else if("brave".equals(browser))i.setPackage("com.brave.browser");else if("chrome".equals(browser))i.setPackage("com.android.chrome");else if("edge".equals(browser))i.setPackage("com.microsoft.emmx");
    try{startActivity(i);}catch(Exception e){Toast.makeText(MainActivity.this,"Preferred app unavailable; choose another app and set speed manually",Toast.LENGTH_LONG).show();try{startActivity(Intent.createChooser(new Intent(Intent.ACTION_VIEW,b.build()),"Open video"));}catch(Exception ignored){Toast.makeText(MainActivity.this,"No compatible app installed",Toast.LENGTH_SHORT).show();}}
   });
  }
  @JavascriptInterface public void saveBackup(String name,String content){runOnUiThread(()->{if(pendingBackup!=null)return;pendingBackup=content;Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("application/json");i.putExtra(Intent.EXTRA_TITLE,name.replaceAll("[^a-zA-Z0-9._-]","_"));try{startActivityForResult(i,43);}catch(Exception e){pendingBackup=null;Toast.makeText(MainActivity.this,"Backup export unavailable",Toast.LENGTH_LONG).show();}});}
  @JavascriptInterface public void vibrateAlert(){runOnUiThread(()->{android.os.Vibrator v=(android.os.Vibrator)getSystemService(VIBRATOR_SERVICE);if(v==null||!v.hasVibrator())return;long[] pattern=new long[21];for(int n=1;n<21;n++)pattern[n]=n%2==1?750:250;if(android.os.Build.VERSION.SDK_INT>=26)v.vibrate(android.os.VibrationEffect.createWaveform(pattern,-1));else v.vibrate(pattern,-1);});}
  @JavascriptInterface public void stopVibration(){runOnUiThread(()->{android.os.Vibrator v=(android.os.Vibrator)getSystemService(VIBRATOR_SERVICE);if(v!=null)v.cancel();});}
  @JavascriptInterface public void saveCsv(String name,String content){runOnUiThread(()->{pendingCsv=content;Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("text/csv");i.putExtra(Intent.EXTRA_TITLE,name.replaceAll("[^a-zA-Z0-9._-]","_"));startActivityForResult(i,42);});}
 }
 private void capturePlayer(double x,double y,double w,double h,double viewport){
  if(android.os.Build.VERSION.SDK_INT<26){Toast.makeText(this,"Player capture requires Android 8 or later",Toast.LENGTH_LONG).show();return;}if(captureBusy||!Double.isFinite(viewport)||viewport<=0)return;
  if(!Double.isFinite(x)||!Double.isFinite(y)||!Double.isFinite(w)||!Double.isFinite(h))return;
  double scale=web.getWidth()/viewport;int[] loc=new int[2];web.getLocationInWindow(loc);
  int left=Math.max(0,(int)Math.round(x*scale)),top=Math.max(0,(int)Math.round(y*scale)),right=Math.min(web.getWidth(),(int)Math.round((x+w)*scale)),bottom=Math.min(web.getHeight(),(int)Math.round((y+h)*scale));
  if(right<=left||bottom<=top){Toast.makeText(this,"Player must be visible",Toast.LENGTH_SHORT).show();return;}
  android.graphics.Rect rect=new android.graphics.Rect(loc[0]+left,loc[1]+top,loc[0]+right,loc[1]+bottom);android.graphics.Bitmap b=android.graphics.Bitmap.createBitmap(rect.width(),rect.height(),android.graphics.Bitmap.Config.ARGB_8888);
  captureBusy=true;
  try{android.view.PixelCopy.request(getWindow(),rect,b,result->{captureBusy=false;if(result!=android.view.PixelCopy.SUCCESS||isFinishing()||isDestroyed()){b.recycle();Toast.makeText(this,"Screenshot unavailable",Toast.LENGTH_SHORT).show();return;}showCapturePreview(b);},new android.os.Handler(android.os.Looper.getMainLooper()));}catch(Exception e){captureBusy=false;b.recycle();Toast.makeText(this,"Screenshot unavailable",Toast.LENGTH_SHORT).show();}
 }
 private void returnRecallFrame(String token,String frame){if(web!=null&&!isDestroyed())web.evaluateJavascript("if(typeof onRecallFrame437==='function')onRecallFrame437("+org.json.JSONObject.quote(token)+","+org.json.JSONObject.quote(frame)+")",null);}
 private void captureRecall(String token,double x,double y,double w,double h,double viewport){
  if(android.os.Build.VERSION.SDK_INT<26||captureBusy||!Double.isFinite(viewport)||viewport<=0||!Double.isFinite(x)||!Double.isFinite(y)||!Double.isFinite(w)||!Double.isFinite(h)){returnRecallFrame(token,"");return;}
  double scale=web.getWidth()/viewport;int[] loc=new int[2];web.getLocationInWindow(loc);
  int left=Math.max(0,(int)Math.round(x*scale)),top=Math.max(0,(int)Math.round(y*scale)),right=Math.min(web.getWidth(),(int)Math.round((x+w)*scale)),bottom=Math.min(web.getHeight(),(int)Math.round((y+h)*scale));
  if(right<=left||bottom<=top){returnRecallFrame(token,"");return;}
  android.graphics.Rect rect=new android.graphics.Rect(loc[0]+left,loc[1]+top,loc[0]+right,loc[1]+bottom);
  double ratio=Math.min(1.0,640.0/Math.max(rect.width(),rect.height()));
  android.graphics.Bitmap b=android.graphics.Bitmap.createBitmap(Math.max(1,(int)(rect.width()*ratio)),Math.max(1,(int)(rect.height()*ratio)),android.graphics.Bitmap.Config.ARGB_8888);
  captureBusy=true;
  try{android.view.PixelCopy.request(getWindow(),rect,b,result->{captureBusy=false;String frame="";try{if(result==android.view.PixelCopy.SUCCESS&&!isFinishing()&&!isDestroyed()){java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();if(b.compress(android.graphics.Bitmap.CompressFormat.JPEG,55,out))frame="data:image/jpeg;base64,"+android.util.Base64.encodeToString(out.toByteArray(),android.util.Base64.NO_WRAP);}}catch(Exception ignored){}finally{b.recycle();}returnRecallFrame(token,frame);},new android.os.Handler(android.os.Looper.getMainLooper()));}catch(Exception e){captureBusy=false;b.recycle();returnRecallFrame(token,"");}
 }
 private Uri cacheCapture(android.graphics.Bitmap bitmap) throws java.io.IOException {
  java.io.File dir=new java.io.File(getCacheDir(),"captures");if(!dir.isDirectory()&&!dir.mkdirs())throw new java.io.IOException("Cache unavailable");
  java.io.File[] old=dir.listFiles();if(old!=null)for(java.io.File f:old)if(System.currentTimeMillis()-f.lastModified()>86400000L)f.delete();
  java.io.File f=java.io.File.createTempFile("velocity-",".png",dir);try(java.io.FileOutputStream out=new java.io.FileOutputStream(f)){if(!bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,out))throw new java.io.IOException("Encoding failed");}
  return androidx.core.content.FileProvider.getUriForFile(this,getPackageName()+".captures",f);
 }
 private void sendCapturedImageNative(String data,String text,boolean share){
  android.graphics.Bitmap bitmap=null;
  try{
   if(data==null||!data.startsWith("data:image/png;base64,")||data.length()>16000000)throw new java.io.IOException("Invalid image");
   byte[] raw=android.util.Base64.decode(data.substring("data:image/png;base64,".length()),android.util.Base64.DEFAULT);
   android.graphics.BitmapFactory.Options options=new android.graphics.BitmapFactory.Options();options.inJustDecodeBounds=true;android.graphics.BitmapFactory.decodeByteArray(raw,0,raw.length,options);
   if(options.outWidth<=0||options.outHeight<=0||(long)options.outWidth*options.outHeight>12000000L)throw new java.io.IOException("Image too large");
   bitmap=android.graphics.BitmapFactory.decodeByteArray(raw,0,raw.length);if(bitmap==null)throw new java.io.IOException("Invalid image");
   Uri uri=cacheCapture(bitmap);String caption=text==null?"":text;
   android.content.ClipData clip=new android.content.ClipData(new android.content.ClipDescription("Velocity capture",new String[]{"image/png","text/plain"}),new android.content.ClipData.Item(caption,null,null,uri));
   if(share){Intent i=new Intent(Intent.ACTION_SEND);i.setType("image/png");i.putExtra(Intent.EXTRA_STREAM,uri);if(!caption.isEmpty())i.putExtra(Intent.EXTRA_TEXT,caption);i.setClipData(clip);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);startActivity(Intent.createChooser(i,"Share Velocity capture"));}
   else{android.content.ClipboardManager c=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);c.setPrimaryClip(clip);Toast.makeText(this,caption.isEmpty()?"Image copied":"Recall image and text copied",Toast.LENGTH_SHORT).show();}
  }catch(Exception e){Toast.makeText(this,"Image copy or share unavailable",Toast.LENGTH_LONG).show();}finally{if(bitmap!=null)bitmap.recycle();}
 }
 private void showCapturePreview(android.graphics.Bitmap bitmap){
  android.widget.LinearLayout panel=new android.widget.LinearLayout(this);panel.setOrientation(android.widget.LinearLayout.VERTICAL);int pad=(int)(16*getResources().getDisplayMetrics().density);panel.setPadding(pad,pad,pad,pad);panel.setBackgroundColor(0xff111c2b);
  android.widget.ImageView image=new android.widget.ImageView(this);image.setImageBitmap(bitmap);image.setAdjustViewBounds(true);image.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);int max=Math.min(getResources().getDisplayMetrics().heightPixels/2,(int)(480*getResources().getDisplayMetrics().density));image.setMaxHeight(max);panel.addView(image,new android.widget.LinearLayout.LayoutParams(-1,-2));
  android.app.AlertDialog dialog=new android.app.AlertDialog.Builder(this,android.R.style.Theme_DeviceDefault_Dialog_Alert).setTitle("Screenshot preview").setView(panel).setPositiveButton("Copy",null).setNeutralButton("Share",null).setNegativeButton("Close",null).create();
  dialog.setOnDismissListener(d->{image.setImageDrawable(null);bitmap.recycle();});dialog.show();
  dialog.getButton(-1).setOnClickListener(v->{try{Uri uri=cacheCapture(bitmap);android.content.ClipboardManager c=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);c.setPrimaryClip(android.content.ClipData.newUri(getContentResolver(),"Velocity screenshot",uri));Toast.makeText(this,"Image copied",Toast.LENGTH_SHORT).show();}catch(Exception e){Toast.makeText(this,"Image copy unavailable",Toast.LENGTH_SHORT).show();}});
  dialog.getButton(-3).setOnClickListener(v->{try{Uri uri=cacheCapture(bitmap);Intent i=new Intent(Intent.ACTION_SEND);i.setType("image/png");i.putExtra(Intent.EXTRA_STREAM,uri);i.setClipData(android.content.ClipData.newUri(getContentResolver(),"Velocity screenshot",uri));i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);startActivity(Intent.createChooser(i,"Share screenshot"));}catch(Exception e){Toast.makeText(this,"Image sharing unavailable",Toast.LENGTH_SHORT).show();}});
 }

 @Override public void onCreate(Bundle state){
  super.onCreate(state);setVolumeControlStream(android.media.AudioManager.STREAM_MUSIC);root=new FrameLayout(this);root.setBackgroundColor(0xff0b1020);web=new WebView(this);root.addView(web,new FrameLayout.LayoutParams(-1,-1));setContentView(root);
  if(android.os.Build.VERSION.SDK_INT>=30)root.setOnApplyWindowInsetsListener((v,i)->{android.graphics.Insets bars=i.getInsets(WindowInsets.Type.systemBars());if(landscapeMode)v.setPadding(0,0,0,0);else v.setPadding(bars.left,bars.top,bars.right,bars.bottom);return i;});
  WebSettings settings=web.getSettings();settings.setJavaScriptEnabled(true);settings.setDomStorageEnabled(true);settings.setAllowFileAccess(false);settings.setAllowContentAccess(false);settings.setMediaPlaybackRequiresUserGesture(true);
  WebViewAssetLoader loader=new WebViewAssetLoader.Builder().addPathHandler("/assets/",new WebViewAssetLoader.AssetsPathHandler(this)).build();
  web.setWebViewClient(new WebViewClient(){@Override public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest r){return loader.shouldInterceptRequest(r.getUrl());}@Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return r.isForMainFrame()&&!"appassets.androidplatform.net".equals(r.getUrl().getHost());}});
  web.setWebChromeClient(new WebChromeClient(){
   @Override public void onShowCustomView(View v,CustomViewCallback cb){if(fullscreen!=null){cb.onCustomViewHidden();return;}fullscreen=v;callback=cb;web.setVisibility(View.GONE);root.addView(v,new FrameLayout.LayoutParams(-1,-1));android.widget.Button portrait=new android.widget.Button(MainActivity.this);portrait.setText("Portrait");portrait.setTextColor(0xffe2e8f0);portrait.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff25344b));FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(-2,-2,android.view.Gravity.TOP|android.view.Gravity.RIGHT);root.addView(portrait,lp);portraitOverlay=portrait;portrait.setOnClickListener(x->exitFullscreen());orient(true);}
   @Override public void onHideCustomView(){exitFullscreen();}
   @Override public boolean onShowFileChooser(WebView w,ValueCallback<Uri[]> cb,FileChooserParams params){if(fileCallback!=null)fileCallback.onReceiveValue(null);fileCallback=cb;Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("*/*");try{startActivityForResult(i,41);return true;}catch(Exception e){fileCallback=null;cb.onReceiveValue(null);return true;}}
  });web.addJavascriptInterface(new Controls(),"VelocityNative");KeyVault.install(this,web);web.loadUrl("https://appassets.androidplatform.net/assets/index.html");
 }
 @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==43){String content=pendingBackup;pendingBackup=null;if(result==RESULT_OK&&data!=null&&data.getData()!=null&&content!=null){try(java.io.OutputStream out=getContentResolver().openOutputStream(data.getData())){if(out==null)throw new java.io.IOException("Cannot open output");out.write(content.getBytes(StandardCharsets.UTF_8));Toast.makeText(this,"Velocity backup exported",Toast.LENGTH_LONG).show();}catch(Exception e){Toast.makeText(this,"Backup export failed",Toast.LENGTH_LONG).show();}}return;}if(request==41&&fileCallback!=null){fileCallback.onReceiveValue(result==RESULT_OK&&data!=null&&data.getData()!=null?new Uri[]{data.getData()}:null);fileCallback=null;}if(request==42){if(result==RESULT_OK&&data!=null&&data.getData()!=null&&pendingCsv!=null){try(java.io.OutputStream out=getContentResolver().openOutputStream(data.getData())){out.write(pendingCsv.getBytes(StandardCharsets.UTF_8));Toast.makeText(this,"Study plan exported",Toast.LENGTH_SHORT).show();}catch(Exception e){Toast.makeText(this,"Export failed",Toast.LENGTH_SHORT).show();}}pendingCsv=null;}}
 private void exitFullscreen(){if(fullscreen==null)return;root.removeView(fullscreen);if(portraitOverlay!=null){root.removeView(portraitOverlay);portraitOverlay=null;}fullscreen=null;web.setVisibility(View.VISIBLE);orient(false);if(callback!=null){callback.onCustomViewHidden();callback=null;}web.evaluateJavascript("portraitMode()",null);}
 @Override public void onBackPressed(){if(fullscreen!=null)exitFullscreen();else if(landscapeMode){orient(false);web.evaluateJavascript("portraitMode()",null);}else web.evaluateJavascript("(function(){var d=Array.from(document.querySelectorAll('dialog[open]')).pop();if(d){if(d.id==='videoRecallDialog33')closeVideoRecall33(false);else d.close();}else showPage('library');})()",null);}
 @Override protected void onPause(){web.evaluateJavascript("if(typeof capturePosition==='function')capturePosition();demoPlaying=false;if(ytReady)ytPlayer.pauseVideo()",null);web.onPause();super.onPause();}
 @Override protected void onResume(){super.onResume();web.onResume();web.evaluateJavascript("if(typeof syncNativeTimers430===\"function\")syncNativeTimers430()",null);}
 @Override protected void onDestroy(){web.destroy();super.onDestroy();}
}
