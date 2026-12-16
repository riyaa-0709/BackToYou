package com.findit.lostfound;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

/** Item details, contact and share actions, return/delete and suggested matches. */
public class DetailActivity extends Activity {
    private Db db;
    private long id;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        db = new Db(this);
        id = getIntent().getLongExtra("id", -1);
    }

    @Override protected void onResume() {
        super.onResume();
        Item it = db.get(id);
        if (it == null) { finish(); return; }
        build(it);
    }

    private void build(Item it) {
        int accent = it.isLost() ? Ui.LOST_C : Ui.FOUND_C;
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        root.addView(Ui.topBar(this, it.isLost() ? "Lost item" : "Found item"));

        ScrollView sv = new ScrollView(this);
        sv.setLayoutParams(new LinearLayout.LayoutParams(-1, 0, 1f));
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 24));
        sv.addView(body);
        root.addView(sv);

        Bitmap bm = Ui.load(it.photoPath, 800);
        if (bm != null) {
            ImageView img = new ImageView(this);
            img.setImageBitmap(bm);
            img.setScaleType(ImageView.ScaleType.CENTER_CROP);
            img.setLayoutParams(Ui.lp(-1, Ui.dp(this, 220), 0, 0, 0, 14, this));
            img.setBackground(Ui.box(Color.parseColor("#F3F4F6"), 12, this));
            img.setClipToOutline(true);
            body.addView(img);
        }

        LinearLayout chips = new LinearLayout(this);
        chips.addView(Ui.chip(this, it.isLost() ? "LOST" : "FOUND", accent));
        TextView cat = Ui.chip(this, it.category, Ui.MUTED);
        cat.setLayoutParams(Ui.lp(-2, -2, 6, 0, 0, 0, this));
        chips.addView(cat);
        if (it.resolved) {
            TextView r = Ui.chip(this, "RETURNED", Ui.MUTED);
            r.setLayoutParams(Ui.lp(-2, -2, 6, 0, 0, 0, this));
            chips.addView(r);
        }
        body.addView(chips);
        TextView title = Ui.text(this, it.title, 24, Ui.INK, true);
        title.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 8));
        body.addView(title);

        body.addView(row("Where", it.location));
        body.addView(row(it.isLost() ? "Date lost" : "Date found", it.date));
        body.addView(row("Description", it.description == null || it.description.isEmpty() ? "No description" : it.description));
        body.addView(row("Contact", it.contact));

        // Actions
        LinearLayout acts = new LinearLayout(this);
        acts.setLayoutParams(Ui.lp(-1, -2, 0, 16, 0, 0, this));
        TextView contact = Ui.button(this, it.contact.contains("@") ? "Email" : "Call", Ui.TEAL);
        contact.setLayoutParams(Ui.lp(0, -2, 0, 0, 6, 0, this));
        ((LinearLayout.LayoutParams) contact.getLayoutParams()).weight = 1f;
        contact.setOnClickListener(v -> contact(it));
        TextView share = Ui.ghost(this, "Share", Ui.TEAL);
        share.setLayoutParams(Ui.lp(0, -2, 6, 0, 0, 0, this));
        ((LinearLayout.LayoutParams) share.getLayoutParams()).weight = 1f;
        share.setOnClickListener(v -> share(it));
        acts.addView(contact);
        acts.addView(share);
        body.addView(acts);

        TextView done = Ui.ghost(this, it.resolved ? "Reopen this report" : (it.isLost() ? "Mark as recovered" : "Mark as returned to owner"), Ui.INK);
        done.setLayoutParams(Ui.lp(-1, -2, 0, 10, 0, 0, this));
        done.setOnClickListener(v -> {
            db.setResolved(it.id, !it.resolved);
            onResume();
        });
        body.addView(done);

        TextView del = Ui.ghost(this, "Delete report", Color.parseColor("#B91C1C"));
        del.setLayoutParams(Ui.lp(-1, -2, 0, 10, 0, 0, this));
        del.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("Delete this report?")
                .setMessage("This cannot be undone.")
                .setPositiveButton("Delete", (d, w) -> { db.delete(it.id); finish(); })
                .setNegativeButton("Cancel", null).show());
        body.addView(del);

        // Smart matches
        if (!it.resolved) {
            List<Item> m = db.matches(it);
            TextView h = Ui.text(this, "Possible matches (" + m.size() + ")", 17, Ui.INK, true);
            h.setPadding(0, Ui.dp(this, 24), 0, Ui.dp(this, 8));
            body.addView(h);
            if (m.isEmpty()) {
                body.addView(Ui.text(this, "No matching " + (it.isLost() ? "found" : "lost")
                        + " reports yet. Check back later.", 13, Ui.MUTED, false));
            }
            for (Item x : m) {
                final long xid = x.id;
                View c = Ui.card(this, x, v -> {
                    Intent i = new Intent(this, DetailActivity.class);
                    i.putExtra("id", xid);
                    startActivity(i);
                });
                ((LinearLayout.LayoutParams) c.getLayoutParams()).setMargins(0, 0, 0, Ui.dp(this, 10));
                body.addView(c);
            }
        }
        setContentView(root);
    }

    private View row(String k, String v) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.VERTICAL);
        r.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 6));
        r.addView(Ui.text(this, k, 12, Ui.MUTED, true));
        r.addView(Ui.text(this, v, 16, Ui.INK, false));
        return r;
    }

    private void contact(Item it) {
        Intent i;
        if (it.contact.contains("@")) {
            i = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + it.contact));
            i.putExtra(Intent.EXTRA_SUBJECT, "About your " + it.title);
        } else {
            i = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + it.contact.replaceAll("[\\s-]", "")));
        }
        try { startActivity(i); } catch (Exception e) {
            Toast.makeText(this, "No app available", Toast.LENGTH_SHORT).show();
        }
    }

    private void share(Item it) {
        String msg = (it.isLost() ? "LOST: " : "FOUND: ") + it.title + " (" + it.category + ")\n"
                + "Place: " + it.location + "\nDate: " + it.date + "\nContact: " + it.contact
                + "\n\nShared via FindIt";
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_TEXT, msg);
        startActivity(Intent.createChooser(i, "Share report"));
    }
}
