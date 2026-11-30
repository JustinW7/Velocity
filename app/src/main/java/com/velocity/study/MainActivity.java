package com.velocity.study;

import android.app.Activity;
import android.content.pm.ActivityInfo;
import android.os.Bundle;
import android.view.View;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.webkit.*;
import androidx.webkit.WebViewAssetLoader;

public class MainActivity extends Activity {
 private WebView web;
 private FrameLayout root;
 private View fullscreen;
 private boolean landscapeMode;
 private void orient(boolean landscape){landscapeMode=landscape;setRequestedOrientation(landscape?ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE:ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);getWindow().getDecorView().setSystemUiVisibility(landscape?5894:0);root.requestApplyInsets();}
 private class Controls { @JavascriptInterface public void landscape(){runOnUiThread(()->orient(true));} @JavascriptInterface public void portrait(){runOnUiThread(()->orient(false));} }
 private WebChromeClient.CustomViewCallback callback;
 @Override public void onCreate(Bundle state) {
  super.onCreate(state);
  root = new FrameLayout(this);
  root.setBackgroundColor(0xff0b1020);
  web = new WebView(this);
  root.addView(web, new FrameLayout.LayoutParams(-1,-1));
  setContentView(root);
  if (android.os.Build.VERSION.SDK_INT >= 30) root.setOnApplyWindowInsetsListener((v,i)-> { android.graphics.Insets bars=i.getInsets(WindowInsets.Type.systemBars()); if(landscapeMode)v.setPadding(0,0,0,0);else v.setPadding(bars.left,bars.top,bars.right,bars.bottom); return i; });
  WebSettings settings=web.getSettings();
  settings.setJavaScriptEnabled(true); settings.setDomStorageEnabled(true);
  settings.setAllowFileAccess(false); settings.setAllowContentAccess(false);
  settings.setMediaPlaybackRequiresUserGesture(true);
  WebViewAssetLoader loader=new WebViewAssetLoader.Builder().addPathHandler("/assets/",new WebViewAssetLoader.AssetsPathHandler(this)).build();
  web.setWebViewClient(new WebViewClient(){
   @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r){return loader.shouldInterceptRequest(r.getUrl());}
   @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r){return r.isForMainFrame() && !"appassets.androidplatform.net".equals(r.getUrl().getHost());}
  });
  web.setWebChromeClient(new WebChromeClient(){
   @Override public void onShowCustomView(View v, CustomViewCallback cb){if(fullscreen!=null){cb.onCustomViewHidden();return;} fullscreen=v;callback=cb;web.setVisibility(View.GONE);root.addView(v,new FrameLayout.LayoutParams(-1,-1));orient(false);}
   @Override public void onHideCustomView(){exitFullscreen();}
  });
  web.addJavascriptInterface(new Controls(),"VelocityNative");
  web.loadUrl("https://appassets.androidplatform.net/assets/index.html");
 }
 private void exitFullscreen(){if(fullscreen==null)return;root.removeView(fullscreen);fullscreen=null;web.setVisibility(View.VISIBLE);orient(false);if(callback!=null){callback.onCustomViewHidden();callback=null;}}
 @Override public void onBackPressed(){if(fullscreen!=null)exitFullscreen();else if(landscapeMode){orient(false);web.evaluateJavascript("portraitMode()",null);}else web.evaluateJavascript("showPage('library')",null);}
 @Override protected void onPause(){web.evaluateJavascript("demoPlaying=false;if(ytReady)ytPlayer.pauseVideo()",null);web.onPause();super.onPause();}
 @Override protected void onResume(){super.onResume();web.onResume();}
 @Override protected void onDestroy(){web.destroy();super.onDestroy();}
}
