package app.droidforge;
import java.util.ArrayList;
import java.util.Locale;
public final class TerminalOutputPolicy {
 private TerminalOutputPolicy() {}
 public static String search(String output,String query,int limit){
  if(output==null||query==null||query.trim().isEmpty())return "Enter text to search terminal output.";
  String[] lines=output.split("\n",-1);String needle=query.trim().toLowerCase(Locale.ROOT);StringBuilder b=new StringBuilder();int count=0;
  for(int i=0;i<lines.length&&count<Math.max(1,limit);i++)if(lines[i].toLowerCase(Locale.ROOT).contains(needle)){b.append(i+1).append(": ").append(lines[i]).append('\n');count++;}
  return count==0?"No matching output.":b.toString().trim();
 }
 public static ArrayList<String> acceptedBatch(String source,int max){
  ArrayList<String> out=new ArrayList<>();if(source==null||max<1)return out;
  for(String line:source.split("\\r?\\n")){String command=line.trim();if(command.isEmpty())continue;if(out.size()>=max)break;if(TerminalPolicy.isSupported(command))out.add(command);}
  return out;
 }
}
