package id.pnggilajacn.multiakun;

import android.webkit.JavascriptInterface;

/** Terima teks limit jadi dari script quota di halaman muse.ai. */
public final class QuotaBridge {

    public interface Listener {
        void onQuota(String text);
    }

    private final Listener listener;

    public QuotaBridge(Listener listener) {
        this.listener = listener;
    }

    @JavascriptInterface
    public void onQuota(String text) {
        if (text == null) {
            return;
        }
        String clean = text.trim();
        // Hanya terima bentuk yang kita hasilkan sendiri: ada persen.
        if (clean.length() < 4 || clean.length() > 160 || !clean.contains("%")) {
            return;
        }
        listener.onQuota(clean);
    }
}
