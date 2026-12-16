package com.findit.lostfound;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

/** Home screen: stats, search, All/Lost/Found filter and the item list. */
public class MainActivity extends Activity {
    private Db db;
    private LinearLayout list;
    private EditText search;
    private TextView stats;
    private TextView[] tabs = new TextView[3];
    private int tab = 0; // 0 all, 1 lost, 2 found

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        db = new Db(this);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        // Header
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.VERTICAL);
        head.setBackgroundColor(Color.WHITE);
        head.setPadding(Ui.dp(this, 20), Ui.dp(this, 18), Ui.dp(this, 20), Ui.dp(this, 14));
        head.addView(Ui.text(this, "FindIt", 26, Ui.INK, true));
        head.addView(Ui.text(this, "Lost and found, made simple", 13, Ui.MUTED, false));
        stats = Ui.text(this, "", 13, Ui.TEAL, false);
        stats.setLayoutParams(Ui.lp(-2, -2, 0, 10, 0, 0, this));
        head.addView(stats);
        root.addView(head);

        // Search
        search = new EditText(this);
        search.setHint("Search items, places, categories");
        search.setSingleLine(true);
        search.setTextSize(14);
        search.setBackground(Ui.outline(Color.WHITE, Color.parseColor("#D1D5DB"), 12, this));
        search.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10));
        search.setLayoutParams(Ui.lp(-1, -2, 16, 14, 16, 8, this));
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {}
            public void afterTextChanged(Editable e) { refresh(); }
        });
        root.addView(search);

        // Tabs
        LinearLayout bar = new LinearLayout(this);
        bar.setLayoutParams(Ui.lp(-1, -2, 16, 0, 16, 8, this));
        String[] names = {"All", "Lost", "Found"};
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            TextView t = Ui.text(this, names[i], 14, Ui.MUTED, true);
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, Ui.dp(this, 9), 0, Ui.dp(this, 9));
            t.setLayoutParams(Ui.lp(0, -2, i == 0 ? 0 : 6, 0, 0, 0, this));
            ((LinearLayout.LayoutParams) t.getLayoutParams()).weight = 1f;
            t.setOnClickListener(v -> { tab = idx; refresh(); });
            tabs[i] = t;
            bar.addView(t);
        }
        root.addView(bar);

        // List
        ScrollView sv = new ScrollView(this);
        sv.setLayoutParams(new LinearLayout.LayoutParams(-1, 0, 1f));
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 8));
        sv.addView(list);
        root.addView(sv);

        // Report buttons
        LinearLayout actions = new LinearLayout(this);
        actions.setBackgroundColor(Color.WHITE);
        actions.setPadding(Ui.dp(this, 16), Ui.dp(this, 10), Ui.dp(this, 16), Ui.dp(this, 12));
        TextView lost = Ui.button(this, "Report lost", Ui.TEAL);
        lost.setLayoutParams(Ui.lp(0, -2, 0, 0, 6, 0, this));
        ((LinearLayout.LayoutParams) lost.getLayoutParams()).weight = 1f;
        lost.setOnClickListener(v -> openAdd(Item.LOST));
        TextView found = Ui.ghost(this, "Report found", Ui.TEAL);
        found.setLayoutParams(Ui.lp(0, -2, 6, 0, 0, 0, this));
        ((LinearLayout.LayoutParams) found.getLayoutParams()).weight = 1f;
        found.setOnClickListener(v -> openAdd(Item.FOUND));
        actions.addView(lost);
        actions.addView(found);
        root.addView(actions);

        setContentView(root);
    }

    @Override protected void onResume() {
        super.onResume();
        refresh();
    }

    private void openAdd(String type) {
        Intent i = new Intent(this, AddItemActivity.class);
        i.putExtra("type", type);
        startActivity(i);
    }

    private void refresh() {
        for (int i = 0; i < 3; i++) {
            boolean on = i == tab;
            tabs[i].setTextColor(on ? Ui.TEAL : Ui.MUTED);
            tabs[i].setBackground(on ? Ui.box(Color.parseColor("#E6F2F0"), 10, this) : null);
        }
        stats.setText(db.count(Item.LOST, false) + " lost  •  " + db.count(Item.FOUND, false)
                + " found  •  " + (db.count(Item.LOST, true) + db.count(Item.FOUND, true)) + " returned");

        String type = tab == 1 ? Item.LOST : tab == 2 ? Item.FOUND : null;
        List<Item> items = db.search(type, search.getText().toString());
        list.removeAllViews();
        if (items.isEmpty()) {
            TextView e = Ui.text(this, "No items yet.\nTap a button below to report one.", 14, Ui.MUTED, false);
            e.setGravity(Gravity.CENTER);
            e.setPadding(0, Ui.dp(this, 60), 0, 0);
            list.addView(e);
            return;
        }
        for (Item it : items) {
            final long id = it.id;
            list.addView(Ui.card(this, it, v -> {
                Intent i = new Intent(this, DetailActivity.class);
                i.putExtra("id", id);
                startActivity(i);
            }));
        }
    }
}
