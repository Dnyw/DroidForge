package app.droidforge;
public final class DroidForgeModuleRegistry {
 private static final String[][] MODULES={
  {"git_tools","GitHub & Git tools","Repository browser, staged file uploads, commits, branches and pull requests."},
  {"project_agent","Project Agent","Local project inventory, source heuristics and symbol indexing."},
  {"template_pack","Project templates","Starter files for common app and web projects."},
  {"model_library","GGUF model library","Persistent model file references; no inference runtime bundled."},
  {"cloud_tasks","Cloud build tasks","Predefined GitHub Actions workflows on temporary runners."},
  {"build_inspector","Build configuration inspector","Read-only inspection of Gradle, wrapper and manifest settings."},
  {"diagnostics","Diagnostics & error navigation","App event log, build error summaries and source links."}
 };
 private DroidForgeModuleRegistry(){}
 public static int size(){return MODULES.length;}
 public static String idAt(int i){return MODULES[i][0];}
 public static String labelAt(int i){return MODULES[i][1];}
 public static String descriptionAt(int i){return MODULES[i][2];}
 public static boolean contains(String id){for(String[] m:MODULES)if(m[0].equals(id))return true;return false;}
}