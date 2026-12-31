package com.sahand.rvcontrol2027;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.webkit.WebView;
import android.webkit.WebSettings;
import android.webkit.WebViewClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.SslErrorHandler;
import android.net.http.SslError;
import android.widget.Toast;
import java.io.InputStream;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

public final class MainActivity extends Activity {
    private static final String ASSET_HOST="appassets.androidplatform.net";
    private static final String LOCAL="https://"+ASSET_HOST+"/assets/index.html";
    private static final String WEB_HOST="dokhtaran1-dot.github.io";
    private static final Set<String> FILES=new HashSet<>(Arrays.asList(
      "index.html","rv-modules.js","mall-payroll.js","mall-performance.js","combined-payroll.js",
      "hr-control.js","rollout.js","rv-performance.js","staff-private.js","qrcode.min.js"));
    private WebView web;
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(8,26,21));
        getWindow().setNavigationBarColor(Color.rgb(8,26,21));
        web=new WebView(this);
        web.setBackgroundColor(Color.rgb(8,26,21));
        WebSettings ws=web.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        ws.setAllowFileAccess(false);
        ws.setAllowContentAccess(false);
        ws.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        ws.setJavaScriptCanOpenWindowsAutomatically(false);
        ws.setSupportMultipleWindows(false);
        ws.setDefaultTextEncodingName("UTF-8");
        web.setWebViewClient(new WebViewClient() {
            @Override public WebResourceResponse shouldInterceptRequest(WebView view,WebResourceRequest request) {
                Uri u=request.getUrl();
                if (!"https".equals(u.getScheme())||!ASSET_HOST.equals(u.getHost())) return null;
                String path=u.getPath();
                if(path==null||!path.startsWith("/assets/")) return blocked();
                String name=path.substring(8);
                if(!FILES.contains(name)) return blocked();
                try {
                    InputStream in=getAssets().open(name);
                    return new WebResourceResponse(name.endsWith(".html")?"text/html":"application/javascript","UTF-8",in);
                } catch(Exception e) { return blocked(); }
            }
            @Override public boolean shouldOverrideUrlLoading(WebView view,WebResourceRequest request) {
                if(!request.isForMainFrame())return false;
                Uri u=request.getUrl();
                if("https".equals(u.getScheme()) && ASSET_HOST.equals(u.getHost()) && "/assets/index.html".equals(u.getPath()))return false;
                String internal=scanLocation(u);
                if(internal!=null){web.loadUrl(internal);return true;}
                Toast.makeText(MainActivity.this,"این آدرس خارج از برنامه است.",Toast.LENGTH_SHORT).show();
                return true;
            }
            @Override public void onReceivedSslError(WebView view,SslErrorHandler handler,SslError error) {
                handler.cancel();
                Toast.makeText(MainActivity.this,"اتصال امن برقرار نشد.",Toast.LENGTH_SHORT).show();
            }
        });
        setContentView(web);
        String fromLink=scanLocation(getIntent()==null?null:getIntent().getData());
        web.loadUrl(fromLink==null?LOCAL:fromLink);
    }
    private WebResourceResponse blocked(){
        return new WebResourceResponse("text/plain","UTF-8",404,"Not Found",java.util.Collections.emptyMap(),new java.io.ByteArrayInputStream(new byte[0]));
    }
    private String scanLocation(Uri u){
        if(u==null||!"https".equals(u.getScheme())||!WEB_HOST.equals(u.getHost())||u.getPath()==null||!u.getPath().startsWith("/rv-control/"))return null;
        String token=u.getFragment();
        if(token==null||!token.matches("scan=[A-Za-z0-9._~=-]{8,512}"))return null;
        return LOCAL+"#"+token;
    }
    @Override protected void onNewIntent(Intent intent){
        super.onNewIntent(intent);setIntent(intent);
        String link=scanLocation(intent.getData());if(link!=null&&web!=null)web.loadUrl(link);
    }
    @Override public void onBackPressed(){if(web!=null&&web.canGoBack())web.goBack();else super.onBackPressed();}
}
