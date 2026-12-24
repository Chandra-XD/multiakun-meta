package id.pnggilajacn.multiakun;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

public final class MainActivity extends Activity {

    private AccountStore store;
    private List<AccountStore.Account> accounts = new ArrayList<>();
    private ArrayAdapter<String> adapter;
    private final List<String> labels = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = new AccountStore(this);
        accounts = store.load();

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.WHITE);

        TextView title = new TextView(this);
        title.setText("MultiAkun");
        title.setTextSize(24);
        title.setTextColor(Color.WHITE);
        title.setBackgroundColor(Color.rgb(11, 87, 208));
        title.setPadding(dp(20), dp(18), dp(20), dp(6));
        root.addView(title, matchWrap());

        TextView subtitle = new TextView(this);
        subtitle.setText("Tiap akun punya sesi sendiri, tidak akan tertukar. "
                + "Ketuk akun untuk membuka, tahan untuk ganti nama atau hapus.");
        subtitle.setTextSize(13);
        subtitle.setTextColor(Color.WHITE);
        subtitle.setBackgroundColor(Color.rgb(11, 87, 208));
        subtitle.setPadding(dp(20), 0, dp(20), dp(16));
        root.addView(subtitle, matchWrap());

        ListView list = new ListView(this);
        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, labels);
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent, view, position, id) -> {
            if (position < accounts.size()) {
                openAccount(accounts.get(position));
            }
        });
        list.setOnItemLongClickListener((parent, view, position, id) -> {
            if (position < accounts.size()) {
                showAccountOptions(position);
            }
            return true;
        });
        root.addView(list, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        Button add = new Button(this);
        add.setText("+ Tambah Akun");
        add.setTextSize(16);
        add.setOnClickListener(v -> promptName("Tambah Akun", "", name -> {
            AccountStore.Account a = store.add(accounts, name);
            refresh();
            openAccount(a);
        }));
        LinearLayout.LayoutParams addParams = matchWrap();
        addParams.setMargins(dp(16), dp(12), dp(16), dp(16));
        root.addView(add, addParams);

        setContentView(root);
        refresh();

        if (!SessionManager.multiProfileSupported()) {
            Toast.makeText(this,
                    "WebView di HP ini versi lama, sesi dipisah lewat cookie per akun.",
                    Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        accounts = store.load();
        refresh();
    }

    private void openAccount(AccountStore.Account account) {
        Intent intent = new Intent(this, WebActivity.class);
        intent.putExtra(WebActivity.EXTRA_PROFILE, account.profileName());
        intent.putExtra(WebActivity.EXTRA_NAME, account.name);
        startActivity(intent);
    }

    private void showAccountOptions(int position) {
        AccountStore.Account account = accounts.get(position);
        new AlertDialog.Builder(this)
                .setTitle(account.name)
                .setItems(new String[]{"Buka", "Ganti Nama", "Hapus Akun"}, (dialog, which) -> {
                    if (which == 0) {
                        openAccount(account);
                    } else if (which == 1) {
                        promptName("Ganti Nama", account.name, name -> {
                            account.name = name;
                            store.save(accounts);
                            refresh();
                        });
                    } else {
                        confirmDelete(position);
                    }
                })
                .show();
    }

    private void confirmDelete(int position) {
        AccountStore.Account account = accounts.get(position);
        new AlertDialog.Builder(this)
                .setTitle("Hapus " + account.name + "?")
                .setMessage("Akun ini dikeluarkan dari daftar dan sesinya di HP ini dihapus. "
                        + "Akun aslinya tidak terpengaruh.")
                .setPositiveButton("Hapus", (dialog, which) -> {
                    SessionManager.deleteSession(this, account.profileName());
                    accounts.remove(position);
                    store.save(accounts);
                    refresh();
                })
                .setNegativeButton("Batal", null)
                .show();
    }

    private interface NameCallback {
        void onName(String name);
    }

    private void promptName(String title, String initial, NameCallback callback) {
        EditText input = new EditText(this);
        input.setHint("Nama akun, contoh: Akun 1");
        input.setText(initial);
        input.setSelection(input.getText().length());
        int pad = dp(20);
        input.setPadding(pad, dp(12), pad, dp(12));
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setView(input)
                .setPositiveButton("Simpan", (dialog, which) -> {
                    String name = input.getText().toString().trim();
                    if (name.isEmpty()) {
                        name = "Akun " + (accounts.size() + 1);
                    }
                    callback.onName(name);
                })
                .setNegativeButton("Batal", null)
                .show();
    }

    private void refresh() {
        labels.clear();
        if (accounts.isEmpty()) {
            labels.add("Belum ada akun. Ketuk + Tambah Akun di bawah.");
        } else {
            for (AccountStore.Account a : accounts) {
                labels.add(a.name);
            }
        }
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
