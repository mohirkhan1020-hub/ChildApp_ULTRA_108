package com.example.childapp.youtube;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Color;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

public final class HybridYouTubePlayerView {

    public interface PlayerEvents {
        void onIframeError(int errorCode);
        void onIframeReady();
    }

    private final WebView webView;
    private boolean isLoaded = false;

    @SuppressLint({"SetJavaScriptEnabled", "AddJavascriptInterface"})
    public HybridYouTubePlayerView(Context ctx, ViewGroup container, PlayerEvents events) {
        webView = new WebView(ctx);
        webView.setBackgroundColor(Color.BLACK);
        webView.setLayerType(WebView.LAYER_TYPE_HARDWARE, null);

        CookieManager cm = CookieManager.getInstance();
        cm.setAcceptCookie(true);
        cm.setAcceptThirdPartyCookies(webView, true);

        WebSettings ws = webView.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        ws.setDatabaseEnabled(true);
        ws.setMediaPlaybackRequiresUserGesture(false);
        ws.setLoadWithOverviewMode(true);
        ws.setUseWideViewPort(true);
        ws.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        ws.setUserAgentString(VpnResilientNetwork.USER_AGENT);

        webView.addJavascriptInterface(new Object() {
            @JavascriptInterface
            public void onReady() {
                if (events != null) webView.post(events::onIframeReady);
            }

            @JavascriptInterface
            public void onError(int code) {
                if (events != null) webView.post(() -> events.onIframeError(code));
            }
        }, "AndroidBridge");

        webView.setWebChromeClient(new WebChromeClient());
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return false;
            }
        });

        container.addView(webView, 0, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));
    }

    public void loadVideo(String videoId) {
        isLoaded = true;
        webView.setVisibility(android.view.View.VISIBLE);
        String html = "<!DOCTYPE html><html><head>"
                + "<meta name='viewport' content='width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no'>"
                + "<style>html,body,#player{margin:0;padding:0;width:100%;height:100%;background:#000;overflow:hidden;}</style>"
                + "</head><body><div id='player'></div>"
                + "<script src='https://www.youtube.com/iframe_api'></script>"
                + "<script>"
                + "var player;"
                + "function onYouTubeIframeAPIReady() {"
                + "  player = new YT.Player('player', {"
                + "    height: '100%', width: '100%', videoId: '" + videoId + "',"
                + "    host: 'https://www.youtube.com',"
                + "    playerVars: {'autoplay': 1, 'playsinline': 1, 'controls': 1, 'rel': 0, 'modestbranding': 1, 'origin': 'https://www.youtube.com'},"
                + "    events: {"
                + "      'onReady': function(e){ e.target.playVideo(); AndroidBridge.onReady(); },"
                + "      'onError': function(e){ AndroidBridge.onError(e.data); }"
                + "    }"
                + "  });"
                + "}"
                + "</script></body></html>";
        webView.loadDataWithBaseURL("https://www.youtube.com", html, "text/html", "utf-8", null);
    }

    public void loadMobileWatchFallback(String videoId) {
        isLoaded = true;
        webView.setVisibility(android.view.View.VISIBLE);
        webView.loadUrl("https://m.youtube.com/watch?v=" + videoId);
    }

    public void setPlaybackSpeed(float speed) {
        if (isLoaded) {
            webView.evaluateJavascript("if(player && player.setPlaybackRate) player.setPlaybackRate(" + speed + ");", null);
        }
    }

    public void hideAndStop() {
        if (isLoaded) {
            isLoaded = false;
            webView.loadUrl("about:blank");
        }
        webView.setVisibility(android.view.View.GONE);
    }

    public void destroy() {
        try {
            webView.loadUrl("about:blank");
            webView.destroy();
        } catch (Throwable ignored) {}
    }
}
