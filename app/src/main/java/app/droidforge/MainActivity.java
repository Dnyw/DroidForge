package app.droidforge;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.AsyncTask;
import org.json.JSONArray;
import org.json.JSONObject;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import android.provider.DocumentsContract;
import android.database.Cursor;
import android.graphics.Typeface;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.text.Spannable;
import android.text.style.ForegroundColorSpan;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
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
    private static final int PICK_MODEL = 42;
    private static final int PICK_BACKUP = 43;
    private LinearLayout root, content;
    private Uri workspaceUri, currentFolder, currentFile, selectedModelUri;
    private final ArrayList<Uri> folderStack = new ArrayList<>();
    private LinearLayout fileList;
    private EditText fileSearch;
    private final java.util.LinkedHashSet<String> selectedFileIds = new java.util.LinkedHashSet<>();
    private boolean fileSelectionMode = false;
    private String fileSortMode = "Name";
    private String fileTypeFilter = "All";
    private EditText editor;
    private TextView pathLabel, editorStatus, editorFileState, wrapControl;
    private LinearLayout tabStrip;
    private LinearLayout editorOutlinePanel;
    private final ArrayList<EditorDocument> openDocuments = new ArrayList<>();
    private int activeDocument = -1;
    private String currentName = "Untitled.txt";
    private String savedText = "";
    private boolean editorDirty = false;
    private boolean suppressEditorWatch = false;
    private boolean wordWrap = true;
    private int editorFontSize = 14;
    private String githubRepository = "Dnyw/DroidForge";
    private String githubSection = "Code";
    private LinearLayout githubResults;
    private TextView githubRepoSummary;
    private final ArrayList<String> undoStack = new ArrayList<>();
    private final ArrayList<String> redoStack = new ArrayList<>();
    private final java.util.LinkedHashMap<String, String> stagedGitFiles = new java.util.LinkedHashMap<>();
    private final java.util.LinkedHashMap<String, String> stagedGitMessages = new java.util.LinkedHashMap<>();
    private final int bg = 0xFFF5F7FB, ink = 0xFF182230, muted = 0xFF687586;
    private final int blue = 0xFF315EFB, line = 0xFFE4E9F0;

    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + .5f); }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        android.content.SharedPreferences suitePrefs = getSharedPreferences("droidforge_suite", MODE_PRIVATE);
        editorFontSize = suitePrefs.getInt("editor_font_size", 14);
        wordWrap = suitePrefs.getBoolean("word_wrap", true);
        String modelUriText = suitePrefs.getString("model_uri", null);
        if (modelUriText != null) try { selectedModelUri = Uri.parse(modelUriText); } catch (Exception ignored) { }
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

    private android.graphics.drawable.GradientDrawable shape(int color, int radius, int strokeColor) {
        android.graphics.drawable.GradientDrawable d = new android.graphics.drawable.GradientDrawable();
        d.setColor(color); d.setCornerRadius(dp(radius));
        if (strokeColor != 0) d.setStroke(dp(1), strokeColor);
        return d;
    }

    private void base(String title, String subtitle) {
        editor=null; editorStatus=null; editorFileState=null; wrapControl=null;
        root=column(); root.setBackgroundColor(0xFFF1F2F5);
        root.setPadding(dp(18),dp(14),dp(18),dp(12));
        LinearLayout top=row(), brandGroup=row();
        TextView mark=text("D",19,Color.WHITE,true);mark.setGravity(Gravity.CENTER);
        mark.setBackground(shape(0xFF315FEA,14,0));mark.setPadding(dp(11),dp(9),dp(11),dp(9));
        brandGroup.addView(mark);
        LinearLayout brandText=column();
        brandText.addView(text("DroidForge",18,0xFF152238,true));
        brandText.addView(text("MOBILE DEVELOPMENT STUDIO",9,0xFF7E8BA0,true));
        LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-2,-2);bp.leftMargin=dp(11);
        brandGroup.addView(brandText,bp);top.addView(brandGroup,new LinearLayout.LayoutParams(0,-2,1));
        TextView settings=text("⚙",20,0xFF40516B,true);settings.setGravity(Gravity.CENTER);
        settings.setBackground(shape(Color.WHITE,18,0x00FFFFFF));
        settings.setMinimumWidth(dp(46));settings.setMinimumHeight(dp(46));
        settings.setContentDescription("Open settings");settings.setOnClickListener(v->showSettingsCenter());
        top.addView(settings);root.addView(top);
        LinearLayout pageHeading=column();
        pageHeading.addView(text(title,25,0xFF152238,true));
        TextView sub=text(subtitle,12,0xFF738198,false);sub.setLineSpacing(dp(3),1.05f);
        pageHeading.addView(sub);
        LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(-1,-2);hp.topMargin=dp(18);hp.bottomMargin=dp(3);
        root.addView(pageHeading,hp);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(false);scroll.setClipToPadding(false);
        scroll.setVerticalScrollBarEnabled(false);scroll.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
        content=column();content.setPadding(0,dp(15),0,dp(30));scroll.addView(content);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout nav=row();nav.setGravity(Gravity.CENTER);nav.setPadding(dp(6),dp(6),dp(6),dp(6));
        nav.setBackground(shape(Color.WHITE,27,0x00FFFFFF));nav.setElevation(dp(8));
        String[] labels={"⌂\\nHome","▤\\nFiles","◉\\nGitHub","☁\\nCloud"};
        Runnable[] jobs={()->showHome(),()->{if(workspaceUri==null)pickFolder();else showExplorer();},()->showGitHub(),()->showCloudWorkspace()};
        int selected=title.equals("Home")?0:(title.contains("Explorer")||title.contains("Editor")||title.contains("Files")?1:
            (title.contains("GitHub")||title.contains("Repository")||title.contains("Pull request")||title.contains("Issue")?2:
            (title.contains("Cloud")||title.contains("Build")||title.contains("Testing")?3:-1)));
        for(int i=0;i<labels.length;i++){final int index=i;boolean active=selected==i;
            TextView item=text(labels[i],11,active?0xFF2459D6:0xFF8390A3,true);
            item.setGravity(Gravity.CENTER);item.setMinHeight(dp(50));item.setPadding(dp(5),dp(6),dp(5),dp(6));
            if(active)item.setBackground(shape(0xFFEDF2FF,14,0));
            nav.addView(item,new LinearLayout.LayoutParams(0,-2,1));item.setOnClickListener(v->jobs[index].run());
        }
        LinearLayout.LayoutParams np=new LinearLayout.LayoutParams(-1,-2);np.topMargin=dp(11);root.addView(nav,np);
        setContentView(root);
    }

    private void base(String title) { base(title, ""); }

    private void card(View child) {
        LinearLayout wrap=column();wrap.setPadding(dp(17),dp(16),dp(17),dp(16));
        wrap.setBackground(shape(Color.WHITE,28,0x00FFFFFF));wrap.setElevation(0);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(15);
        wrap.addView(child);content.addView(wrap,p);
    }

    private TextView action(String label,Runnable run) {
        TextView v=text(label,14,0xFF2459B8,true);v.setGravity(Gravity.CENTER_VERTICAL);
        v.setMinHeight(dp(54));v.setPadding(dp(17),dp(13),dp(17),dp(13));
        v.setBackground(shape(0xFFEFF3FC,17,0x00FFFFFF));v.setOnClickListener(w->run.run());
        return v;
    }

    private void addEditorToolStrip(LinearLayout parent, LinearLayout strip) {
        // Keep editor actions at readable touch widths; let the user swipe each tool row.
        for (int i = 0; i < strip.getChildCount(); i++) {
            View child = strip.getChildAt(i);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
            p.rightMargin = dp(6);
            child.setLayoutParams(p);
        }
        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setFillViewport(false);
        scroll.setClipToPadding(false);
        scroll.addView(strip, new HorizontalScrollView.LayoutParams(-2, -2));
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2);
        sp.topMargin = dp(3);
        parent.addView(scroll, sp);
    }

    private TextView sectionLabel(String value) {
        TextView v=text(value.toUpperCase(java.util.Locale.ROOT),10,0xFF7B899D,true);
        v.setLetterSpacing(.08f);return v;
    }


    // One UI-inspired category rows: clear icon, title, supporting text and generous touch area.
    private View menuItem(String symbol, String title, String detail, int accent, Runnable run, boolean divider) {
        LinearLayout item=row();
        item.setMinimumHeight(dp(76));
        TextView icon=text(symbol,21,Color.WHITE,true);
        icon.setGravity(Gravity.CENTER);
        icon.setBackground(shape(accent,50,0));
        icon.setWidth(dp(48)); icon.setHeight(dp(48));
        LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(dp(48),dp(48));
        ip.rightMargin=dp(14); item.addView(icon,ip);
        LinearLayout labels=column();
        labels.addView(text(title,16,0xFF171B24,false));
        TextView sub=text(detail,11,0xFF818792,false);
        sub.setMaxLines(2); sub.setLineSpacing(dp(1),1f);
        LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,-2);sp.topMargin=dp(3);
        labels.addView(sub,sp);
        item.addView(labels,new LinearLayout.LayoutParams(0,-2,1));
        TextView arrow=text("›",27,0xFF9AA0AA,false);arrow.setGravity(Gravity.CENTER);
        item.addView(arrow,new LinearLayout.LayoutParams(dp(22),-1));
        item.setPadding(dp(1),dp(7),dp(1),dp(7));
        item.setBackgroundResource(android.R.drawable.list_selector_background);
        item.setOnClickListener(v->run.run());
        if(!divider)return item;
        LinearLayout wrap=column();wrap.addView(item);
        View lineView=new View(this);lineView.setBackgroundColor(0xFFE5E6EA);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(1));lp.leftMargin=dp(62);
        wrap.addView(lineView,lp);return wrap;
    }

    private LinearLayout menuGroup(String heading) {
        LinearLayout group=column();
        if(heading!=null&&!heading.isEmpty()){
            TextView label=sectionLabel(heading);
            LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(-1,-2);
            hp.bottomMargin=dp(8);group.addView(label,hp);
        }
        return group;
    }

    private void showHome() {
        base("Home", "Your pocket development environment.");
        LinearLayout hero = column();
        hero.setPadding(dp(18), dp(18), dp(18), dp(18));
        android.graphics.drawable.GradientDrawable heroBg = new android.graphics.drawable.GradientDrawable(
            android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT,
            new int[]{0xFF174AAB, 0xFF3979E5});
        heroBg.setCornerRadius(dp(25)); hero.setBackground(heroBg);
        hero.addView(text("DROIDFORGE WORKSPACE", 10, 0xFFD9E8FF, true));
        TextView headline = text("Build from your pocket.", 22, Color.WHITE, true);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-1, -2); hp.topMargin = dp(9);
        hero.addView(headline, hp);
        TextView desc = text("Code, explore repositories and run cloud builds from Android.", 12, 0xFFEAF2FF, false);
        desc.setLineSpacing(dp(2), 1f);
        LinearLayout.LayoutParams dp0 = new LinearLayout.LayoutParams(-1, -2); dp0.topMargin = dp(5);
        hero.addView(desc, dp0);
        TextView open = text(workspaceUri == null ? "＋  Select project folder" : "✓  Project folder connected", 13, Color.WHITE, true);
        open.setGravity(Gravity.CENTER); open.setPadding(dp(13), dp(12), dp(13), dp(12));
        open.setBackground(shape(0xFF123D91, 12, 0));
        LinearLayout.LayoutParams op = new LinearLayout.LayoutParams(-1, -2); op.topMargin = dp(15);
        hero.addView(open, op); open.setOnClickListener(v -> pickFolder());
        card(hero);

        LinearLayout tools=menuGroup("WORKSPACE TOOLS");
        tools.addView(menuItem("▤","File Explorer","Browse and organize project files",0xFF3478E5,
            ()->{if(workspaceUri==null)pickFolder();else showExplorer();},true));
        tools.addView(menuItem("⌘","Code Editor","Edit source files and manage tabs",0xFF7456E8,
            ()->{if(workspaceUri==null)pickFolder();else showExplorer();},true));
        tools.addView(menuItem("◉","GitHub","Repositories, branches and pull requests",0xFF2879C8,
            ()->showGitHub(),true));
        tools.addView(menuItem("☁","Cloud Workspace","Build and test with GitHub Actions",0xFF20A47A,
            ()->showCloudWorkspace(),false));
        card(tools);

        LinearLayout status = column();
        status.addView(text("CURRENT STATUS", 11, 0xFF718096, true));
        status.addView(text("Open documents  ·  " + openDocuments.size() +
            (countDirtyDocuments() > 0 ? "  ·  " + countDirtyDocuments() + " unsaved" : ""), 12, ink, false));
        status.addView(text("Project folder  ·  " + (workspaceUri == null ? "Not selected" : "Connected"), 12, ink, false));
        status.addView(text("GitHub account  ·  " + (getGitHubToken() == null ? "Not connected" : "Token stored securely"), 12, ink, false));
        status.addView(text("Local GGUF  ·  " + (selectedModelUri == null ? "Not selected" : "Reference saved"), 12, ink, false));
        card(status);

        // Compact dashboard metrics make the workspace state scannable at phone width.
        LinearLayout metrics = row();
        String[][] metricData = {
            {"OPEN TABS", String.valueOf(openDocuments.size()), "Editor"},
            {"UNSAVED", String.valueOf(countDirtyDocuments()), "Changes"},
            {"PROJECT", workspaceUri == null ? "—" : "OK", "Folder"}
        };
        for (int i = 0; i < metricData.length; i++) {
            LinearLayout metric = column();
            metric.setPadding(dp(12), dp(12), dp(10), dp(12));
            metric.setBackground(shape(Color.WHITE, 19, 0x00FFFFFF));
            metric.addView(text(metricData[i][0], 9, 0xFF7B899D, true));
            TextView value = text(metricData[i][1], 21, 0xFF1D4FC4, true);
            LinearLayout.LayoutParams vp = new LinearLayout.LayoutParams(-1, -2);
            vp.topMargin = dp(4);
            metric.addView(value, vp);
            metric.addView(text(metricData[i][2], 10, 0xFF7B899D, false));
            LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(0, -2, 1);
            if (i > 0) mp.leftMargin = dp(7);
            metrics.addView(metric, mp);
        }
        LinearLayout.LayoutParams metricParams = new LinearLayout.LayoutParams(-1, -2);
        metricParams.bottomMargin = dp(12);
        content.addView(metrics, metricParams);

        content.addView(text("QUICK ACCESS", 10, 0xFF7B899D, true));
        content.addView(action("▦  Open Developer Studio", () -> showDeveloperStudio()));
        content.addView(action("✓  Testing & Quality Center", () -> showTestingCenter()));
        content.addView(action("⌘  Workspace Command Center", () -> showWorkspaceCenter()));
        content.addView(action("▤  Continue recent editor session", () -> {
            if (openDocuments.isEmpty()) {
                if (workspaceUri == null) pickFolder(); else showExplorer();
            } else activateDocument(Math.max(0, Math.min(activeDocument, openDocuments.size() - 1)));
        }));
        TextView foot = text("Cloud builds run on temporary GitHub Actions runners. Download artifacts from completed runs to keep build outputs.", 10, 0xFF8290A3, false);
        foot.setPadding(dp(3), dp(8), dp(3), dp(4)); content.addView(foot);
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
        } else if (request == PICK_MODEL) {
            selectedModelUri = uri;
            try { getContentResolver().takePersistableUriPermission(uri, data.getFlags() & Intent.FLAG_GRANT_READ_URI_PERMISSION); } catch (Exception ignored) { }
            getSharedPreferences("droidforge_suite", MODE_PRIVATE).edit().putString("model_uri", uri.toString()).putString("model_name", queryDisplayName(uri)).apply();
            recordDiagnostic("GGUF model reference imported");
            showModelLibrary();
        } else if (request == PICK_BACKUP) {
            restoreWorkspaceBackup(uri);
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
        LinearLayout toolbar=column();toolbar.addView(sectionLabel("Project tools"));
        LinearLayout toolRowOne=row();
        TextView searchAction=action("⌕  Search project",()->promptProjectSearch());
        TextView replaceAction=action("⇄  Replace",()->showProjectSearchReplace());
        toolRowOne.addView(searchAction,new LinearLayout.LayoutParams(0,-2,1));
        LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(0,-2,1);rp.leftMargin=dp(7);
        toolRowOne.addView(replaceAction,rp);
        LinearLayout toolRowTwo=row();
        TextView selectAction=action(fileSelectionMode?"Cancel selection":"☑  Select",()->{fileSelectionMode=!fileSelectionMode;selectedFileIds.clear();showExplorer(currentFolder);});
        TextView favAction=action("★  Favorites",()->showFavorites());
        TextView refreshAction=action("↻  Refresh",()->renderFolderItems());
        toolRowTwo.addView(selectAction,new LinearLayout.LayoutParams(0,-2,1));
        LinearLayout.LayoutParams fp=new LinearLayout.LayoutParams(0,-2,1);fp.leftMargin=dp(7);toolRowTwo.addView(favAction,fp);
        LinearLayout.LayoutParams xp=new LinearLayout.LayoutParams(0,-2,1);xp.leftMargin=dp(7);toolRowTwo.addView(refreshAction,xp);
        toolbar.addView(toolRowOne);toolbar.addView(toolRowTwo);card(toolbar);
        LinearLayout options=row();
        Spinner sort=new Spinner(this);
        String[] sorts={"Name","Newest","Largest","Type"};
        sort.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,sorts));
        sort.setSelection(java.util.Arrays.asList(sorts).indexOf(fileSortMode));
        sort.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
            public void onNothingSelected(android.widget.AdapterView<?> p){}
            public void onItemSelected(android.widget.AdapterView<?> p,View v,int pos,long id){String n=sorts[pos];if(!n.equals(fileSortMode)){fileSortMode=n;renderFolderItems();}}
        });
        Spinner filter=new Spinner(this);
        String[] filters={"All","Folders","Code","Text","Images","Other"};
        filter.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,filters));
        filter.setSelection(java.util.Arrays.asList(filters).indexOf(fileTypeFilter));
        filter.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
            public void onNothingSelected(android.widget.AdapterView<?> p){}
            public void onItemSelected(android.widget.AdapterView<?> p,View v,int pos,long id){String n=filters[pos];if(!n.equals(fileTypeFilter)){fileTypeFilter=n;renderFolderItems();}}
        });
        options.addView(sort,new LinearLayout.LayoutParams(0,-2,1));
        options.addView(filter,new LinearLayout.LayoutParams(0,-2,1));
        card(options);
        if(fileSelectionMode){
            LinearLayout bulk=row();
            bulk.addView(action("Rename",()->bulkRename()));
            bulk.addView(action("Copy",()->chooseBulkDestination(false)));
            bulk.addView(action("Move",()->chooseBulkDestination(true)));
            bulk.addView(action("Delete",()->bulkDelete()));
            card(bulk);
            content.addView(text(selectedFileIds.size()+" selected",12,muted,true));
        }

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
        content.addView(action("Recent files", () -> showRecentFiles()));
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
                boolean ad=DocumentsContract.Document.MIME_TYPE_DIR.equals(a.mime), bd=DocumentsContract.Document.MIME_TYPE_DIR.equals(b.mime);
                if(ad!=bd)return ad?-1:1;
                if("Newest".equals(fileSortMode))return Long.compare(b.modified,a.modified);
                if("Largest".equals(fileSortMode))return Long.compare(b.size,a.size);
                if("Type".equals(fileSortMode)){int t=fileType(a.name).compareToIgnoreCase(fileType(b.name));if(t!=0)return t;}
                return a.name.compareToIgnoreCase(b.name);
            });
            String filter = fileSearch == null ? "" : fileSearch.getText().toString().trim().toLowerCase(java.util.Locale.ROOT);
            int shown = 0;
            for (FileEntry entry : entries) {
                if (!entry.name.toLowerCase(java.util.Locale.ROOT).contains(filter) || !matchesFileType(entry)) continue;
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
                    if(fileSelectionMode){if(selectedFileIds.contains(entry.id))selectedFileIds.remove(entry.id);else selectedFileIds.add(entry.id);renderFolderItems();}
                    else if(isFolder){folderStack.add(currentFolder);showExplorer(itemUri);}
                    else openFile(itemUri,entry.name);
                });
                item.setOnLongClickListener(v -> {
                    showFileActions(itemUri, entry.name, isFolder);
                    return true;
                });
                LinearLayout fileCard = column();
                if(fileSelectionMode){CheckBox pick=new CheckBox(this);pick.setText("Select item");pick.setChecked(selectedFileIds.contains(entry.id));pick.setOnClickListener(v->{if(pick.isChecked())selectedFileIds.add(entry.id);else selectedFileIds.remove(entry.id);renderFolderItems();});fileCard.addView(pick);}
                fileCard.setPadding(dp(14), dp(12), dp(14), dp(12));
                fileCard.setBackgroundColor(Color.WHITE);
                LinearLayout.LayoutParams fileCardParams = new LinearLayout.LayoutParams(-1, -2);
                fileCardParams.bottomMargin = dp(8);
                fileCard.addView(item);
                TextView meta=text("Details · "+readableSize(entry.size)+" · "+(entry.modified>0?new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm",java.util.Locale.ROOT).format(new java.util.Date(entry.modified)):"Date unavailable"),10,muted,false);
                meta.setOnClickListener(v->showFileDetails(entry));fileCard.addView(meta);
                fileList.addView(fileCard,fileCardParams);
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

    private static class EditorDocument {
        Uri uri; String name, text, savedText;
        EditorDocument(Uri u, String n, String t) { uri=u; name=n; text=t; savedText=t; }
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

    private void promptProjectSearch() {
        EditText q=new EditText(this); q.setSingleLine(true); q.setHint("Search file names across project");
        new AlertDialog.Builder(this).setTitle("Search project").setView(q).setNegativeButton("Cancel",null)
            .setPositiveButton("Search",(d,w)->runProjectSearch(q.getText().toString().trim())).show();
    }

    private void runProjectSearch(String query) {
        if(query.isEmpty()) return;
        ArrayList<Uri> found=new ArrayList<>(); ArrayList<String> labels=new ArrayList<>();
        scanProject(workspaceUri,query,found,labels,0);
        if(found.isEmpty()) { new AlertDialog.Builder(this).setTitle("Search results").setMessage("No matching file names found.").setPositiveButton("OK",null).show(); return; }
        new AlertDialog.Builder(this).setTitle(found.size()+" result(s)").setItems(labels.toArray(new String[0]),(d,which)->openFile(found.get(which),labels.get(which).split("  ·  ")[0]))
            .setNegativeButton("Close",null).show();
    }

    private void scanProject(Uri folder,String query,ArrayList<Uri> found,ArrayList<String> labels,int depth) {
        if(folder==null || depth>8 || found.size()>=100) return;
        Cursor c=null;
        try {
            String id=folder.equals(workspaceUri)?DocumentsContract.getTreeDocumentId(workspaceUri):DocumentsContract.getDocumentId(folder);
            Uri children=DocumentsContract.buildChildDocumentsUriUsingTree(workspaceUri,id);
            c=getContentResolver().query(children,new String[]{DocumentsContract.Document.COLUMN_DOCUMENT_ID,DocumentsContract.Document.COLUMN_DISPLAY_NAME,DocumentsContract.Document.COLUMN_MIME_TYPE},null,null,null);
            if(c==null) return;
            while(c.moveToNext() && found.size()<100) {
                String childId=c.getString(0), name=c.getString(1), mime=c.getString(2);
                Uri child=DocumentsContract.buildDocumentUriUsingTree(workspaceUri,childId);
                if(name.toLowerCase(java.util.Locale.ROOT).contains(query.toLowerCase(java.util.Locale.ROOT)) && !DocumentsContract.Document.MIME_TYPE_DIR.equals(mime)) {
                    found.add(child); labels.add(name+"  ·  "+fileType(name));
                }
                if(DocumentsContract.Document.MIME_TYPE_DIR.equals(mime)) scanProject(child,query,found,labels,depth+1);
            }
        } catch(Exception ignored) { } finally { if(c!=null)c.close(); }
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
                    openDocument(created, name, "");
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

    private boolean matchesFileType(FileEntry e){
        boolean dir=DocumentsContract.Document.MIME_TYPE_DIR.equals(e.mime);
        String n=e.name.toLowerCase(java.util.Locale.ROOT);
        if("Folders".equals(fileTypeFilter))return dir;
        if(dir)return "All".equals(fileTypeFilter);
        if("Code".equals(fileTypeFilter))return endsWithAny(n,".java",".kt",".kts",".py",".js",".jsx",".ts",".tsx",".c",".cpp",".h",".html",".css",".xml",".gradle",".sh");
        if("Text".equals(fileTypeFilter))return endsWithAny(n,".txt",".md",".json",".csv",".yml",".yaml",".toml",".properties");
        if("Images".equals(fileTypeFilter))return endsWithAny(n,".png",".jpg",".jpeg",".webp",".gif",".svg");
        if("Other".equals(fileTypeFilter))return !matchesAnyKnownType(n);
        return true;
    }
    private boolean endsWithAny(String value,String... endings){for(String x:endings)if(value.endsWith(x))return true;return false;}
    private boolean matchesAnyKnownType(String n){return endsWithAny(n,".java",".kt",".kts",".py",".js",".jsx",".ts",".tsx",".c",".cpp",".h",".html",".css",".xml",".gradle",".sh",".txt",".md",".json",".csv",".yml",".yaml",".toml",".properties",".png",".jpg",".jpeg",".webp",".gif",".svg");}
    private void showFileDetails(FileEntry e){
        String kind=DocumentsContract.Document.MIME_TYPE_DIR.equals(e.mime)?"Folder":fileType(e.name);
        String date=e.modified>0?new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss",java.util.Locale.ROOT).format(new java.util.Date(e.modified)):"Unavailable";
        new AlertDialog.Builder(this).setTitle(e.name).setMessage("Type: "+kind+"\\nSize: "+readableSize(e.size)+"\\nModified: "+date+"\\nDocument ID: "+e.id).setPositiveButton("OK",null).show();
    }
    private void toggleFavorite(Uri uri){
        android.content.SharedPreferences p=getSharedPreferences("droidforge_suite",MODE_PRIVATE);
        java.util.HashSet<String> fav=new java.util.HashSet<>(p.getStringSet("favorite_uris",new java.util.HashSet<String>()));
        if(!fav.add(uri.toString()))fav.remove(uri.toString());
        p.edit().putStringSet("favorite_uris",fav).apply();
        Toast.makeText(this,fav.contains(uri.toString())?"Added to favorites":"Removed from favorites",Toast.LENGTH_SHORT).show();
    }
    private void showFavorites(){
        java.util.Set<String> fav=getSharedPreferences("droidforge_suite",MODE_PRIVATE).getStringSet("favorite_uris",new java.util.HashSet<String>());
        ArrayList<String> names=new ArrayList<>();ArrayList<Uri> uris=new ArrayList<>();
        for(String raw:fav)try{Uri u=Uri.parse(raw);names.add(queryDisplayName(u));uris.add(u);}catch(Exception ignored){}
        if(names.isEmpty()){new AlertDialog.Builder(this).setTitle("Favorites").setMessage("No favorites yet. Long-press an item and choose Favorite.").setPositiveButton("OK",null).show();return;}
        new AlertDialog.Builder(this).setTitle("Favorites").setItems(names.toArray(new String[0]),(d,w)->{Uri u=uris.get(w);if(DocumentsContract.Document.MIME_TYPE_DIR.equals(queryMime(u)))showExplorer(u);else openFile(u,names.get(w));}).setNegativeButton("Close",null).show();
    }
    private String queryMime(Uri uri){
        Cursor c=null;try{c=getContentResolver().query(uri,new String[]{DocumentsContract.Document.COLUMN_MIME_TYPE},null,null,null);if(c!=null&&c.moveToFirst())return c.getString(0);}catch(Exception ignored){}finally{if(c!=null)c.close();}return "";
    }
    private void recordRecent(Uri uri,String name){
        android.content.SharedPreferences p=getSharedPreferences("droidforge_suite",MODE_PRIVATE);JSONArray a;
        try{a=new JSONArray(p.getString("recent_files","[]"));}catch(Exception e){a=new JSONArray();}
        JSONArray next=new JSONArray();try{next.put(new JSONObject().put("uri",uri.toString()).put("name",name));}catch(Exception ignored){}
        for(int i=0;i<a.length()&&next.length()<20;i++)try{JSONObject o=a.getJSONObject(i);if(!uri.toString().equals(o.optString("uri")))next.put(o);}catch(Exception ignored){}
        p.edit().putString("recent_files",next.toString()).apply();
    }
    private void showRecentFiles(){
        JSONArray a;try{a=new JSONArray(getSharedPreferences("droidforge_suite",MODE_PRIVATE).getString("recent_files","[]"));}catch(Exception e){a=new JSONArray();}
        ArrayList<String> names=new ArrayList<>();ArrayList<Uri> uris=new ArrayList<>();
        for(int i=0;i<a.length();i++)try{JSONObject o=a.getJSONObject(i);names.add(o.optString("name","File"));uris.add(Uri.parse(o.getString("uri")));}catch(Exception ignored){}
        if(names.isEmpty()){new AlertDialog.Builder(this).setTitle("Recent files").setMessage("No recent files yet.").setPositiveButton("OK",null).show();return;}
        new AlertDialog.Builder(this).setTitle("Recent files").setItems(names.toArray(new String[0]),(d,w)->openFile(uris.get(w),names.get(w))).setNegativeButton("Close",null).show();
    }
    private ArrayList<FileEntry> selectedEntries(){
        ArrayList<FileEntry> out=new ArrayList<>();Cursor c=null;
        try{String id=currentFolder.equals(workspaceUri)?DocumentsContract.getTreeDocumentId(workspaceUri):DocumentsContract.getDocumentId(currentFolder);Uri children=DocumentsContract.buildChildDocumentsUriUsingTree(workspaceUri,id);
            c=getContentResolver().query(children,new String[]{DocumentsContract.Document.COLUMN_DOCUMENT_ID,DocumentsContract.Document.COLUMN_DISPLAY_NAME,DocumentsContract.Document.COLUMN_MIME_TYPE,DocumentsContract.Document.COLUMN_SIZE,DocumentsContract.Document.COLUMN_LAST_MODIFIED},null,null,null);
            if(c!=null)while(c.moveToNext())if(selectedFileIds.contains(c.getString(0)))out.add(new FileEntry(c.getString(0),c.getString(1),c.getString(2),c.isNull(3)?-1:c.getLong(3),c.isNull(4)?0:c.getLong(4)));
        }finally{if(c!=null)c.close();}return out;
    }
    private void bulkDelete(){
        ArrayList<FileEntry> items=selectedEntries();if(items.isEmpty())return;
        new AlertDialog.Builder(this).setTitle("Delete "+items.size()+" selected items?").setMessage("This cannot be undone.").setNegativeButton("Cancel",null).setPositiveButton("Delete",(d,w)->{
            int ok=0,fail=0;for(FileEntry e:items)try{if(DocumentsContract.deleteDocument(getContentResolver(),DocumentsContract.buildDocumentUriUsingTree(workspaceUri,e.id)))ok++;else fail++;}catch(Exception ex){fail++;}
            selectedFileIds.clear();fileSelectionMode=false;renderFolderItems();Toast.makeText(this,"Deleted "+ok+" · Failed "+fail,Toast.LENGTH_LONG).show();
        }).show();
    }
    private void bulkRename(){
        ArrayList<FileEntry> items=selectedEntries();if(items.isEmpty())return;EditText prefix=new EditText(this);prefix.setSingleLine(true);prefix.setHint("New common prefix");
        new AlertDialog.Builder(this).setTitle("Bulk rename "+items.size()+" items").setMessage("Names become prefix_001.ext, prefix_002.ext, etc.").setView(prefix).setNegativeButton("Cancel",null).setPositiveButton("Preview",(d,w)->{
            String p=prefix.getText().toString().trim();if(!validDocumentName(p)){Toast.makeText(this,"Invalid prefix",Toast.LENGTH_SHORT).show();return;}
            ArrayList<String> names=new ArrayList<>();StringBuilder preview=new StringBuilder();
            for(int i=0;i<items.size();i++){String old=items.get(i).name;int dot=old.lastIndexOf('.');String ext=dot>0?old.substring(dot):"";String n=p+"_"+String.format(java.util.Locale.ROOT,"%03d",i+1)+ext;names.add(n);preview.append(old).append(" -> ").append(n).append("\\n");}
            new AlertDialog.Builder(this).setTitle("Confirm rename").setMessage(preview.toString()).setNegativeButton("Cancel",null).setPositiveButton("Rename",(dd,ww)->{int ok=0,fail=0;for(int i=0;i<items.size();i++)try{if(DocumentsContract.renameDocument(getContentResolver(),DocumentsContract.buildDocumentUriUsingTree(workspaceUri,items.get(i).id),names.get(i))!=null)ok++;else fail++;}catch(Exception ex){fail++;}
                selectedFileIds.clear();fileSelectionMode=false;renderFolderItems();Toast.makeText(this,"Renamed "+ok+" · Failed "+fail,Toast.LENGTH_LONG).show();}).show();
        }).show();
    }
    private boolean validDocumentName(String n){return n!=null&&!n.trim().isEmpty()&&n.indexOf('/')<0&&n.indexOf(92)<0&&!n.equals(".")&&!n.equals("..");}
    private void chooseBulkDestination(boolean move){
        ArrayList<Uri> dirs=new ArrayList<>();ArrayList<String> labels=new ArrayList<>();collectFolders(workspaceUri,"Project root",dirs,labels,0);
        new AlertDialog.Builder(this).setTitle(move?"Move selected to":"Copy selected to").setItems(labels.toArray(new String[0]),(d,w)->{ArrayList<FileEntry> items=selectedEntries();int ok=0,fail=0;
            for(FileEntry e:items)try{Uri src=DocumentsContract.buildDocumentUriUsingTree(workspaceUri,e.id);Uri result=move?DocumentsContract.moveDocument(getContentResolver(),src,currentFolder,dirs.get(w)):DocumentsContract.copyDocument(getContentResolver(),src,dirs.get(w));if(result!=null)ok++;else fail++;}catch(Exception ex){fail++;}
            selectedFileIds.clear();fileSelectionMode=false;renderFolderItems();Toast.makeText(this,(move?"Moved ":"Copied ")+ok+" · Failed "+fail,Toast.LENGTH_LONG).show();
        }).setNegativeButton("Cancel",null).show();
    }
    private void collectFolders(Uri dir,String label,ArrayList<Uri> out,ArrayList<String> labels,int depth){
        if(depth>5||out.size()>100)return;out.add(dir);labels.add(label);Cursor c=null;
        try{String id=dir.equals(workspaceUri)?DocumentsContract.getTreeDocumentId(workspaceUri):DocumentsContract.getDocumentId(dir);Uri children=DocumentsContract.buildChildDocumentsUriUsingTree(workspaceUri,id);
            c=getContentResolver().query(children,new String[]{DocumentsContract.Document.COLUMN_DOCUMENT_ID,DocumentsContract.Document.COLUMN_DISPLAY_NAME,DocumentsContract.Document.COLUMN_MIME_TYPE},null,null,null);
            if(c!=null)while(c.moveToNext())if(DocumentsContract.Document.MIME_TYPE_DIR.equals(c.getString(2)))collectFolders(DocumentsContract.buildDocumentUriUsingTree(workspaceUri,c.getString(0)),label+"/"+c.getString(1),out,labels,depth+1);
        }catch(Exception ignored){}finally{if(c!=null)c.close();}
    }

    private void showFileActions(Uri uri, String name, boolean isFolder) {
        String[] actions = {"Open","Rename","Delete","Favorite","Details"};
        new AlertDialog.Builder(this)
            .setTitle(name)
            .setItems(actions, (dialog, which) -> {
                if(which==0){if(isFolder){folderStack.add(currentFolder);showExplorer(uri);}else openFile(uri,name);}
                else if(which==1)renameItem(uri,name);
                else if(which==2)new AlertDialog.Builder(this)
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
                else if(which==3)toggleFavorite(uri);
                else showFileDetails(new FileEntry(DocumentsContract.getDocumentId(uri),name,queryMime(uri),-1,0));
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
        recordRecent(uri,name);
        try {
            for (int i=0; i<openDocuments.size(); i++) if (openDocuments.get(i).uri.equals(uri)) { activateDocument(i); return; }
            InputStream in=getContentResolver().openInputStream(uri);
            if (in == null) throw new IOException("Cannot open file");
            ByteArrayOutputStream out=new ByteArrayOutputStream();
            byte[] buf=new byte[4096]; int n;
            while((n=in.read(buf))>0) {
                if (!CodeEditorPolicy.isSizeAllowed(out.size()+n)) { in.close(); throw new IOException("File exceeds the 2 MiB editor safety limit."); }
                out.write(buf,0,n);
            }
            in.close();
            openDocument(uri,name,out.toString("UTF-8"));
        } catch(Exception e) { Toast.makeText(this,"Cannot open file: "+e.getMessage(),Toast.LENGTH_LONG).show(); }
    }

    private void openDocument(Uri uri,String name,String value) {
        openDocuments.add(new EditorDocument(uri,name,value));
        activeDocument=openDocuments.size()-1; currentFile=uri; currentName=name;
        showEditor(value); renderEditorTabs();
    }

    private void activateDocument(int index) {
        if(index<0 || index>=openDocuments.size()) return;
        if(editor!=null && activeDocument>=0 && activeDocument<openDocuments.size()) {
            EditorDocument old=openDocuments.get(activeDocument);
            old.text=editor.getText().toString(); old.savedText=savedText;
        }
        activeDocument=index;
        EditorDocument doc=openDocuments.get(index);
        currentFile=doc.uri; currentName=doc.name;
        showEditor(doc.text);
        savedText=doc.savedText; editorDirty=!doc.text.equals(doc.savedText);
        updateEditorStatus(); renderEditorTabs();
    }

    private void renderEditorTabs() {
        if(tabStrip==null) return;
        tabStrip.removeAllViews();
        for(int i=0;i<openDocuments.size();i++) {
            final int index=i; EditorDocument doc=openDocuments.get(i);
            TextView tab=text((i==activeDocument?"● ":"")+doc.name+(doc.text.equals(doc.savedText)?"":" •"),12,i==activeDocument?Color.WHITE:ink,true);
            tab.setPadding(dp(12),dp(10),dp(12),dp(10));
            tab.setBackgroundColor(i==activeDocument?0xFF315EFB:0xFFE9EEF6);
            tab.setOnClickListener(v->{if(index!=activeDocument) activateDocument(index);});
            tab.setOnLongClickListener(v -> { requestCloseEditorDocument(index); return true; });
            tab.setContentDescription(doc.name + (EditorWorkspacePolicy.isDirty(doc.text, doc.savedText) ? ", unsaved changes" : ", saved") + ". Long press to close.");
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-2,-2); p.rightMargin=dp(6); tabStrip.addView(tab,p);
        }
    }

    private int countDirtyDocuments() {
        int count = 0;
        for (EditorDocument doc : openDocuments) if (EditorWorkspacePolicy.isDirty(doc.text, doc.savedText)) count++;
        return count;
    }

    private boolean saveEditorDocument(EditorDocument doc) {
        if (doc == null || doc.uri == null) return false;
        try {
            OutputStream out = getContentResolver().openOutputStream(doc.uri, "wt");
            if (out == null) throw new IOException("Cannot open output stream");
            out.write(doc.text.getBytes("UTF-8")); out.flush(); out.close();
            doc.savedText = doc.text;
            return true;
        } catch (Exception e) {
            Toast.makeText(this, "Could not save " + doc.name + ": " + e.getMessage(), Toast.LENGTH_LONG).show();
            return false;
        }
    }

    private void saveAllEditorDocuments() {
        if (activeDocument >= 0 && activeDocument < openDocuments.size() && editor != null)
            openDocuments.get(activeDocument).text = editor.getText().toString();
        int saved = 0, failed = 0;
        for (EditorDocument doc : openDocuments) {
            if (!EditorWorkspacePolicy.isDirty(doc.text, doc.savedText)) continue;
            if (doc.uri == null) failed++;
            else if (saveEditorDocument(doc)) saved++;
            else failed++;
        }
        if (activeDocument >= 0 && activeDocument < openDocuments.size()) {
            EditorDocument active = openDocuments.get(activeDocument);
            if (editor != null) {
                savedText = active.savedText;
                editorDirty = EditorWorkspacePolicy.isDirty(active.text, active.savedText);
                updateEditorStatus();
            }
        }
        renderEditorTabs();
        Toast.makeText(this, "Saved " + saved + " document(s)" + (failed > 0 ? " · " + failed + " need attention" : ""), Toast.LENGTH_LONG).show();
    }

    private void requestCloseEditorDocument(int index) {
        if (index < 0 || index >= openDocuments.size()) return;
        if (editor != null && index == activeDocument) openDocuments.get(index).text = editor.getText().toString();
        EditorDocument doc = openDocuments.get(index);
        Runnable close = () -> closeEditorDocumentNow(index);
        if (!EditorWorkspacePolicy.isDirty(doc.text, doc.savedText)) { close.run(); return; }
        new AlertDialog.Builder(this).setTitle("Close " + doc.name + "?")
            .setMessage("This document has unsaved changes.")
            .setNegativeButton("Keep open", null)
            .setNeutralButton("Discard", (d, w) -> close.run())
            .setPositiveButton("Save", (d, w) -> {
                boolean ok = index == activeDocument ? saveFile() : saveEditorDocument(doc);
                if (ok) close.run();
            }).show();
    }

    private void closeEditorDocumentNow(int index) {
        if (index < 0 || index >= openDocuments.size()) return;
        boolean wasActive = index == activeDocument;
        openDocuments.remove(index);
        if (openDocuments.isEmpty()) {
            activeDocument = -1; currentFile = null; editor = null;
            if (workspaceUri != null) showExplorer(currentFolder == null ? workspaceUri : currentFolder); else showHome();
            return;
        }
        if (wasActive) {
            activeDocument = Math.min(index, openDocuments.size() - 1);
            activateDocument(activeDocument);
        } else {
            if (index < activeDocument) activeDocument--;
            renderEditorTabs();
        }
    }

    private void closeSavedEditorDocuments() {
        if (editor != null && activeDocument >= 0 && activeDocument < openDocuments.size())
            openDocuments.get(activeDocument).text = editor.getText().toString();
        for (int i = openDocuments.size() - 1; i >= 0; i--) {
            EditorDocument doc = openDocuments.get(i);
            if (!EditorWorkspacePolicy.isDirty(doc.text, doc.savedText)) {
                openDocuments.remove(i);
                if (i < activeDocument) activeDocument--;
            }
        }
        if (openDocuments.isEmpty()) {
            activeDocument = -1; currentFile = null; editor = null;
            if (workspaceUri != null) showExplorer(currentFolder == null ? workspaceUri : currentFolder); else showHome();
        } else {
            activeDocument = EditorWorkspacePolicy.clampActiveIndex(activeDocument, openDocuments.size());
            activateDocument(activeDocument);
        }
    }

    private void showEditor(String value) {
        savedText = value;
        editorDirty = false;
        undoStack.clear();
        redoStack.clear();
        String language = CodeEditorPolicy.languageForFilename(currentName);
        base(currentName, "Code Editor  ·  " + language + " ·  " + CodeEditorPolicy.formatBytes(value.length() * 2L));
        editorFileState = text("SAVED  ·  " + currentName, 12, muted, true);
        content.addView(editorFileState);
        HorizontalScrollView tabScroll = new HorizontalScrollView(this);
        tabScroll.setHorizontalScrollBarEnabled(false);
        tabStrip = row(); tabScroll.addView(tabStrip);
        LinearLayout.LayoutParams tabParams = new LinearLayout.LayoutParams(-1,-2); tabParams.topMargin=dp(8);
        content.addView(tabScroll,tabParams);
        renderEditorTabs();
        LinearLayout documentActions = row();
        documentActions.addView(action("Save all", () -> saveAllEditorDocuments()), new LinearLayout.LayoutParams(0, -2, 1));
        documentActions.addView(action("Close tab", () -> requestCloseEditorDocument(activeDocument)), new LinearLayout.LayoutParams(0, -2, 1));
        documentActions.addView(action("Close saved tabs", () -> closeSavedEditorDocuments()), new LinearLayout.LayoutParams(0, -2, 1));
        content.addView(documentActions);
        LinearLayout tools = column();
        LinearLayout firstRow = row();
        firstRow.addView(action("Undo", () -> undoEditor()));
        firstRow.addView(action("Redo", () -> redoEditor()));
        firstRow.addView(action("A−", () -> changeEditorFont(-1)));
        firstRow.addView(action("A+", () -> changeEditorFont(1)));
        wrapControl = action(wordWrap ? "Wrap: On" : "Wrap: Off", () -> toggleWordWrap());
        firstRow.addView(wrapControl);
        addEditorToolStrip(tools, firstRow);
        LinearLayout secondRow = row();
        secondRow.addView(action("Find", () -> showFindReplace()), new LinearLayout.LayoutParams(0, -2, 1));
        secondRow.addView(action("Complete", () -> showAutocomplete()), new LinearLayout.LayoutParams(0, -2, 1));
        secondRow.addView(action("Outline", () -> toggleEditorOutline()), new LinearLayout.LayoutParams(0, -2, 1));
        secondRow.addView(action("Symbols", () -> showEditorSymbols()), new LinearLayout.LayoutParams(0, -2, 1));
        secondRow.addView(action("Problems", () -> showProblems()), new LinearLayout.LayoutParams(0, -2, 1));
        secondRow.addView(action("Save", () -> saveFile()), new LinearLayout.LayoutParams(0, -2, 1));
        addEditorToolStrip(tools, secondRow);
        LinearLayout thirdRow = row();
        thirdRow.addView(action("Snippets", () -> showCodeSnippets()), new LinearLayout.LayoutParams(0, -2, 1));
        thirdRow.addView(action("Go to line", () -> showGoToLine()), new LinearLayout.LayoutParams(0, -2, 1));
        thirdRow.addView(action("Compare tabs", () -> showSplitCompare()), new LinearLayout.LayoutParams(0, -2, 1));
        thirdRow.addView(action("Multi-edit", () -> showMultiEdit()), new LinearLayout.LayoutParams(0, -2, 1));
        thirdRow.addView(action("Stage", () -> stageCurrentDocument()), new LinearLayout.LayoutParams(0, -2, 1));
        addEditorToolStrip(tools, thirdRow);
        LinearLayout fourthRow = row();
        fourthRow.addView(action("Indent", () -> indentSelection()), new LinearLayout.LayoutParams(0, -2, 1));
        fourthRow.addView(action("Unindent", () -> unindentSelection()), new LinearLayout.LayoutParams(0, -2, 1));
        fourthRow.addView(action("Duplicate line", () -> duplicateCurrentLine()), new LinearLayout.LayoutParams(0, -2, 1));
        fourthRow.addView(action("Select all", () -> { if (editor != null) editor.selectAll(); }), new LinearLayout.LayoutParams(0, -2, 1));
        addEditorToolStrip(tools, fourthRow);
        LinearLayout fifthRow = row();
        fifthRow.addView(action("Match bracket", () -> matchEditorBracket()), new LinearLayout.LayoutParams(0, -2, 1));
        fifthRow.addView(action("Comment", () -> toggleEditorComment()), new LinearLayout.LayoutParams(0, -2, 1));
        fifthRow.addView(action("Trim spaces", () -> trimEditorWhitespace()), new LinearLayout.LayoutParams(0, -2, 1));
        addEditorToolStrip(tools, fifthRow);
        LinearLayout sixthRow = row();
        sixthRow.addView(action("Move line ↑", () -> moveEditorLine(-1)), new LinearLayout.LayoutParams(0, -2, 1));
        sixthRow.addView(action("Move line ↓", () -> moveEditorLine(1)), new LinearLayout.LayoutParams(0, -2, 1));
        addEditorToolStrip(tools, sixthRow);
        card(tools);

        editor = new EditText(this);
        editor.setGravity(Gravity.TOP | Gravity.START);
        editor.setTextSize(editorFontSize); editor.setTextColor(0xFFE7EDF7);
        editor.setTypeface(Typeface.MONOSPACE);
        editor.setPadding(dp(14), dp(14), dp(14), dp(14));
        editor.setBackgroundColor(0xFF172231);
        editor.setMinLines(16);
        editor.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        editor.setHorizontallyScrolling(!wordWrap);
        editor.setText(value);
        LinearLayout editorWorkspace = row();
        editorWorkspace.setGravity(Gravity.TOP);
        editorWorkspace.addView(editor, new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout outlinePanel = column();
        outlinePanel.setVisibility(View.GONE);
        outlinePanel.setBackgroundColor(0xFFF0F4FA);
        outlinePanel.setPadding(dp(6), dp(8), dp(6), dp(8));
        outlinePanel.setMinimumWidth(dp(116));
        outlinePanel.addView(text("OUTLINE", 10, muted, true));
        editorOutlinePanel = outlinePanel;
        editorWorkspace.addView(outlinePanel, new LinearLayout.LayoutParams(dp(124), -1));
        content.addView(editorWorkspace, new LinearLayout.LayoutParams(-1, -2));
        editorStatus = text("Line 1  ·  Column 1  ·  0 characters", 12, muted, false);
        editorStatus.setPadding(dp(4), dp(10), dp(4), dp(8));
        content.addView(editorStatus);
        updateEditorStatus();
        applySyntaxHighlighting();
        editor.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence old, int start, int count, int after) {
                if (!suppressEditorWatch && editor != null) {
                    String previous = old.toString();
                    if (undoStack.isEmpty() || !undoStack.get(undoStack.size() - 1).equals(previous)) {
                        undoStack.add(previous);
                        if (undoStack.size() > 100) undoStack.remove(0);
                    }
                    redoStack.clear();
                }
            }
            public void onTextChanged(CharSequence value, int start, int before, int count) {
                if (!suppressEditorWatch) {
                    editorDirty = !value.toString().equals(savedText);
                    if (activeDocument >= 0 && activeDocument < openDocuments.size()) openDocuments.get(activeDocument).text = value.toString();
                }
                updateEditorStatus();
            }
            public void afterTextChanged(Editable e) {
                applySyntaxHighlighting();
                if (editorOutlinePanel != null && editorOutlinePanel.getVisibility() == View.VISIBLE) renderEditorOutline();
            }
        });
        content.addView(action("←  Back to files", () -> confirmUnsaved(() ->
            showExplorer(currentFolder == null ? workspaceUri : currentFolder))));
    }


    private void showMultiEdit() {
        if (editor == null) return;
        LinearLayout form = column();
        form.setPadding(dp(8), dp(8), dp(8), dp(4));
        EditText find = new EditText(this);
        find.setSingleLine(true);
        find.setHint("Text to find");
        form.addView(find);
        EditText replacement = new EditText(this);
        replacement.setSingleLine(true);
        replacement.setHint("Replace with (can be empty)");
        form.addView(replacement);
        TextView hint = text("All literal matches in the current document are edited together. Matching is case-sensitive.", 11, muted, false);
        form.addView(hint);
        new AlertDialog.Builder(this).setTitle("Multi-edit occurrences").setView(form)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Preview", (dialog, which) -> {
                String needle = find.getText().toString();
                if (needle.isEmpty()) {
                    Toast.makeText(this, "Enter text to find", Toast.LENGTH_SHORT).show();
                    return;
                }
                String source = editor.getText().toString();
                String replacementText = replacement.getText().toString();
                int count = MultiEditPolicy.count(source, needle);
                if (count == 0) {
                    Toast.makeText(this, "No matching occurrences found", Toast.LENGTH_SHORT).show();
                    return;
                }
                String preview = MultiEditPolicy.replaceAll(source, needle, replacementText);
                new AlertDialog.Builder(this).setTitle("Replace " + count + " occurrence(s)?")
                    .setMessage("Preview:\\n\\n" + preview.substring(0, Math.min(preview.length(), 1800)))
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Apply", (d, w) -> {
                        if (editor != null) {
                            int cursor = Math.max(0, Math.min(editor.getSelectionStart(), preview.length()));
                            editor.getText().replace(0, editor.length(), preview);
                            editor.setSelection(Math.min(cursor, editor.length()));
                            Toast.makeText(this, count + " occurrence(s) updated", Toast.LENGTH_SHORT).show();
                        }
                    }).show();
            }).show();
    }


    private void showSplitCompare() {
        if (openDocuments.size() < 2) {
            Toast.makeText(this, "Open at least two files to compare them", Toast.LENGTH_SHORT).show();
            return;
        }
        final int leftIndex = Math.max(0, Math.min(activeDocument, openDocuments.size() - 1));
        String[] choices = new String[openDocuments.size()];
        for (int i = 0; i < openDocuments.size(); i++) {
            EditorDocument doc = openDocuments.get(i);
            choices[i] = (i == leftIndex ? "Current · " : "") + doc.name + (doc.text.equals(doc.savedText) ? "" : " *");
        }
        new AlertDialog.Builder(this).setTitle("Choose second document")
            .setItems(choices, (dialog, which) -> {
                if (which == leftIndex) return;
                EditorDocument left = openDocuments.get(leftIndex);
                EditorDocument right = openDocuments.get(which);
                String leftText = leftIndex == activeDocument && editor != null ? editor.getText().toString() : left.text;
                String rightText = right.text;
                showSplitCompareResult(left.name, leftText, right.name, rightText);
            }).setNegativeButton("Cancel", null).show();
    }

    private void showSplitCompareResult(String leftName, String leftText, String rightName, String rightText) {
        String summary = EditorDiffPolicy.summary(leftText, rightText);
        LinearLayout panel = column();
        panel.setPadding(dp(8), dp(8), dp(8), dp(8));
        panel.addView(text(summary, 12, muted, true));
        HorizontalScrollView horizontal = new HorizontalScrollView(this);
        LinearLayout panes = row();
        panes.setGravity(Gravity.TOP);
        panes.addView(createComparePane(leftName, leftText), new LinearLayout.LayoutParams(dp(300), -1));
        panes.addView(createComparePane(rightName, rightText), new LinearLayout.LayoutParams(dp(300), -1));
        horizontal.addView(panes);
        panel.addView(horizontal, new LinearLayout.LayoutParams(-1, dp(420)));
        new AlertDialog.Builder(this).setTitle("Split document comparison")
            .setView(panel).setPositiveButton("Close", null).show();
    }

    private View createComparePane(String name, String value) {
        LinearLayout pane = column();
        pane.setPadding(dp(8), dp(8), dp(8), dp(8));
        pane.setBackground(shape(0xFFF4F6FA, 10, line));
        pane.addView(text(name, 12, ink, true));
        ScrollView scroll = new ScrollView(this);
        TextView body = text(value, 11, ink, false);
        body.setTypeface(Typeface.MONOSPACE);
        body.setTextIsSelectable(true);
        body.setGravity(Gravity.TOP | Gravity.START);
        scroll.addView(body);
        pane.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        return pane;
    }

    private void applySyntaxHighlighting() {
        if(editor==null) return;
        Editable e=editor.getText();
        ForegroundColorSpan[] old=e.getSpans(0,e.length(),ForegroundColorSpan.class);
        for(ForegroundColorSpan span:old) e.removeSpan(span);
        String source=e.toString();
        highlightPattern(e,source,"//[^\\n]*|/\\*[\\s\\S]*?\\*/|#[^\\n]*",0xFF7F91A8);
        highlightPattern(e,source,"\"(?:\\\\.|[^\"\\\\])*\"|'(?:\\\\.|[^'\\\\])*'",0xFFB7D98B);
        highlightPattern(e,source,"\\b[0-9]+(?:\\.[0-9]+)?\\b",0xFFE7B56A);
        String language = CodeEditorPolicy.languageForFilename(currentName);
        highlightPattern(e,source,CodeEditorPolicy.keywordPattern(language),0xFF83B8FF);
        highlightPattern(e,source,"</?[A-Za-z][A-Za-z0-9:_-]*|[A-Za-z_:][-A-Za-z0-9_:.]*(?=\\s*=)",0xFF83B8FF);
    }

    private void highlightPattern(Editable target,String source,String regex,int color) {
        Matcher m=Pattern.compile(regex).matcher(source);
        while(m.find()) target.setSpan(new ForegroundColorSpan(color),m.start(),m.end(),Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
    }

    private void showAutocomplete() {
        if(editor==null) return;
        int end=editor.getSelectionStart(), start=end;
        String value=editor.getText().toString();
        while(start>0 && (Character.isLetterOrDigit(value.charAt(start-1)) || value.charAt(start-1)=='_')) start--;
        final int tokenStart=start, tokenEnd=end;
        String prefix=value.substring(start,end);
        java.util.List<String> matches = CodeEditorPolicy.suggestions(currentName, value, prefix, 40);
        if(matches.isEmpty()) { Toast.makeText(this,"No suggestions for this prefix",Toast.LENGTH_SHORT).show(); return; }
        new AlertDialog.Builder(this).setTitle("Suggestions").setItems(matches.toArray(new String[0]),(d,which)->{
            editor.getText().replace(tokenStart,tokenEnd,matches.get(which));
            editor.setSelection(tokenStart+matches.get(which).length());
        }).setNegativeButton("Close",null).show();
    }

    private void showProblems() {
        if(editor==null) return;
        String source=editor.getText().toString();
        ArrayList<String> issues=new ArrayList<>();
        String[] lines=source.split("\\n",-1);
        for(int i=0;i<lines.length;i++) {
            if(lines[i].contains("TODO")) issues.add("Line "+(i+1)+": TODO marker");
            if(lines[i].contains("FIXME")) issues.add("Line "+(i+1)+": FIXME marker");
        }
        int balance=0;
        for(int i=0;i<source.length();i++) { char ch=source.charAt(i); if(ch=='{') balance++; else if(ch=='}') balance--; }
        if(balance>0) issues.add("Possible issue: "+balance+" unmatched opening brace(s)");
        if(balance<0) issues.add("Possible issue: extra closing brace(s)");
        StringBuilder report=new StringBuilder("OUTPUT  ·  "+currentName+"\n");
        report.append("Lines: ").append(lines.length).append("  ·  Characters: ").append(source.length()).append("\n\n");
        if(issues.isEmpty()) report.append("No basic issues detected.");
        else { report.append("PROBLEMS  ·  ").append(issues.size()).append("\n"); for(String issue:issues) report.append("• ").append(issue).append("\n"); }
        report.append("\nNote: lightweight text checks only; this is not a compiler.");
        TextView output=text(report.toString(),14,ink,false); output.setPadding(dp(16),dp(12),dp(16),dp(12));
        new AlertDialog.Builder(this).setTitle("Problems & Output").setView(output).setPositiveButton("Close",null).show();
    }

    private void changeEditorFont(int delta) {
        if (editor == null) return;
        editorFontSize = Math.max(11, Math.min(24, editorFontSize + delta));
        editor.setTextSize(editorFontSize);
    }

    private void toggleWordWrap() {
        if (editor == null) return;
        wordWrap = !wordWrap;
        editor.setHorizontallyScrolling(!wordWrap);
        if (wrapControl != null) wrapControl.setText(wordWrap ? "Wrap: On" : "Wrap: Off");
        Toast.makeText(this, wordWrap ? "Word wrap enabled" : "Word wrap disabled", Toast.LENGTH_SHORT).show();
    }

    private void undoEditor() {
        if (editor == null || undoStack.isEmpty()) return;
        String current = editor.getText().toString();
        redoStack.add(current);
        String previous = undoStack.remove(undoStack.size() - 1);
        replaceEditorText(previous);
    }

    private void redoEditor() {
        if (editor == null || redoStack.isEmpty()) return;
        String current = editor.getText().toString();
        undoStack.add(current);
        String next = redoStack.remove(redoStack.size() - 1);
        replaceEditorText(next);
    }

    private void replaceEditorText(String value) {
        suppressEditorWatch = true;
        editor.setText(value);
        editor.setSelection(editor.length());
        suppressEditorWatch = false;
        editorDirty = !value.equals(savedText);
        updateEditorStatus();
    }

    private void confirmUnsaved(Runnable proceed) {
        if (editor == null || !editorDirty) {
            proceed.run();
            return;
        }
        new AlertDialog.Builder(this)
            .setTitle("Unsaved changes")
            .setMessage("Save your changes before leaving this file?")
            .setNegativeButton("Keep editing", null)
            .setNeutralButton("Discard", (d, w) -> proceed.run())
            .setPositiveButton("Save", (d, w) -> {
                if (saveFile()) proceed.run();
            }).show();
    }

    @Override public void onBackPressed() {
        if (editor != null) {
            confirmUnsaved(() -> showExplorer(currentFolder == null ? workspaceUri : currentFolder));
        } else {
            showHome();
        }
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
        if (editorFileState != null) {
            editorFileState.setText((editorDirty ? "UNSAVED CHANGES  ·  " : "SAVED  ·  ") + currentName);
            editorFileState.setTextColor(editorDirty ? 0xFFB26A00 : muted);
        }
        renderEditorTabs();
    }

    private void showCodeSnippets() {
        if (editor == null) return;
        String className = currentName.replaceAll("[^A-Za-z0-9_]", "").replaceAll("^[0-9]+", "");
        if (className.isEmpty()) className = "NewClass";
        String[] labels = {"Java class", "Java main method", "Python starter", "HTML page", "JSON object", "Markdown notes"};
        String[] snippets = {
            "public class " + className + " {\n    \n}\n",
            "public static void main(String[] args) {\n    \n}\n",
            "def main():\n    print(\"Hello, world!\")\n\nif __name__ == \"__main__\":\n    main()\n",
            "<!doctype html>\n<html lang=\"en\">\n<head>\n  <meta charset=\"utf-8\">\n  <meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">\n  <title>Page title</title>\n</head>\n<body>\n  <h1>Hello</h1>\n</body>\n</html>\n",
            "{\n  \"name\": \"value\",\n  \"enabled\": true\n}\n",
            "# Project notes\n\n## Overview\n\n## Tasks\n- [ ] First task\n"
        };
        new AlertDialog.Builder(this).setTitle("Insert code snippet")
            .setItems(labels, (dialog, which) -> {
                int position = Math.max(0, editor.getSelectionStart());
                editor.getText().insert(position, snippets[which]);
                editor.setSelection(Math.min(position + snippets[which].length(), editor.length()));
            }).setNegativeButton("Cancel", null).show();
    }

    private void toggleEditorOutline() {
        if (editorOutlinePanel == null) return;
        boolean show = editorOutlinePanel.getVisibility() != View.VISIBLE;
        editorOutlinePanel.setVisibility(show ? View.VISIBLE : View.GONE);
        if (show) renderEditorOutline();
    }

    private void renderEditorOutline() {
        if (editorOutlinePanel == null || editor == null) return;
        editorOutlinePanel.removeAllViews();
        editorOutlinePanel.addView(text("OUTLINE", 10, muted, true));
        java.util.List<CodeEditorPolicy.Symbol> symbols = CodeEditorPolicy.findSymbols(currentName, editor.getText().toString());
        if (symbols.isEmpty()) { editorOutlinePanel.addView(text("No symbols detected", 11, muted, false)); return; }
        for (CodeEditorPolicy.Symbol symbol : symbols) {
            TextView item = text(symbol.name, 11, ink, false);
            item.setMaxLines(2); item.setPadding(dp(4), dp(8), dp(4), dp(8));
            item.setOnClickListener(v -> {
                int pos = Math.max(0, Math.min(symbol.offset, editor.length()));
                editor.requestFocus(); editor.setSelection(pos);
                editor.post(() -> { android.text.Layout layout=editor.getLayout(); if(layout!=null) editor.scrollTo(0,Math.max(0,layout.getLineTop(layout.getLineForOffset(pos)))); });
            });
            editorOutlinePanel.addView(item);
        }
    }

    private void showEditorSymbols() {
        if (editor == null) return;
        java.util.List<CodeEditorPolicy.Symbol> symbols = CodeEditorPolicy.findSymbols(currentName, editor.getText().toString());
        if (symbols.isEmpty()) { Toast.makeText(this, "No supported symbols found", Toast.LENGTH_SHORT).show(); return; }
        String[] labels = new String[symbols.size()];
        for (int i=0;i<symbols.size();i++) labels[i]=symbols.get(i).name+"  ·  line "+symbols.get(i).line;
        new AlertDialog.Builder(this).setTitle("Go to symbol").setItems(labels,(d,which)->{
            int pos=Math.max(0,Math.min(symbols.get(which).offset,editor.length()));
            editor.requestFocus();editor.setSelection(pos);
            android.text.Layout layout=editor.getLayout();
            if(layout!=null)editor.scrollTo(0,Math.max(0,layout.getLineTop(layout.getLineForOffset(pos))));
        }).setNegativeButton("Close",null).show();
    }

    private void showGoToLine() {
        if (editor == null) return;
        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setSingleLine(true);
        input.setHint("Line number");
        new AlertDialog.Builder(this).setTitle("Go to line")
            .setView(input).setNegativeButton("Cancel", null)
            .setPositiveButton("Go", (dialog, which) -> {
                try {
                    int target = Integer.parseInt(input.getText().toString().trim());
                    String value = editor.getText().toString();
                    int line = 1, position = 0;
                    while (line < target && position < value.length()) {
                        if (value.charAt(position++) == '\n') line++;
                    }
                    if (target < 1 || line != target) throw new IllegalArgumentException();
                    editor.requestFocus();
                    editor.setSelection(Math.min(position, editor.length()));
                    Toast.makeText(this, "Moved to line " + target, Toast.LENGTH_SHORT).show();
                } catch (Exception e) {
                    Toast.makeText(this, "Enter an existing line number", Toast.LENGTH_SHORT).show();
                }
            }).show();
    }

    private void showFindReplace() {
        if (editor == null) return;
        LinearLayout panel = column();
        panel.setPadding(dp(20), dp(8), dp(20), 0);
        EditText find = new EditText(this);
        find.setSingleLine(true); find.setHint("Find text");
        EditText replacement = new EditText(this);
        replacement.setSingleLine(true); replacement.setHint("Replace with");
        Switch matchCase = new Switch(this); matchCase.setText("Match case");
        panel.addView(find); panel.addView(replacement); panel.addView(matchCase);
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
                String haystack = matchCase.isChecked() ? all : all.toLowerCase(java.util.Locale.ROOT);
                String needle = matchCase.isChecked() ? query : query.toLowerCase(java.util.Locale.ROOT);
                int at = haystack.indexOf(needle, start);
                if (at < 0) at = haystack.indexOf(needle);
                if (at < 0) Toast.makeText(this, "No match found", Toast.LENGTH_SHORT).show();
                else { editor.requestFocus(); editor.setSelection(at, at + query.length()); }
            });
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(w -> {
                String query = find.getText().toString();
                if (query.isEmpty()) { find.setError("Enter text to find"); return; }
                String all = editor.getText().toString();
                java.util.regex.Pattern pattern = java.util.regex.Pattern.compile(java.util.regex.Pattern.quote(query),
                    matchCase.isChecked() ? 0 : java.util.regex.Pattern.CASE_INSENSITIVE | java.util.regex.Pattern.UNICODE_CASE);
                java.util.regex.Matcher matcher = pattern.matcher(all);
                StringBuffer result = new StringBuffer(); int count = 0;
                while (matcher.find()) { count++; matcher.appendReplacement(result, java.util.regex.Matcher.quoteReplacement(replacement.getText().toString())); }
                matcher.appendTail(result);
                editor.setText(result.toString());
                Toast.makeText(this, count + " replacement(s)", Toast.LENGTH_SHORT).show();
            });
        });
        dialog.show();
    }

    private boolean saveFile() {
        if (currentFile == null || editor == null) return false;
        try {
            OutputStream out = getContentResolver().openOutputStream(currentFile, "wt");
            if (out == null) throw new IOException("Cannot open output stream");
            out.write(editor.getText().toString().getBytes("UTF-8")); out.flush(); out.close();
            savedText = editor.getText().toString();
            if (activeDocument >= 0 && activeDocument < openDocuments.size()) {
                EditorDocument doc=openDocuments.get(activeDocument); doc.text=savedText; doc.savedText=savedText;
            }
            editorDirty = false;
            updateEditorStatus();
            Toast.makeText(this, "Saved " + currentName, Toast.LENGTH_SHORT).show();
            return true;
        } catch (Exception e) {
            Toast.makeText(this, "Save failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
            return false;
        }
    }

    // GitHub-style public repository browser. Mutating operations are intentionally disabled
    // until a secure OAuth/device authorization flow is added.
    private void showGitHub() {
        base("GitHub", "Browse repositories, code, issues and build activity.");
        LinearLayout repoPanel = column();
        repoPanel.addView(text("REPOSITORY", 12, muted, true));
        EditText repoInput = new EditText(this);
        repoInput.setSingleLine(true);
        repoInput.setText(githubRepository);
        repoInput.setHint("owner/repository");
        repoInput.setTextSize(15);
        repoPanel.addView(repoInput);
        LinearLayout repoActions = row();
        repoActions.addView(action("Open repository", () -> {
            String value = repoInput.getText().toString().trim();
            if (!value.matches("[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+")) {
                repoInput.setError("Use owner/repository");
                return;
            }
            githubRepository = value;
            loadGitHubSection(githubSection);
        }), new LinearLayout.LayoutParams(0, -2, 1));
        repoActions.addView(action("↻ Refresh", () -> {
            githubRepository = repoInput.getText().toString().trim();
            loadGitHubSection(githubSection);
        }));
                repoPanel.addView(repoActions);
        LinearLayout githubTools = column();
        githubTools.addView(action("☁  Cloud Development Workspace", () -> showCloudWorkspace()));
        githubTools.addView(action("🔐  Connect GitHub token", () -> connectGitHubToken()));
        githubTools.addView(action("＋  Create issue", () -> createGitHubIssue()));
        githubTools.addView(action("⑂  Create branch", () -> createGitHubBranch()));
        githubTools.addView(action("↥  Commit / upload file", () -> commitGitHubFile()));
        githubTools.addView(action("⇄  Create pull request", () -> createGitHubPullRequest()));
        githubTools.addView(action("⇄  Compare branches / commits", () -> showGitHubCompareDialog()));
        githubTools.addView(action("▣  Git staging & diff", () -> showGitStaging()));
        repoPanel.addView(githubTools);
        card(repoPanel);

        githubRepoSummary = text("Public repository browser · No sign-in required", 13, muted, false);
        card(githubRepoSummary);
        LinearLayout quickLinks = row();
        quickLinks.addView(action("↗  Open GitHub", () -> openGitHubWeb("https://github.com/" + githubRepository)), new LinearLayout.LayoutParams(0, -2, 1));
        quickLinks.addView(action("＋  New issue", () -> createGitHubIssue()), new LinearLayout.LayoutParams(0, -2, 1));
        quickLinks.addView(action("⇄  New pull request", () -> createGitHubPullRequest()), new LinearLayout.LayoutParams(0, -2, 1));
        content.addView(quickLinks);

        HorizontalScrollView navScroll = new HorizontalScrollView(this);
        navScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout nav = row();
        String[] sections = {"Dashboard", "Code", "README", "Issues", "Pull requests", "Actions", "Branches", "Commits", "Releases", "Tags", "Activity"};
        for (String section : sections) {
            TextView tab = text(section, 13, section.equals(githubSection) ? Color.WHITE : ink, true);
            tab.setPadding(dp(13), dp(11), dp(13), dp(11));
            tab.setBackgroundColor(section.equals(githubSection) ? 0xFF24292F : 0xFFE9EEF6);
            LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-2, -2);
            tp.rightMargin = dp(6);
            nav.addView(tab, tp);
            tab.setOnClickListener(v -> {
                githubSection = section;
                showGitHub();
                loadGitHubSection(section);
            });
        }
        navScroll.addView(nav);
        content.addView(navScroll);

        githubResults = column();
        content.addView(githubResults);
        LinearLayout bottom = row();
        bottom.addView(action("← Back", () -> showHome()), new LinearLayout.LayoutParams(0, -2, 1));
        bottom.addView(action("Open on github.com ↗", () -> {
            try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/" + githubRepository))); }
            catch (Exception e) { Toast.makeText(this, "Cannot open browser", Toast.LENGTH_SHORT).show(); }
        }));
        content.addView(bottom);
        loadGitHubSection(githubSection);
    }

    private void loadGitHubSection(String section) {
        if (githubResults == null) return;
        githubResults.removeAllViews();
        githubResults.addView(text("Loading " + section + "…", 14, muted, false));
        if (githubRepoSummary != null) githubRepoSummary.setText(githubRepository + "  ·  Loading repository details…");
        String endpoint;
        try {
            String encodedRepo = githubRepository.trim();
            if (!encodedRepo.matches("[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+")) throw new IllegalArgumentException("Invalid repository name");
            if ("Dashboard".equals(section)) endpoint = "";
            else if ("Code".equals(section)) endpoint = "contents";
            else if ("README".equals(section)) endpoint = "readme";
            else if ("Releases".equals(section)) endpoint = "releases?per_page=30";
            else if ("Tags".equals(section)) endpoint = "tags?per_page=50";
            else if ("Activity".equals(section)) endpoint = "events?per_page=30";
            else if ("Issues".equals(section)) endpoint = "issues?state=all&per_page=30";
            else if ("Pull requests".equals(section)) endpoint = "pulls?state=all&per_page=30";
            else if ("Actions".equals(section)) endpoint = "actions/runs?per_page=20";
            else if ("Branches".equals(section)) endpoint = "branches?per_page=50";
            else endpoint = "commits?per_page=30";
            new GitHubRequestTask(section).execute("https://api.github.com/repos/" + encodedRepo + "/" + endpoint);
            new GitHubRequestTask("SUMMARY").execute("https://api.github.com/repos/" + encodedRepo);
        } catch (Exception e) {
            githubResults.removeAllViews();
            githubResults.addView(text("Repository name must use owner/repository.", 14, 0xFFB3261E, false));
        }
    }

    private class GitHubRequestTask extends AsyncTask<String, Void, String> {
        private final String section;
        private String error;
        GitHubRequestTask(String value) { section = value; }
        protected String doInBackground(String... urls) {
            HttpURLConnection connection = null;
            try {
                connection = (HttpURLConnection) new URL(urls[0]).openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(12000);
                connection.setReadTimeout(12000);
                connection.setRequestProperty("Accept", "application/vnd.github+json");
                String auth=getGitHubToken();
                if(auth!=null) connection.setRequestProperty("Authorization","Bearer "+auth);
                connection.setRequestProperty("X-GitHub-Api-Version", "2022-11-28");
                int code = connection.getResponseCode();
                InputStream stream = code >= 200 && code < 300 ? connection.getInputStream() : connection.getErrorStream();
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buffer = new byte[4096];
                int count;
                while (stream != null && (count = stream.read(buffer)) != -1) out.write(buffer, 0, count);
                if (code < 200 || code >= 300) {
                    error = "GitHub API returned HTTP " + code;
                    return null;
                }
                return out.toString("UTF-8");
            } catch (Exception e) {
                error = e.getMessage();
                return null;
            } finally {
                if (connection != null) connection.disconnect();
            }
        }
        protected void onPostExecute(String result) {
            if (isFinishing()) return;
            if ("SUMMARY".equals(section)) {
                if (result != null) {
                    try {
                        JSONObject repo = new JSONObject(result);
                        String summary = repo.optString("full_name", githubRepository)
                            + "  ·  " + (repo.optBoolean("private") ? "Private" : "Public")
                            + "  ·  ★ " + repo.optInt("stargazers_count")
                            + "  ·  Forks " + repo.optInt("forks_count")
                            + "\n" + repo.optString("description", "No description");
                        if (githubRepoSummary != null) githubRepoSummary.setText(summary);
                    } catch (Exception ignored) { }
                }
                return;
            }
            if ("COMMIT_DETAIL".equals(section)) {
                if (githubResults == null) return;
                githubResults.removeAllViews();
                if (result == null) { githubResults.addView(text("Could not load commit details: " + (error == null ? "Unknown error" : error), 14, 0xFFB3261E, false)); return; }
                try { renderGitHubCommitDetail(new JSONObject(result)); }
                catch (Exception e) { githubResults.addView(text("Invalid commit response: " + e.getMessage(), 13, 0xFFB3261E, false)); }
                return;
            }
            if ("COMPARE".equals(section)) {
                if (githubResults == null) return;
                githubResults.removeAllViews();
                if (result == null) { githubResults.addView(text("Could not compare refs: " + (error == null ? "Unknown error" : error), 14, 0xFFB3261E, false)); return; }
                try { renderGitHubCompare(new JSONObject(result)); }
                catch (Exception e) { githubResults.addView(text("Invalid compare response: " + e.getMessage(), 13, 0xFFB3261E, false)); }
                return;
            }
            if (githubResults == null) return;
            githubResults.removeAllViews();
            if (result == null) {
                githubResults.addView(text("Could not load data: " + (error == null ? "Unknown error" : error)
                    + "\nCheck your internet connection or repository name.", 14, 0xFFB3261E, false));
                return;
            }
            try {
                if ("Dashboard".equals(section)) renderGitHubDashboard(new JSONObject(result));
                else if ("Actions".equals(section)) renderGitHubActions(new JSONObject(result));
                else if ("README".equals(section)) renderGitHubReadme(new JSONObject(result));
                else renderGitHubList(new JSONArray(result), section);
            } catch (Exception e) {
                githubResults.addView(text("Could not read GitHub response: " + e.getMessage(), 13, 0xFFB3261E, false));
            }
        }
    }

    private void renderGitHubDashboard(JSONObject repo) {
        githubResults.removeAllViews();
        LinearLayout hero=column(); hero.setPadding(dp(16),dp(16),dp(16),dp(16)); hero.setBackground(shape(Color.WHITE,18,line));
        hero.addView(text(repo.optString("full_name",githubRepository),19,ink,true));
        hero.addView(text((repo.optBoolean("private")?"Private":"Public")+"  ·  Default branch: "+repo.optString("default_branch","—"),12,muted,false));
        hero.addView(text(repo.optString("description","No repository description."),14,ink,false));
        githubResults.addView(hero);
        String[][] stats={{"★ Stars",String.valueOf(repo.optInt("stargazers_count"))},{"⑂ Forks",String.valueOf(repo.optInt("forks_count"))},{"◉ Open issues",String.valueOf(repo.optInt("open_issues_count"))},{"◷ Watchers",String.valueOf(repo.optInt("watchers_count"))}};
        for(String[] stat:stats){LinearLayout item=row();item.addView(text(stat[0],13,muted,true),new LinearLayout.LayoutParams(0,-2,1));item.addView(text(stat[1],16,ink,true));item.setPadding(dp(14),dp(13),dp(14),dp(13));item.setBackground(shape(Color.WHITE,14,line));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(7);githubResults.addView(item,lp);}
        githubResults.addView(action("▤  Browse repository files",()->{githubSection="Code";showGitHub();}));
        githubResults.addView(action("⑂  Manage branches",()->{githubSection="Branches";showGitHub();}));
        githubResults.addView(action("◉  View issues",()->{githubSection="Issues";showGitHub();}));
        githubResults.addView(action("⇄  View pull requests",()->{githubSection="Pull requests";showGitHub();}));
        githubResults.addView(action("☁  View Actions runs",()->{githubSection="Actions";showGitHub();}));
        githubResults.addView(action("＋  Create or update repository file",()->commitGitHubFile()));
    }

    private void renderGitHubReadme(JSONObject payload) {
        githubResults.removeAllViews();
        String name = payload.optString("name", "README");
        String encoded = payload.optString("content", "");
        String encoding = payload.optString("encoding", "");
        if (!"base64".equalsIgnoreCase(encoding) || encoded.isEmpty()) {
            githubResults.addView(text("README content is unavailable through the API response.", 14, muted, false));
            githubResults.addView(action("Open README on GitHub ↗", () -> openGitHubWeb("https://github.com/" + githubRepository + "#readme")));
            return;
        }
        try {
            String markdown = new String(android.util.Base64.decode(encoded, android.util.Base64.DEFAULT), "UTF-8").trim();
            LinearLayout header = column();
            header.addView(text(name, 17, ink, true));
            header.addView(text("Repository documentation · read-only preview", 12, muted, false));
            card(header);
            TextView body = text(markdown, 13, ink, false);
            body.setTypeface(Typeface.MONOSPACE);
            body.setTextIsSelectable(true);
            body.setPadding(dp(14), dp(14), dp(14), dp(14));
            body.setBackground(shape(Color.WHITE, 16, line));
            githubResults.addView(body, new LinearLayout.LayoutParams(-1, -2));
            githubResults.addView(action("Open formatted README on GitHub ↗", () -> openGitHubWeb("https://github.com/" + githubRepository + "#readme")));
        } catch (Exception e) {
            githubResults.addView(text("Could not decode README: " + e.getMessage(), 13, 0xFFB3261E, false));
        }
    }

    private void renderGitHubList(JSONArray items, String section) throws Exception {
        if ("Issues".equals(section) || "Pull requests".equals(section)) {
            final String endpoint = "Issues".equals(section) ? "issues" : "pulls";
            LinearLayout filters=row();
            filters.addView(action("All",()->loadGitHubStateFilter(section,"all")),new LinearLayout.LayoutParams(0,-2,1));
            filters.addView(action("Open",()->loadGitHubStateFilter(section,"open")),new LinearLayout.LayoutParams(0,-2,1));
            filters.addView(action("Closed",()->loadGitHubStateFilter(section,"closed")),new LinearLayout.LayoutParams(0,-2,1));
            githubResults.addView(filters);
        }
        if ("Code".equals(section)) githubResults.addView(action("＋  Create / update repository file",()->commitGitHubFile()));
        else if ("Branches".equals(section)) githubResults.addView(action("＋  Create branch",()->createGitHubBranch()));
        else if ("Issues".equals(section)) githubResults.addView(action("＋  Create issue",()->createGitHubIssue()));
        else if ("Pull requests".equals(section)) githubResults.addView(action("⇄  Create pull request",()->createGitHubPullRequest()));
        if (items.length() == 0) {
            githubResults.addView(text("Nothing to show here yet.", 14, muted, false));
            return;
        }
        for (int i = 0; i < items.length(); i++) {
            JSONObject item = items.getJSONObject(i);
            LinearLayout entry = column();
            String title, detail;
            if ("Code".equals(section)) {
                title = (item.optString("type").equals("dir") ? "📁  " : "📄  ") + item.optString("name");
                detail = item.optString("type") + (item.has("size") ? "  ·  " + readableSize(item.optLong("size")) : "");
                String path = item.optString("path");
                TextView open = action(title, () -> {
                    if (item.optString("type").equals("dir")) {
                        githubRepository = githubRepository;
                        loadGitHubPath(path);
                    } else openGitHubFile(path);
                });
                entry.addView(open);
            } else if ("Branches".equals(section)) {
                title = "⑂  " + item.optString("name");
                JSONObject branchCommit = item.optJSONObject("commit");
                String branchSha = branchCommit == null ? "" : branchCommit.optString("sha", "");
                detail = "Latest commit " + branchSha.substring(0, Math.min(7, branchSha.length()));
                entry.addView(action(title, () -> {
                    githubSection = "Code";
                    Toast.makeText(this, "Branch: " + item.optString("name") + " · Read-only preview", Toast.LENGTH_SHORT).show();
                    loadGitHubBranch(item.optString("name"));
                }));
            } else if ("Releases".equals(section)) {
                title = item.optString("name", item.optString("tag_name", "Release"));
                detail = item.optString("tag_name") + "  ·  " + item.optString("published_at", "Draft or unpublished");
                String releaseUrl = item.optString("html_url");
                entry.addView(action("▣  " + title, () -> openGitHubWeb(releaseUrl)));
                String notes = item.optString("body", "").trim();
                if (!notes.isEmpty()) {
                    TextView note = text(notes.length() > 420 ? notes.substring(0, 420) + "…" : notes, 12, muted, false);
                    note.setMaxLines(5);
                    entry.addView(note);
                }
            } else if ("Tags".equals(section)) {
                title = "◆  " + item.optString("name");
                JSONObject tagCommit = item.optJSONObject("commit");
                String tagSha = tagCommit == null ? "" : tagCommit.optString("sha", "");
                detail = "Commit " + tagSha.substring(0, Math.min(7, tagSha.length()));
                String tagName = item.optString("name");
                entry.addView(action(title, () -> openGitHubWeb("https://github.com/" + githubRepository + "/tree/" + Uri.encode(tagName))));
            } else if ("Activity".equals(section)) {
                title = item.optString("type", "Repository activity").replace("Event", " event");
                JSONObject actor = item.optJSONObject("actor");
                JSONObject repoObject = item.optJSONObject("repo");
                detail = (actor == null ? "Someone" : actor.optString("login", "Someone"))
                    + "  ·  " + item.optString("created_at", "")
                    + (repoObject == null ? "" : "  ·  " + repoObject.optString("name", ""));
                entry.addView(action("◷  " + title, () -> openGitHubWeb("https://github.com/" + githubRepository + "/activity")));
            } else if ("Commits".equals(section)) {
                JSONObject commit = item.optJSONObject("commit");
                title = commit == null ? "Commit" : commit.optJSONObject("messageObject") == null
                    ? commit.optString("message", "Commit").split("\\n")[0] : "Commit";
                if (commit != null) title = commit.optString("message", "Commit").split("\\n")[0];
                detail = item.optString("sha", "").substring(0, Math.min(7, item.optString("sha", "").length()))
                    + "  ·  " + (commit == null ? "" : commit.optJSONObject("author") == null ? "" : commit.optJSONObject("author").optString("name"));
                entry.addView(action("●  " + title, () -> openGitHubCommit(item.optString("sha"))));
            } else {
                title = item.optString("title", "(untitled)");
                detail = "#" + item.optInt("number") + "  ·  " + item.optString("state")
                    + "  ·  " + (item.optJSONObject("user") == null ? "" : item.optJSONObject("user").optString("login"));
                if ("Pull requests".equals(section) && item.optBoolean("draft")) detail += "  ·  Draft";
                if ("Issues".equals(section) || "Pull requests".equals(section)) {
                    final int number = item.optInt("number");
                    final boolean isPull = "Pull requests".equals(section);
                    entry.addView(action(title, () -> openGitHubItemDetail(number, isPull)));
                    entry.addView(action("Open on github.com ↗", () -> openGitHubWeb(item.optString("html_url"))));
                } else {
                    entry.addView(action(title, () -> openGitHubWeb(item.optString("html_url"))));
                }
            }
            if (!"Code".equals(section) && !"Branches".equals(section) && !"Commits".equals(section)) { }
            entry.addView(text(detail, 12, muted, false));
            entry.setPadding(dp(14), dp(13), dp(14), dp(13));
            entry.setBackground(shape(Color.WHITE, 17, line));
            entry.setElevation(dp(1));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
            p.bottomMargin = dp(8);
            githubResults.addView(entry, p);
        }
    }

    private void loadGitHubStateFilter(String section, String state) {
        if (githubResults == null) return;
        githubResults.removeAllViews();
        githubResults.addView(text("Loading "+section.toLowerCase()+" ("+state+")…",14,muted,false));
        String endpoint="Issues".equals(section)?"issues":"pulls";
        new GitHubRequestTask(section).execute("https://api.github.com/repos/"+githubRepository+"/"+endpoint+"?state="+state+"&per_page=50");
    }

    private void renderGitHubActions(JSONObject payload) throws Exception {
        JSONArray runs = payload.optJSONArray("workflow_runs");
        if (runs == null || runs.length() == 0) {
            githubResults.addView(text("No workflow runs found.", 14, muted, false));
            return;
        }
        for (int i = 0; i < runs.length(); i++) {
            JSONObject run = runs.getJSONObject(i);
            String status = run.optString("status");
            String conclusion = run.optString("conclusion", "in progress");
            String icon = "completed".equals(status) && "success".equals(conclusion) ? "✓"
                : "completed".equals(status) ? "×" : "●";
            LinearLayout entry = column();
            entry.addView(action(icon + "  " + run.optString("name", "Workflow"), () -> openGitHubRunDetails(run.optLong("id"), run.optString("html_url"))));
            entry.addView(text("#" + run.optLong("run_number") + "  ·  " + status + "  ·  " + conclusion
                + "  ·  " + run.optString("head_branch"), 12, muted, false));
            entry.addView(action("View run details  →", () -> openGitHubRunDetails(run.optLong("id"), run.optString("html_url"))));
            entry.setPadding(dp(12), dp(12), dp(12), dp(12));
            entry.setBackgroundColor(Color.WHITE);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
            p.bottomMargin = dp(8);
            githubResults.addView(entry, p);
        }
    }

    private void openGitHubRunDetails(long runId, String webUrl) {
        base("Workflow run", "Inspect jobs, logs and build outputs.");
        LinearLayout header = column();
        header.addView(text("RUN #" + runId, 12, muted, true));
        header.addView(action("Open run on GitHub ↗", () -> openGitHubWeb(webUrl)));
        header.addView(action("← Back to Actions", () -> { githubSection = "Actions"; showGitHub(); }));
        card(header);
        githubResults = column();
        githubResults.addView(text("Loading jobs and artifacts…", 14, muted, false));
        content.addView(githubResults);
        new GitHubRunDetailsTask(webUrl).execute(runId);
    }

    private class GitHubRunDetailsTask extends AsyncTask<Long, Void, JSONObject> {
        private String error;
        private final String webUrl;
        GitHubRunDetailsTask(String url) { webUrl = url; }
        protected JSONObject doInBackground(Long... ids) {
            try {
                String token = getGitHubToken();
                if (token == null) throw new IOException("Connect a GitHub token to inspect private workflow logs.");
                String baseUrl = "https://api.github.com/repos/" + githubRepository + "/actions/";
                JSONObject result = new JSONObject();
                result.put("jobs", requestGitHubJson(baseUrl + "runs/" + ids[0] + "/jobs?per_page=50", token));
                result.put("artifacts", requestGitHubJson(baseUrl + "runs/" + ids[0] + "/artifacts?per_page=50", token));
                return result;
            } catch (Exception e) { error = e.getMessage(); return null; }
        }
        protected void onPostExecute(JSONObject result) {
            if (isFinishing() || githubResults == null) return;
            githubResults.removeAllViews();
            if (result == null) {
                githubResults.addView(text("Could not load workflow details: " + error, 14, 0xFFB3261E, false));
                githubResults.addView(action("Open run on GitHub ↗", () -> openGitHubWeb(webUrl)));
                return;
            }
            try {
                JSONObject jobsPayload = result.optJSONObject("jobs");
                JSONArray jobs = jobsPayload == null ? null : jobsPayload.optJSONArray("jobs");
                githubResults.addView(text("JOBS  ·  " + (jobs == null ? 0 : jobs.length()), 12, muted, true));
                if (jobs == null || jobs.length() == 0) {
                    githubResults.addView(text("No jobs returned for this run.", 14, muted, false));
                } else {
                    for (int i = 0; i < jobs.length(); i++) {
                        JSONObject job = jobs.getJSONObject(i);
                        long jobId = job.optLong("id");
                        String conclusion = job.optString("conclusion", job.optString("status", "unknown"));
                        LinearLayout item = column();
                        item.setPadding(dp(12), dp(12), dp(12), dp(12));
                        item.setBackgroundColor(Color.WHITE);
                        item.addView(text(job.optString("name", "Job"), 15, ink, true));
                        item.addView(text(job.optString("status") + "  ·  " + conclusion, 12, muted, false));
                        item.addView(action("View job logs  →", () -> loadGitHubJobLogs(jobId)));
                        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2); p.bottomMargin = dp(8);
                        githubResults.addView(item, p);
                    }
                }
                githubResults.addView(text("ARTIFACTS", 12, muted, true));
                JSONObject artifactPayload = result.optJSONObject("artifacts");
                JSONArray artifacts = artifactPayload == null ? null : artifactPayload.optJSONArray("artifacts");
                if (artifacts == null || artifacts.length() == 0) {
                    githubResults.addView(text("No artifacts attached to this run.", 14, muted, false));
                } else {
                    for (int i = 0; i < artifacts.length(); i++) {
                        JSONObject artifact = artifacts.getJSONObject(i);
                        String name = artifact.optString("name", "Artifact");
                        String size = readableSize(artifact.optLong("size_in_bytes", -1));
                        String expiry = artifact.optString("expires_at", "Unknown expiry");
                        githubResults.addView(text("📦  " + name + "\n" + size + "  ·  Expires: " + expiry, 13, ink, false));
                    }
                    githubResults.addView(action("Open artifacts on GitHub ↗", () -> openGitHubWeb(webUrl)));
                }
            } catch (Exception e) {
                githubResults.addView(text("Could not display run details: " + e.getMessage(), 13, 0xFFB3261E, false));
            }
        }
    }

    private JSONObject requestGitHubJson(String url, String token) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setRequestMethod("GET");
        c.setConnectTimeout(12000); c.setReadTimeout(15000);
        c.setRequestProperty("Authorization", "Bearer " + token);
        c.setRequestProperty("Accept", "application/vnd.github+json");
        c.setRequestProperty("X-GitHub-Api-Version", "2022-11-28");
        int code = c.getResponseCode();
        InputStream in = code >= 200 && code < 300 ? c.getInputStream() : c.getErrorStream();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096]; int n;
        while (in != null && (n = in.read(buffer)) != -1) out.write(buffer, 0, n);
        String body = out.toString("UTF-8");
        c.disconnect();
        if (code < 200 || code >= 300) throw new IOException("GitHub API HTTP " + code + ": " + body);
        return new JSONObject(body);
    }

    private void loadGitHubJobLogs(long jobId) {
        Toast.makeText(this, "Loading job logs…", Toast.LENGTH_SHORT).show();
        new AsyncTask<Void, Void, String>() {
            String error;
            protected String doInBackground(Void... ignored) {
                HttpURLConnection c = null;
                try {
                    String token = getGitHubToken();
                    if (token == null) throw new IOException("Connect GitHub first.");
                    URL url = new URL("https://api.github.com/repos/" + githubRepository + "/actions/jobs/" + jobId + "/logs");
                    c = (HttpURLConnection) url.openConnection();
                    c.setInstanceFollowRedirects(true);
                    c.setConnectTimeout(15000); c.setReadTimeout(30000);
                    c.setRequestProperty("Authorization", "Bearer " + token);
                    c.setRequestProperty("Accept", "application/vnd.github+json");
                    int code = c.getResponseCode();
                    InputStream in = code >= 200 && code < 300 ? c.getInputStream() : c.getErrorStream();
                    ByteArrayOutputStream out = new ByteArrayOutputStream();
                    byte[] buffer = new byte[8192]; int n;
                    while (in != null && (n = in.read(buffer)) != -1) out.write(buffer, 0, n);
                    if (code < 200 || code >= 300) throw new IOException("GitHub HTTP " + code + ": " + out.toString("UTF-8"));
                    String logs = out.toString("UTF-8");
                    if (logs.length() > 24000) logs = "[Showing last 24,000 characters]\n" + logs.substring(logs.length() - 24000);
                    return logs;
                } catch (Exception e) { error = e.getMessage(); return null; }
                finally { if (c != null) c.disconnect(); }
            }
            protected void onPostExecute(String logs) {
                if (logs == null) {
                    new AlertDialog.Builder(MainActivity.this).setTitle("Job logs unavailable")
                        .setMessage(error == null ? "Unknown error" : error).setPositiveButton("OK", null).show();
                    return;
                }
                LinearLayout logPanel=column();
                ArrayList<String> errors=BuildErrorPolicy.extract(logs,30);
                logPanel.addView(text("POTENTIAL ERRORS · "+errors.size(),11,muted,true));
                java.util.regex.Pattern sourceRef=java.util.regex.Pattern.compile("([A-Za-z0-9_./-]+\\\\.(?:java|kt|xml|gradle|kts)):(\\\\d+)");
                java.util.LinkedHashSet<String> links=new java.util.LinkedHashSet<>();
                for(String issue:errors){
                    java.util.regex.Matcher m=sourceRef.matcher(issue);
                    if(m.find()){
                        String path=m.group(1);int lineNo=1;try{lineNo=Integer.parseInt(m.group(2));}catch(Exception ignored){}
                        String key=path+":"+lineNo;
                        if(links.add(key)){final String url="https://github.com/"+githubRepository+"/blob/main/"+encodeGitHubPath(path)+"#L"+lineNo;logPanel.addView(action("Open "+key+" ↗",()->openGitHubWeb(url)));}
                    }else{TextView t=text(issue,11,0xFFB3261E,false);t.setTypeface(Typeface.MONOSPACE);logPanel.addView(t);}
                }
                if(errors.isEmpty())logPanel.addView(text("No common compiler markers found.",12,muted,false));
                TextView output=text(logs,10,0xFFE7EDF7,false);output.setTypeface(Typeface.MONOSPACE);output.setTextIsSelectable(true);
                output.setPadding(dp(12),dp(12),dp(12),dp(12));output.setBackgroundColor(0xFF172231);
                ScrollView scroll=new ScrollView(MainActivity.this);scroll.setFillViewport(true);scroll.addView(output);
                logPanel.addView(action("Show full raw log",()->new AlertDialog.Builder(MainActivity.this).setTitle("Raw job log").setView(scroll).setPositiveButton("Close",null).show()));
                new AlertDialog.Builder(MainActivity.this).setTitle("Job logs · "+jobId).setView(logPanel).setPositiveButton("Close",null).show();
            }
        }.execute();
    }

    private void showCloudWorkspace() {
        base("Cloud Workspace", "Run controlled development tasks on a temporary Ubuntu runner.");
        LinearLayout intro = column();
        intro.addView(text("LINUX RUNNER", 12, muted, true));
        intro.addView(text("Request a short-lived GitHub Actions runner to inspect the environment or build the Android project.", 14, ink, false));
        intro.addView(text("The runner is temporary. Files created there are not permanent unless uploaded as artifacts.", 12, muted, false));
        card(intro);
        LinearLayout tasks = column();
        tasks.addView(text("AVAILABLE TASKS", 12, muted, true));
        tasks.addView(action("▣  Inspect Ubuntu environment", () -> confirmCloudTask("environment")));
        tasks.addView(action("▶  Build Android debug APK", () -> confirmCloudTask("android-build")));
        tasks.addView(action("✓  Run unit tests", () -> confirmCloudTask("unit-tests")));
        tasks.addView(action("⌕  Run Android lint", () -> confirmCloudTask("android-lint")));
        tasks.addView(action("▤  Generate dependency report", () -> confirmCloudTask("dependency-report")));
        tasks.addView(action("◈  Audit project structure", () -> confirmCloudTask("project-audit")));
        card(tasks);
        LinearLayout access = column();
        access.addView(text("REQUIREMENTS", 12, muted, true));
        access.addView(text("Connect a fine-grained GitHub token with Actions: read and write permission for this repository. Contents: read is also required by the workflow.", 13, muted, false));
        access.addView(action("Open recent Actions runs", () -> { githubSection = "Actions"; showGitHub(); }));
        access.addView(action("Open GitHub Actions ↗", () -> openGitHubWeb("https://github.com/" + githubRepository + "/actions")));
        access.addView(action("← Back to repository", () -> showGitHub()));
        card(access);
    }

    private void confirmCloudTask(String task) {
        String label;
        switch (task) {
            case "environment": label = "Inspect Ubuntu environment"; break;
            case "android-build": label = "Build Android debug APK"; break;
            case "unit-tests": label = "Run unit tests"; break;
            case "android-lint": label = "Run Android lint"; break;
            case "dependency-report": label = "Generate dependency report"; break;
            case "project-audit": label = "Audit project structure"; break;
            default: Toast.makeText(this, "Unknown cloud task", Toast.LENGTH_SHORT).show(); return;
        }
        new AlertDialog.Builder(this).setTitle("Start cloud task?")
            .setMessage(label + "\n\nThis starts a temporary GitHub Actions runner for " + githubRepository + ".")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Start", (d, w) -> new CloudDispatchTask(task).execute())
            .show();
    }

    private class CloudDispatchTask extends AsyncTask<Void, Void, Boolean> {
        private final String task;
        private String error;
        CloudDispatchTask(String value) { task = value; }
        protected Boolean doInBackground(Void... ignored) {
            HttpURLConnection c = null;
            try {
                String token = getGitHubToken();
                if (token == null) throw new IOException("Connect your GitHub token first.");
                URL url = new URL("https://api.github.com/repos/" + githubRepository + "/actions/workflows/cloud-workspace.yml/dispatches");
                c = (HttpURLConnection) url.openConnection();
                c.setRequestMethod("POST"); c.setDoOutput(true);
                c.setConnectTimeout(12000); c.setReadTimeout(15000);
                c.setRequestProperty("Authorization", "Bearer " + token);
                c.setRequestProperty("Accept", "application/vnd.github+json");
                c.setRequestProperty("X-GitHub-Api-Version", "2022-11-28");
                c.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                JSONObject body = new JSONObject(); body.put("ref", "main");
                JSONObject inputs = new JSONObject(); inputs.put("task", task); body.put("inputs", inputs);
                OutputStream out = c.getOutputStream();
                out.write(body.toString().getBytes("UTF-8")); out.close();
                int code = c.getResponseCode();
                if (code != 204) {
                    InputStream in = code >= 400 ? c.getErrorStream() : c.getInputStream();
                    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                    byte[] buffer = new byte[2048]; int n;
                    while (in != null && (n = in.read(buffer)) != -1) bytes.write(buffer, 0, n);
                    String detail = bytes.toString("UTF-8");
                    if (code == 403 || code == 404) throw new IOException("GitHub rejected dispatch (HTTP " + code + "). Check Actions: read and write permission and workflow availability. " + detail);
                    throw new IOException("GitHub API HTTP " + code + ": " + detail);
                }
                return true;
            } catch (Exception e) { error = e.getMessage(); return false; }
            finally { if (c != null) c.disconnect(); }
        }
        protected void onPostExecute(Boolean ok) {
            if (isFinishing()) return;
            if (ok) new AlertDialog.Builder(MainActivity.this).setTitle("Cloud task queued")
                .setMessage("GitHub accepted the request. Open Actions to monitor the runner and download its artifact when the task finishes.")
                .setPositiveButton("Open Actions", (d,w) -> openGitHubWeb("https://github.com/" + githubRepository + "/actions"))
                .setNegativeButton("Close", null).show();
            else new AlertDialog.Builder(MainActivity.this).setTitle("Could not start cloud task")
                .setMessage(error == null ? "Unknown error" : error).setPositiveButton("OK", null).show();
        }
    }

    private void loadGitHubPath(String path) {
        githubResults.removeAllViews();
        githubResults.addView(action("← Repository root", () -> loadGitHubSection("Code")));
        new GitHubRequestTask("Code").execute("https://api.github.com/repos/" + githubRepository + "/contents/" + Uri.encode(path));
    }

    private void loadGitHubBranch(String branch) {
        githubResults.removeAllViews();
        githubResults.addView(text("Branch: " + branch + "  ·  Read-only code view", 13, muted, false));
        new GitHubRequestTask("Code").execute("https://api.github.com/repos/" + githubRepository + "/contents?ref=" + Uri.encode(branch));
    }

    private void openGitHubFile(String path) {
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/" + githubRepository + "/blob/HEAD/" + path))); }
        catch (Exception ignored) { }
    }

    private void openGitHubCommit(String sha) {
        base("Commit Details", "Inspect commit metadata, file changes and patch excerpts.");
        githubResults = column();
        content.addView(githubResults);
        githubResults.addView(text("Loading commit " + sha.substring(0, Math.min(7, sha.length())) + "…", 14, muted, false));
        new GitHubRequestTask("COMMIT_DETAIL").execute("https://api.github.com/repos/" + githubRepository + "/commits/" + Uri.encode(sha));
    }

    private void showGitHubCompareDialog() {
        LinearLayout panel = column(); panel.setPadding(dp(16), dp(8), dp(16), 0);
        EditText baseRef = new EditText(this); baseRef.setSingleLine(true); baseRef.setText("main"); baseRef.setHint("Base branch / SHA");
        EditText headRef = new EditText(this); headRef.setSingleLine(true); headRef.setHint("Compare branch / SHA");
        panel.addView(text("Base reference", 12, muted, true)); panel.addView(baseRef);
        panel.addView(text("Compare reference", 12, muted, true)); panel.addView(headRef);
        new AlertDialog.Builder(this).setTitle("Compare Git references").setView(panel)
            .setNegativeButton("Cancel", null).setPositiveButton("Compare", (d, w) -> {
                String baseValue = baseRef.getText().toString().trim();
                String headValue = headRef.getText().toString().trim();
                if (baseValue.isEmpty() || headValue.isEmpty()) {
                    Toast.makeText(this, "Enter both references", Toast.LENGTH_SHORT).show(); return;
                }
                if (baseValue.length() > 120 || headValue.length() > 120 || baseValue.contains(" ") || headValue.contains(" ")) {
                    Toast.makeText(this, "References must be valid branch names or commit SHAs", Toast.LENGTH_SHORT).show(); return;
                }
                showGitHubCompare(baseValue, headValue);
            }).show();
    }

    private void showGitHubCompare(String baseRef, String headRef) {
        base("Compare Changes", baseRef + "  →  " + headRef);
        githubResults = column(); content.addView(githubResults);
        githubResults.addView(text("Loading comparison…", 14, muted, false));
        new GitHubRequestTask("COMPARE").execute("https://api.github.com/repos/" + githubRepository + "/compare/" + Uri.encode(baseRef) + "..." + Uri.encode(headRef));
    }

    private void renderGitHubCommitDetail(JSONObject data) throws Exception {
        JSONObject commit = data.optJSONObject("commit");
        JSONObject author = commit == null ? null : commit.optJSONObject("author");
        String sha = data.optString("sha", "");
        githubResults.addView(text("Commit " + sha, 12, muted, false));
        githubResults.addView(text(commit == null ? "Commit" : commit.optString("message", "Commit"), 17, ink, true));
        githubResults.addView(text((author == null ? "Unknown author" : author.optString("name", "Unknown author"))
            + "  ·  " + (author == null ? "" : author.optString("date", "")), 12, muted, false));
        JSONObject stats = data.optJSONObject("stats");
        if (stats != null) githubResults.addView(text("Files " + (data.optJSONArray("files") == null ? 0 : data.optJSONArray("files").length())
            + "  ·  +" + stats.optInt("additions") + "  ·  -" + stats.optInt("deletions"), 13, blue, true));
        JSONArray files = data.optJSONArray("files");
        if (files == null || files.length() == 0) {
            githubResults.addView(text("No file details returned by GitHub.", 13, muted, false));
            return;
        }
        for (int i = 0; i < files.length(); i++) {
            JSONObject file = files.getJSONObject(i);
            LinearLayout item = column();
            item.addView(text(file.optString("status", "modified").toUpperCase() + "  ·  " + file.optString("filename"), 13, ink, true));
            item.addView(text("+" + file.optInt("additions") + "  -" + file.optInt("deletions")
                + (file.optBoolean("changes") ? "  ·  " + file.optInt("changes") + " changes" : ""), 11, muted, false));
            String patch = file.optString("patch", "");
            if (!patch.isEmpty()) item.addView(text(DiffTextPolicy.limitLines(patch, 80), 11, muted, false));
            else if ("removed".equals(file.optString("status"))) item.addView(text("File removed", 11, muted, false));
            githubResults.addView(item);
            View divider = new View(this); divider.setBackgroundColor(line);
            LinearLayout.LayoutParams dpv = new LinearLayout.LayoutParams(-1, dp(1)); dpv.topMargin = dp(8); dpv.bottomMargin = dp(8);
            githubResults.addView(divider, dpv);
        }
        githubResults.addView(action("Open full commit on GitHub ↗", () -> openGitHubWeb(data.optString("html_url"))));
    }

    private void renderGitHubCompare(JSONObject data) throws Exception {
        JSONObject base = data.optJSONObject("base_commit"), head = data.optJSONObject("head_commit");
        githubResults.addView(text(data.optString("status", "Comparison") + "  ·  " + data.optInt("ahead_by")
            + " ahead  ·  " + data.optInt("behind_by") + " behind", 14, blue, true));
        githubResults.addView(text("Commits: " + data.optInt("total_commits") + "  ·  Files: "
            + (data.optJSONArray("files") == null ? 0 : data.optJSONArray("files").length()), 12, muted, false));
        if (base != null) githubResults.addView(text("Base: " + base.optString("sha", "").substring(0, Math.min(7, base.optString("sha", "").length())), 12, muted, false));
        if (head != null) githubResults.addView(text("Head: " + head.optString("sha", "").substring(0, Math.min(7, head.optString("sha", "").length())), 12, muted, false));
        JSONArray commits = data.optJSONArray("commits");
        if (commits != null) {
            githubResults.addView(text("COMMITS", 12, ink, true));
            for (int i = 0; i < commits.length(); i++) {
                JSONObject item = commits.getJSONObject(i), detail = item.optJSONObject("commit");
                String message = detail == null ? "Commit" : detail.optString("message", "Commit").split("\\n")[0];
                String sha = item.optString("sha", "");
                githubResults.addView(action(sha.substring(0, Math.min(7, sha.length())) + "  ·  " + message, () -> openGitHubCommit(sha)));
            }
        }
        JSONArray files = data.optJSONArray("files");
        if (files != null) {
            githubResults.addView(text("CHANGED FILES", 12, ink, true));
            for (int i = 0; i < files.length(); i++) {
                JSONObject file = files.getJSONObject(i);
                LinearLayout item = column();
                item.addView(text(file.optString("status", "modified").toUpperCase() + "  ·  " + file.optString("filename"), 13, ink, true));
                item.addView(text("+" + file.optInt("additions") + "  -" + file.optInt("deletions"), 11, muted, false));
                String patch = file.optString("patch", "");
                if (!patch.isEmpty()) item.addView(text(DiffTextPolicy.limitLines(patch, 60), 11, muted, false));
                githubResults.addView(item);
            }
        }
        githubResults.addView(action("Open comparison on GitHub ↗", () -> openGitHubWeb(data.optString("html_url"))));
    }

    private void openGitHubWeb(String url) {
        if (url == null || !url.startsWith("https://github.com/")) return;
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); }
        catch (Exception ignored) { }
    }


    // GitHub writes use a fine-grained token entered by the user and encrypted with Android Keystore.
    private String getGitHubToken() {
        try {
            android.content.SharedPreferences prefs = getSharedPreferences("github_secure", MODE_PRIVATE);
            String ivText = prefs.getString("iv", null), dataText = prefs.getString("data", null);
            if (ivText == null || dataText == null) return null;
            byte[] iv = android.util.Base64.decode(ivText, android.util.Base64.NO_WRAP);
            byte[] data = android.util.Base64.decode(dataText, android.util.Base64.NO_WRAP);
            java.security.KeyStore ks = java.security.KeyStore.getInstance("AndroidKeyStore");
            ks.load(null);
            javax.crypto.SecretKey key = (javax.crypto.SecretKey) ks.getKey("droidforge_github_token", null);
            javax.crypto.Cipher cipher = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(javax.crypto.Cipher.DECRYPT_MODE, key, new javax.crypto.spec.GCMParameterSpec(128, iv));
            return new String(cipher.doFinal(data), "UTF-8");
        } catch (Exception e) { return null; }
    }

    private void saveGitHubToken(String token) {
        try {
            java.security.KeyStore ks = java.security.KeyStore.getInstance("AndroidKeyStore");
            ks.load(null);
            if (!ks.containsAlias("droidforge_github_token")) {
                javax.crypto.KeyGenerator generator = javax.crypto.KeyGenerator.getInstance("AES", "AndroidKeyStore");
                android.security.keystore.KeyGenParameterSpec spec = new android.security.keystore.KeyGenParameterSpec.Builder(
                    "droidforge_github_token", android.security.keystore.KeyProperties.PURPOSE_ENCRYPT | android.security.keystore.KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(android.security.keystore.KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(android.security.keystore.KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setRandomizedEncryptionRequired(true).build();
                generator.init(spec); generator.generateKey();
            }
            javax.crypto.SecretKey key = (javax.crypto.SecretKey) ks.getKey("droidforge_github_token", null);
            javax.crypto.Cipher cipher = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(javax.crypto.Cipher.ENCRYPT_MODE, key);
            byte[] encrypted = cipher.doFinal(token.getBytes("UTF-8"));
            android.content.SharedPreferences.Editor edit = getSharedPreferences("github_secure", MODE_PRIVATE).edit();
            edit.putString("iv", android.util.Base64.encodeToString(cipher.getIV(), android.util.Base64.NO_WRAP));
            edit.putString("data", android.util.Base64.encodeToString(encrypted, android.util.Base64.NO_WRAP));
            edit.apply();
            Toast.makeText(this, "GitHub token encrypted and saved on this device", Toast.LENGTH_LONG).show();
        } catch (Exception e) { Toast.makeText(this, "Could not secure token: " + e.getMessage(), Toast.LENGTH_LONG).show(); }
    }

    private void connectGitHubToken() {
        LinearLayout panel = column(); panel.setPadding(dp(16), dp(8), dp(16), 0);
        panel.addView(text("Use a fine-grained Personal Access Token. Recommended permissions: Contents (Read and write), Issues (Read and write), Pull requests (Read and write), Metadata (read-only). Limit it to repositories you trust.", 13, muted, false));
        EditText token = new EditText(this); token.setSingleLine(true); token.setHint("github_pat_…");
        token.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        panel.addView(token);
        new AlertDialog.Builder(this).setTitle("Connect GitHub")
            .setView(panel).setNegativeButton("Cancel", null)
            .setNeutralButton("Disconnect", (d,w) -> {
                getSharedPreferences("github_secure", MODE_PRIVATE).edit().clear().apply();
                try { java.security.KeyStore ks=java.security.KeyStore.getInstance("AndroidKeyStore"); ks.load(null); ks.deleteEntry("droidforge_github_token"); } catch(Exception ignored) {}
                Toast.makeText(this, "GitHub token removed from this device", Toast.LENGTH_SHORT).show();
            })
            .setPositiveButton("Save securely", (d,w) -> {
                String value=token.getText().toString().trim();
                if (!value.startsWith("github_pat_") && !value.startsWith("ghp_")) {
                    Toast.makeText(this, "Token format not recognized", Toast.LENGTH_LONG).show(); return;
                }
                saveGitHubToken(value);
            }).show();
    }


    private void openGitHubItemDetail(int number, boolean isPull) {
        base((isPull ? "Pull request #" : "Issue #") + number, "GitHub repository detail");
        LinearLayout detail = column();
        content.addView(detail);
        detail.addView(text("Loading details…", 14, muted, false));
        String kind = isPull ? "pulls" : "issues";
        new GitHubItemDetailTask(number, isPull, detail).execute(
            "https://api.github.com/repos/" + githubRepository + "/" + kind + "/" + number,
            "https://api.github.com/repos/" + githubRepository + "/issues/" + number + "/comments?per_page=50"
        );
        content.addView(action("← Back to " + (isPull ? "Pull requests" : "Issues"), () -> loadGitHubSection(isPull ? "Pull requests" : "Issues")));
        content.addView(action("Open full page on GitHub ↗", () -> openGitHubWeb("https://github.com/" + githubRepository + "/" + (isPull ? "pull" : "issues") + "/" + number)));
    }

    private class GitHubItemDetailTask extends AsyncTask<String, Void, JSONObject[]> {
        final int number; final boolean isPull; final LinearLayout target; String error;
        GitHubItemDetailTask(int n, boolean p, LinearLayout v) { number=n; isPull=p; target=v; }
        protected JSONObject[] doInBackground(String... urls) {
            JSONObject[] values = new JSONObject[2];
            try {
                String token = getGitHubToken();
                for (int i=0;i<2;i++) {
                    HttpURLConnection c=(HttpURLConnection)new URL(urls[i]).openConnection();
                    c.setConnectTimeout(12000); c.setReadTimeout(15000);
                    c.setRequestProperty("Accept","application/vnd.github+json");
                    c.setRequestProperty("X-GitHub-Api-Version","2022-11-28");
                    if(token!=null)c.setRequestProperty("Authorization","Bearer "+token);
                    int code=c.getResponseCode();
                    InputStream in=code>=200&&code<300?c.getInputStream():c.getErrorStream();
                    ByteArrayOutputStream out=new ByteArrayOutputStream(); byte[] b=new byte[4096]; int n;
                    while(in!=null&&(n=in.read(b))!=-1)out.write(b,0,n);
                    String response=out.toString("UTF-8"); c.disconnect();
                    if(code<200||code>=300)throw new IOException("GitHub API HTTP "+code+": "+response);
                    if(i==0)values[0]=new JSONObject(response);else values[1]=new JSONObject().put("items",new JSONArray(response));
                }
                return values;
            } catch(Exception e) { error=e.getMessage(); return null; }
        }
        protected void onPostExecute(JSONObject[] values) {
            if(isFinishing()||target==null)return;
            target.removeAllViews();
            if(values==null){target.addView(text("Could not load details: "+error,13,0xFFB3261E,false));return;}
            try {
                JSONObject item=values[0]; JSONArray comments=values[1].optJSONArray("items");
                String state=item.optString("state","unknown");
                String author=item.optJSONObject("user")==null?"":item.optJSONObject("user").optString("login","");
                target.addView(text(item.optString("title","(untitled)"),20,ink,true));
                target.addView(text("#"+number+"  ·  "+state.toUpperCase(java.util.Locale.ROOT)+(item.optBoolean("draft")?"  ·  DRAFT":"")+"  ·  @"+author,12,muted,true));
                String body=item.optString("body","").trim();
                TextView description=text(body.isEmpty()?"No description provided.":body,14,ink,false);
                description.setTextIsSelectable(true); description.setPadding(dp(14),dp(14),dp(14),dp(14));
                description.setBackground(shape(Color.WHITE,16,line)); target.addView(description);
                JSONArray labels=item.optJSONArray("labels");
                if(labels!=null&&labels.length()>0){StringBuilder names=new StringBuilder("Labels: ");for(int i=0;i<labels.length();i++){if(i>0)names.append(" · ");JSONObject label=labels.optJSONObject(i);names.append(label==null?"":label.optString("name"));}target.addView(text(names.toString(),12,muted,false));}
                if(isPull){
                    target.addView(text("Base: "+item.optString("base", "—")+"  ←  Head: "+item.optString("head","—"),12,muted,false));
                    target.addView(text("Changed files: "+item.optInt("changed_files")+"  ·  Commits: "+item.optInt("commits")+"  ·  Additions: "+item.optInt("additions")+"  ·  Deletions: "+item.optInt("deletions"),12,muted,false));
                }
                target.addView(text("COMMENTS  ·  "+(comments==null?0:comments.length()),12,muted,true));
                if(comments!=null)for(int i=0;i<comments.length();i++){
                    JSONObject c=comments.optJSONObject(i); if(c==null)continue;
                    JSONObject user=c.optJSONObject("user");
                    LinearLayout comment=column();
                    comment.addView(text("@"+(user==null?"unknown":user.optString("login"))+"  ·  "+c.optString("created_at"),12,muted,true));
                    TextView commentBody=text(c.optString("body",""),13,ink,false);commentBody.setTextIsSelectable(true);comment.addView(commentBody);
                    comment.setPadding(dp(12),dp(10),dp(12),dp(10));comment.setBackground(shape(Color.WHITE,14,line));
                    LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.bottomMargin=dp(7);target.addView(comment,cp);
                }
                target.addView(action("＋  Add comment",()->promptGitHubComment(number,isPull)));
                if(isPull) {
                    target.addView(action("Review, merge or close pull request on GitHub ↗",()->openGitHubWeb("https://github.com/"+githubRepository+"/pull/"+number)));
                    target.addView(action("View changed files / diff ↗",()->openGitHubWeb("https://github.com/"+githubRepository+"/pull/"+number+"/files")));
                } else {
                    target.addView(action("Manage labels, assignees or close/reopen ↗",()->openGitHubWeb("https://github.com/"+githubRepository+"/issues/"+number)));
                }
            } catch(Exception e){target.addView(text("Could not render details: "+e.getMessage(),13,0xFFB3261E,false));}
        }
    }

    private void promptGitHubComment(int number, boolean isPull) {
        if(getGitHubToken()==null){connectGitHubToken();return;}
        EditText input=new EditText(this);input.setHint("Write a comment…");input.setMinLines(3);
        new AlertDialog.Builder(this).setTitle("Add comment to #"+number).setView(input)
            .setNegativeButton("Cancel",null).setPositiveButton("Comment",(d,w)->{
                String value=input.getText().toString().trim();
                if(value.isEmpty()){Toast.makeText(this,"Comment cannot be empty",Toast.LENGTH_SHORT).show();return;}
                JSONObject payload=new JSONObject();
                try{payload.put("body",value);}catch(Exception ignored){}
                new GitHubWriteTask("POST","https://api.github.com/repos/"+githubRepository+"/issues/"+number+"/comments",payload.toString(),(isPull?"Comment PR #":"Comment issue #")+number).execute();
            }).show();
    }

    private void createGitHubIssue() {
        if (getGitHubToken()==null) { connectGitHubToken(); return; }
        LinearLayout panel=column(); panel.setPadding(dp(16),dp(8),dp(16),0);
        EditText title=new EditText(this); title.setSingleLine(true); title.setHint("Issue title");
        EditText body=new EditText(this); body.setHint("Describe the issue…"); body.setMinLines(3);
        panel.addView(title); panel.addView(body);
        new AlertDialog.Builder(this).setTitle("Create issue").setView(panel).setNegativeButton("Cancel",null)
            .setPositiveButton("Create",(d,w)->{
                String t=title.getText().toString().trim();
                if(t.isEmpty()){Toast.makeText(this,"Title is required",Toast.LENGTH_SHORT).show();return;}
                JSONObject payload=new JSONObject();
                try { payload.put("title",t); payload.put("body",body.getText().toString()); }
                catch(Exception ignored){}
                new GitHubWriteTask("POST","https://api.github.com/repos/"+githubRepository+"/issues",payload.toString(),"Issue").execute();
            }).show();
    }

    private void createGitHubBranch() {
        if (getGitHubToken()==null) { connectGitHubToken(); return; }
        EditText name=new EditText(this); name.setSingleLine(true); name.setHint("feature/my-change");
        new AlertDialog.Builder(this).setTitle("Create branch from default branch").setView(name)
            .setNegativeButton("Cancel",null).setPositiveButton("Create",(d,w)->{
                String branch=name.getText().toString().trim();
                if(!branch.matches("[A-Za-z0-9._/-]+") || branch.startsWith("/") || branch.endsWith("/") || branch.contains("..")) {
                    Toast.makeText(this,"Invalid branch name",Toast.LENGTH_SHORT).show();return;
                }
                new GitHubWriteTask("BRANCH","https://api.github.com/repos/"+githubRepository+"/git/refs",branch,"Branch").execute();
            }).show();
    }

    private void commitGitHubFile() {
        if (getGitHubToken()==null) { connectGitHubToken(); return; }
        LinearLayout panel=column(); panel.setPadding(dp(16),dp(8),dp(16),0);
        EditText path=new EditText(this); path.setSingleLine(true); path.setHint("path/to/file.txt");
        EditText message=new EditText(this); message.setSingleLine(true); message.setHint("Commit message");
        EditText contentBox=new EditText(this); contentBox.setHint("File content"); contentBox.setMinLines(5);
        panel.addView(path);panel.addView(message);panel.addView(contentBox);
        new AlertDialog.Builder(this).setTitle("Commit file to "+githubRepository).setView(panel)
            .setNegativeButton("Cancel",null).setPositiveButton("Continue",(d,w)->{
                String p=path.getText().toString().trim(), m=message.getText().toString().trim(), c=contentBox.getText().toString();
                if(p.isEmpty() || p.startsWith("/") || p.contains("..") || m.isEmpty()) {
                    Toast.makeText(this,"Enter a safe file path and commit message",Toast.LENGTH_SHORT).show();return;
                }
                new GitHubWriteTask("FILE","https://api.github.com/repos/"+githubRepository+"/contents/"+Uri.encode(p),
                    p+"\n"+m+"\n"+c,"File").execute();
            }).show();
    }

    private void createGitHubPullRequest() {
        if (getGitHubToken()==null) { connectGitHubToken(); return; }
        LinearLayout panel=column();panel.setPadding(dp(16),dp(8),dp(16),0);
        EditText title=new EditText(this);title.setSingleLine(true);title.setHint("Pull request title");
        EditText head=new EditText(this);head.setSingleLine(true);head.setHint("Head branch");
        EditText baseBranch=new EditText(this);baseBranch.setSingleLine(true);baseBranch.setText("main");
        EditText body=new EditText(this);body.setHint("What changed?");body.setMinLines(3);
        panel.addView(title);panel.addView(head);panel.addView(baseBranch);panel.addView(body);
        new AlertDialog.Builder(this).setTitle("Create pull request").setView(panel).setNegativeButton("Cancel",null)
            .setPositiveButton("Create",(d,w)->{
                JSONObject payload=new JSONObject();
                try{payload.put("title",title.getText().toString().trim());payload.put("head",head.getText().toString().trim());payload.put("base",baseBranch.getText().toString().trim());payload.put("body",body.getText().toString());}
                catch(Exception ignored){}
                new GitHubWriteTask("POST","https://api.github.com/repos/"+githubRepository+"/pulls",payload.toString(),"Pull request").execute();
            }).show();
    }

    private String encodeGitHubPath(String path) {
        String[] parts=path.split("/");
        StringBuilder encoded=new StringBuilder();
        for(String part:parts){if(encoded.length()>0)encoded.append("/");encoded.append(Uri.encode(part));}
        return encoded.toString();
    }

    private class GitHubWriteTask extends AsyncTask<Void,Void,String> {
        final String method,url,payload,kind; String error;
        GitHubWriteTask(String m,String u,String p,String k){method=m;url=u;payload=p;kind=k;}
        protected String doInBackground(Void... ignored) {
            HttpURLConnection c=null;
            try {
                String token=getGitHubToken(); if(token==null) throw new IOException("Connect GitHub first");
                String body=payload;
                String requestMethod=method;
                if("BRANCH".equals(method)) {
                    HttpURLConnection base=(HttpURLConnection)new URL("https://api.github.com/repos/"+githubRepository+"/git/ref/heads/main").openConnection();
                    base.setRequestProperty("Authorization","Bearer "+token);
                    base.setRequestProperty("Accept","application/vnd.github+json");
                    int baseCode=base.getResponseCode();
                    if(baseCode<200||baseCode>=300) throw new IOException("Cannot read base branch (HTTP "+baseCode+").");
                    JSONObject baseJson=new JSONObject(readConnection(base)); base.disconnect();
                    String baseSha=baseJson.optJSONObject("object").optString("sha","");
                    if(baseSha.isEmpty()) throw new IOException("Base branch commit was not found.");
                    JSONObject branchJson=new JSONObject();branchJson.put("ref","refs/heads/"+payload);branchJson.put("sha",baseSha);
                    body=branchJson.toString();requestMethod="POST";
                }
                if("FILE".equals(method)) {
                    String[] parts=payload.split("\\n",3);
                    String path=parts[0], message=parts[1], content=parts.length>2?parts[2]:"";
                    URL getUrl=new URL(url); HttpURLConnection check=(HttpURLConnection)getUrl.openConnection();
                    check.setRequestProperty("Authorization","Bearer "+token); check.setRequestProperty("Accept","application/vnd.github+json");
                    int status=check.getResponseCode(); String sha=null;
                    if(status==200) { JSONObject old=new JSONObject(readConnection(check)); sha=old.optString("sha",null); }
                    check.disconnect();
                    JSONObject file=new JSONObject(); file.put("message",message); file.put("content",android.util.Base64.encodeToString(content.getBytes("UTF-8"),android.util.Base64.NO_WRAP)); file.put("branch","main");
                    if(sha!=null && !sha.isEmpty()) file.put("sha",sha);
                    body=file.toString(); requestMethod="PUT";
                }
                c=(HttpURLConnection)new URL(url).openConnection(); c.setRequestMethod(requestMethod);
                c.setConnectTimeout(15000);c.setReadTimeout(20000);c.setDoOutput(true);
                c.setRequestProperty("Authorization","Bearer "+token);
                c.setRequestProperty("Accept","application/vnd.github+json");
                c.setRequestProperty("X-GitHub-Api-Version","2022-11-28");
                c.setRequestProperty("Content-Type","application/json; charset=utf-8");
                c.getOutputStream().write(body.getBytes("UTF-8"));
                int code=c.getResponseCode();String response=readConnection(c);
                if(code<200||code>=300) throw new IOException("GitHub HTTP "+code+": "+response);
                return response;
            } catch(Exception e){error=e.getMessage();return null;}
            finally{if(c!=null)c.disconnect();}
        }
        private String readConnection(HttpURLConnection c)throws Exception{
            InputStream in=c.getResponseCode()>=200&&c.getResponseCode()<300?c.getInputStream():c.getErrorStream();
            ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[4096];int n;
            while(in!=null&&(n=in.read(b))!=-1)out.write(b,0,n);
            return out.toString("UTF-8");
        }
        protected void onPostExecute(String result){
            if(result==null){new AlertDialog.Builder(MainActivity.this).setTitle(kind+" failed").setMessage(error==null?"Unknown error":error).setPositiveButton("OK",null).show();return;}
            try {
                JSONObject json=new JSONObject(result);
                String url=json.optString("html_url",json.optString("url",""));
                Toast.makeText(MainActivity.this,kind+" completed successfully",Toast.LENGTH_LONG).show();
                if(kind.startsWith("Comment PR #")) {
                    int number=Integer.parseInt(kind.substring("Comment PR #".length()));
                    openGitHubItemDetail(number,true);
                } else if(kind.startsWith("Comment issue #")) {
                    int number=Integer.parseInt(kind.substring("Comment issue #".length()));
                    openGitHubItemDetail(number,false);
                } else if(!url.isEmpty()&&url.startsWith("https://github.com/"))openGitHubWeb(url);
                else loadGitHubSection(githubSection);
            }catch(Exception e){Toast.makeText(MainActivity.this,kind+" completed",Toast.LENGTH_SHORT).show();loadGitHubSection(githubSection);}
        }
    }


    // DroidForge 2.0: Android-first developer tools with explicit platform boundaries.
    private void recordDiagnostic(String message) {
        String line = new java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.ROOT).format(new java.util.Date()) + "  " + message;
        try {
            File file = new File(getFilesDir(), "droidforge-diagnostics.log");
            FileOutputStream out = new FileOutputStream(file, true);
            out.write((line + "\n").getBytes("UTF-8")); out.close();
        } catch (Exception ignored) { }
    }

    private void showDeveloperStudio() {
        base("Developer Studio", "A clear index of DroidForge development tools.");
        String[][] groups = {
            {"PROJECT & CODE", "Explore files, edit source, search a project and use the safe local command console.", "Open Project Explorer", "project"},
            {"BUILD & QUALITY", "Run Android builds, unit tests, lint checks and inspect cloud workflow results.", "Open Testing Center", "test"},
            {"GITHUB & CLOUD", "Browse repositories, branches, commits, issues, pull requests and Actions.", "Open GitHub", "github"},
            {"DEBUG & INSPECT", "Review DroidForge diagnostics and run bounded source-health checks.", "Open Debug Center", "debug"},
            {"AUTOMATION", "Save build profiles, create templates and restore validated workspace backups.", "Open Build Automation", "automation"},
            {"LOCAL ASSISTANT", "Inspect active source context with offline rules. A generative model runtime is not bundled.", "Open Coding Assistant", "assistant"},
            {"PROJECT AGENT", "Inventory files and detect TODO/FIXME markers with local static heuristics.", "Open Project Agent", "agent"},
            {"MODEL LIBRARY", "Keep a SAF reference to a GGUF file. Model inference is not available yet.", "Open Model Library", "model"},
            {"SECURITY & SETTINGS", "Review storage boundaries, preferences, built-in modules and integrations.", "Open Settings", "settings"},
            {"WORKSPACE", "Quick overview of project, repository and build entry points.", "Open Command Center", "workspace"}
        };
        Runnable[] jobs = {
            () -> { if (workspaceUri == null) pickFolder(); else showExplorer(); },
            () -> showTestingCenter(), () -> showGitHub(), () -> showDebugCenter(),
            () -> showBuildAutomation(), () -> showCodingAssistant(), () -> showProjectAgent(),
            () -> showModelLibrary(), () -> showSettingsCenter(), () -> showWorkspaceCenter()
        };
        for (int i=0;i<groups.length;i++) {
            final int index=i;
            LinearLayout item=column();
            item.addView(text(groups[i][0], 10, 0xFF718096, true));
            TextView description=text(groups[i][1], 12, 0xFF26364B, false);
            description.setLineSpacing(dp(2),1f);
            LinearLayout.LayoutParams d=new LinearLayout.LayoutParams(-1,-2);d.topMargin=dp(5);item.addView(description,d);
            item.addView(action(groups[i][2]+"  →",jobs[index]));
            card(item);
        }
        content.addView(text("Advanced modules", 15, ink, true));
        content.addView(action("Code Editor Pro", () -> { if(workspaceUri==null)pickFolder();else showExplorer(); }));
        content.addView(action("Advanced Project Templates", () -> showAdvancedTemplates()));
        content.addView(action("Backup & Restore", () -> showBackupRestore()));
        content.addView(action("Plugin Manager", () -> showPluginManager()));
        content.addView(action("Security Center", () -> showSecurityCenter()));
        content.addView(action("Performance Center", () -> showPerformanceCenter()));
        content.addView(action("Integration Center", () -> showIntegrationCenter()));
        recordDiagnostic("Developer Studio opened");
    }

    private void indentSelection() {
        if(editor==null)return; Editable e=editor.getText(); int a=editor.getSelectionStart(),b=editor.getSelectionEnd();
        int start=e.toString().lastIndexOf("\n",Math.max(0,a-1))+1; int end=e.toString().indexOf("\n",Math.max(a,b));if(end<0)end=e.length();
        String block=e.subSequence(start,end).toString().replace("\n","\n    ");e.replace(start,end,"    "+block);
        editor.setSelection(Math.min(editor.length(),a+4),Math.min(editor.length(),b+4));
    }
    private void unindentSelection() {
        if(editor==null)return;Editable e=editor.getText();int a=editor.getSelectionStart(),b=editor.getSelectionEnd();
        int start=e.toString().lastIndexOf("\n",Math.max(0,a-1))+1;int end=e.toString().indexOf("\n",Math.max(a,b));if(end<0)end=e.length();
        String[] lines=e.subSequence(start,end).toString().split("\n",-1);StringBuilder out=new StringBuilder();
        for(int i=0;i<lines.length;i++){if(i>0)out.append("\n");String line=lines[i];out.append(line.startsWith("    ")?line.substring(4):line.startsWith("\t")?line.substring(1):line);}
        e.replace(start,end,out.toString());editor.setSelection(Math.max(0,a-4),Math.max(0,b-4));
    }
    private void duplicateCurrentLine() {
        if(editor==null)return;Editable e=editor.getText();int c=editor.getSelectionStart();int start=e.toString().lastIndexOf("\n",Math.max(0,c-1))+1;int end=e.toString().indexOf("\n",c);if(end<0)end=e.length();
        String line=e.subSequence(start,end).toString();e.insert(end,"\n"+line);editor.setSelection(Math.min(editor.length(),end+1+line.length()));
    }

    private void matchEditorBracket() {
        if (editor == null) return;
        int match = EditorTextPolicy.findMatchingBracket(editor.getText().toString(), editor.getSelectionStart());
        if (match < 0) { Toast.makeText(this, "No matching bracket found at the cursor", Toast.LENGTH_SHORT).show(); return; }
        editor.requestFocus();
        editor.setSelection(match, match + 1);
        Toast.makeText(this, "Matching bracket selected", Toast.LENGTH_SHORT).show();
    }

    private void toggleEditorComment() {
        if (editor == null) return;
        int start = editor.getSelectionStart(), end = editor.getSelectionEnd();
        String source = editor.getText().toString();
        String updated = EditorTextPolicy.toggleLineComment(source, start, end, "//");
        if (updated.equals(source)) return;
        editor.setText(updated);
        editor.setSelection(Math.min(start, editor.length()), Math.min(end, editor.length()));
    }

    private void trimEditorWhitespace() {
        if (editor == null) return;
        int start = editor.getSelectionStart(), end = editor.getSelectionEnd();
        String source = editor.getText().toString();
        String updated = EditorTextPolicy.trimTrailingWhitespace(source);
        if (updated.equals(source)) { Toast.makeText(this, "No trailing spaces found", Toast.LENGTH_SHORT).show(); return; }
        editor.setText(updated);
        editor.setSelection(Math.min(start, editor.length()), Math.min(end, editor.length()));
        Toast.makeText(this, "Trailing spaces removed", Toast.LENGTH_SHORT).show();
    }

    private void moveEditorLine(int direction) {
        if (editor == null) return;
        int caret = editor.getSelectionStart();
        String source = editor.getText().toString();
        int line = EditorTextPolicy.lineNumberAt(source, caret);
        String updated = EditorTextPolicy.moveLine(source, caret, direction);
        if (updated.equals(source)) { Toast.makeText(this, direction < 0 ? "Already on the first line" : "Already on the last line", Toast.LENGTH_SHORT).show(); return; }
        editor.setText(updated);
        int newStart = EditorTextPolicy.lineStartForNumber(updated, direction < 0 ? line - 1 : line + 1);
        int oldStart = EditorTextPolicy.lineStartForNumber(source, line);
        editor.setSelection(Math.min(newStart + Math.max(0, caret - oldStart), editor.length()));
    }

    private int terminalActiveTab=0;
    private void showLocalTerminal() {
        base("Local Terminal","Safe project console · command allowlist · no arbitrary shell execution.");
        android.content.SharedPreferences prefs=getSharedPreferences("droidforge_terminal",MODE_PRIVATE);
        LinearLayout tabs=row();
        final TextView output=text("",12,0xFFE7EDF7,false);
        output.setTypeface(Typeface.MONOSPACE);output.setTextIsSelectable(true);
        output.setPadding(dp(12),dp(12),dp(12),dp(12));output.setBackground(shape(0xFF172231,14,0));
        ScrollView scroll=new ScrollView(this);scroll.addView(output);
        final EditText input=new EditText(this);input.setSingleLine(true);input.setHint("help");
        Runnable load=()->{String saved=prefs.getString("session_"+terminalActiveTab,"");output.setText(saved.isEmpty()?"DroidForge Terminal · Session "+(terminalActiveTab+1)+"\nType help for commands.\n":saved);scroll.post(()->scroll.fullScroll(View.FOCUS_DOWN));};
        for(int i=0;i<3;i++){final int index=i;tabs.addView(action("Tab "+(i+1),()->{terminalActiveTab=index;load.run();}));}
        content.addView(tabs);content.addView(scroll,new LinearLayout.LayoutParams(-1,dp(300)));
        LinearLayout commandRow=row();commandRow.addView(input,new LinearLayout.LayoutParams(0,-2,1));
        commandRow.addView(action("Run",()->executeTerminalCommand(input,output,scroll,prefs)));
        content.addView(commandRow);
        LinearLayout tools=row();
        tools.addView(action("⌘ Commands",()->showTerminalCommandPalette(input)));
        tools.addView(action("History",()->showTerminalHistory(input,prefs)));
        tools.addView(action("Tasks",()->showTerminalTasks()));
        tools.addView(action("Search output",()->showTerminalOutputSearch(output)));
        tools.addView(action("Copy output",()->copyTerminalOutput(output)));
        content.addView(tools);
        LinearLayout tools2=row();
        tools2.addView(action("Build logs",()->openGitHubWeb("https://github.com/"+githubRepository+"/actions")));
        tools2.addView(action("Settings",()->showTerminalSettings()));
        tools2.addView(action("Run batch",()->showTerminalBatchDialog(input,output,scroll,prefs)));
        tools2.addView(action("Clear",()->{output.setText("");prefs.edit().putString("session_"+terminalActiveTab,"").apply();}));
        content.addView(tools2);
        load.run();
        content.addView(action("← Developer Studio",()->showDeveloperStudio()));
    }
    private void executeTerminalCommand(EditText input,TextView output,ScrollView scroll,android.content.SharedPreferences prefs){
        String cmd=input.getText().toString().trim();input.setText("");if(cmd.isEmpty())return;
        java.util.ArrayList<String> history=new java.util.ArrayList<>();
        try{org.json.JSONArray a=new org.json.JSONArray(prefs.getString("history","[]"));for(int i=0;i<a.length();i++)history.add(a.optString(i));}catch(Exception ignored){}
        history=new java.util.ArrayList<>(TerminalPolicy.appendHistory(history,cmd,60));
        org.json.JSONArray savedHistory=new org.json.JSONArray();for(String h:history)savedHistory.put(h);
        prefs.edit().putString("history",savedHistory.toString()).apply();
        String[] parts=cmd.split("\\s+",2);String op=parts[0].toLowerCase(java.util.Locale.ROOT),arg=parts.length>1?parts[1].trim():"";
        String result="";
        if(!TerminalPolicy.isSupported(cmd))result="Unsupported command. DroidForge does not execute arbitrary shell commands.";
        else if("help".equals(op))result="pwd · ls · find NAME · info · env · set KEY=VALUE · unset KEY · history · tasks · run TASK · doctor · clear";
        else if("pwd".equals(op))result=workspaceUri==null?"No project selected":queryDisplayName(workspaceUri);
        else if("ls".equals(op))result=listWorkspaceNames();
        else if("find".equals(op)){if(arg.isEmpty())result="Usage: find NAME";else{ArrayList<Uri> u=new ArrayList<>();ArrayList<String> n=new ArrayList<>();if(workspaceUri!=null)scanProject(workspaceUri,arg,u,n,0);result=n.isEmpty()?"No matches":android.text.TextUtils.join("\n",n);}}
        else if("info".equals(op))result="DroidForge "+appVersionName()+" · Android "+android.os.Build.VERSION.RELEASE+" · "+getPackageName();
        else if("clear".equals(op)){output.setText("");prefs.edit().putString("session_"+terminalActiveTab,"").apply();return;}
        else if("env".equals(op)){java.util.LinkedHashMap<String,String> vars=TerminalPolicy.parseVariables(prefs.getString("env",""));StringBuilder b=new StringBuilder("Session variables (local only):\n");for(java.util.Map.Entry<String,String> e:vars.entrySet())b.append(e.getKey()).append("=").append(e.getValue()).append("\n");result=vars.isEmpty()?"No variables set. Use set KEY=VALUE.":b.toString();}
        else if("set".equals(op)){int eq=arg.indexOf('=');if(eq<1)result="Usage: set KEY=VALUE";else{String key=arg.substring(0,eq).trim(),value=arg.substring(eq+1);if(!TerminalPolicy.isValidVariable(key))result="Invalid variable name.";else{java.util.LinkedHashMap<String,String> vars=TerminalPolicy.parseVariables(prefs.getString("env",""));vars.put(key,value);prefs.edit().putString("env",TerminalPolicy.serializeVariables(vars)).apply();result="Set "+key;}}}
        else if("unset".equals(op)){java.util.LinkedHashMap<String,String> vars=TerminalPolicy.parseVariables(prefs.getString("env",""));if(!TerminalPolicy.isValidVariable(arg))result="Usage: unset KEY";else{vars.remove(arg);prefs.edit().putString("env",TerminalPolicy.serializeVariables(vars)).apply();result="Removed "+arg;}}
        else if("history".equals(op)){result=history.isEmpty()?"No command history.":android.text.TextUtils.join("\n",history);}
        else if("tasks".equals(op))result="Cloud tasks: "+android.text.TextUtils.join(", ",TerminalPolicy.taskNames());
        else if("run".equals(op)){if(!TerminalPolicy.isTask(arg))result="Usage: run environment|android-build|unit-tests|android-lint|dependency-report|project-audit";else{result="Dispatching predefined cloud task: "+arg;appendTerminalOutput(output,cmd,result,prefs);confirmCloudTask(arg);return;}}
        else if("doctor".equals(op)){StringBuilder b=new StringBuilder();b.append("Project folder: ").append(workspaceUri==null?"not selected":"connected").append("\n");b.append("GitHub repository: ").append(githubRepository==null||githubRepository.trim().isEmpty()?"not configured":"configured").append("\n");b.append("GitHub credential: ").append(getSharedPreferences("github_secure",MODE_PRIVATE).contains("data")?"stored":"not stored").append("\n");b.append("Cloud runner: GitHub Actions (temporary)\n");result=b.toString();}
        appendTerminalOutput(output,cmd,result,prefs);
        scroll.post(()->scroll.fullScroll(View.FOCUS_DOWN));
    }
    private void appendTerminalOutput(TextView output,String cmd,String result,android.content.SharedPreferences prefs){
        String line="$ "+cmd+"\n"+result+"\n\n";output.append(line);
        String value=output.getText().toString();if(value.length()>24000)value=value.substring(value.length()-20000);
        prefs.edit().putString("session_"+terminalActiveTab,value).apply();recordDiagnostic("Console command: "+TerminalPolicy.commandName(cmd));
    }
    private void showTerminalOutputSearch(TextView output){
        EditText query=new EditText(this);query.setSingleLine(true);query.setHint("Find text in terminal output");LinearLayout panel=column();panel.addView(query);TextView matches=text("",12,ink,false);matches.setTextIsSelectable(true);panel.addView(matches);
        query.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int a){}public void onTextChanged(CharSequence s,int st,int before,int count){matches.setText(TerminalOutputPolicy.search(output.getText().toString(),s.toString(),80));}public void afterTextChanged(Editable e){}});
        new AlertDialog.Builder(this).setTitle("Search terminal output").setView(panel).setPositiveButton("Close",null).show();
    }
    private void copyTerminalOutput(TextView output){String value=output.getText().toString();if(value.isEmpty()){Toast.makeText(this,"No terminal output",Toast.LENGTH_SHORT).show();return;}android.content.ClipboardManager cb=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);cb.setPrimaryClip(android.content.ClipData.newPlainText("DroidForge terminal output",value));Toast.makeText(this,"Terminal output copied",Toast.LENGTH_SHORT).show();}
    private void showTerminalBatchDialog(EditText input,TextView output,ScrollView scroll,android.content.SharedPreferences prefs){
        EditText batch=new EditText(this);batch.setHint("help\\ninfo\\npwd");batch.setMinLines(4);batch.setGravity(Gravity.TOP|Gravity.START);
        new AlertDialog.Builder(this).setTitle("Safe command batch").setMessage("One allowlisted command per line. Maximum 20 commands; unsupported lines are skipped.").setView(batch).setNegativeButton("Cancel",null).setPositiveButton("Run",(d,w)->{String[] lines=batch.getText().toString().split("\\r?\\n");int ran=0,skipped=0;for(String raw:lines){String command=raw.trim();if(command.isEmpty())continue;if(ran+skipped>=20){skipped++;continue;}if(!TerminalPolicy.isSupported(command)){appendTerminalOutput(output,command,"Skipped: command is not allowlisted.",prefs);skipped++;continue;}input.setText(command);executeTerminalCommand(input,output,scroll,prefs);ran++;}Toast.makeText(this,"Batch finished · "+ran+" accepted · "+skipped+" skipped",Toast.LENGTH_LONG).show();}).show();
    }
    private void showTerminalCommandPalette(EditText input){
        String[] commands={"help","pwd","ls","find ","info","env","set KEY=VALUE","unset KEY","history","tasks","run android-build","doctor","clear"};
        new AlertDialog.Builder(this).setTitle("Command palette").setItems(commands,(d,w)->{input.setText(commands[w]);input.setSelection(input.length());}).setNegativeButton("Close",null).show();
    }
    private void showTerminalHistory(EditText input,android.content.SharedPreferences prefs){
        java.util.ArrayList<String> items=new java.util.ArrayList<>();try{org.json.JSONArray a=new org.json.JSONArray(prefs.getString("history","[]"));for(int i=a.length()-1;i>=0;i--)items.add(a.optString(i));}catch(Exception ignored){}
        if(items.isEmpty()){new AlertDialog.Builder(this).setTitle("Command history").setMessage("No commands yet.").setPositiveButton("OK",null).show();return;}
        new AlertDialog.Builder(this).setTitle("Command history").setItems(items.toArray(new String[0]),(d,w)->{input.setText(items.get(w));input.setSelection(input.length());}).setNegativeButton("Close",null).show();
    }
    private void showTerminalTasks(){
        String[] labels={"Inspect Ubuntu environment","Build Android debug APK","Run unit tests","Run Android lint","Dependency report","Project audit"};
        String[] tasks=TerminalPolicy.taskNames();
        new AlertDialog.Builder(this).setTitle("Predefined cloud tasks").setItems(labels,(d,w)->confirmCloudTask(tasks[w])).setNegativeButton("Close",null).show();
    }
    private void showTerminalSettings(){
        android.content.SharedPreferences p=getSharedPreferences("droidforge_terminal",MODE_PRIVATE);
        new AlertDialog.Builder(this).setTitle("Terminal settings").setMessage("Command history is limited to 60 entries. Each of three session tabs stores up to 20,000 characters. Environment variables are local app preferences and are not injected into cloud runners.").setPositiveButton("Clear history",(d,w)->p.edit().remove("history").apply()).setNegativeButton("Close",null).show();
    }

    private String listWorkspaceNames() {
        if(workspaceUri==null)return "Choose a project folder first.";Cursor c=null;StringBuilder b=new StringBuilder();
        try{String id=DocumentsContract.getTreeDocumentId(workspaceUri);Uri children=DocumentsContract.buildChildDocumentsUriUsingTree(workspaceUri,id);
            c=getContentResolver().query(children,new String[]{DocumentsContract.Document.COLUMN_DISPLAY_NAME,DocumentsContract.Document.COLUMN_MIME_TYPE},null,null,null);
            if(c!=null)while(c.moveToNext())b.append(DocumentsContract.Document.MIME_TYPE_DIR.equals(c.getString(1))?"[DIR] ":"      ").append(c.getString(0)).append("\n");
        }catch(Exception e){return e.getMessage();}finally{if(c!=null)c.close();}return b.length()==0?"(empty)":b.toString();
    }

    private void showBuildSystem() {
        content.addView(action("Analyze pasted build output",()->showBuildOutputAnalyzer()));
        content.addView(action("Inspect project build configuration",()->showBuildConfiguration()));
        base("Build System","Predefined Gradle tasks on a temporary GitHub Actions runner.");
        content.addView(text("Choose a task for the connected repository. Build logs and artifacts are available in Actions.",13,muted,false));
        content.addView(action("▶ Assemble Android debug APK",()->confirmCloudTask("android-build")));
        content.addView(action("✓ Unit tests",()->confirmCloudTask("unit-tests")));
        content.addView(action("⌕ Android lint",()->confirmCloudTask("android-lint")));
        content.addView(action("▤ Dependency report",()->confirmCloudTask("dependency-report")));
        content.addView(action("◈ Project audit",()->confirmCloudTask("project-audit")));
        content.addView(action("View workflow history ↗",()->openGitHubWeb("https://github.com/"+githubRepository+"/actions")));
        content.addView(action("← Developer Studio",()->showDeveloperStudio()));
    }

    private void showBuildOutputAnalyzer(){EditText logs=new EditText(this);logs.setHint("Paste Gradle / javac output here");logs.setMinLines(7);logs.setGravity(Gravity.TOP|Gravity.START);logs.setTypeface(Typeface.MONOSPACE);TextView result=text("Paste build output and choose Analyze.",12,ink,false);result.setTextIsSelectable(true);LinearLayout panel=column();panel.addView(logs);panel.addView(result);new AlertDialog.Builder(this).setTitle("Build output analyzer").setView(panel).setNegativeButton("Close",null).setPositiveButton("Analyze",(d,w)->result.setText(BuildErrorPolicy.summarize(logs.getText().toString(),100))).show();}

    private void showDiagnostics() {
        base("Debugging & Diagnostics","DroidForge application events.");
        content.addView(text("Android restricts access to other apps' private logs. This screen reads only DroidForge's own saved diagnostic events.",12,muted,false));
        File file=new File(getFilesDir(),"droidforge-diagnostics.log");StringBuilder b=new StringBuilder();
        try{if(file.exists()){BufferedReader r=new BufferedReader(new InputStreamReader(new FileInputStream(file),"UTF-8"));String line;while((line=r.readLine())!=null)b.append(line).append("\n");r.close();}}catch(Exception e){b.append(e.getMessage());}
        if(b.length()==0)b.append("No events recorded yet.");
        TextView log=text(b.toString(),11,0xFFE7EDF7,false);log.setTypeface(Typeface.MONOSPACE);log.setTextIsSelectable(true);log.setPadding(dp(12),dp(12),dp(12),dp(12));log.setBackground(shape(0xFF172231,14,0));card(log);
        content.addView(action("Refresh",()->showDiagnostics()));
        content.addView(action("Clear log",()->{try{new FileOutputStream(file,false).close();}catch(Exception ignored){}recordDiagnostic("Log cleared");showDiagnostics();}));
        content.addView(action("← Developer Studio",()->showDeveloperStudio()));
    }

    private void showBuildAutomation() {
        base("Build Automation","Save and rerun a predefined cloud build profile.");
        String[] tasks={"android-build","unit-tests","android-lint","dependency-report","project-audit","environment"};
        String[] labels={"Android debug APK","Unit tests","Android lint","Dependency report","Project audit","Ubuntu environment"};
        android.content.SharedPreferences prefs=getSharedPreferences("build_profiles",MODE_PRIVATE);int old=prefs.getInt("selected",0);
        Spinner spinner=new Spinner(this);spinner.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,labels));spinner.setSelection(Math.min(old,tasks.length-1));card(spinner);
        content.addView(action("Save profile",()->{prefs.edit().putInt("selected",spinner.getSelectedItemPosition()).apply();Toast.makeText(this,"Profile saved",Toast.LENGTH_SHORT).show();}));
        content.addView(action("▶ Run saved profile",()->{int i=prefs.getInt("selected",0);confirmCloudTask(tasks[Math.max(0,Math.min(i,tasks.length-1))]);}));
        content.addView(action("← Developer Studio",()->showDeveloperStudio()));
    }

    private void showProjectTemplates() {
        base("Dev Environment Templates","Create a starter source file in your project root.");
        if(workspaceUri==null){content.addView(action("Choose project folder",()->pickFolder()));return;}
        String[] labels={"Java console","Python","Node.js","Android Gradle"};
        String[] names={"Main.java","main.py","index.js","build.gradle"};
        String[] bodies={
            "public class Main {\\n    public static void main(String[] args) {\\n        System.out.println(\"Hello, DroidForge!\");\\n    }\\n}\\n",
            "def main():\\n    print(\"Hello, DroidForge!\")\\n\\nif __name__ == \"__main__\":\\n    main()\\n",
            "console.log(\"Hello, DroidForge!\");\\n",
            "plugins { id 'com.android.application' }\\n\\nandroid { namespace 'example.app'; compileSdk 34 }\\n"
        };
        for(int i=0;i<labels.length;i++){final int n=i;content.addView(action("＋ "+labels[i],()->createTemplateFile(names[n],bodies[n])));}
        content.addView(text("These are starter files, not complete SDK installations or configured build environments.",12,muted,false));
        content.addView(action("← Developer Studio",()->showDeveloperStudio()));
    }
    private void createTemplateFile(String name,String body) {
        try{Uri uri=DocumentsContract.createDocument(getContentResolver(),workspaceUri,mimeForName(name),name);if(uri==null)throw new IOException("Could not create file");
            OutputStream out=getContentResolver().openOutputStream(uri,"w");if(out==null)throw new IOException("Cannot write file");out.write(body.getBytes("UTF-8"));out.close();Toast.makeText(this,name+" created",Toast.LENGTH_SHORT).show();openFile(uri,name);
        }catch(Exception e){new AlertDialog.Builder(this).setTitle("Template failed").setMessage(e.getMessage()).setPositiveButton("OK",null).show();}
    }

    private void showCodingAssistant() {
        base("Coding Assistant", "Offline source helper · no cloud upload.");
        LinearLayout notice=column();
        notice.addView(text("LOCAL ASSISTANT",11,0xFF245FC8,true));
        notice.addView(text("This build uses deterministic source checks and context summaries. It is not a generative AI chat and does not run the selected GGUF model.",12,muted,false));
        card(notice);
        EditText question=new EditText(this);
        question.setHint("Try: explain, TODO, FIXME, summarize");
        question.setMinLines(2); question.setPadding(dp(12),dp(10),dp(12),dp(10));
        question.setBackground(shape(Color.WHITE,12,line)); content.addView(question);
        TextView answer=text("Open a source file, then choose an analysis request.",12,ink,false);
        answer.setTextIsSelectable(true); answer.setPadding(dp(13),dp(13),dp(13),dp(13));
        answer.setBackground(shape(0xFFF0F4FA,14,0)); LinearLayout.LayoutParams ap=new LinearLayout.LayoutParams(-1,-2);ap.topMargin=dp(9);content.addView(answer,ap);
        content.addView(action("Analyze active editor",()->{
            String q=question.getText().toString().toLowerCase(java.util.Locale.ROOT);
            String source=editor==null?"":editor.getText().toString();
            if(source.isEmpty()&&activeDocument>=0&&activeDocument<openDocuments.size())source=openDocuments.get(activeDocument).text;
            String result;
            if(source.isEmpty()) result="No active editor context. Open a source file first.";
            else if(q.contains("explain")||q.contains("jelaskan")||q.contains("summarize")||q.contains("ringkas"))
                result="FILE: "+currentName+"\nLINES: "+source.split("\n",-1).length+"\nCHARACTERS: "+source.length()+"\n\n"+(source.length()>2400?source.substring(0,2400)+"…":source);
            else if(q.contains("todo")||q.contains("fixme")||q.contains("bug")||q.contains("problem"))
                result=SourceHealthPolicy.analyze(source);
            else result="Active file: "+currentName+"\nLines: "+source.split("\n",-1).length+" · Characters: "+source.length()+"\n\nTry 'explain', 'summarize', 'TODO' or 'FIXME'.";
            answer.setText(result); recordDiagnostic("Offline assistant analyzed editor context");
        }));
        content.addView(action("Run source health checks",()->showDebugCenter()));
        content.addView(action("Open Model Library",()->showModelLibrary()));
        content.addView(text("GGUF import currently stores a file reference only. Runtime integration is a separate future milestone.",10,muted,false));
        content.addView(action("← Developer Studio",()->showDeveloperStudio()));
    }

    // DroidForge 3.0 · batches 21–30
    private void showTestingCenter() {
        base("Testing & Quality", "Run repeatable checks on GitHub Actions.");
        LinearLayout intro=column();
        intro.addView(text("CLOUD TEST RUNS",11,0xFF245FC8,true));
        intro.addView(text("Choose a check below. GitHub Actions runs it on a temporary Linux runner; results remain available in the Actions run and uploaded artifacts.",12,muted,false));
        card(intro);
        String[][] checks={
            {"Unit tests","unit-tests","Run the project's unit test suite."},
            {"Android debug build","android-build","Compile and package the debug APK."},
            {"Android lint","android-lint","Run Android static analysis."},
            {"Dependency report","dependency-report","Inspect resolved Gradle dependencies."},
            {"Project audit","project-audit","Run the repository's configured project checks."}
        };
        for(String[] check:checks){
            LinearLayout item=column();
            item.addView(text(check[0],14,ink,true));
            item.addView(text(check[2],11,muted,false));
            String task=check[1];
            item.addView(action("Run "+check[0]+"  →",()->confirmCloudTask(task)));
            card(item);
        }
        content.addView(action("View recent Actions runs",()->{githubSection="Actions";showGitHub();}));
        content.addView(action("Open Cloud Workspace",()->showCloudWorkspace()));
        content.addView(action("Open Debug Center",()->showDebugCenter()));
    }

    private void showDebugCenter() {
        base("Debug Center", "Local source checks and DroidForge diagnostic events.");
        content.addView(text("Select an open source file to run quick static checks. These checks are advisory and are not a substitute for compiling or running tests.",12,muted,false));
        String source=editor==null?"":editor.getText().toString();
        if(source.isEmpty()&&activeDocument>=0&&activeDocument<openDocuments.size())source=openDocuments.get(activeDocument).text;
        final String snapshot=source;
        TextView report=text(snapshot.isEmpty()?"No active editor file. Open a file to inspect it.":SourceHealthPolicy.analyze(snapshot),12,ink,false);
        report.setTextIsSelectable(true); report.setPadding(dp(13),dp(13),dp(13),dp(13));
        report.setBackground(shape(Color.WHITE,14,line)); card(report);
        content.addView(action("Refresh source checks",()->showDebugCenter()));
        content.addView(action("Open project explorer",()->showExplorer()));
        content.addView(action("Open workspace dashboard",()->showWorkspaceCenter()));
        content.addView(action("Open app diagnostic log",()->showDiagnostics()));
        content.addView(action("Inspect build configuration",()->showBuildConfiguration()));
        content.addView(action("Git staging & diff",()->showGitStaging()));
        content.addView(action("Run unit tests on Actions",()->confirmCloudTask("unit-tests")));
        content.addView(action("← Developer Studio",()->showDeveloperStudio()));
    }

    private void showWorkspaceCenter() {
        base("Workspace Center", "One place to continue your development work.");
        String repo=githubRepository==null?"Not configured":githubRepository;
        String[] status={
            "Local project folder  ·  "+(workspaceUri==null?"Not selected":"Connected"),
            "Open editor documents  ·  "+openDocuments.size(),
            "GitHub repository  ·  "+repo,
            "GitHub credentials  ·  "+(getGitHubToken()==null?"Not connected":"Stored securely"),
            "Local model reference  ·  "+(selectedModelUri==null?"Not selected":"Imported (reference only)")
        };
        LinearLayout overview=column();
        for(String line:status){TextView t=text("• "+line,12,ink,false);t.setPadding(0,dp(5),0,dp(5));overview.addView(t);}
        card(overview);
        content.addView(action("Open project files",()->{if(workspaceUri==null)pickFolder();else showExplorer();}));
        content.addView(action("Continue editing",()->{if(workspaceUri==null)pickFolder();else showExplorer();}));
        content.addView(action("Open GitHub repository",()->showGitHub()));
        content.addView(action("Run Android build",()->confirmCloudTask("android-build")));
        content.addView(action("Open Testing & Quality",()->showTestingCenter()));
        content.addView(action("Open Debug Center",()->showDebugCenter()));
        content.addView(action("Run unit tests",()->confirmCloudTask("unit-tests")));
        content.addView(action("Open Testing & Quality",()->showTestingCenter()));
        content.addView(action("Open Developer Studio",()->showDeveloperStudio()));
    }

    private void showProjectAgent() {
        base("AI Project Agent","Local project inventory and static source analysis; no remote upload.");
        if(workspaceUri==null){content.addView(text("Choose a project folder to begin analysis.",13,muted,false));content.addView(action("Choose project folder",()->pickFolder()));return;}
        content.addView(text("The agent scans filenames and readable source text on this device. It does not modify files or claim compiler-level understanding.",12,muted,false));
        content.addView(action("Run project analysis",()->{
            ArrayList<Uri> files=new ArrayList<>();ArrayList<String> labels=new ArrayList<>();
            scanProject(workspaceUri,"",files,labels,0);
            java.util.HashMap<String,Integer> types=new java.util.HashMap<>();
            int todo=0,fixme=0,read=0,bytes=0;StringBuilder examples=new StringBuilder();
            for(int i=0;i<files.size();i++){
                String name=labels.get(i);int dot=name.lastIndexOf('.');String ext=dot>=0?name.substring(dot+1).toLowerCase(java.util.Locale.ROOT):"(no extension)";
                types.put(ext,types.containsKey(ext)?types.get(ext)+1:1);
                try(InputStream in=getContentResolver().openInputStream(files.get(i))){
                    if(in==null)continue;ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buf=new byte[4096];int n;
                    while((n=in.read(buf))>0 && bytes<2*1024*1024){out.write(buf,0,n);bytes+=n;}
                    String body=new String(out.toByteArray(),"UTF-8");read++;
                    for(String line:body.split("\\n")){if(line.contains("TODO"))todo++;if(line.contains("FIXME"))fixme++;}
                    if(examples.length()<1200 && (name.endsWith(".java")||name.endsWith(".py")||name.endsWith(".js"))){examples.append(name).append(" · ").append(body.split("\\n",-1).length).append(" lines\n");}
                }catch(Exception ignored){}
            }
            java.util.ArrayList<String> sorted=new java.util.ArrayList<>(types.keySet());java.util.Collections.sort(sorted);
            StringBuilder report=new StringBuilder("PROJECT ANALYSIS\nFiles indexed: ").append(files.size()).append("\nReadable source files: ").append(read).append("\nSource bytes inspected: ").append(bytes).append("\nTODO markers: ").append(todo).append("\nFIXME markers: ").append(fixme).append("\n\nLANGUAGES / TYPES\n");
            for(String ext:sorted)report.append(ext).append(": ").append(types.get(ext)).append("\n");
            report.append("\nSAMPLE FILES\n").append(examples.length()==0?"No source sample found.":examples);
            report.append("\n\nScope: filename and text heuristics only; no AST, compiler or generative reasoning.");
            TextView result=text(report.toString(),12,ink,false);result.setTextIsSelectable(true);card(result);recordDiagnostic("Project Agent scan completed: "+files.size()+" files");
        }));
        content.addView(action("Build project symbol index",()->showProjectSymbolIndex()));
        content.addView(action("Open project explorer",()->showExplorer()));
        content.addView(action("← Developer Studio",()->showDeveloperStudio()));
    }

    private void showProjectSymbolIndex(){
        base("Project Symbol Index","Search common declarations across readable project source files.");EditText query=new EditText(this);query.setSingleLine(true);query.setHint("Search symbol name");content.addView(query);TextView results=text("Choose Build / refresh index to scan the selected workspace.",12,ink,false);results.setTextIsSelectable(true);card(results);
        content.addView(action("Build / refresh index",()->{if(workspaceUri==null){results.setText("Select a project folder first.");return;}ArrayList<String> entries=new ArrayList<>();scanProjectSymbols(workspaceUri,"",entries,0);org.json.JSONArray arr=new org.json.JSONArray();for(String e:entries)arr.put(e);getSharedPreferences("droidforge_symbol_index",MODE_PRIVATE).edit().putString("items",arr.toString()).apply();results.setText(ProjectSymbolIndexPolicy.search(entries,query.getText().toString(),200)+"\n\nIndexed entries: "+entries.size());}));
        query.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int a){}public void onTextChanged(CharSequence s,int st,int before,int count){ArrayList<String> entries=new ArrayList<>();try{org.json.JSONArray arr=new org.json.JSONArray(getSharedPreferences("droidforge_symbol_index",MODE_PRIVATE).getString("items","[]"));for(int i=0;i<arr.length();i++)entries.add(arr.optString(i));}catch(Exception ignored){}results.setText(ProjectSymbolIndexPolicy.search(entries,s.toString(),200));}public void afterTextChanged(Editable e){}});content.addView(action("← Project Agent",()->showProjectAgent()));
    }
    private void scanProjectSymbols(Uri folder,String prefix,ArrayList<String> out,int depth){
        if(depth>8||out.size()>2000)return;Cursor c=null;try{String id=folder.equals(workspaceUri)?DocumentsContract.getTreeDocumentId(workspaceUri):DocumentsContract.getDocumentId(folder);Uri children=DocumentsContract.buildChildDocumentsUriUsingTree(workspaceUri,id);c=getContentResolver().query(children,new String[]{DocumentsContract.Document.COLUMN_DOCUMENT_ID,DocumentsContract.Document.COLUMN_DISPLAY_NAME,DocumentsContract.Document.COLUMN_MIME_TYPE},null,null,null);if(c==null)return;while(c.moveToNext()&&out.size()<2000){String childId=c.getString(0),name=c.getString(1),mime=c.getString(2);Uri child=DocumentsContract.buildDocumentUriUsingTree(workspaceUri,childId);if(DocumentsContract.Document.MIME_TYPE_DIR.equals(mime))scanProjectSymbols(child,prefix+name+"/",out,depth+1);else if(name.matches("(?i).+\\.(java|kt|py|js|ts|md)$")){try(InputStream in=getContentResolver().openInputStream(child)){if(in==null)continue;ByteArrayOutputStream bytes=new ByteArrayOutputStream();byte[] buffer=new byte[4096];int n,total=0;while((n=in.read(buffer))>0&&total<512*1024){bytes.write(buffer,0,n);total+=n;}for(String symbol:ProjectSymbolIndexPolicy.extract(bytes.toString("UTF-8")))out.add(prefix+name+": "+symbol);}}}}catch(Exception ignored){}finally{if(c!=null)c.close();}
    }

    private void showProjectSearchReplace(){
        if(workspaceUri==null){pickFolder();return;}LinearLayout panel=column();EditText find=new EditText(this);find.setSingleLine(true);find.setHint("Text to find");EditText replacement=new EditText(this);replacement.setSingleLine(true);replacement.setHint("Replace with");Switch matchCase=new Switch(this);matchCase.setText("Match case");panel.addView(find);panel.addView(replacement);panel.addView(matchCase);
        new AlertDialog.Builder(this).setTitle("Project-wide search & replace").setMessage("Supported text files only. Maximum 120 files, 256 KiB each. Preview before applying. Make a backup first.").setView(panel).setNegativeButton("Cancel",null).setNeutralButton("Preview",(d,w)->{String needle=find.getText().toString();if(needle.isEmpty()){find.setError("Enter text to find");return;}ArrayList<ProjectSearchPolicy.Match> matches=new ArrayList<>();scanProjectMatches(workspaceUri,"",needle,matchCase.isChecked(),matches,0);new AlertDialog.Builder(this).setTitle(matches.size()+" matching files").setMessage(ProjectSearchPolicy.preview(matches,120)).setNegativeButton("Close",null).setPositiveButton("Replace all",(dd,ww)->new AlertDialog.Builder(this).setTitle("Confirm replacement").setMessage("Write changes to "+matches.size()+" files?").setNegativeButton("Cancel",null).setPositiveButton("Replace",(ddd,www)->applyProjectMatches(matches,needle,replacement.getText().toString(),matchCase.isChecked())).show()).show();}).show();
    }
    private void scanProjectMatches(Uri folder,String prefix,String needle,boolean matchCase,ArrayList<ProjectSearchPolicy.Match> matches,int depth){if(depth>7||matches.size()>=120)return;Cursor c=null;try{String id=folder.equals(workspaceUri)?DocumentsContract.getTreeDocumentId(workspaceUri):DocumentsContract.getDocumentId(folder);Uri children=DocumentsContract.buildChildDocumentsUriUsingTree(workspaceUri,id);c=getContentResolver().query(children,new String[]{DocumentsContract.Document.COLUMN_DOCUMENT_ID,DocumentsContract.Document.COLUMN_DISPLAY_NAME,DocumentsContract.Document.COLUMN_MIME_TYPE},null,null,null);if(c==null)return;while(c.moveToNext()&&matches.size()<120){String childId=c.getString(0),name=c.getString(1),mime=c.getString(2);Uri child=DocumentsContract.buildDocumentUriUsingTree(workspaceUri,childId);if(DocumentsContract.Document.MIME_TYPE_DIR.equals(mime)){if(!ProjectSearchPolicy.isExcludedDirectory(name))scanProjectMatches(child,prefix+name+"/",needle,matchCase,matches,depth+1);}else if(ProjectSearchPolicy.isSupportedTextFile(name)){try(InputStream in=getContentResolver().openInputStream(child)){if(in==null)continue;ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buf=new byte[4096];int n,total=0;while((n=in.read(buf))>0&&total<262144){out.write(buf,0,n);total+=n;}if(total>=262144)continue;String value=out.toString("UTF-8");int count=ProjectSearchPolicy.count(value,needle,matchCase);if(count>0)matches.add(new ProjectSearchPolicy.Match(child,prefix+name,value,count));}}}}catch(Exception ignored){}finally{if(c!=null)c.close();}}
    private void applyProjectMatches(ArrayList<ProjectSearchPolicy.Match> matches,String needle,String replacement,boolean matchCase){int changed=0,failed=0;for(ProjectSearchPolicy.Match match:matches){try{String next=ProjectSearchPolicy.replace(match.content,needle,replacement,matchCase);OutputStream out=getContentResolver().openOutputStream(match.uri,"wt");if(out==null)throw new IOException("Cannot write");out.write(next.getBytes("UTF-8"));out.flush();out.close();changed++;}catch(Exception e){failed++;}}new AlertDialog.Builder(this).setTitle("Replacement finished").setMessage("Updated files: "+changed+"\nFailed: "+failed).setPositiveButton("OK",null).show();}


    private void stageCurrentDocument(){
        if(editor==null||activeDocument<0||activeDocument>=openDocuments.size()){Toast.makeText(this,"Open a document first",Toast.LENGTH_SHORT).show();return;}
        EditorDocument doc=openDocuments.get(activeDocument);
        EditText path=new EditText(this);path.setSingleLine(true);path.setText(doc.name);path.setHint("Repository-relative path");
        EditText message=new EditText(this);message.setSingleLine(true);message.setText("Update "+doc.name);
        LinearLayout panel=column();panel.addView(text("Repository path",12,muted,true));panel.addView(path);panel.addView(text("Commit message",12,muted,true));panel.addView(message);
        new AlertDialog.Builder(this).setTitle("Stage current file").setView(panel).setNegativeButton("Cancel",null).setPositiveButton("Stage",(d,w)->{
            String p=path.getText().toString().trim(),m=message.getText().toString().trim();
            if(p.isEmpty()||p.startsWith("/")||p.contains("..")||m.isEmpty()){path.setError("Use a safe relative path and commit message");return;}
            stagedGitFiles.put(p,editor.getText().toString());stagedGitMessages.put(p,m);
            recordDiagnostic("Staged repository file: "+p);Toast.makeText(this,"Staged "+p,Toast.LENGTH_SHORT).show();showGitStaging();
        }).show();
    }
    private void showGitStaging(){
        base("Git Staging & Diff","Review staged editor snapshots before sending them to GitHub.");
        if(stagedGitFiles.isEmpty())content.addView(text("No staged files. Open a document and use Stage in the editor toolbar.",13,muted,false));
        for(String path:new ArrayList<>(stagedGitFiles.keySet())){
            LinearLayout item=column();item.addView(text(path,14,ink,true));item.addView(text(stagedGitMessages.get(path),11,muted,false));
            item.addView(action("View staged content",()->{TextView view=text(stagedGitFiles.get(path),11,0xFFE7EDF7,false);view.setTypeface(Typeface.MONOSPACE);view.setTextIsSelectable(true);view.setPadding(dp(12),dp(12),dp(12),dp(12));view.setBackgroundColor(0xFF172231);new AlertDialog.Builder(this).setTitle("Staged · "+path).setView(view).setPositiveButton("Close",null).show();}));
            item.addView(action("Remove from staging",()->{stagedGitFiles.remove(path);stagedGitMessages.remove(path);showGitStaging();}));card(item);
        }
        content.addView(text("Commit target: main. Each staged file is uploaded as its own GitHub Contents API commit. This is not a local .git index.",11,muted,false));
        content.addView(action("Commit all staged files",()->{
            if(stagedGitFiles.isEmpty())return;if(getGitHubToken()==null){connectGitHubToken();return;}
            new AlertDialog.Builder(this).setTitle("Commit "+stagedGitFiles.size()+" file(s)?").setMessage("Each file creates a separate commit on main in "+githubRepository+".")
            .setNegativeButton("Cancel",null).setPositiveButton("Commit",(d,w)->{for(String path:new ArrayList<>(stagedGitFiles.keySet())){String payload=path+"\\n"+stagedGitMessages.get(path)+"\\n"+stagedGitFiles.get(path);new GitHubWriteTask("FILE","https://api.github.com/repos/"+githubRepository+"/contents/"+encodeGitHubPath(path),payload,"Staged file: "+path).execute();}}).show();
        }));
        content.addView(action("Clear staging queue",()->{stagedGitFiles.clear();stagedGitMessages.clear();showGitStaging();}));
        content.addView(action("← GitHub",()->showGitHub()));
    }
    private String readWorkspaceRootFile(String wanted){
        if(workspaceUri==null)return null;Cursor c=null;
        try{String id=DocumentsContract.getTreeDocumentId(workspaceUri);Uri children=DocumentsContract.buildChildDocumentsUriUsingTree(workspaceUri,id);
            c=getContentResolver().query(children,new String[]{DocumentsContract.Document.COLUMN_DOCUMENT_ID,DocumentsContract.Document.COLUMN_DISPLAY_NAME,DocumentsContract.Document.COLUMN_MIME_TYPE},null,null,null);
            if(c!=null)while(c.moveToNext())if(wanted.equals(c.getString(1))&&!DocumentsContract.Document.MIME_TYPE_DIR.equals(c.getString(2))){
                Uri u=DocumentsContract.buildDocumentUriUsingTree(workspaceUri,c.getString(0));
                try(InputStream in=getContentResolver().openInputStream(u)){if(in==null)return null;ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[4096];int n,total=0;while((n=in.read(b))!=-1&&total<262144){out.write(b,0,n);total+=n;}return out.toString("UTF-8");}
            }
        }catch(Exception ignored){}finally{if(c!=null)c.close();}return null;
    }
    private void showBuildConfiguration(){
        base("Build Configuration","Read-only overview of common Android / Gradle project settings.");
        if(workspaceUri==null){content.addView(text("Select a project folder to inspect its build files.",13,muted,false));content.addView(action("Choose project folder",()->pickFolder()));return;}
        String gradle=readWorkspaceRootFile("build.gradle");if(gradle==null)gradle=readWorkspaceRootFile("build.gradle.kts");
        String settings=readWorkspaceRootFile("settings.gradle");if(settings==null)settings=readWorkspaceRootFile("settings.gradle.kts");
        String props=readWorkspaceRootFile("gradle.properties");String wrapper=readWorkspaceRootFile("gradle-wrapper.properties");
        TextView overview=text(BuildConfigPolicy.summarize(gradle,settings,props,wrapper,null),12,ink,false);overview.setTextIsSelectable(true);card(overview);
        content.addView(text("Reads root files only. App-module Gradle configuration may differ.",11,muted,false));
        content.addView(action("Open project explorer",()->showExplorer()));content.addView(action("Run dependency report",()->confirmCloudTask("dependency-report")));
        content.addView(action("← Build System",()->showBuildSystem()));
    }

    private void showModelLibrary() {
        base("Local AI Model Library","Manage a local GGUF file reference.");
        android.content.SharedPreferences prefs=getSharedPreferences("droidforge_suite",MODE_PRIVATE);
        String name=prefs.getString("model_name","No model selected");
        content.addView(text("Selected model: "+name,15,ink,true));
        content.addView(text(selectedModelUri==null?"No model URI stored.":"Model URI is stored through Android's document picker permission.",12,muted,false));
        content.addView(action("＋ Import GGUF model",()->{
            Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("*/*");i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);startActivityForResult(i,PICK_MODEL);
        }));
        if(selectedModelUri!=null)content.addView(action("Check selected model file",()->{
            try(InputStream in=getContentResolver().openInputStream(selectedModelUri)){
                if(in==null)throw new IOException("Cannot open model URI");
                String n=prefs.getString("model_name","model file");long size=-1;Cursor c=getContentResolver().query(selectedModelUri,null,null,null,null);
                if(c!=null){try{if(c.moveToFirst()){int col=c.getColumnIndex(android.provider.OpenableColumns.SIZE);if(col>=0&&!c.isNull(col))size=c.getLong(col);}}finally{c.close();}}
                new AlertDialog.Builder(this).setTitle("Model reference").setMessage(n+"\nSize: "+(size>=0?readableSize(size):"unknown")+"\n\nThe file can be opened, but DroidForge does not yet include a GGUF inference runtime.").setPositiveButton("OK",null).show();
            }catch(Exception e){new AlertDialog.Builder(this).setTitle("Model check failed").setMessage(e.getMessage()).setPositiveButton("OK",null).show();}
        }));
        content.addView(text("Important: this is model import and permission management only. No model is loaded into RAM and no AI inference is performed in this build.",12,0xFF9A5B12,false));
        content.addView(action("Clear selected model",()->{selectedModelUri=null;prefs.edit().remove("model_uri").remove("model_name").apply();showModelLibrary();}));
        content.addView(action("← Developer Studio",()->showDeveloperStudio()));
    }

    private void showSettingsCenter() {
        base("Settings Center","Preferences are stored locally on this device.");
        android.content.SharedPreferences prefs=getSharedPreferences("droidforge_suite",MODE_PRIVATE);
        content.addView(text("Editor font size",14,ink,true));
        SeekBar font=new SeekBar(this);font.setMax(12);font.setProgress(Math.max(0,Math.min(12,editorFontSize-10)));content.addView(font);
        TextView fontValue=text(editorFontSize+" sp",12,muted,false);content.addView(fontValue);
        font.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int v,boolean u){fontValue.setText((v+10)+" sp");}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}});
        Switch wrap=new Switch(this);wrap.setText("Word wrap");wrap.setChecked(wordWrap);content.addView(wrap);
        EditText repo=new EditText(this);repo.setSingleLine(true);repo.setHint("Default GitHub repository (owner/name)");repo.setText(prefs.getString("default_repo","Dnyw/DroidForge"));content.addView(repo);
        content.addView(action("Save settings",()->{
            editorFontSize=font.getProgress()+10;wordWrap=wrap.isChecked();String r=repo.getText().toString().trim();
            android.content.SharedPreferences.Editor e=prefs.edit().putInt("editor_font_size",editorFontSize).putBoolean("word_wrap",wordWrap);
            if(r.matches("[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+")){e.putString("default_repo",r);githubRepository=r;}
            e.apply();Toast.makeText(this,"Settings saved",Toast.LENGTH_SHORT).show();recordDiagnostic("Settings updated");
        }));
        content.addView(text("Preferences apply to new editor sessions. Repository changes are accepted only in owner/name format.",12,muted,false));
        content.addView(action("Open editor preferences", () -> showEditorPreferences()));
        content.addView(action("← Developer Studio",()->showDeveloperStudio()));
    }

    private void showEditorPreferences() {
        base("Editor Preferences", "Tune the editor for your device.");
        android.content.SharedPreferences prefs=getSharedPreferences("droidforge_suite",MODE_PRIVATE);
        Switch wrap=new Switch(this);wrap.setText("Word wrap");wrap.setChecked(prefs.getBoolean("word_wrap",wordWrap));content.addView(wrap);
        Switch outline=new Switch(this);outline.setText("Show outline by default");outline.setChecked(prefs.getBoolean("editor_outline_default",false));content.addView(outline);
        EditText font=new EditText(this);font.setSingleLine(true);font.setInputType(InputType.TYPE_CLASS_NUMBER);font.setHint("Font size (10–22 sp)");font.setText(String.valueOf(prefs.getInt("editor_font_size",editorFontSize)));content.addView(font);
        content.addView(action("Save editor preferences",()->{
            int size;try{size=Integer.parseInt(font.getText().toString().trim());}catch(Exception e){font.setError("Enter 10–22");return;}
            if(size<10||size>22){font.setError("Enter 10–22");return;}
            wordWrap=wrap.isChecked();editorFontSize=size;
            prefs.edit().putBoolean("word_wrap",wordWrap).putBoolean("editor_outline_default",outline.isChecked()).putInt("editor_font_size",size).apply();
            Toast.makeText(this,"Editor preferences saved",Toast.LENGTH_SHORT).show();
        }));
        content.addView(action("← Settings Center",()->showSettingsCenter()));
    }

    private void showPluginManager() {
        base("Plugin Manager","Built-in capability registry · no arbitrary code execution.");
        android.content.SharedPreferences p=getSharedPreferences("droidforge_plugins",MODE_PRIVATE);
        for(int i=0;i<DroidForgeModuleRegistry.size();i++){
            final String id=DroidForgeModuleRegistry.idAt(i);
            LinearLayout item=column();item.addView(text(DroidForgeModuleRegistry.labelAt(i),15,ink,true));
            item.addView(text(DroidForgeModuleRegistry.descriptionAt(i),12,muted,false));
            Switch sw=new Switch(this);sw.setChecked(p.getBoolean(id,true));
            sw.setOnCheckedChangeListener((button,enabled)->{p.edit().putBoolean(id,enabled).apply();recordDiagnostic("Module "+id+" "+(enabled?"enabled":"disabled"));});
            item.addView(sw);card(item);
        }
        content.addView(text("The registry exposes built-in DroidForge modules only. It does not download or execute arbitrary APKs, JARs or scripts.",12,muted,false));
        content.addView(action("← Developer Studio",()->showDeveloperStudio()));
    }

    private void showAdvancedTemplates() {
        base("Advanced Project Templates","Create useful starter files in the selected project root.");
        if(workspaceUri==null){content.addView(action("Choose project folder",()->pickFolder()));return;}
        String[] names={"README.md",".gitignore","index.html","requirements.txt","package.json","src/main.py"};
        String[] labels={"Project README","Git ignore rules","HTML starter page","Python requirements","Node package manifest","Python package entry"};
        String[] bodies={
            "# Project\n\nDescribe your project, setup steps and usage here.\n",
            "*.apk\n*.aab\n.gradle/\nbuild/\n.DS_Store\n",
            "<!doctype html>\n<html lang=\"en\"><head><meta charset=\"utf-8\"><meta name=\"viewport\" content=\"width=device-width,initial-scale=1\"><title>App</title></head><body><main><h1>Hello, DroidForge</h1></main></body></html>\n",
            "# Add Python dependencies, one per line.\n",
            "{\n  \"name\": \"droidforge-project\",\n  \"version\": \"1.0.0\",\n  \"private\": true,\n  \"scripts\": { \"start\": \"node index.js\" }\n}\n",
            "def main():\n    print(\"Hello from DroidForge\")\n\nif __name__ == \"__main__\":\n    main()\n"
        };
        for(int i=0;i<names.length;i++){final int n=i;content.addView(action("＋ "+labels[i]+" · "+names[i],()->createTemplateFile(names[n],bodies[n])));}
        content.addView(text("Files are created in the workspace root. Existing files are not overwritten.",12,muted,false));
        content.addView(action("← Developer Studio",()->showDeveloperStudio()));
    }

    private void showBackupRestore() {
        base("Backup & Restore","Create a ZIP snapshot or restore a ZIP into the selected workspace.");
        if(workspaceUri==null){content.addView(text("Select a project folder first.",13,muted,false));content.addView(action("Choose project folder",()->pickFolder()));return;}
        content.addView(text("Backup includes readable files and folder paths under the selected project. Keep the ZIP outside the source folder after creating it.",12,muted,false));
        content.addView(action("Create workspace ZIP backup",()->createWorkspaceBackup()));
        content.addView(action("Restore ZIP backup",()->{
            Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("application/zip");i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);startActivityForResult(i,PICK_BACKUP);
        }));
        content.addView(action("← Developer Studio",()->showDeveloperStudio()));
    }

    private void createWorkspaceBackup() {
        try {
            String fileName="droidforge-backup-"+System.currentTimeMillis()+".zip";
            Uri zipUri=DocumentsContract.createDocument(getContentResolver(),workspaceUri,"application/zip",fileName);
            if(zipUri==null)throw new IOException("Cannot create backup in selected folder");
            OutputStream raw=getContentResolver().openOutputStream(zipUri,"w");if(raw==null)throw new IOException("Cannot open backup output");
            java.util.zip.ZipOutputStream zip=new java.util.zip.ZipOutputStream(raw);int[] count={0};
            zipWorkspaceFolder(workspaceUri,"",zip,0,count);zip.finish();zip.close();
            new AlertDialog.Builder(this).setTitle("Backup created").setMessage(fileName+"\\nFiles archived: "+count[0]+"\\n\\nMove this ZIP outside the project folder to keep it as a separate backup.").setPositiveButton("OK",null).show();
            recordDiagnostic("Workspace ZIP backup created: "+count[0]+" entries");
        }catch(Exception e){new AlertDialog.Builder(this).setTitle("Backup failed").setMessage(e.getMessage()).setPositiveButton("OK",null).show();}
    }

    private void zipWorkspaceFolder(Uri folder,String prefix,java.util.zip.ZipOutputStream zip,int depth,int[] count) throws Exception {
        if(depth>12||count[0]>=1500)return;String id=folder.equals(workspaceUri)?DocumentsContract.getTreeDocumentId(workspaceUri):DocumentsContract.getDocumentId(folder);
        Uri children=DocumentsContract.buildChildDocumentsUriUsingTree(workspaceUri,id);
        Cursor c=getContentResolver().query(children,new String[]{DocumentsContract.Document.COLUMN_DOCUMENT_ID,DocumentsContract.Document.COLUMN_DISPLAY_NAME,DocumentsContract.Document.COLUMN_MIME_TYPE},null,null,null);
        if(c==null)return;
        try{while(c.moveToNext()&&count[0]<1500){String name=c.getString(1),mime=c.getString(2);if(name==null||name.startsWith("droidforge-backup-"))continue;
            String safe=name.replace("\\\\","_").replace("/","_");Uri child=DocumentsContract.buildDocumentUriUsingTree(workspaceUri,c.getString(0));String entry=prefix+safe;
            if(DocumentsContract.Document.MIME_TYPE_DIR.equals(mime)){zip.putNextEntry(new java.util.zip.ZipEntry(entry+"/"));zip.closeEntry();count[0]++;zipWorkspaceFolder(child,entry+"/",zip,depth+1,count);}
            else{zip.putNextEntry(new java.util.zip.ZipEntry(entry));try(InputStream in=getContentResolver().openInputStream(child)){if(in!=null){byte[] buf=new byte[8192];int n;while((n=in.read(buf))>0)zip.write(buf,0,n);}}zip.closeEntry();count[0]++;}
        }}finally{c.close();}
    }

    private void restoreWorkspaceBackup(Uri backupUri) {
        if(workspaceUri==null){Toast.makeText(this,"Choose a project folder first",Toast.LENGTH_SHORT).show();return;}
        new AlertDialog.Builder(this).setTitle("Restore workspace backup?")
            .setMessage("Files from this ZIP will be added or replaced in the selected project folder. Only safe relative paths are accepted.")
            .setNegativeButton("Cancel",null).setPositiveButton("Restore",(d,w)->{
                int restored=0;long total=0;int entryCount=0;
                try(InputStream raw=getContentResolver().openInputStream(backupUri);java.util.zip.ZipInputStream zip=new java.util.zip.ZipInputStream(raw)){
                    java.util.zip.ZipEntry entry;while((entry=zip.getNextEntry())!=null){
                        if(!BackupPathPolicy.isEntryCountAllowed(++entryCount))throw new IOException("Restore entry limit exceeded (2000 entries)");
                        String path=BackupPathPolicy.normalizeEntry(entry.getName());if(path==null){zip.closeEntry();continue;}
                        String[] parts=path.split("/");Uri parent=workspaceUri;boolean valid=true;
                        for(int i=0;i<parts.length-(entry.isDirectory()?0:1);i++){if(parts[i].isEmpty())continue;parent=findOrCreateFolder(parent,parts[i]);if(parent==null){valid=false;break;}}
                        if(valid&&!entry.isDirectory()&&parts.length>0){String name=parts[parts.length-1];if(name.isEmpty())continue;Uri file=findChildDocument(parent,name);if(file==null)file=DocumentsContract.createDocument(getContentResolver(),parent,mimeForName(name),name);
                            if(file!=null){try(OutputStream out=getContentResolver().openOutputStream(file,"w")){if(out!=null){byte[] buf=new byte[8192];int n;while((n=zip.read(buf))>0){total+=n;if(total>200L*1024*1024)throw new IOException("Restore size limit exceeded (200 MB)");out.write(buf,0,n);}restored++;}}}
                        }if(restored>=1000)break;zip.closeEntry();
                    }
                    Toast.makeText(this,"Restored "+restored+" files",Toast.LENGTH_LONG).show();recordDiagnostic("Workspace ZIP restored: "+restored+" files");showBackupRestore();
                }catch(Exception e){new AlertDialog.Builder(this).setTitle("Restore failed").setMessage(e.getMessage()).setPositiveButton("OK",null).show();}
            }).show();
    }

    private Uri findChildDocument(Uri folder,String name) {
        try{String id=folder.equals(workspaceUri)?DocumentsContract.getTreeDocumentId(workspaceUri):DocumentsContract.getDocumentId(folder);Uri children=DocumentsContract.buildChildDocumentsUriUsingTree(workspaceUri,id);
            Cursor c=getContentResolver().query(children,new String[]{DocumentsContract.Document.COLUMN_DOCUMENT_ID,DocumentsContract.Document.COLUMN_DISPLAY_NAME},null,null,null);
            if(c!=null)try{while(c.moveToNext())if(name.equals(c.getString(1)))return DocumentsContract.buildDocumentUriUsingTree(workspaceUri,c.getString(0));}finally{c.close();}
        }catch(Exception ignored){}return null;
    }

    private Uri findOrCreateFolder(Uri parent,String name) throws Exception {
        Uri existing=findChildDocument(parent,name);if(existing!=null)return existing;
        return DocumentsContract.createDocument(getContentResolver(),parent,DocumentsContract.Document.MIME_TYPE_DIR,name);
    }

    private void showSecurityCenter() {
        base("Security Center","Review local app security and permission boundaries.");
        android.content.SharedPreferences tokenPrefs=getSharedPreferences("github_secure",MODE_PRIVATE);
        boolean tokenPresent=tokenPrefs.contains("iv")&&tokenPrefs.contains("data");
        content.addView(text("GitHub token: "+(tokenPresent?"Encrypted token record exists":"Not connected"),14,ink,true));
        content.addView(text("Storage: Android Storage Access Framework grants access only to folders/files you explicitly select.",12,muted,false));
        content.addView(text("Model: "+(selectedModelUri==null?"No model URI":"One selected document URI with persisted read permission where supported."),12,muted,false));
        content.addView(text("Package: "+getPackageName()+"\\nAndroid: "+android.os.Build.VERSION.RELEASE+"\\nApp version: "+appVersionName(),12,muted,false));
        content.addView(text("No root access is requested. The local console does not execute arbitrary shell commands. Third-party plugin code is not loaded.",12,muted,false));
        content.addView(action("Disconnect GitHub token",()->new AlertDialog.Builder(this).setTitle("Disconnect GitHub?").setMessage("The encrypted token record and Android Keystore alias will be cleared using the existing disconnect flow.").setNegativeButton("Cancel",null).setPositiveButton("Disconnect",(d,w)->{try{getSharedPreferences("github_secure",MODE_PRIVATE).edit().clear().apply();java.security.KeyStore ks=java.security.KeyStore.getInstance("AndroidKeyStore");ks.load(null);if(ks.containsAlias("droidforge_github_token"))ks.deleteEntry("droidforge_github_token");Toast.makeText(this,"GitHub credentials cleared",Toast.LENGTH_SHORT).show();showSecurityCenter();}catch(Exception e){Toast.makeText(this,e.getMessage(),Toast.LENGTH_LONG).show();}}).show()));
        content.addView(action("← Developer Studio",()->showDeveloperStudio()));
    }

    private void showPerformanceCenter() {
        base("Performance Center","Lightweight diagnostics and editor preferences.");
        content.addView(text("Open editor documents: "+openDocuments.size(),14,ink,true));
        content.addView(text("Editor font: "+editorFontSize+" sp\\nWord wrap: "+(wordWrap?"On":"Off")+"\\nWorkspace selected: "+(workspaceUri!=null?"Yes":"No"),12,muted,false));
        content.addView(action("Tune editor settings",()->showSettingsCenter()));
        content.addView(action("Clear editor undo/redo history",()->{undoStack.clear();redoStack.clear();Toast.makeText(this,"Undo/redo history cleared",Toast.LENGTH_SHORT).show();}));
        content.addView(action("Refresh workspace inventory",()->showProjectAgent()));
        content.addView(text("This screen does not claim to change Android process priority, GPU scheduling or system RAM limits.",12,muted,false));
        content.addView(action("← Developer Studio",()->showDeveloperStudio()));
    }

    private String appVersionName() { try { return getPackageManager().getPackageInfo(getPackageName(),0).versionName; } catch (Exception e) { return "unknown"; } }

    private void showIntegrationCenter() {
        base("Integration Center","Status of connected DroidForge modules.");
        android.content.SharedPreferences tp=getSharedPreferences("github_secure",MODE_PRIVATE);
        android.content.SharedPreferences sp=getSharedPreferences("droidforge_suite",MODE_PRIVATE);
        String[] rows={"Workspace folder: "+(workspaceUri==null?"Not selected":"Connected"),
            "GitHub credentials: "+(tp.contains("iv")&&tp.contains("data")?"Encrypted token present":"Not connected"),
            "GGUF model reference: "+(sp.getString("model_uri",null)==null?"Not imported":"Imported"),
            "Cloud workflow: .github/workflows/cloud-workspace.yml",
            "Application package: "+getPackageName(),"Version: "+appVersionName()};
        for(String value:rows){TextView t=text("• "+value,13,ink,false);t.setPadding(dp(4),dp(9),dp(4),dp(9));card(t);}
        content.addView(action("Open GitHub",()->showGitHub()));
        content.addView(action("Open Cloud Workspace",()->showCloudWorkspace()));
        content.addView(action("Open Model Library",()->showModelLibrary()));
        content.addView(action("← Developer Studio",()->showDeveloperStudio()));
    }

}
