package id.pnggilajacn.multiakun;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Menyimpan daftar akun (id + nama tampilan saja).
 * Kata sandi tidak pernah dibaca atau disimpan aplikasi ini;
 * proses masuk sepenuhnya terjadi di dalam WebView masing-masing akun.
 */
public final class AccountStore {

    public static final class Account {
        public final String id;
        public String name;

        Account(String id, String name) {
            this.id = id;
            this.name = name;
        }

        /** Nama profil WebView untuk akun ini. */
        public String profileName() {
            return "acc_" + id.replace("-", "");
        }
    }

    private static final String PREFS = "accounts";
    private static final String KEY_LIST = "list";

    private final SharedPreferences prefs;

    public AccountStore(Context context) {
        prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public List<Account> load() {
        List<Account> out = new ArrayList<>();
        String raw = prefs.getString(KEY_LIST, "[]");
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                out.add(new Account(o.getString("id"), o.optString("name", "Akun")));
            }
        } catch (JSONException ignored) {
            // Daftar rusak dianggap kosong daripada aplikasi berhenti.
        }
        return out;
    }

    public void save(List<Account> accounts) {
        JSONArray arr = new JSONArray();
        try {
            for (Account a : accounts) {
                JSONObject o = new JSONObject();
                o.put("id", a.id);
                o.put("name", a.name);
                arr.put(o);
            }
        } catch (JSONException ignored) {
        }
        prefs.edit().putString(KEY_LIST, arr.toString()).apply();
    }

    public Account add(List<Account> accounts, String name) {
        Account a = new Account(UUID.randomUUID().toString(), name);
        accounts.add(a);
        save(accounts);
        return a;
    }
}
