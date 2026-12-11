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
 @Override public void onCreate(Bundle state){
  super.onCreate(state);root=new FrameLayout(this);root.setBackgroundColor(0xff0b1020);web=new WebView(this);root.addView(web,new FrameLayout.LayoutParams(-1,-1));setContentView(root);
  if(android.os.Build.VERSION.SDK_INT>=30)root.setOnApplyWindowInsetsListener((v,i)->{android.graphics.Insets bars=i.getInsets(WindowInsets.Type.systemBars());if(landscapeMode)v.setPadding(0,0,0,0);else v.setPadding(bars.left,bars.top,bars.right,bars.bottom);return i;});
  WebSettings settings=web.getSettings();settings.setJavaScriptEnabled(true);settings.setDomStorageEnabled(true);settings.setAllowFileAccess(false);settings.setAllowContentAccess(false);settings.setMediaPlaybackRequiresUserGesture(true);
  WebViewAssetLoader loader=new WebViewAssetLoader.Builder().addPathHandler("/assets/",new WebViewAssetLoader.AssetsPathHandler(this)).build();
  web.setWebViewClient(new WebViewClient(){@Override public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest r){return loader.shouldInterceptRequest(r.getUrl());}@Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return r.isForMainFrame()&&!"appassets.androidplatform.net".equals(r.getUrl().getHost());}});
  web.setWebChromeClient(new WebChromeClient(){
   @Override public void onShowCustomView(View v,CustomViewCallback cb){if(fullscreen!=null){cb.onCustomViewHidden();return;}fullscreen=v;callback=cb;web.setVisibility(View.GONE);root.addView(v,new FrameLayout.LayoutParams(-1,-1));orient(true);}
   @Override public void onHideCustomView(){exitFullscreen();}
   @Override public boolean onShowFileChooser(WebView w,ValueCallback<Uri[]> cb,FileChooserParams params){if(fileCallback!=null)fileCallback.onReceiveValue(null);fileCallback=cb;Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("*/*");try{startActivityForResult(i,41);return true;}catch(Exception e){fileCallback=null;cb.onReceiveValue(null);return true;}}
  });web.addJavascriptInterface(new Controls(),"VelocityNative");web.loadUrl("https://appassets.androidplatform.net/assets/index.html");
 }
 @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==43){String content=pendingBackup;pendingBackup=null;if(result==RESULT_OK&&data!=null&&data.getData()!=null&&content!=null){try(java.io.OutputStream out=getContentResolver().openOutputStream(data.getData())){if(out==null)throw new java.io.IOException("Cannot open output");out.write(content.getBytes(StandardCharsets.UTF_8));Toast.makeText(this,"Velocity backup exported",Toast.LENGTH_LONG).show();}catch(Exception e){Toast.makeText(this,"Backup export failed",Toast.LENGTH_LONG).show();}}return;}if(request==41&&fileCallback!=null){fileCallback.onReceiveValue(result==RESULT_OK&&data!=null&&data.getData()!=null?new Uri[]{data.getData()}:null);fileCallback=null;}if(request==42){if(result==RESULT_OK&&data!=null&&data.getData()!=null&&pendingCsv!=null){try(java.io.OutputStream out=getContentResolver().openOutputStream(data.getData())){out.write(pendingCsv.getBytes(StandardCharsets.UTF_8));Toast.makeText(this,"Study plan exported",Toast.LENGTH_SHORT).show();}catch(Exception e){Toast.makeText(this,"Export failed",Toast.LENGTH_SHORT).show();}}pendingCsv=null;}}
 private void exitFullscreen(){if(fullscreen==null)return;root.removeView(fullscreen);fullscreen=null;web.setVisibility(View.VISIBLE);orient(false);if(callback!=null){callback.onCustomViewHidden();callback=null;}web.evaluateJavascript("portraitMode()",null);}
 @Override public void onBackPressed(){if(fullscreen!=null)exitFullscreen();else if(landscapeMode){orient(false);web.evaluateJavascript("portraitMode()",null);}else web.evaluateJavascript("showPage('library')",null);}
 @Override protected void onPause(){web.evaluateJavascript("if(typeof capturePosition==='function')capturePosition();demoPlaying=false;if(ytReady)ytPlayer.pauseVideo()",null);web.onPause();super.onPause();}
 @Override protected void onResume(){super.onResume();web.onResume();}
 @Override protected void onDestroy(){web.destroy();super.onDestroy();}
}
