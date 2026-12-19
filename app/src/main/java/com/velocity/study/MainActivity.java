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
 private Uri cameraOutput;
 private boolean captureBusy;
 private String allowedTap45;
 private long tapExpires45;
 private float tapX45,tapY45;
 private View portraitOverlay;
 private String pendingCsv;
 private String pendingBackup;
 private BackupTransfer backupTransfer59;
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
  @JavascriptInterface public void tapVideoSurface46(String token){runOnUiThread(()->{
   if(web==null||isFinishing()||isDestroyed()||fullscreen!=null||!web.isShown()||!hasWindowFocus()||!"https://appassets.androidplatform.net/assets/index.html".equals(web.getUrl())||token==null||!token.equals(allowedTap45)||android.os.SystemClock.uptimeMillis()>tapExpires45)return;
   float px=tapX45,py=tapY45;allowedTap45=null;if(px<0||py<0||px>=web.getWidth()||py>=web.getHeight())return;
   long start=android.os.SystemClock.uptimeMillis();android.view.MotionEvent down=android.view.MotionEvent.obtain(start,start,android.view.MotionEvent.ACTION_DOWN,px,py,0);
   try{down.setSource(android.view.InputDevice.SOURCE_TOUCHSCREEN);web.dispatchTouchEvent(down);}finally{down.recycle();}
   web.postDelayed(()->{if(web==null||isDestroyed())return;android.view.MotionEvent up=android.view.MotionEvent.obtain(start,android.os.SystemClock.uptimeMillis(),android.view.MotionEvent.ACTION_UP,px,py,0);try{up.setSource(android.view.InputDevice.SOURCE_TOUCHSCREEN);web.dispatchTouchEvent(up);}finally{up.recycle();}},60);
  });}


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
 private static double[] overlayPixel45(android.graphics.Bitmap b,double x,double y){
  int c=b.getPixel(Math.max(0,Math.min(b.getWidth()-1,(int)Math.round(x))),Math.max(0,Math.min(b.getHeight()-1,(int)Math.round(y))));
  int r=android.graphics.Color.red(c),g=android.graphics.Color.green(c),bl=android.graphics.Color.blue(c);
  return new double[]{(r+g+bl)/3.0,Math.max(r,Math.max(g,bl))-Math.min(r,Math.min(g,bl))};
 }
 private static boolean hasCenterPlay45(android.graphics.Bitmap b){
  int w=b.getWidth(),h=b.getHeight();double[][] tri={{-.23,-.25},{-.23,0},{-.23,.25},{0,0},{.22,0}},ring={{-.65,-.3},{-.65,.3},{0,-.7},{0,.7},{.65,-.3},{.65,.3}};
  for(double dx:new double[]{0,.012,-.012,.024,-.024})for(double dy:new double[]{0,.018,-.018})for(double f:new double[]{.14,.12,.16,.10,.18}){
   double x=w*(.5+dx),y=h*(.5+dy),r=h*f,tm=0,rm=0,low=256,high=0;int white=0,gray=0;
   for(double[] q:tri){double[] a=overlayPixel45(b,x+q[0]*r,y+q[1]*r);tm+=a[0];if(a[0]>215&&a[1]<35)white++;}
   for(double[] q:ring){double[] a=overlayPixel45(b,x+q[0]*r,y+q[1]*r);rm+=a[0];if(a[1]<45&&a[0]<220)gray++;low=Math.min(low,a[0]);high=Math.max(high,a[0]);}
   if(white>=4&&gray>=5&&tm/5-rm/6>37&&rm/6>35&&high-low<95)return true;
  }return false;
 }
 private void captureRecall(String token,double x,double y,double w,double h,double viewport){
  allowedTap45=null;
  if(android.os.Build.VERSION.SDK_INT<26||captureBusy||!Double.isFinite(viewport)||viewport<=0||!Double.isFinite(x)||!Double.isFinite(y)||!Double.isFinite(w)||!Double.isFinite(h)){returnRecallFrame(token,"");return;}
  double scale=web.getWidth()/viewport;int[] loc=new int[2];web.getLocationInWindow(loc);
  int left=Math.max(0,(int)Math.round(x*scale)),top=Math.max(0,(int)Math.round(y*scale)),right=Math.min(web.getWidth(),(int)Math.round((x+w)*scale)),bottom=Math.min(web.getHeight(),(int)Math.round((y+h)*scale));
  if(right<=left||bottom<=top){returnRecallFrame(token,"");return;}
  android.graphics.Rect rect=new android.graphics.Rect(loc[0]+left,loc[1]+top,loc[0]+right,loc[1]+bottom);
  double ratio=Math.min(1.0,640.0/Math.max(rect.width(),rect.height()));
  android.graphics.Bitmap b=android.graphics.Bitmap.createBitmap(Math.max(1,(int)(rect.width()*ratio)),Math.max(1,(int)(rect.height()*ratio)),android.graphics.Bitmap.Config.ARGB_8888);
  captureBusy=true;
  android.os.Handler handler=new android.os.Handler(android.os.Looper.getMainLooper());
  final boolean[] delivered={false};
  Runnable fallback=()->{if(delivered[0])return;delivered[0]=true;captureBusy=false;String frame="";
   if(!isFinishing()&&!isDestroyed())try{android.graphics.Bitmap f=android.graphics.Bitmap.createBitmap(b.getWidth(),b.getHeight(),android.graphics.Bitmap.Config.ARGB_8888);try{android.graphics.Canvas c=new android.graphics.Canvas(f);c.scale((float)f.getWidth()/(right-left),(float)f.getHeight()/(bottom-top));c.translate(-left,-top);web.draw(c);if(nonBlank46(f))frame=encodeRecall46(f);}finally{f.recycle();}}catch(Exception ignored){}returnRecallFrame(token,frame);};
  handler.postDelayed(fallback,1250);
  try{android.view.PixelCopy.request(getWindow(),rect,b,result->{
   if(delivered[0]){b.recycle();return;}handler.removeCallbacks(fallback);
   if(result!=android.view.PixelCopy.SUCCESS||isFinishing()||isDestroyed()){fallback.run();b.recycle();return;}
   String frame="";try{if(nonBlank46(b)){if(token!=null&&token.startsWith("capture46-")&&hasCenterPlay45(b)){allowedTap45=token;tapX45=left+(right-left)*.25f;tapY45=top+(bottom-top)*.50f;tapExpires45=android.os.SystemClock.uptimeMillis()+2500;}frame=encodeRecall46(b);}}catch(Exception ignored){}
   if(frame.isEmpty()){fallback.run();b.recycle();return;}delivered[0]=true;captureBusy=false;b.recycle();returnRecallFrame(token,frame);
  },handler);}catch(Exception e){handler.removeCallbacks(fallback);fallback.run();b.recycle();}
 }
 private static boolean nonBlank46(android.graphics.Bitmap b){int lo=765,hi=0;for(int y=1;y<10;y++)for(int x=1;x<10;x++){int c=b.getPixel(Math.min(b.getWidth()-1,x*b.getWidth()/10),Math.min(b.getHeight()-1,y*b.getHeight()/10));int l=android.graphics.Color.red(c)+android.graphics.Color.green(c)+android.graphics.Color.blue(c);lo=Math.min(lo,l);hi=Math.max(hi,l);}return hi-lo>18;}
 private static String encodeRecall46(android.graphics.Bitmap b){java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();return b.compress(android.graphics.Bitmap.CompressFormat.JPEG,55,out)?"data:image/jpeg;base64,"+android.util.Base64.encodeToString(out.toByteArray(),android.util.Base64.NO_WRAP):"";}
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
   @Override public boolean onShowFileChooser(WebView w,ValueCallback<Uri[]> cb,FileChooserParams params){
    if(fileCallback!=null)fileCallback.onReceiveValue(null);fileCallback=cb;cameraOutput=null;
    boolean image=false;for(String type:params.getAcceptTypes())if(type.startsWith("image/"))image=true;
    if(image&&params.isCaptureEnabled())try{
     java.io.File dir=new java.io.File(getCacheDir(),"captures");if(!dir.isDirectory()&&!dir.mkdirs())throw new java.io.IOException("Cache unavailable");
     java.io.File f=java.io.File.createTempFile("recall-camera-",".jpg",dir);
     cameraOutput=androidx.core.content.FileProvider.getUriForFile(MainActivity.this,getPackageName()+".captures",f);
     Intent camera=new Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE);camera.putExtra(android.provider.MediaStore.EXTRA_OUTPUT,cameraOutput);camera.setClipData(android.content.ClipData.newRawUri("Recall photo",cameraOutput));camera.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION);startActivityForResult(camera,41);return true;
    }catch(Exception e){cameraOutput=null;Toast.makeText(MainActivity.this,"Camera unavailable; choose an image",Toast.LENGTH_SHORT).show();}
    Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType(image?"image/*":"*/*");i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,params.getMode()==FileChooserParams.MODE_OPEN_MULTIPLE);
    try{startActivityForResult(i,41);}catch(Exception e){fileCallback=null;cb.onReceiveValue(null);}return true;
   }
  });web.addJavascriptInterface(new Controls(),"VelocityNative");KeyVault.install(this,web);backupTransfer59=new BackupTransfer(this,web);backupTransfer59.install();backupTransfer59.handleIntent(getIntent());web.loadUrl("https://appassets.androidplatform.net/assets/index.html");
 }
 @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(backupTransfer59!=null&&backupTransfer59.onActivityResult(request,result,data))return;if(request==43){String content=pendingBackup;pendingBackup=null;if(result==RESULT_OK&&data!=null&&data.getData()!=null&&content!=null){try(java.io.OutputStream out=getContentResolver().openOutputStream(data.getData())){if(out==null)throw new java.io.IOException("Cannot open output");out.write(content.getBytes(StandardCharsets.UTF_8));Toast.makeText(this,"Velocity backup exported",Toast.LENGTH_LONG).show();}catch(Exception e){Toast.makeText(this,"Backup export failed",Toast.LENGTH_LONG).show();}}return;}if(request==41&&fileCallback!=null){Uri[] selected=null;if(result==RESULT_OK){if(cameraOutput!=null)selected=new Uri[]{cameraOutput};else if(data!=null&&data.getClipData()!=null){android.content.ClipData clips=data.getClipData();selected=new Uri[clips.getItemCount()];for(int j=0;j<selected.length;j++)selected[j]=clips.getItemAt(j).getUri();}else if(data!=null&&data.getData()!=null)selected=new Uri[]{data.getData()};}cameraOutput=null;fileCallback.onReceiveValue(selected);fileCallback=null;}if(request==42){if(result==RESULT_OK&&data!=null&&data.getData()!=null&&pendingCsv!=null){try(java.io.OutputStream out=getContentResolver().openOutputStream(data.getData())){out.write(pendingCsv.getBytes(StandardCharsets.UTF_8));Toast.makeText(this,"Study plan exported",Toast.LENGTH_SHORT).show();}catch(Exception e){Toast.makeText(this,"Export failed",Toast.LENGTH_SHORT).show();}}pendingCsv=null;}}
 private void exitFullscreen(){if(fullscreen==null)return;root.removeView(fullscreen);if(portraitOverlay!=null){root.removeView(portraitOverlay);portraitOverlay=null;}fullscreen=null;web.setVisibility(View.VISIBLE);orient(false);if(callback!=null){callback.onCustomViewHidden();callback=null;}web.evaluateJavascript("portraitMode()",null);}
 @Override public void onBackPressed(){if(fullscreen!=null)exitFullscreen();else if(landscapeMode){orient(false);web.evaluateJavascript("portraitMode()",null);}else web.evaluateJavascript("(function(){var d=Array.from(document.querySelectorAll('dialog[open]')).pop();if(d){if(d.id==='videoRecallDialog33')closeVideoRecall33(false);else if(d.id==='exportDialog59'||d.id==='importDialog59')closeTransfer59(d.id);else d.close();}else showPage('library');})()",null);}
 @Override protected void onNewIntent(Intent intent){super.onNewIntent(intent);setIntent(intent);if(backupTransfer59!=null)backupTransfer59.handleIntent(intent);}
 @Override protected void onPause(){web.evaluateJavascript("if(typeof capturePosition==='function')capturePosition();demoPlaying=false;if(ytReady)ytPlayer.pauseVideo()",null);web.onPause();super.onPause();}
 @Override protected void onResume(){super.onResume();web.onResume();web.evaluateJavascript("if(typeof syncNativeTimers430===\"function\")syncNativeTimers430()",null);}
 @Override protected void onDestroy(){if(backupTransfer59!=null)backupTransfer59.destroy();web.destroy();super.onDestroy();}
}
