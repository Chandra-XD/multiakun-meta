package id.pnggilajacn.multiakun;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.FrameLayout;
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
    private AccountAdapter adapter;
    private ListView list;
    private LinearLayout emptyState;
    private TextView countLabel;
    private boolean dark;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = new AccountStore(this);
        dark = getSharedPreferences("ui", MODE_PRIVATE).getBoolean("dark", false);
        accounts = store.load();

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(dark ? Color.rgb(15,17,23) : Color.rgb(246,247,249));

        TextView title = new TextView(this);
        title.setText("MultiAkun");
        title.setTextSize(26);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(Color.WHITE);
        title.setBackgroundColor(Color.rgb(17,24,39));
        title.setPadding(dp(20), dp(18), dp(20), dp(6));
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setBackgroundColor(Color.rgb(17,24,39));
        header.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Button theme = new Button(this);
        theme.setText(dark ? "☀️ Terang" : "🌙 Gelap");
        theme.setTextColor(Color.WHITE);
        theme.setBackground(rounded(Color.rgb(31,41,55), 10));
        theme.setOnClickListener(v -> {
            getSharedPreferences("ui", MODE_PRIVATE).edit().putBoolean("dark", !dark).apply();
            recreate();
        });
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tp.setMargins(0, dp(12), dp(16), 0);
        header.addView(theme, tp);
        root.addView(header, matchWrap());

        TextView subtitle = new TextView(this);
        subtitle.setText("Tiap akun punya sesi sendiri, tidak akan tertukar. "
                + "Ketuk akun untuk membuka, tahan untuk ganti nama atau hapus.");
        subtitle.setTextSize(13);
        subtitle.setTextColor(Color.rgb(209,213,219));
        subtitle.setBackgroundColor(Color.rgb(17,24,39));
        subtitle.setPadding(dp(20), 0, dp(20), dp(16));
        root.addView(subtitle, matchWrap());

        countLabel = new TextView(this);
        countLabel.setTextSize(12);
        countLabel.setTypeface(Typeface.DEFAULT_BOLD);
        countLabel.setTextColor(Color.rgb(107,114,128));
        countLabel.setPadding(dp(20), dp(16), dp(20), dp(4));
        root.addView(countLabel, matchWrap());

        list = new ListView(this);
        list.setDivider(null);
        list.setDividerHeight(0);
        list.setPadding(dp(16), dp(4), dp(16), dp(8));
        list.setClipToPadding(false);
        adapter = new AccountAdapter();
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
        FrameLayout content = new FrameLayout(this);
        content.addView(list, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        emptyState = buildEmptyState();
        content.addView(emptyState, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        root.addView(content, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        Button add = new Button(this);
        add.setText("+  Tambah Akun");
        add.setTextSize(16);
        add.setTypeface(Typeface.DEFAULT_BOLD);
        add.setTextColor(Color.WHITE);
        add.setBackground(rounded(Color.rgb(11,87,208), 14));
        add.setPadding(dp(16), dp(14), dp(16), dp(14));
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
        openAccount(account, false);
    }

    private void openAccount(AccountStore.Account account, boolean usage) {
        Intent intent = new Intent(this, WebActivity.class);
        intent.putExtra(WebActivity.EXTRA_PROFILE, account.profileName());
        intent.putExtra(WebActivity.EXTRA_NAME, account.name);
        intent.putExtra(WebActivity.EXTRA_USAGE, usage);
        startActivity(intent);
    }

    private void showAccountOptions(int position) {
        AccountStore.Account account = accounts.get(position);
        new AlertDialog.Builder(this)
                .setTitle(account.name)
                .setItems(new String[]{"Buka", "📊 Lihat Limit", "Ganti Nama", "Hapus Akun"}, (dialog, which) -> {
                    if (which == 0) {
                        openAccount(account);
                    } else if (which == 1) {
                        openAccount(account, true);
                    } else if (which == 2) {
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
        if (countLabel != null) {
            countLabel.setText(accounts.isEmpty() ? "AKUN" : "AKUN  •  " + accounts.size());
        }
        if (list != null) {
            list.setVisibility(accounts.isEmpty() ? View.GONE : View.VISIBLE);
        }
        if (emptyState != null) {
            emptyState.setVisibility(accounts.isEmpty() ? View.VISIBLE : View.GONE);
        }
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }

    private LinearLayout buildEmptyState() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(dp(32), dp(24), dp(32), dp(24));

        TextView icon = new TextView(this);
        icon.setText("👤");
        icon.setTextSize(44);
        icon.setGravity(Gravity.CENTER);
        box.addView(icon, matchWrap());

        TextView head = new TextView(this);
        head.setText("Belum ada akun");
        head.setTextSize(19);
        head.setTypeface(Typeface.DEFAULT_BOLD);
        head.setTextColor(dark ? Color.WHITE : Color.rgb(17,24,39));
        head.setGravity(Gravity.CENTER);
        head.setPadding(0, dp(12), 0, dp(6));
        box.addView(head, matchWrap());

        TextView body = new TextView(this);
        body.setText("Tambah akun pertama kamu, lalu login.\nAkun berikutnya sesinya tetap terpisah.");
        body.setTextSize(14);
        body.setTextColor(Color.rgb(107,114,128));
        body.setGravity(Gravity.CENTER);
        body.setLineSpacing(0, 1.25f);
        box.addView(body, matchWrap());
        return box;
    }

    private GradientDrawable rounded(int color, int radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radiusDp));
        return d;
    }

    private final class AccountAdapter extends BaseAdapter {
        private final int[] avatarColors = {
                Color.rgb(11,87,208), Color.rgb(124,58,237), Color.rgb(5,150,105),
                Color.rgb(217,119,6), Color.rgb(220,38,38), Color.rgb(8,145,178)
        };

        @Override public int getCount() { return accounts.size(); }
        @Override public Object getItem(int position) { return accounts.get(position); }
        @Override public long getItemId(int position) { return position; }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            AccountStore.Account account = accounts.get(position);
            LinearLayout card = new LinearLayout(MainActivity.this);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setBackground(rounded(dark ? Color.rgb(28,31,40) : Color.WHITE, 16));
            card.setPadding(dp(14), dp(14), dp(14), dp(14));
            card.setElevation(dp(1));

            TextView avatar = new TextView(MainActivity.this);
            String name = account.name == null ? "?" : account.name.trim();
            avatar.setText(name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase());
            avatar.setTextColor(Color.WHITE);
            avatar.setTextSize(18);
            avatar.setTypeface(Typeface.DEFAULT_BOLD);
            avatar.setGravity(Gravity.CENTER);
            avatar.setBackground(rounded(avatarColors[position % avatarColors.length], 24));
            card.addView(avatar, new LinearLayout.LayoutParams(dp(48), dp(48)));

            LinearLayout texts = new LinearLayout(MainActivity.this);
            texts.setOrientation(LinearLayout.VERTICAL);
            texts.setPadding(dp(14), 0, dp(8), 0);

            TextView title = new TextView(MainActivity.this);
            title.setText(account.name);
            title.setTextSize(16);
            title.setTypeface(Typeface.DEFAULT_BOLD);
            title.setTextColor(dark ? Color.WHITE : Color.rgb(17,24,39));
            title.setSingleLine(true);
            texts.addView(title, matchWrap());

            TextView sub = new TextView(MainActivity.this);
            String usage = getSharedPreferences("usage", MODE_PRIVATE)
                    .getString(account.profileName(), null);
            sub.setText(usage != null ? "📊 Limit: " + usage
                    : "📊 Limit belum terbaca — ketuk tombol Limit");
            sub.setTextSize(13);
            sub.setTypeface(usage != null ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            sub.setTextColor(usage != null ? Color.rgb(11,87,208) : Color.rgb(107,114,128));
            sub.setPadding(0, dp(4), 0, 0);
            texts.addView(sub, matchWrap());

            card.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            // Tombol Limit selalu kelihatan di kartu, tidak perlu tahan dulu.
            Button limit = new Button(MainActivity.this);
            limit.setText("📊 Limit");
            limit.setTextSize(13);
            limit.setTypeface(Typeface.DEFAULT_BOLD);
            limit.setTextColor(Color.WHITE);
            limit.setBackground(rounded(Color.rgb(11,87,208), 12));
            limit.setPadding(dp(12), dp(8), dp(12), dp(8));
            limit.setFocusable(false);
            limit.setOnClickListener(v -> openAccount(account, true));
            card.addView(limit, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            Button menu = new Button(MainActivity.this);
            menu.setText("⋮");
            menu.setTextSize(20);
            menu.setTypeface(Typeface.DEFAULT_BOLD);
            menu.setTextColor(dark ? Color.WHITE : Color.rgb(17,24,39));
            menu.setBackground(rounded(dark ? Color.rgb(31,41,55) : Color.rgb(243,244,246), 12));
            menu.setPadding(dp(10), dp(8), dp(10), dp(8));
            menu.setFocusable(false);
            menu.setOnClickListener(v -> showAccountOptions(position));
            LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            mp.setMargins(dp(8), 0, 0, 0);
            card.addView(menu, mp);

            card.setOnClickListener(v -> openAccount(account));
            card.setOnLongClickListener(v -> { showAccountOptions(position); return true; });
            LinearLayout wrapper = new LinearLayout(MainActivity.this);
            wrapper.setOrientation(LinearLayout.VERTICAL);
            wrapper.setPadding(0, dp(5), 0, dp(5));
            wrapper.addView(card, matchWrap());
            return wrapper;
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
