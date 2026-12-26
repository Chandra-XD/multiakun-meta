package id.pnggilajacn.multiakun;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.webkit.CookieManager;
import android.webkit.PermissionRequest;
import android.webkit.ServiceWorkerClient;
import android.webkit.ServiceWorkerController;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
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

public final class WebActivity extends Activity {

    public static final String EXTRA_PROFILE = "profile";
    public static final String EXTRA_NAME = "name";
    public static final String EXTRA_USAGE = "usage";

    private static final String HOME_URL = "https://muse.ai/";
    private static final String USAGE_URL = "https://muse.ai/";
    private static final int FILE_CHOOSER = 41;
    // Naikkan tiap rilis yang perlu membuang cache web lama sekali jalan.
    private static final int CACHE_BUST_VERSION = 8;

    private WebView webView;
    private ProgressBar progress;
    private FrameLayout stage;
    private LinearLayout stuckBanner;
    private TextView usageBar;
    private String profileName;
    private ValueCallback<Uri[]> fileCallback;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private long previewSeenAt = 0L;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED);
        profileName = getIntent().getStringExtra(EXTRA_PROFILE);
        String accountName = getIntent().getStringExtra(EXTRA_NAME);
        if (profileName == null) {
            finish();
            return;
        }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        boolean dark = getSharedPreferences("ui", MODE_PRIVATE).getBoolean("dark", false);
        root.setBackgroundColor(dark ? Color.rgb(15, 17, 23) : Color.WHITE);

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackgroundColor(Color.rgb(17, 24, 39));
        bar.setPadding(dp(8), dp(8), dp(8), dp(8));

        Button back = barButton("‹ Akun");
        back.setTextSize(14);
        back.setOnClickListener(v -> finish());
        bar.addView(back);

        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setPadding(dp(10), 0, dp(6), 0);

        TextView title = new TextView(this);
        title.setText(accountName == null ? "Akun" : accountName);
        title.setTextColor(Color.WHITE);
        title.setTextSize(16);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setSingleLine(true);
        titles.addView(title, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView subtitle = new TextView(this);
        subtitle.setText("muse.ai  •  sesi akun ini");
        subtitle.setTextColor(Color.rgb(156, 163, 175));
        subtitle.setTextSize(11);
        subtitle.setSingleLine(true);
        titles.addView(subtitle, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        bar.addView(titles, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Button usage = barButton("📊 Limit");
        usage.setOnClickListener(v -> openUsage());
        bar.addView(usage);

        Button home = barButton("⌂");
        home.setOnClickListener(v -> webView.loadUrl(HOME_URL));
        bar.addView(home);

        Button reload = barButton("↻");
        reload.setOnClickListener(v -> webView.reload());
        bar.addView(reload);

        // Jalan keluar kalau pratinjau browser Muse tetap muter di WebView:
        // buka halaman yang sama di Chrome asli, sesi login di sana terpisah.
        Button desktop = barButton("🖥");
        desktop.setOnClickListener(v -> toggleDesktop());
        bar.addView(desktop);


        root.addView(bar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        usageBar = new TextView(this);
        usageBar.setTextSize(14);
        usageBar.setTypeface(Typeface.DEFAULT_BOLD);
        usageBar.setTextColor(dark ? Color.rgb(209,213,219) : Color.rgb(55,65,81));
        usageBar.setBackgroundColor(dark ? Color.rgb(28,31,40) : Color.rgb(243,244,246));
        usageBar.setPadding(dp(14), dp(7), dp(14), dp(7));
        usageBar.setOnClickListener(v -> openUsage());
        root.addView(usageBar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        showStoredUsage();

        stuckBanner = new LinearLayout(this);
        stuckBanner.setOrientation(LinearLayout.HORIZONTAL);
        stuckBanner.setGravity(Gravity.CENTER_VERTICAL);
        stuckBanner.setBackgroundColor(Color.rgb(254, 243, 199));
        stuckBanner.setPadding(dp(10), dp(6), dp(10), dp(6));
        stuckBanner.setVisibility(View.GONE);
        TextView stuckText = new TextView(this);
        stuckText.setText("Pratinjau nggak kebuka di app? Buka di Chrome aja:");
        stuckText.setTextColor(Color.rgb(120, 53, 15));
        stuckText.setTextSize(13);
        stuckBanner.addView(stuckText,
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Button stuckBtn = new Button(this);
        stuckBtn.setText("🌐 Buka Pratinjau di Chrome");
        stuckBtn.setTextSize(13);
        stuckBtn.setOnClickListener(v -> openInChrome());
        stuckBanner.addView(stuckBtn);
        root.addView(stuckBanner, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(100);
        root.addView(progress, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(3)));

        stage = new FrameLayout(this);
        webView = new WebView(this);
        stage.addView(webView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        root.addView(stage, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);

        configure(webView);
        webView.setWebViewClient(mainClient());
        webView.setWebChromeClient(chromeClient());

        // Service worker Muse harus boleh jalan dan mengambil jaringan
        // sendiri; kembalikan null supaya permintaan diteruskan apa adanya.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            ServiceWorkerController.getInstance().setServiceWorkerClient(new ServiceWorkerClient() {
                @Override
                public WebResourceResponse shouldInterceptRequest(WebResourceRequest request) {
                    return null;
                }
            });
        }

        // Buang cache web lama sekali saja per versi: bundel muse.ai basi
        // bisa bikin pratinjau muter terus. Cookie dan sesi tidak disentuh.
        android.content.SharedPreferences ui = getSharedPreferences("ui", MODE_PRIVATE);
        if (ui.getInt("cacheBust", 0) < CACHE_BUST_VERSION) {
            webView.clearCache(true);
            ui.edit().putInt("cacheBust", CACHE_BUST_VERSION).apply();
        }

        // Pasang sesi akun ini dulu, baru muat halaman, supaya tidak ada
        // sisa sesi akun lain yang ikut terbawa.
        boolean openUsage = getIntent().getBooleanExtra(EXTRA_USAGE, false);
        SessionManager.attach(this, webView, profileName,
                () -> webView.loadUrl(openUsage ? USAGE_URL : HOME_URL));
        handler.postDelayed(this::watchPreviewStuck, 5000);
        handler.postDelayed(() -> scrapeUsageFrom(webView), 3000);
        handler.postDelayed(() -> scrapeUsageFrom(webView), 7000);
        if (!openUsage) {
            handler.postDelayed(this::startBackgroundUsage, 3000);
        }
    }

    /** Pengaturan WebView lengkap, dipakai jendela utama dan popup. */
    @SuppressLint("SetJavaScriptEnabled")
    private void configure(WebView view) {
        // Jembatan hasil quota: script yang disuntik di halaman muse.ai
        // mengirim teks limit jadi ke sini (evaluateJavascript tidak
        // menunggu Promise, jadi hasilnya lewat jembatan ini).
        view.addJavascriptInterface(new QuotaBridge(text -> handler.post(() -> {
            usageFound = true;
            quotaFromApi = true;
            getSharedPreferences("usage", MODE_PRIVATE).edit()
                    .putString(profileName, text).apply();
            usageBar.setText("📊 Limit: " + text);
            stopProbe();
        })), "MultiAkunQuota");
        view.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            view.setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, true);
        }
        WebSettings s = view.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(true);
        s.setAllowFileAccessFromFileURLs(true);
        s.setAllowUniversalAccessFromFileURLs(true);
        s.setAllowContentAccess(true);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setSupportZoom(true);
        s.setBuiltInZoomControls(true);
        s.setDisplayZoomControls(false);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setSupportMultipleWindows(true);
        s.setJavaScriptCanOpenWindowsAutomatically(true);
        // Pratinjau browser Muse bisa memuat iframe/stream dari skema
        // campuran; mode kompatibilitas kadang menahannya sampai muter terus.
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        s.setLoadsImagesAutomatically(true);
        s.setBlockNetworkImage(false);
        s.setBlockNetworkLoads(false);
        s.setSaveFormData(true);
        s.setGeolocationEnabled(false);
        s.setOffscreenPreRaster(true);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            s.setSafeBrowsingEnabled(true);
        }
        // Samarkan sebagai Chrome Android biasa: UA bawaan WebView mengandung
        // penanda "; wv" dan "Version/4.0" yang membuat sebagian halaman
        // (termasuk pratinjau) menolak jalan dan hanya menampilkan pemuat.
        String ua = s.getUserAgentString();
        if (ua != null) {
            s.setUserAgentString(ua.replace("; wv", "").replace("Version/4.0 ", ""));
        }
        applyUserAgent(view);
        CookieManager cookies = CookieManager.getInstance();
        cookies.setAcceptCookie(true);
        cookies.setAcceptThirdPartyCookies(view, true);
    }

    private WebViewClient mainClient() {
        return new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                String scheme = uri.getScheme();
                if ("http".equals(scheme) || "https".equals(scheme)) {
                    // Semua tautan https tetap di dalam WebView: pratinjau
                    // web Muse dimuat dari domain lain, melemparnya ke
                    // browser luar membuat pratinjau muter terus.
                    return false;
                }
                openExternal(uri);
                return true;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                CookieManager.getInstance().flush();
                SessionManager.persist(WebActivity.this, profileName);
                handler.postDelayed(WebActivity.this::scrapeUsage, 2500);
            }
        };
    }

    private WebChromeClient chromeClient() {
        return new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                progress.setProgress(newProgress);
                progress.setVisibility(newProgress >= 100 ? View.GONE : View.VISIBLE);
            }

            @Override
            public void onPermissionRequest(PermissionRequest request) {
                // Kamera/mikrofon/DRM untuk pratinjau dan media di halaman.
                request.grant(request.getResources());
            }

            @Override
            public boolean onCreateWindow(WebView view, boolean isDialog,
                                          boolean isUserGesture, Message resultMsg) {
                // Popup WAJIB ditempel ke layar: popup yang tidak terpasang
                // tidak pernah selesai dimuat, opener-nya menunggu terus
                // (gejala "Menyiapkan pratinjau browser" muter).
                final WebView popup = new WebView(WebActivity.this);
                configure(popup);
                SessionManager.attachProfileOnly(popup, profileName);
                final LinearLayout holder = new LinearLayout(WebActivity.this);
                holder.setOrientation(LinearLayout.VERTICAL);
                holder.setBackgroundColor(Color.WHITE);
                Button close = new Button(WebActivity.this);
                close.setText("✕ Tutup jendela");
                close.setOnClickListener(v -> closePopup(holder, popup));
                holder.addView(close, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                holder.addView(popup, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
                popup.setWebViewClient(new WebViewClient() {
                    @Override
                    public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                        String scheme = r.getUrl().getScheme();
                        if ("http".equals(scheme) || "https".equals(scheme)) {
                            return false;
                        }
                        openExternal(r.getUrl());
                        return true;
                    }

                    @Override
                    public void onPageFinished(WebView v, String url) {
                        CookieManager.getInstance().flush();
                    }
                });
                popup.setWebChromeClient(new WebChromeClient() {
                    @Override
                    public void onCloseWindow(WebView window) {
                        closePopup(holder, popup);
                    }

                    @Override
                    public void onPermissionRequest(PermissionRequest request) {
                        request.grant(request.getResources());
                    }
                });
                stage.addView(holder, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
                WebView.WebViewTransport transport = (WebView.WebViewTransport) resultMsg.obj;
                transport.setWebView(popup);
                resultMsg.sendToTarget();
                return true;
            }

            @Override
            public void onCloseWindow(WebView window) {
                if (window == webView) {
                    finish();
                }
            }

            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback,
                                             FileChooserParams params) {
                if (fileCallback != null) {
                    fileCallback.onReceiveValue(null);
                }
                fileCallback = callback;
                Intent intent = params.createIntent();
                try {
                    startActivityForResult(intent, FILE_CHOOSER);
                } catch (Exception e) {
                    fileCallback = null;
                    return false;
                }
                return true;
            }
        };
    }

    private void closePopup(View holder, WebView popup) {
        stage.removeView(holder);
        popup.destroy();
        CookieManager.getInstance().flush();
        SessionManager.persist(this, profileName);
    }

    /** Deteksi teks pemuat pratinjau yang kelamaan, lalu tawarkan Chrome. */
    private void watchPreviewStuck() {
        if (webView == null) {
            return;
        }
        webView.evaluateJavascript(
                "(document.body && document.body.innerText.indexOf('Menyiapkan pratinjau browser') >= 0)",
                value -> {
                    if ("true".equals(value)) {
                        if (previewSeenAt == 0L) {
                            previewSeenAt = System.currentTimeMillis();
                        } else if (System.currentTimeMillis() - previewSeenAt > 10000) {
                            stuckBanner.setVisibility(View.GONE);
                        }
                    } else {
                        previewSeenAt = 0L;
                        stuckBanner.setVisibility(View.GONE);
                    }
                });
        handler.postDelayed(this::watchPreviewStuck, 8000);
    }

    private void openUsage() {
        // Usage Muse adalah dialog di dalam muse.ai, bukan halaman
        // /settings (itu yang menampilkan "halaman tidak tersedia").
        // Jadi cukup segarkan data quota dari halaman utama dan
        // tampilkan hasilnya di dialog app sendiri.
        String saved = getSharedPreferences("usage", MODE_PRIVATE)
                .getString(profileName, null);
        new android.app.AlertDialog.Builder(this)
                .setTitle("📊 Limit akun ini")
                .setMessage(saved != null ? saved
                        : "Limit lagi dicari otomatis, tunggu beberapa detik lalu ketuk Limit lagi.")
                .setPositiveButton("Tutup", null)
                .show();
        injectQuotaScript(webView);
        handler.postDelayed(() -> injectQuotaScript(webView), 3000);
        handler.postDelayed(() -> scrapeUsageFrom(webView), 3000);
    }

    private void showStoredUsage() {
        String saved = getSharedPreferences("usage", MODE_PRIVATE)
                .getString(profileName, null);
        usageBar.setText(saved != null ? "📊 Limit: " + saved
                : "📊 Limit minggu ini lagi dicari otomatis… ketuk untuk buka");
    }

    private WebView usageProbe;
    private int probeTries = 0;
    private boolean usageFound = false;
    private boolean quotaFromApi = false;

    /**
     * Cari limit otomatis di latar belakang: WebView tersembunyi membuka
     * halaman settings akun ini dan membaca persen + reset, jadi limit
     * langsung kelihatan di bar/kartu tanpa BOS buka halaman dulu.
     */
    private void startBackgroundUsage() {
        if (usageProbe != null || usageFound) {
            return;
        }
        usageProbe = new WebView(this);
        configure(usageProbe);
        SessionManager.attachProfileOnly(usageProbe, profileName);
        usageProbe.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                handler.postDelayed(() -> injectQuotaScript(usageProbe), 2500);
                handler.postDelayed(() -> scrapeUsageFrom(usageProbe), 4000);
            }
        });
        usageProbe.setVisibility(View.INVISIBLE);
        stage.addView(usageProbe, new FrameLayout.LayoutParams(dp(1), dp(1)));
        usageProbe.loadUrl(USAGE_URL);
        handler.postDelayed(this::probeTick, 6000);
    }

    private void probeTick() {
        if (usageFound || usageProbe == null) {
            stopProbe();
            return;
        }
        probeTries++;
        injectQuotaScript(usageProbe);
        scrapeUsageFrom(usageProbe);
        if (probeTries >= 12) {
            stopProbe();
            if (!usageFound) {
                usageBar.setText("📊 Limit belum terbaca — ketuk di sini untuk buka halaman limit");
            }
            return;
        }
        handler.postDelayed(this::probeTick, 6000);
    }

    private void stopProbe() {
        if (usageProbe != null) {
            stage.removeView(usageProbe);
            usageProbe.destroy();
            usageProbe = null;
        }
    }

    /**
     * Ambil quota langsung dari data subscription muse.ai, bukan scrape
     * teks halaman (halaman settings tidak selalu menampilkan persennya
     * sebagai teks, itu sebabnya cara lama sering kosong).
     *
     * Tekniknya: muse.ai itu Next.js/Turbopack. Di dalam halamannya ada
     * server action fetchSubscriptionAction yang mengembalikan data
     * subscription termasuk usage.percentUsed dan resetsAt — data yang
     * sama yang dipakai halaman settings buat menggambar bar limit.
     * Script ini mencari id action itu di chunk JS yang sudah dimuat,
     * memanggilnya lewat callServer bawaan runtime, lalu memetakan
     * hasilnya jadi teks sisa persen + jadwal reset.
     */
    private void injectQuotaScript(WebView view) {
        if (view == null) {
            return;
        }
        String url = view.getUrl();
        if (url == null || !url.contains("muse.ai")) {
            return;
        }
        view.evaluateJavascript(QUOTA_JS, null);
    }

    private static final String QUOTA_JS =
            "(function(){try{"
            + "if(window.__multiQuotaBusy)return;window.__multiQuotaBusy=true;"
            + "var done=function(){window.__multiQuotaBusy=false};"
            + "var fmtReset=function(v){"
            + "if(v==null)return '';"
            + "var ms=typeof v==='number'?(v>1e12?v:v*1000):Date.parse(v);"
            + "if(!ms||isNaN(ms))return '';"
            + "var d=new Date(ms);"
            + "var bln=['Jan','Feb','Mar','Apr','Mei','Jun','Jul','Agu','Sep','Okt','Nov','Des'];"
            + "var pad=function(n){return(n<10?'0':'')+n};"
            + "return 'reset '+d.getDate()+' '+bln[d.getMonth()]+' '+pad(d.getHours())+'.'+pad(d.getMinutes());};"
            + "var mapSub=function(node){"
            + "if(!node||typeof node!=='object')return null;"
            + "var s=(node.subscription&&node.subscription.usage)?node.subscription:node;"
            + "var u=s&&s.usage;"
            + "if(!u||typeof u!=='object')return null;"
            + "if(!('percentUsed'in u)&&!('percent_used'in u)&&!('state'in u)"
            + "&&!('quotaStatus'in u)&&!('quota_status'in u))return null;"
            + "var raw=typeof u.percentUsed==='number'?u.percentUsed:u.percent_used;"
            + "var parts=[];"
            + "if(u.state==='UNLIMITED'){parts.push('Tanpa batas');}"
            + "else if(typeof raw==='number'&&isFinite(raw)){"
            + "var used=Math.max(0,Math.min(100,Math.round(raw)));"
            + "parts.push('Terpakai '+used+'%');"
            + "parts.push('Sisa '+(100-used)+'%');}"
            + "else if((u.quotaStatus||u.quota_status)==='DEPLETED'){parts.push('Terpakai 100%');parts.push('Sisa 0%');}"
            + "else return null;"
            + "var sub=s.statusSubtitle||s.status_subtitle||s.usageRowFooter||s.usage_row_footer||'';"
            + "var rst=fmtReset(u.resetsAt!=null?u.resetsAt:u.resets_at);"
            + "if(rst)parts.push(rst);else if(sub)parts.push(String(sub).trim());"
            + "var tBal=typeof s.topupBalance==='number'?s.topupBalance:s.topup_balance;"
            + "var tTot=typeof s.topupTotal==='number'?s.topupTotal:s.topup_total;"
            + "var tVal=s.topupRowValueLabel||s.topup_row_value_label||'';"
            + "if(typeof tTot==='number'&&tTot>0&&typeof tBal==='number'){"
            + "var tUsed=Math.max(0,Math.min(100,Math.round(((tTot-tBal)/tTot)*100)));"
            + "parts.push('Ekstra sisa '+(100-tUsed)+'%');}"
            + "else if(tVal)parts.push('Ekstra: '+String(tVal).trim());"
            + "return parts.join('  •  ');};"
            + "var send=function(node){var t=mapSub(node);"
            + "if(t&&window.MultiAkunQuota){window.MultiAkunQuota.onQuota(t);return true}return false};"
            + "(async function(){try{"
            + "var tp=globalThis.TURBOPACK;"
            + "if(!tp||Array.isArray(tp)||typeof tp.push!=='function'){done();return}"
            + "if(!window.__multiTp){"
            + "tp.push(['__multi_init__',999999992,function(ctx){window.__multiTp=ctx}]);"
            + "tp.push(['__multi_run__',{otherChunks:[],runtimeModuleIds:[999999992]}]);}"
            + "var ctx=window.__multiTp;if(!ctx){done();return}"
            + "if(!window.__multiActionId){"
            + "var scripts=Array.from(document.querySelectorAll('script[src*=\"/_next/static/\"]'));"
            + "for(var i=0;i<scripts.length;i++){"
            + "try{var txt=await fetch(scripts[i].src,{cache:'force-cache'}).then(function(r){return r.text()});"
            + "var m=txt.match(/createServerReference\\)\\(\"([0-9a-f]{32,64})\"[^\\)]*\"fetchSubscriptionAction\"\\)/);"
            + "if(m){window.__multiActionId=m[1];break}"
            + "var mp=txt.match(/\\.A\\((\\d+)\\)\\.then\\(\\(\\{preloadHatchSettingsData\\b/);"
            + "if(mp)window.__multiPreloadId=parseInt(mp[1],10);"
            + "}catch(e){}}}"
            + "if(window.__multiPreloadId&&typeof ctx.A==='function'){"
            + "await ctx.A(window.__multiPreloadId).catch(function(){});}"
            + "var callServer=null;"
            + "if(ctx.c&&typeof ctx.c.values==='function'){"
            + "for(var mod of ctx.c.values()){"
            + "if(mod&&mod.exports&&typeof mod.exports.callServer==='function'){"
            + "callServer=mod.exports.callServer;break}}}"
            + "var aid=window.__multiActionId;"
            + "if(callServer&&aid){"
            + "var res=await callServer(aid,[{includeAgreement:true}]);"
            + "send(res);}"
            + "}catch(e){}done();})();"
            + "}catch(e){}})()";

    private void scrapeUsage() {
        injectQuotaScript(webView);
        scrapeUsageFrom(webView);
        handler.postDelayed(this::scrapeUsage, 20000);
    }

    /**
     * Ambil teks limit dari halaman muse.ai (persen terpakai/tersisa dan
     * jadwal reset), simpan per akun supaya tampil juga di daftar akun.
     * Dicari dari teks halaman, label aksesibilitas, dan progress bar.
     */
    private void scrapeUsageFrom(WebView view) {
        if (view == null) {
            return;
        }
        String js = "(function(){try{"
                + "var raw=(document.body?document.body.innerText:'');"
                + "var els=document.querySelectorAll('[aria-label],[title],[role=progressbar]');"
                + "for(var i=0;i<els.length;i++){raw+='\\n'+(els[i].getAttribute('aria-label')||'')"
                + "+' '+(els[i].getAttribute('title')||'')"
                + "+' '+(els[i].getAttribute('aria-valuenow')||'')+'%';}"
                + "var flat=raw.replace(/\\s+/g,' ');"
                + "var lines=raw.split('\\n').map(function(x){return x.trim()}).filter(Boolean);"
                + "var hit=lines.filter(function(x){return /%|reset|limit|usage|tersisa|sisa|pemakaian|allowance/i.test(x)&&x.length<160});"
                + "var pct=hit.filter(function(x){return x.indexOf('%')>=0});"
                + "var rst=hit.filter(function(x){return /reset/i.test(x)});"
                + "if(!pct.length){var m=flat.match(/[^.]{0,60}\\d{1,3}\\s*%[^.]{0,60}/g);if(m)pct=m.slice(0,2);}"
                + "if(!rst.length){var r=flat.match(/[^.]{0,40}reset[^.]{0,80}/i);if(r)rst=[r[0]];}"
                + "return pct.slice(0,2).concat(rst.slice(0,1)).join('  •  ');"
                + "}catch(e){return ''}})()";
        view.evaluateJavascript(js, value -> {
            if (value == null) {
                return;
            }
            String text = value.replace("\\u003C", "<")
                    .replaceAll("^\"|\"$", "")
                    .replace("\\\"", "\"")
                    .replace("\\n", " ").trim();
            if (!quotaFromApi && text.length() >= 4 && text.contains("%")) {
                usageFound = true;
                getSharedPreferences("usage", MODE_PRIVATE).edit()
                        .putString(profileName, text).apply();
                usageBar.setText("📊 Limit: " + text);
            }
        });
    }

    /** Mode desktop: sebagian pratinjau hanya jalan dengan UA desktop. */
    private void toggleDesktop() {
        android.content.SharedPreferences ui = getSharedPreferences("ui", MODE_PRIVATE);
        boolean desktop = !ui.getBoolean("desktopUa", false);
        ui.edit().putBoolean("desktopUa", desktop).apply();
        applyUserAgent(webView);
        webView.clearCache(true);
        webView.reload();
        Toast.makeText(this, desktop ? "Mode desktop aktif, halaman dimuat ulang."
                : "Mode HP aktif, halaman dimuat ulang.", Toast.LENGTH_SHORT).show();
    }

    private void applyUserAgent(WebView view) {
        boolean desktop = getSharedPreferences("ui", MODE_PRIVATE)
                .getBoolean("desktopUa", false);
        if (desktop) {
            view.getSettings().setUserAgentString(
                    "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 "
                    + "(KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36");
            view.getSettings().setUseWideViewPort(true);
            view.getSettings().setLoadWithOverviewMode(true);
        }
    }

    private void openInChrome() {
        String url = webView != null && webView.getUrl() != null ? webView.getUrl() : HOME_URL;
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            intent.setPackage("com.android.chrome");
            startActivity(intent);
        } catch (Exception e) {
            openExternal(Uri.parse(url));
        }
        Toast.makeText(this,
                "Dibuka di Chrome. Sesi di Chrome terpisah dari akun di app ini.",
                Toast.LENGTH_LONG).show();
    }

    private void openExternal(Uri uri) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (Exception ignored) {
            // Tidak ada aplikasi untuk tautan ini, abaikan.
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == FILE_CHOOSER && fileCallback != null) {
            Uri[] result = WebChromeClient.FileChooserParams.parseResult(resultCode, data);
            fileCallback.onReceiveValue(result);
            fileCallback = null;
        }
    }

    @Override
    public void onBackPressed() {
        if (stage != null && stage.getChildCount() > 1) {
            View top = stage.getChildAt(stage.getChildCount() - 1);
            if (top != usageProbe) {
                stage.removeView(top);
                return;
            }
        }
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onPause() {
        SessionManager.persist(this, profileName);
        CookieManager.getInstance().flush();
        if (webView != null) {
            webView.onPause();
        }
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (webView != null) {
            webView.onResume();
        }
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        stopProbe();
        SessionManager.persist(this, profileName);
        if (webView != null) {
            webView.destroy();
        }
        super.onDestroy();
    }

    private Button barButton(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextSize(18);
        b.setTextColor(Color.WHITE);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.rgb(31, 41, 55));
        bg.setCornerRadius(dp(10));
        b.setBackground(bg);
        b.setPadding(dp(10), dp(6), dp(10), dp(6));
        b.setMinWidth(dp(44));
        b.setMinimumWidth(dp(44));
        return b;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
