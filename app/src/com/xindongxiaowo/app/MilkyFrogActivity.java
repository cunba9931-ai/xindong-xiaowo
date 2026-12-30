package com.xindongxiaowo.app;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

// 奶蛙游戏厅：只用 WebView 打开官网合集页，不复制任何游戏素材。
public class MilkyFrogActivity extends Activity {
  static final String HOME_URL = "https://milkyfrog.com/games";
  static final int DEEP = 0xFFE8437A, INK = 0xFF3A2E35, MUT = 0xFF9A8A92, BG = 0xFFFFF5F8;

  WebView web;
  ProgressBar progress;
  LinearLayout errorBox;
  TextView errorText;
  boolean mainFrameFailed = false;

  int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

  GradientDrawable round(int c, float r) {
    GradientDrawable g = new GradientDrawable();
    g.setColor(c);
    g.setCornerRadius(dp((int) r));
    return g;
  }

  TextView tv(String t, int sz, int c, boolean b) {
    TextView v = new TextView(this);
    v.setText(t);
    v.setTextSize(sz);
    v.setTextColor(c);
    if (b) v.setTypeface(Typeface.DEFAULT_BOLD);
    return v;
  }

  Button barButton(String t, View.OnClickListener l) {
    Button b = new Button(this);
    b.setText(t);
    b.setTextSize(14);
    b.setTextColor(DEEP);
    b.setTypeface(Typeface.DEFAULT_BOLD);
    b.setBackground(round(0xFFFFE3EC, 14));
    b.setPadding(dp(10), dp(8), dp(10), dp(8));
    b.setMinWidth(0);
    b.setMinHeight(0);
    b.setOnClickListener(l);
    return b;
  }

  Button primaryButton(String t, View.OnClickListener l) {
    Button b = barButton(t, l);
    GradientDrawable g = new GradientDrawable(
        GradientDrawable.Orientation.TL_BR, new int[]{0xFFFF7AA2, DEEP});
    g.setCornerRadius(dp(16));
    b.setBackground(g);
    b.setTextColor(Color.WHITE);
    b.setTextSize(15);
    b.setPadding(dp(12), dp(12), dp(12), dp(12));
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
    p.setMargins(0, dp(6), 0, dp(6));
    b.setLayoutParams(p);
    return b;
  }

