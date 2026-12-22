package app.droidforge;
import java.util.ArrayList;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
public final class ProjectSymbolIndexPolicy {
 private static final Pattern SYMBOL=Pattern.compile("(?m)^\\s*(?:(?:public|private|protected|static|final|async|export)\\s+)*(?:class|interface|enum|def|function)\\s+([A-Za-z_$][\\w$]*)|^\\s*#{1,6}\\s+(.+)$");
 private ProjectSymbolIndexPolicy(){}
 public static ArrayList<String> extract(String source){
  ArrayList<String> out=new ArrayList<>();if(source==null)return out;Matcher m=SYMBOL.matcher(source);
  while(m.find()){String name=m.group(1)!=null?m.group(1):m.group(2);if(name!=null)out.add(name.trim()+" (line "+source.substring(0,m.start()).split("\n",-1).length+")");if(out.size()>=500)break;}return out;
 }
 public static String search(java.util.List<String> entries,String query,int limit){
  if(entries==null||entries.isEmpty())return "No symbols indexed. Build the index first.";String q=query==null?"":query.trim().toLowerCase(Locale.ROOT);StringBuilder b=new StringBuilder();int n=0;
  for(String e:entries)if(q.isEmpty()||e.toLowerCase(Locale.ROOT).contains(q)){b.append("• ").append(e).append('\n');if(++n>=Math.max(1,limit))break;}
  return n==0?"No matching symbols.":b.toString().trim();
 }
}
