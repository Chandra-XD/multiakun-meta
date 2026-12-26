package id.pnggilajacn.multiakun;

import android.content.Context;
import android.content.SharedPreferences;
import android.webkit.CookieManager;
import android.webkit.WebStorage;
import android.webkit.WebView;

import androidx.webkit.ProfileStore;
import androidx.webkit.WebViewCompat;
import androidx.webkit.WebViewFeature;

/**
 * Pemisahan sesi antar akun.
 *
 * Jalur utama: profil WebView terpisah per akun (AndroidX Webkit
 * ProfileStore). Cookie, local storage, dan cache tiap profil benar-benar
 * terpisah, jadi satu akun tidak bisa melihat sesi akun lain.
 *
 * Jalur cadangan untuk WebView lama yang belum mendukung multi profil:
 * cookie akun yang sedang dibuka disimpan ke penyimpanan privat aplikasi,
 * lalu cookie dibersihkan dan cookie akun tujuan dipulihkan sebelum halaman
 * dimuat. Kata sandi tidak pernah disentuh; yang disimpan hanya cookie sesi
 * milik akun itu sendiri, sama seperti yang disimpan browser biasa.
 */
public final class SessionManager {

    /** Domain yang cookie sesinya ikut dipindah pada jalur cadangan. */
    private static final String[] COOKIE_URLS = {
            "https://muse.ai",
            "https://auth.muse.ai",
            "https://www.meta.ai",
            "https://meta.ai",
            "https://www.facebook.com",
            "https://facebook.com",
            "https://login.facebook.com",
            "https://accountscenter.facebook.com",
            "https://www.instagram.com",
            "https://instagram.com",
            "https://www.meta.com",
            "https://meta.com"
    };

    private SessionManager() {
    }

    public static boolean multiProfileSupported() {
        return WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE);
    }

    /**
     * Pasang sesi akun ke WebView, lalu jalankan {@code onReady} saat halaman
     * sudah aman dimuat.
     */
    public static void attach(Context context, WebView webView, String profileName, Runnable onReady) {
        if (multiProfileSupported()) {
            WebViewCompat.setProfile(webView, profileName);
            onReady.run();
            return;
        }
        restoreCookies(context, profileName, onReady);
    }

    /** Pasang profil yang sama ke popup, tanpa memuat halaman apa pun. */
    public static void attachProfileOnly(WebView webView, String profileName) {
        if (multiProfileSupported() && profileName != null) {
            try { WebViewCompat.setProfile(webView, profileName); } catch (Exception ignored) {}
        }
    }

    /** Simpan sesi akun yang sedang terbuka (hanya jalur cadangan). */
    public static void persist(Context context, String profileName) {
        if (multiProfileSupported()) {
            return;
        }
        CookieManager cm = CookieManager.getInstance();
        SharedPreferences prefs = cookiePrefs(context, profileName);
        SharedPreferences.Editor editor = prefs.edit();
        for (String url : COOKIE_URLS) {
            String cookies = cm.getCookie(url);
            if (cookies != null && !cookies.isEmpty()) {
                editor.putString(url, cookies);
            } else {
                editor.remove(url);
            }
        }
        editor.apply();
        cm.flush();
    }

    /** Hapus sesi akun untuk selamanya, dipakai saat akun dihapus dari daftar. */
    public static void deleteSession(Context context, String profileName) {
        if (multiProfileSupported()) {
            try {
                ProfileStore.getInstance().deleteProfile(profileName);
            } catch (Exception ignored) {
                // Profil mungkin belum pernah dibuat.
            }
        }
        cookiePrefs(context, profileName).edit().clear().apply();
    }

    private static void restoreCookies(Context context, String profileName, Runnable onReady) {
        CookieManager cm = CookieManager.getInstance();
        SharedPreferences prefs = cookiePrefs(context, profileName);
        // Bersihkan sisa sesi akun sebelumnya supaya tidak bocor ke akun ini,
        // termasuk local storage yang pada WebView lama dipakai bersama.
        WebStorage.getInstance().deleteAllData();
        cm.removeAllCookies(removed -> {
            for (String url : COOKIE_URLS) {
                String saved = prefs.getString(url, null);
                if (saved == null || saved.isEmpty()) {
                    continue;
                }
                for (String pair : saved.split(";")) {
                    String cookie = pair.trim();
                    if (!cookie.isEmpty()) {
                        cm.setCookie(url, cookie);
                    }
                }
            }
            cm.flush();
            onReady.run();
        });
    }

    private static SharedPreferences cookiePrefs(Context context, String profileName) {
        return context.getSharedPreferences("cookies_" + profileName, Context.MODE_PRIVATE);
    }
}
