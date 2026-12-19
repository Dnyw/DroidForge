package app.droidforge;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.database.Cursor;
import android.graphics.Typeface;
import android.graphics.Color;
import android.text.Editable;
import android.text.TextWatcher;
import android.text.InputType;
import android.app.AlertDialog;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.io.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;

public class MainActivity extends Activity {
    private static final int PICK_FOLDER = 41;
    private LinearLayout root, content;
    private Uri workspaceUri, currentFolder, currentFile;
    private final ArrayList<Uri> folderStack = new ArrayList<>();
    private LinearLayout fileList;
    private EditText fileSearch;
    private EditText editor;
    private TextView pathLabel, editorStatus;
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
            currentFolder = workspaceUri;
            folderStack.clear();
            showExplorer(workspaceUri);
        }
    }

    private void showExplorer() {
        if (workspaceUri == null) { pickFolder(); return; }
        currentFolder = workspaceUri;
        folderStack.clear();
        showExplorer(currentFolder);
    }

    private void showExplorer(Uri folder) {
        currentFolder = folder;
        base("File Explorer", "Manage your project files on this device.");
        LinearLayout toolbar = row();
        toolbar.addView(text("PROJECT", 12, muted, true), new LinearLayout.LayoutParams(0, -2, 1));
        toolbar.addView(action("↻ Refresh", () -> renderFolderItems()));
        card(toolbar);

        LinearLayout tools = column();
        tools.addView(action("＋ New file", () -> createFile()));
        tools.addView(action("＋ New folder", () -> createFolder()));
        card(tools);

        String folderName = folder.equals(workspaceUri) ? "Project root" : queryDisplayName(folder);
        pathLabel = text("📁  " + folderName, 13, muted, false);
        card(pathLabel);

        fileSearch = new EditText(this);
        fileSearch.setSingleLine(true);
        fileSearch.setTextSize(14);
        fileSearch.setHint("Search files in this folder...");
        fileSearch.setCompoundDrawablePadding(dp(8));
        fileSearch.setPadding(dp(12), dp(8), dp(12), dp(8));
        card(fileSearch);

        fileList = column();
        content.addView(fileList);
        fileSearch.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            public void onTextChanged(CharSequence s, int start, int before, int count) { renderFolderItems(); }
            public void afterTextChanged(Editable e) {}
        });
        renderFolderItems();
        content.addView(action("←  Back", () -> {
            if (!folderStack.isEmpty()) {
                Uri parent = folderStack.remove(folderStack.size() - 1);
                showExplorer(parent);
            } else showHome();
        }));
        content.addView(action("⌂  Home", () -> showHome()));
    }

    private String queryDisplayName(Uri uri) {
        Cursor c = null;
        try {
            c = getContentResolver().query(uri, new String[]{DocumentsContract.Document.COLUMN_DISPLAY_NAME}, null, null, null);
            if (c != null && c.moveToFirst()) return c.getString(0);
        } catch (Exception ignored) {
        } finally {
            if (c != null) c.close();
        }
        return "Folder";
    }

    private void renderFolderItems() {
        if (fileList == null || currentFolder == null) return;
        fileList.removeAllViews();
        Cursor c = null;
        try {
            String folderId = currentFolder.equals(workspaceUri)
                ? DocumentsContract.getTreeDocumentId(workspaceUri)
                : DocumentsContract.getDocumentId(currentFolder);
            Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(workspaceUri, folderId);
            c = getContentResolver().query(children, new String[]{
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_SIZE,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED
            }, null, null, null);
            if (c == null) {
                fileList.addView(text("Storage provider did not return a file list.", 14, muted, false));
                return;
            }
            ArrayList<FileEntry> entries = new ArrayList<>();
            while (c.moveToNext()) {
                entries.add(new FileEntry(
                    c.getString(0), c.getString(1), c.getString(2),
                    c.isNull(3) ? -1L : c.getLong(3),
                    c.isNull(4) ? 0L : c.getLong(4)
                ));
            }
            Collections.sort(entries, (a, b) -> {
                boolean ad = DocumentsContract.Document.MIME_TYPE_DIR.equals(a.mime);
                boolean bd = DocumentsContract.Document.MIME_TYPE_DIR.equals(b.mime);
                if (ad != bd) return ad ? -1 : 1;
                return a.name.compareToIgnoreCase(b.name);
            });
            String filter = fileSearch == null ? "" : fileSearch.getText().toString().trim().toLowerCase(java.util.Locale.ROOT);
            int shown = 0;
            for (FileEntry entry : entries) {
                if (!entry.name.toLowerCase(java.util.Locale.ROOT).contains(filter)) continue;
                shown++;
                Uri itemUri = DocumentsContract.buildDocumentUriUsingTree(workspaceUri, entry.id);
                boolean isFolder = DocumentsContract.Document.MIME_TYPE_DIR.equals(entry.mime);
                LinearLayout item = column();
                TextView title = text((isFolder ? "📁  " : fileIcon(entry.name) + "  ") + entry.name, 15, ink, true);
                item.addView(title);
                String detail = isFolder ? "Folder" : readableSize(entry.size) + "  ·  " + fileType(entry.name);
                item.addView(text(detail, 12, muted, false));
                item.setPadding(dp(4), dp(7), dp(4), dp(7));
                item.setOnClickListener(v -> {
                    if (isFolder) {
                        folderStack.add(currentFolder);
                        showExplorer(itemUri);
                    } else openFile(itemUri, entry.name);
                });
                item.setOnLongClickListener(v -> {
                    showFileActions(itemUri, entry.name, isFolder);
                    return true;
                });
                LinearLayout fileCard = column();
                fileCard.setPadding(dp(14), dp(12), dp(14), dp(12));
                fileCard.setBackgroundColor(Color.WHITE);
                LinearLayout.LayoutParams fileCardParams = new LinearLayout.LayoutParams(-1, -2);
                fileCardParams.bottomMargin = dp(8);
                fileCard.addView(item);
                fileList.addView(fileCard, fileCardParams);
            }
            if (shown == 0) {
                String message = filter.isEmpty()
                    ? "This folder is empty. Create a file or folder to get started."
                    : "No files match \"" + filter + "\".";
                fileList.addView(text(message, 14, muted, false));
            }
        } catch (Exception e) {
            fileList.addView(text("Could not read this folder: " + e.getMessage(), 13, 0xFFB3261E, false));
        } finally {
            if (c != null) c.close();
        }
    }

    private static class FileEntry {
        final String id, name, mime;
        final long size, modified;
        FileEntry(String id, String name, String mime, long size, long modified) {
            this.id = id; this.name = name; this.mime = mime; this.size = size; this.modified = modified;
        }
    }

    private String readableSize(long bytes) {
        if (bytes < 0) return "Size unavailable";
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format(java.util.Locale.ROOT, "%.1f KB", bytes / 1024.0);
        return String.format(java.util.Locale.ROOT, "%.1f MB", bytes / (1024.0 * 1024.0));
    }

    private String fileType(String name) {
        int dot = name.lastIndexOf('.');
        return dot < 0 ? "File" : name.substring(dot + 1).toUpperCase(java.util.Locale.ROOT) + " file";
    }

    private String fileIcon(String name) {
        String n = name.toLowerCase(java.util.Locale.ROOT);
        if (n.endsWith(".java") || n.endsWith(".kt") || n.endsWith(".gradle") || n.endsWith(".js") || n.endsWith(".py") || n.endsWith(".json") || n.endsWith(".xml") || n.endsWith(".html") || n.endsWith(".css")) return "⌘";
        if (n.endsWith(".md") || n.endsWith(".txt")) return "📝";
        return "📄";
    }

    private void createFile() {
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setHint("Example: Main.java");
        new AlertDialog.Builder(this)
            .setTitle("Create new file")
            .setView(input)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Create", (d, w) -> {
                String name = input.getText().toString().trim();
                if (name.isEmpty() || name.contains("/") || name.contains("\\") || name.equals(".") || name.equals("..")) {
                    Toast.makeText(this, "Enter a valid file name", Toast.LENGTH_SHORT).show();
                    return;
                }
                try {
                    Uri created = DocumentsContract.createDocument(getContentResolver(), currentFolder, mimeForName(name), name);
                    if (created == null) throw new IOException("Storage provider could not create the file");
                    currentFile = created;
                    currentName = name;
                    showEditor("");
                } catch (Exception e) {
                    Toast.makeText(this, "Create failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                }
            }).show();
    }

    private String mimeForName(String name) {
        String n = name.toLowerCase(java.util.Locale.ROOT);
        if (n.endsWith(".java") || n.endsWith(".kt") || n.endsWith(".js") || n.endsWith(".py") || n.endsWith(".css") || n.endsWith(".gradle")) return "text/plain";
        if (n.endsWith(".json")) return "application/json";
        if (n.endsWith(".xml")) return "application/xml";
        if (n.endsWith(".html") || n.endsWith(".htm")) return "text/html";
        if (n.endsWith(".md")) return "text/markdown";
        return "text/plain";
    }

    private void createFolder() {
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setHint("Folder name");
        new AlertDialog.Builder(this)
            .setTitle("Create new folder")
            .setView(input)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Create", (d, w) -> {
                String name = input.getText().toString().trim();
                if (name.isEmpty() || name.contains("/") || name.contains("\\") || name.equals(".") || name.equals("..")) {
                    Toast.makeText(this, "Enter a valid folder name", Toast.LENGTH_SHORT).show();
                    return;
                }
                try {
                    Uri created = DocumentsContract.createDocument(getContentResolver(), currentFolder, DocumentsContract.Document.MIME_TYPE_DIR, name);
                    if (created == null) throw new IOException("Storage provider could not create the folder");
                    renderFolderItems();
                    Toast.makeText(this, "Folder created", Toast.LENGTH_SHORT).show();
                } catch (Exception e) {
                    Toast.makeText(this, "Create failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                }
            }).show();
    }

    private void showFileActions(Uri uri, String name, boolean isFolder) {
        String[] actions = {"Rename", "Delete"};
        new AlertDialog.Builder(this)
            .setTitle(name)
            .setItems(actions, (dialog, which) -> {
                if (which == 0) renameItem(uri, name);
                else new AlertDialog.Builder(this)
                    .setTitle("Delete " + (isFolder ? "folder" : "file") + "?")
                    .setMessage("This action cannot be undone.")
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Delete", (d, w) -> {
                        try {
                            if (!DocumentsContract.deleteDocument(getContentResolver(), uri)) throw new IOException("Delete was not completed");
                            renderFolderItems();
                            Toast.makeText(this, "Deleted", Toast.LENGTH_SHORT).show();
                        } catch (Exception e) {
                            Toast.makeText(this, "Delete failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                        }
                    }).show();
            }).show();
    }

    private void renameItem(Uri uri, String oldName) {
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setText(oldName);
        input.setSelection(oldName.length());
        new AlertDialog.Builder(this)
            .setTitle("Rename")
            .setView(input)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save", (d, w) -> {
                String name = input.getText().toString().trim();
                if (name.isEmpty() || name.contains("/") || name.contains("\\") || name.equals(".") || name.equals("..")) {
                    Toast.makeText(this, "Enter a valid name", Toast.LENGTH_SHORT).show();
                    return;
                }
                try {
                    Uri renamed = DocumentsContract.renameDocument(getContentResolver(), uri, name);
                    if (renamed == null) throw new IOException("Rename was not completed");
                    renderFolderItems();
                    Toast.makeText(this, "Renamed", Toast.LENGTH_SHORT).show();
                } catch (Exception e) {
                    Toast.makeText(this, "Rename failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                }
            }).show();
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
        bar.addView(action("Find", () -> showFindReplace()));
        bar.addView(action("Save", () -> saveFile()));
        card(bar);
        editor = new EditText(this);
        editor.setGravity(Gravity.TOP | Gravity.START);
        editor.setTextSize(14); editor.setTextColor(0xFFE7EDF7);
        editor.setTypeface(Typeface.MONOSPACE);
        editor.setPadding(dp(14), dp(14), dp(14), dp(14));
        editor.setBackgroundColor(0xFF172231);
        editor.setMinLines(16);
        editor.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        editor.setHorizontallyScrolling(true);
        editor.setText(value);
        content.addView(editor, new LinearLayout.LayoutParams(-1, -2));
        editorStatus = text("Line 1  ·  Column 1  ·  0 characters", 12, muted, false);
        editorStatus.setPadding(dp(4), dp(10), dp(4), dp(8));
        content.addView(editorStatus);
        updateEditorStatus();
        editor.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            public void onTextChanged(CharSequence s, int start, int before, int count) { updateEditorStatus(); }
            public void afterTextChanged(Editable e) {}
        });
        Uri returnFolder = currentFolder;
        content.addView(action("←  Back to files", () -> showExplorer(returnFolder == null ? workspaceUri : returnFolder)));
    }

    private void updateEditorStatus() {
        if (editor == null || editorStatus == null) return;
        int pos = Math.max(0, editor.getSelectionStart());
        String value = editor.getText().toString();
        int line = 1, column = 1;
        for (int i = 0; i < Math.min(pos, value.length()); i++) {
            if (value.charAt(i) == '\n') { line++; column = 1; } else column++;
        }
        editorStatus.setText("Line " + line + "  ·  Column " + column + "  ·  " + value.length() + " characters");
    }

    private void showFindReplace() {
        if (editor == null) return;
        LinearLayout panel = column();
        panel.setPadding(dp(20), dp(8), dp(20), 0);
        EditText find = new EditText(this);
        find.setSingleLine(true); find.setHint("Find text");
        EditText replacement = new EditText(this);
        replacement.setSingleLine(true); replacement.setHint("Replace with");
        panel.addView(find); panel.addView(replacement);
        AlertDialog dialog = new AlertDialog.Builder(this)
            .setTitle("Find & Replace")
            .setView(panel)
            .setNegativeButton("Close", null)
            .setNeutralButton("Find next", null)
            .setPositiveButton("Replace all", null)
            .create();
        dialog.setOnShowListener(v -> {
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(w -> {
                String query = find.getText().toString();
                if (query.isEmpty()) { find.setError("Enter text to find"); return; }
                String all = editor.getText().toString();
                int start = Math.max(0, editor.getSelectionEnd());
                int at = all.toLowerCase(java.util.Locale.ROOT).indexOf(query.toLowerCase(java.util.Locale.ROOT), start);
                if (at < 0) at = all.toLowerCase(java.util.Locale.ROOT).indexOf(query.toLowerCase(java.util.Locale.ROOT));
                if (at < 0) Toast.makeText(this, "No match found", Toast.LENGTH_SHORT).show();
                else { editor.requestFocus(); editor.setSelection(at, at + query.length()); }
            });
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(w -> {
                String query = find.getText().toString();
                if (query.isEmpty()) { find.setError("Enter text to find"); return; }
                String all = editor.getText().toString();
                String updated = all.replace(query, replacement.getText().toString());
                int count = (all.length() - all.replace(query, "").length()) / query.length();
                editor.setText(updated);
                Toast.makeText(this, count + " replacement(s)", Toast.LENGTH_SHORT).show();
            });
        });
        dialog.show();
    }

    private void saveFile() {
        if (currentFile == null || editor == null) return;
        try {
            OutputStream out = getContentResolver().openOutputStream(currentFile, "wt");
            if (out == null) throw new IOException("Cannot open output stream");
            out.write(editor.getText().toString().getBytes("UTF-8")); out.flush(); out.close();
            Toast.makeText(this, "Saved " + currentName, Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "Save failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
}
