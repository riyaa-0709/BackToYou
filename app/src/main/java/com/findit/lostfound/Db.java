package com.findit.lostfound;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** SQLite data layer: all SQL for the app lives here. */
public class Db extends SQLiteOpenHelper {
    public static final String[] CATEGORIES = {
            "Phone", "Wallet", "Keys", "Bag", "ID Card", "Books", "Electronics", "Clothing", "Other"};

    public Db(Context c) { super(c, "findit.db", null, 1); }

    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE items (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "type TEXT NOT NULL CHECK(type IN ('LOST','FOUND'))," +
                "title TEXT NOT NULL, category TEXT NOT NULL, description TEXT," +
                "location TEXT NOT NULL, date TEXT NOT NULL, contact TEXT NOT NULL," +
                "photo TEXT, resolved INTEGER NOT NULL DEFAULT 0," +
                "created INTEGER NOT NULL)");
    }

    @Override public void onUpgrade(SQLiteDatabase db, int o, int n) {
        db.execSQL("DROP TABLE IF EXISTS items");
        onCreate(db);
    }

    public long add(Item i) {
        ContentValues v = new ContentValues();
        v.put("type", i.type);
        v.put("title", i.title);
        v.put("category", i.category);
        v.put("description", i.description);
        v.put("location", i.location);
        v.put("date", i.date);
        v.put("contact", i.contact);
        v.put("photo", i.photoPath);
        v.put("created", System.currentTimeMillis());
        return getWritableDatabase().insert("items", null, v);
    }

    public void setResolved(long id, boolean r) {
        ContentValues v = new ContentValues();
        v.put("resolved", r ? 1 : 0);
        getWritableDatabase().update("items", v, "id=?", new String[]{String.valueOf(id)});
    }

    public void delete(long id) {
        getWritableDatabase().delete("items", "id=?", new String[]{String.valueOf(id)});
    }

    public Item get(long id) {
        List<Item> l = query("id=?", new String[]{String.valueOf(id)});
        return l.isEmpty() ? null : l.get(0);
    }

    /** type may be null for all; q filters title, description, location and category. */
    public List<Item> search(String type, String q) {
        StringBuilder w = new StringBuilder("1=1");
        List<String> a = new ArrayList<>();
        if (type != null) { w.append(" AND type=?"); a.add(type); }
        if (q != null && !q.trim().isEmpty()) {
            w.append(" AND (title LIKE ? OR description LIKE ? OR location LIKE ? OR category LIKE ?)");
            String p = "%" + q.trim() + "%";
            for (int k = 0; k < 4; k++) a.add(p);
        }
        return query(w.toString(), a.toArray(new String[0]));
    }

    public int count(String type, boolean resolved) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT COUNT(*) FROM items WHERE type=? AND resolved=?",
                new String[]{type, resolved ? "1" : "0"});
        try { c.moveToFirst(); return c.getInt(0); } finally { c.close(); }
    }

    private List<Item> query(String where, String[] args) {
        List<Item> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT id,type,title,category,description,location,date,contact,photo,resolved " +
                        "FROM items WHERE " + where + " ORDER BY resolved ASC, created DESC", args);
        try {
            while (c.moveToNext()) {
                Item i = new Item();
                i.id = c.getLong(0); i.type = c.getString(1); i.title = c.getString(2);
                i.category = c.getString(3); i.description = c.getString(4);
                i.location = c.getString(5); i.date = c.getString(6); i.contact = c.getString(7);
                i.photoPath = c.getString(8); i.resolved = c.getInt(9) == 1;
                out.add(i);
            }
        } finally { c.close(); }
        return out;
    }

    /**
     * Rule-based matching against open items of the opposite type.
     * score = 40 (same category) + 20 per shared title word (max 40) + 20 (shared location word).
     * Items scoring 60 or more are returned, best first.
     */
    public List<Item> matches(Item src) {
        String other = src.isLost() ? Item.FOUND : Item.LOST;
        List<Item> cand = query("type=? AND resolved=0", new String[]{other});
        final Map<Long, Integer> score = new HashMap<>();
        List<Item> out = new ArrayList<>();
        Set<String> t1 = words(src.title), l1 = words(src.location);
        for (Item c : cand) {
            int s = 0;
            if (c.category.equals(src.category)) s += 40;
            s += Math.min(40, 20 * overlap(t1, words(c.title)));
            if (overlap(l1, words(c.location)) > 0) s += 20;
            if (s >= 60) { score.put(c.id, s); out.add(c); }
        }
        Collections.sort(out, (a, b) -> score.get(b.id) - score.get(a.id));
        return out;
    }

    private static Set<String> words(String s) {
        Set<String> r = new HashSet<>();
        if (s == null) return r;
        for (String w : s.toLowerCase(Locale.ROOT).split("[^a-z0-9]+"))
            if (w.length() > 2 && !w.equals("the") && !w.equals("and")) r.add(w);
        return r;
    }

    private static int overlap(Set<String> a, Set<String> b) {
        int n = 0;
        for (String w : a) if (b.contains(w)) n++;
        return n;
    }
}
