package app.droidforge;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.database.Cursor;
import android.graphics.Typeface;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.io.*;

public class MainActivity extends Activity {
    private static final int PICK_FOLDER = 41;
    private static final int CREATE_FILE = 42;
    private LinearLayout root, content;
    private Uri workspaceUri, currentFile;
    private EditText editor;
    private TextView pathLabel;
    private String currentName = "Untitled.txt";
    private final int bg = 0xFFF5F7FB, ink = 0xFF182230, muted = 0xFF687586;
    private final int blue = 0xFF315EFB, line = 0xFFE4E9F0;

    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + .5f); }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        showHome();
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l;
    }

    private LinearLayout row() {
        LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL); return l;
    }

    private TextView button(String label, int color) {
        TextView b = text(label, 15, Color.WHITE, true);
        b.setGravity(Gravity.CENTER); b.setPadding(dp(16), dp(13), dp(16), dp(13));
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(color));
        b.setBackground(getDrawable(android.R.drawable.btn_default));
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(color));
        return b;
    }

    private void base(String title, String subtitle) {
        root = column(); root.setBackgroundColor(bg);
        root.setPadding(dp(20), dp(18), dp(20), dp(12));
        LinearLayout top = row();
        TextView brand = text("◆  DroidForge", 20, ink, true);
        top.addView(brand, new LinearLayout.LayoutParams(0, -2, 1));
        TextView status = text("● READY", 11, 0xFF16865B, true);
        top.addView(status);
        root.addView(top);
        TextView heading = text(title, 27, ink, true);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-1, -2); hp.topMargin = dp(28);
        root.addView(heading, hp);
        TextView sub = text(subtitle, 14, muted, false);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2); sp.topMargin = dp(5);
        root.addView(sub, sp);
        ScrollView scroll = new ScrollView(this);
        content = column(); content.setPadding(0, dp(20), 0, dp(24));
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
    }

    private void card(View child) {
        LinearLayout wrap = column(); wrap.setPadding(dp(16), dp(15), dp(16), dp(15));
        wrap.setBackgroundColor(Color.WHITE);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2); p.bottomMargin = dp(12);
        wrap.addView(child); content.addView(wrap, p);
    }

    private TextView action(String label, Runnable run) {
        TextView v = text(label, 15, blue, true);
        v.setPadding(0, dp(12), 0, dp(7)); v.setOnClickListener(w -> run.run()); return v;
    }

    private void showHome() {
        base("Build something great.", "Your pocket-sized development workspace.");
        LinearLayout welcome = column();
        welcome.addView(text("Welcome to your workspace", 18, ink, true));
        welcome.addView(text("Keep your project files on your phone. Open a folder to start exploring and editing.", 14, muted, false));
        welcome.addView(action("＋  Open project folder", () -> pickFolder()));
        card(welcome);

        LinearLayout tools = column();
        tools.addView(text("YOUR WORKSPACE", 12, muted, true));
        tools.addView(action("▤  File Explorer", () -> {
            if (workspaceUri == null) pickFolder(); else showExplorer();
        }));
        tools.addView(action("⌘  Code Editor", () -> {
            if (workspaceUri == null) pickFolder(); else showExplorer();
        }));
        card(tools);

        LinearLayout info = column();
        info.addView(text("Designed for Android", 16, ink, true));
        info.addView(text("Local-first • Your files stay in your chosen folder • Cloud builds come later", 13, muted, false));
        card(info);
        TextView footer = text("DroidForge 0.2.0  ·  Android control surface", 11, muted, false);
        footer.setGravity(Gravity.CENTER); root.addView(footer);
    }

    private void pickFolder() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(i, PICK_FOLDER);
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (result != RESULT_OK || data == null) return;
        Uri uri = data.getData();
        if (request == PICK_FOLDER) {
            workspaceUri = uri;
            getContentResolver().takePersistableUriPermission(uri, data.getFlags() & (Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION));
            showExplorer();
        } else if (request == CREATE_FILE) {
            currentFile = uri; currentName = "New file";
            showEditor("");
        }
    }

    private void showExplorer() {
        base("File Explorer", "Browse your project files.");
        LinearLayout toolbar = row();
        toolbar.addView(text("PROJECT FOLDER", 12, muted, true), new LinearLayout.LayoutParams(0, -2, 1));
        toolbar.addView(action("＋ New file", () -> createFile()));
        card(toolbar);
        pathLabel = text("Your selected folder", 13, muted, false);
        card(pathLabel);
        listFolder(workspaceUri);
        content.addView(action("←  Home", () -> showHome()));
    }

    private void listFolder(Uri folder) {
        try {
            String folderId = folder.equals(workspaceUri) ? DocumentsContract.getTreeDocumentId(workspaceUri) : DocumentsContract.getDocumentId(folder);
            Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(workspaceUri, folderId);
            Cursor c = getContentResolver().query(children, new String[]{DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME, DocumentsContract.Document.COLUMN_MIME_TYPE}, null, null, null);
            if (c == null) return;
            boolean any = false;
            while (c.moveToNext()) {
                any = true;
                String id = c.getString(0), name = c.getString(1), mime = c.getString(2);
                Uri fileUri = DocumentsContract.buildDocumentUriUsingTree(workspaceUri, id);
                LinearLayout item = row();
                item.setPadding(dp(4), dp(10), dp(4), dp(10));
                String symbol = DocumentsContract.Document.MIME_TYPE_DIR.equals(mime) ? "📁  " : "📄  ";
                item.addView(text(symbol + name, 15, ink, false), new LinearLayout.LayoutParams(0, -2, 1));
                item.setOnClickListener(v -> {
                    if (DocumentsContract.Document.MIME_TYPE_DIR.equals(mime)) {
                        base(name, "Folder contents");
                        content.addView(action("←  Back to project", () -> showExplorer()));
                        listFolder(fileUri);
                    } else openFile(fileUri, name);
                });
                card(item);
            }
            c.close();
            if (!any) card(text("This folder is empty. Create a file to get started.", 14, muted, false));
        } catch (Exception e) { card(text("Could not read this folder: " + e.getMessage(), 13, 0xFFB3261E, false)); }
    }

    private void createFile() {
        if (workspaceUri == null) return;
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("text/plain"); i.putExtra(Intent.EXTRA_TITLE, "NewFile.txt");
        startActivityForResult(i, CREATE_FILE);
    }

    private void openFile(Uri uri, String name) {
        try {
            currentFile = uri; currentName = name;
            InputStream in = getContentResolver().openInputStream(uri);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[4096]; int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            in.close();
            showEditor(out.toString("UTF-8"));
        } catch (Exception e) { Toast.makeText(this, "Cannot open file: " + e.getMessage(), Toast.LENGTH_LONG).show(); }
    }

    private void showEditor(String value) {
        base(currentName, "Code Editor  ·  Plain text");
        LinearLayout bar = row();
        bar.addView(text("EDITING FILE", 12, muted, true), new LinearLayout.LayoutParams(0, -2, 1));
        bar.addView(action("Save", () -> saveFile()));
        card(bar);
        editor = new EditText(this);
        editor.setGravity(Gravity.TOP | Gravity.START);
        editor.setTextSize(14); editor.setTextColor(0xFFE7EDF7);
        editor.setTypeface(Typeface.MONOSPACE);
        editor.setPadding(dp(14), dp(14), dp(14), dp(14));
        editor.setBackgroundColor(0xFF172231);
        editor.setMinLines(16); editor.setText(value);
        content.addView(editor, new LinearLayout.LayoutParams(-1, -1));
        content.addView(action("←  Back to files", () -> showExplorer()));
    }

    private void saveFile() {
        if (currentFile == null || editor == null) return;
        try {
            OutputStream out = getContentResolver().openOutputStream(currentFile, "wt");
            out.write(editor.getText().toString().getBytes("UTF-8")); out.close();
            Toast.makeText(this, "Saved " + currentName, Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "Save failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
}
