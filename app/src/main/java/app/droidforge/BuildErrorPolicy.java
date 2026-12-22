package app.droidforge;
import java.util.ArrayList;
import java.util.regex.Pattern;
public final class BuildErrorPolicy {
 private static final Pattern ERROR=Pattern.compile("(?i)^.*?(?:error:|e: |failed|exception|cannot find symbol|unreported exception|compilation failed).*$");
 private BuildErrorPolicy(){}
 public static ArrayList<String> extract(String log,int limit){
  ArrayList<String> out=new ArrayList<>();
  if(log==null)return out;
  String[] lines=log.split("\\n");
  for(int i=0;i<lines.length&&out.size()<Math.max(1,limit);i++){
   String line=lines[i].trim();
   // The final Gradle summary duplicates the more useful task/compiler failure above.
   if(line.equalsIgnoreCase("BUILD FAILED")||line.equalsIgnoreCase("BUILD SUCCESSFUL"))continue;
   if(ERROR.matcher(line).matches())out.add((i+1)+": "+line);
  }
  return out;
 }
 public static String summarize(String log,int limit){
  ArrayList<String> e=extract(log,limit);
  if(e.isEmpty())return "No common compiler/error markers found. Check the complete Actions log.";
  StringBuilder b=new StringBuilder("Potential errors: ").append(e.size()).append("\n\n");
  for(String s:e)b.append("• ").append(s).append('\n');
  return b.toString().trim();
 }
}