package com.findit.lostfound;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.util.Patterns;
import android.view.Gravity;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Calendar;
import java.util.Locale;

/** Form to report a lost or found item, with validation and an optional photo. */
public class AddItemActivity extends Activity {
    private static final int PICK = 11;
    private String type;
    private EditText title, desc, place, contact;
    private Spinner category;
    private TextView dateBtn;
    private ImageView preview;
    private String photoPath;
    private String date;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        type = getIntent().getStringExtra("type");
        boolean lost = Item.LOST.equals(type);
        int accent = Ui.TEAL;

        Calendar c = Calendar.getInstance();
        date = fmt(c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.addView(Ui.topBar(this, lost ? "Report a lost item" : "Report a found item"));

        ScrollView sv = new ScrollView(this);
        sv.setLayoutParams(new LinearLayout.LayoutParams(-1, 0, 1f));
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 24));
        sv.addView(form);
        root.addView(sv);

        title = field(form, "Item name *", lost ? "e.g. Black wallet" : "e.g. Blue water bottle", false);

        form.addView(label("Category *"));
        category = new Spinner(this);
        category.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, Db.CATEGORIES));
        category.setBackground(Ui.outline(Color.WHITE, Color.parseColor("#D1D5DB"), 10, this));
        form.addView(category);

        desc = field(form, "Description", "Colour, brand, marks, contents", true);
        place = field(form, lost ? "Where did you lose it? *" : "Where did you find it? *", "e.g. Library, Block B", false);

        form.addView(label(lost ? "Date lost *" : "Date found *"));
        dateBtn = Ui.text(this, date, 15, Ui.INK, false);
        dateBtn.setBackground(Ui.outline(Color.WHITE, Color.parseColor("#D1D5DB"), 10, this));
        dateBtn.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        dateBtn.setOnClickListener(v -> {
            Calendar n = Calendar.getInstance();
            DatePickerDialog d = new DatePickerDialog(this, (p, y, m, day) -> {
                date = fmt(y, m, day);
                dateBtn.setText(date);
            }, n.get(Calendar.YEAR), n.get(Calendar.MONTH), n.get(Calendar.DAY_OF_MONTH));
            d.getDatePicker().setMaxDate(System.currentTimeMillis());
            d.show();
        });
        form.addView(dateBtn);

        contact = field(form, "Your phone or email *", "10-digit phone or name@mail.com", false);

        form.addView(label("Photo (optional)"));
        preview = new ImageView(this);
        preview.setScaleType(ImageView.ScaleType.CENTER_CROP);
        preview.setLayoutParams(Ui.lp(-1, Ui.dp(this, 160), 0, 0, 0, 8, this));
        preview.setBackground(Ui.box(Color.parseColor("#F3F4F6"), 12, this));
        preview.setClipToOutline(true);
        form.addView(preview);
        TextView pick = Ui.ghost(this, "Choose photo", Ui.TEAL);
        pick.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_GET_CONTENT);
            i.setType("image/*");
            startActivityForResult(i, PICK);
        });
        form.addView(pick);

        TextView save = Ui.button(this, "Submit report", accent);
        save.setLayoutParams(Ui.lp(-1, -2, 0, 20, 0, 0, this));
        save.setOnClickListener(v -> save());
        form.addView(save);

        setContentView(root);
    }

    private TextView label(String s) {
        TextView t = Ui.text(this, s, 13, Ui.MUTED, true);
        t.setPadding(Ui.dp(this, 2), Ui.dp(this, 14), 0, Ui.dp(this, 4));
        return t;
    }

    private EditText field(LinearLayout form, String lbl, String hint, boolean multi) {
        form.addView(label(lbl));
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setTextSize(15);
        if (multi) {
            e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
            e.setMinLines(3);
            e.setGravity(Gravity.TOP);
        } else {
            e.setSingleLine(true);
        }
        e.setBackground(Ui.outline(Color.WHITE, Color.parseColor("#D1D5DB"), 10, this));
        e.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        form.addView(e);
        return e;
    }

    private static String fmt(int y, int m, int d) {
        return String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d);
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != PICK || res != RESULT_OK || data == null || data.getData() == null) return;
        Uri u = data.getData();
        try (InputStream in = getContentResolver().openInputStream(u)) {
            File f = new File(getFilesDir(), "img_" + System.currentTimeMillis() + ".jpg");
            try (OutputStream out = new FileOutputStream(f)) {
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            }
            photoPath = f.getAbsolutePath();
            Bitmap bm = Ui.load(photoPath, 600);
            preview.setImageBitmap(bm);
        } catch (Exception e) {
            Toast.makeText(this, "Could not load that photo", Toast.LENGTH_SHORT).show();
        }
    }

    private void save() {
        String t = title.getText().toString().trim();
        String p = place.getText().toString().trim();
        String k = contact.getText().toString().trim();
        if (t.length() < 3) { title.setError("Enter at least 3 characters"); title.requestFocus(); return; }
        if (p.isEmpty()) { place.setError("Location is required"); place.requestFocus(); return; }
        boolean phone = k.replaceAll("[\\s-]", "").matches("\\+?\\d{10,13}");
        boolean mail = Patterns.EMAIL_ADDRESS.matcher(k).matches();
        if (!phone && !mail) { contact.setError("Enter a valid phone number or email"); contact.requestFocus(); return; }

        Item it = new Item();
        it.type = type;
        it.title = t;
        it.category = (String) category.getSelectedItem();
        it.description = desc.getText().toString().trim();
        it.location = p;
        it.date = date;
        it.contact = k;
        it.photoPath = photoPath;
        Db db = new Db(this);
        long id = db.add(it);
        it.id = id;
        int m = db.matches(it).size();
        Toast.makeText(this, m > 0 ? "Saved. " + m + " possible match(es) found!" : "Report saved", Toast.LENGTH_LONG).show();
        if (m > 0) {
            Intent i = new Intent(this, DetailActivity.class);
            i.putExtra("id", id);
            startActivity(i);
        }
        finish();
    }
}
