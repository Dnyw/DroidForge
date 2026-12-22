package app.droidforge;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
public final class BuildConfigPolicy {
 private static final Pattern COMPILE=Pattern.compile("(?m)\\bcompileSdk(?:Version)?\\s*(?:=\\s*)?(\\d+)");
 private static final Pattern MIN=Pattern.compile("(?m)\\bminSdk(?:Version)?\\s*(?:=\\s*)?(\\d+)");
 private static final Pattern TARGET=Pattern.compile("(?m)\\btargetSdk(?:Version)?\\s*(?:=\\s*)?(\\d+)");
 private static final Pattern NAME=Pattern.compile("(?m)\\bversionName\\s*(?:=\\s*)?['\"]([^'\"]+)['\"]");
 private static final Pattern CODE=Pattern.compile("(?m)\\bversionCode\\s*(?:=\\s*)?(\\d+)");
 private static final Pattern WRAPPER=Pattern.compile("gradle-([0-9.]+)-(?:bin|all)\\.zip");
 private BuildConfigPolicy(){}
 private static String find(String s,Pattern p){if(s==null)return "Not detected";Matcher m=p.matcher(s);return m.find()?m.group(1):"Not detected";}
 public static String summarize(String gradle,String settings,String props,String wrapper,String manifest){
  StringBuilder b=new StringBuilder("ANDROID BUILD SETTINGS\n");
  b.append("compileSdk: ").append(find(gradle,COMPILE)).append("\n");
  b.append("minSdk: ").append(find(gradle,MIN)).append("\n");
  b.append("targetSdk: ").append(find(gradle,TARGET)).append("\n");
  b.append("versionName: ").append(find(gradle,NAME)).append("\n");
  b.append("versionCode: ").append(find(gradle,CODE)).append("\n");
  b.append("Gradle wrapper: ").append(find(wrapper,WRAPPER)).append("\n");
  b.append("Root settings file: ").append(settings==null?"Not found":"Found").append("\n");
  b.append("gradle.properties: ").append(props==null?"Not found":"Found").append("\n");
  b.append("Manifest supplied: ").append(manifest==null?"No":"Yes").append("\n\n");
  b.append("Read-only overview. App-module settings may differ from root configuration.");
  return b.toString();
 }
}