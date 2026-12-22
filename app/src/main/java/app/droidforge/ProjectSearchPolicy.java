package app.droidforge;
import android.net.Uri;
import java.util.List;
import java.util.Locale;
public final class ProjectSearchPolicy {
 public static final class Match {public final Uri uri;public final String path,content;public final int count;public Match(Uri u,String p,String c,int n){uri=u;path=p;content=c;count=n;}}
 private ProjectSearchPolicy(){}
 public static int count(String s,String q,boolean mc){if(s==null||q==null||q.isEmpty())return 0;String a=mc?s:s.toLowerCase(Locale.ROOT),b=mc?q:q.toLowerCase(Locale.ROOT);int n=0,p=0;while((p=a.indexOf(b,p))>=0){n++;p+=b.length();}return n;}
 public static int totalMatches(List<Match> matches){int total=0;if(matches!=null)for(Match m:matches)if(m!=null)total+=Math.max(0,m.count);return total;}
 public static String replace(String s,String q,String r,boolean mc){if(s==null||q==null||q.isEmpty())return s;String a=mc?s:s.toLowerCase(Locale.ROOT),b=mc?q:q.toLowerCase(Locale.ROOT);StringBuilder o=new StringBuilder();int p=0,f;while((f=a.indexOf(b,p))>=0){o.append(s,p,f).append(r==null?"":r);p=f+q.length();}return o.append(s.substring(p)).toString();}
 public static boolean isExcludedDirectory(String name){if(name==null)return false;String n=name.toLowerCase(Locale.ROOT);return n.equals(".git")||n.equals(".gradle")||n.equals("build")||n.equals("node_modules")||n.equals("dist")||n.equals("out");}
 public static boolean isSupportedTextFile(String name){if(name==null)return false;return name.matches("(?i).+\\.(java|kt|py|js|ts|json|xml|html|css|md|txt|gradle|properties|sh|kts|yaml|yml|toml|sql|c|cpp|h)$");}
 public static String preview(List<Match> ms,int limit){if(ms==null||ms.isEmpty())return "No matching files.";StringBuilder b=new StringBuilder();int n=0;for(Match m:ms){if(n++>=Math.max(1,limit))break;b.append(m.path).append(" · ").append(m.count).append(" match(es)\\n");}return b.toString().trim();}
}