  @Override
  protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);

    LinearLayout root = new LinearLayout(this);
    root.setOrientation(LinearLayout.VERTICAL);
    root.setBackgroundColor(BG);

    LinearLayout bar = new LinearLayout(this);
    bar.setOrientation(LinearLayout.HORIZONTAL);
    bar.setGravity(Gravity.CENTER_VERTICAL);
    bar.setBackgroundColor(Color.WHITE);
    bar.setPadding(dp(10), dp(8), dp(10), dp(8));
    bar.setElevation(dp(4));

    Button back = barButton("← 返回游戏页", v -> goBackOrFinish());
    bar.addView(back, new LinearLayout.LayoutParams(-2, -2));

    TextView title = tv("🐸 奶蛙游戏厅", 17, INK, true);
    title.setGravity(Gravity.CENTER);
    bar.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));

    Button browser = barButton("浏览器打开", v -> openInBrowser());
    bar.addView(browser, new LinearLayout.LayoutParams(-2, -2));
    root.addView(bar);

    progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
    progress.setMax(100);
    progress.setVisibility(View.GONE);
    root.addView(progress, new LinearLayout.LayoutParams(-1, dp(3)));

    FrameLayout holder = new FrameLayout(this);

    web = new WebView(this);
    WebSettings s = web.getSettings();
    s.setJavaScriptEnabled(true);
    s.setDomStorageEnabled(true);
    s.setLoadWithOverviewMode(true);
    s.setUseWideViewPort(true);
    s.setBuiltInZoomControls(true);
    s.setDisplayZoomControls(false);
    s.setMediaPlaybackRequiresUserGesture(false);
    s.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
    web.setWebChromeClient(new WebChromeClient() {
      @Override public void onProgressChanged(WebView view, int newProgress) {
        progress.setProgress(newProgress);
        progress.setVisibility(newProgress >= 100 ? View.GONE : View.VISIBLE);
      }
    });
    web.setWebViewClient(new WebViewClient() {
      @Override
      public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
        return handleUrl(request.getUrl());
      }

      @Override
      public boolean shouldOverrideUrlLoading(WebView view, String url) {
        return handleUrl(Uri.parse(url));
      }

      @Override
      public void onPageStarted(WebView view, String url, android.graphics.Bitmap favicon) {
        mainFrameFailed = false;
        errorBox.setVisibility(View.GONE);
        web.setVisibility(View.VISIBLE);
        progress.setVisibility(View.VISIBLE);
      }

      @Override
      public void onPageFinished(WebView view, String url) {
        progress.setVisibility(View.GONE);
        if (!mainFrameFailed) {
          errorBox.setVisibility(View.GONE);
          web.setVisibility(View.VISIBLE);
        }
      }

      @Override
      public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
        if (request.isForMainFrame()) {
          showError("页面加载失败，检查一下网络再重试。");
        }
      }

      @Override
      public void onReceivedHttpError(WebView view, WebResourceRequest request,
                                      WebResourceResponse errorResponse) {
        if (request.isForMainFrame() && errorResponse.getStatusCode() >= 400) {
          showError("页面打开失败（" + errorResponse.getStatusCode() + "），可以重试或用浏览器打开。");
        }
      }
    });
    holder.addView(web, new FrameLayout.LayoutParams(-1, -1));

    errorBox = new LinearLayout(this);
    errorBox.setOrientation(LinearLayout.VERTICAL);
    errorBox.setGravity(Gravity.CENTER);
    errorBox.setPadding(dp(28), dp(28), dp(28), dp(28));
    errorBox.setBackgroundColor(BG);
    errorBox.setVisibility(View.GONE);
    TextView frog = tv("🐸", 56, INK, false);
    frog.setGravity(Gravity.CENTER);
    errorBox.addView(frog);
    errorText = tv("页面加载失败，检查一下网络再重试。", 16, INK, true);
    errorText.setGravity(Gravity.CENTER);
    errorText.setPadding(0, dp(12), 0, dp(12));
    errorBox.addView(errorText);
    errorBox.addView(primaryButton("重新加载", v -> {
      errorBox.setVisibility(View.GONE);
      web.setVisibility(View.VISIBLE);
      String url = web.getUrl();
      web.loadUrl(url == null || url.length() == 0 ? HOME_URL : url);
    }));
    Button errorBrowser = barButton("用浏览器打开", v -> openInBrowser());
    LinearLayout.LayoutParams ebp = new LinearLayout.LayoutParams(-1, -2);
    ebp.setMargins(0, dp(6), 0, dp(6));
    errorBrowser.setLayoutParams(ebp);
    errorBox.addView(errorBrowser);
    errorBox.addView(barButton("← 返回游戏页", v -> finish()));
    holder.addView(errorBox, new FrameLayout.LayoutParams(-1, -1));

    root.addView(holder, new LinearLayout.LayoutParams(-1, 0, 1f));
    setContentView(root);
    web.loadUrl(HOME_URL);
  }

  boolean handleUrl(Uri uri) {
    if (uri == null) return true;
    String scheme = uri.getScheme();
    if ("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme)) {
      return false; // 页面内跳转继续留在 WebView 里
    }
    try {
      startActivity(new Intent(Intent.ACTION_VIEW, uri));
    } catch (Exception e) {
      Toast.makeText(this, "这个链接打不开，可以试试浏览器打开", Toast.LENGTH_SHORT).show();
    }
    return true;
  }

  void showError(String msg) {
    mainFrameFailed = true;
    progress.setVisibility(View.GONE);
    errorText.setText(msg);
    web.setVisibility(View.GONE);
    errorBox.setVisibility(View.VISIBLE);
  }

  void openInBrowser() {
    String url = web == null ? null : web.getUrl();
    if (url == null || url.length() == 0 || mainFrameFailed) url = HOME_URL;
    try {
      startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
    } catch (Exception e) {
      Toast.makeText(this, "没有找到能打开链接的浏览器", Toast.LENGTH_SHORT).show();
    }
  }

  void goBackOrFinish() {
    if (web != null && errorBox.getVisibility() != View.VISIBLE && web.canGoBack()) {
      web.goBack();
    } else {
      finish();
    }
  }

  @Override
  public void onBackPressed() {
    goBackOrFinish();
  }

  @Override
  protected void onDestroy() {
    if (web != null) {
      web.stopLoading();
      web.destroy();
      web = null;
    }
    super.onDestroy();
  }
}
