package app.droidforge;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

public final class TerminalPolicy {
    private static final Pattern KEY = Pattern.compile("[A-Za-z_][A-Za-z0-9_]{0,39}");
    private TerminalPolicy() {}
    public static String commandName(String command) {
        if(command==null)return "";
        String s=command.trim();
        if(s.isEmpty())return "";
        int i=s.indexOf(' ');
        return (i<0?s:s.substring(0,i)).toLowerCase(Locale.ROOT);
    }
    public static boolean isSupported(String command) {
        String op=commandName(command);
        return "help".equals(op)||"pwd".equals(op)||"ls".equals(op)||"find".equals(op)||
            "info".equals(op)||"clear".equals(op)||"history".equals(op)||"env".equals(op)||
            "set".equals(op)||"unset".equals(op)||"tasks".equals(op)||"run".equals(op)||"doctor".equals(op);
    }
    public static boolean isValidVariable(String key) { return key!=null&&KEY.matcher(key).matches(); }
    public static LinkedHashMap<String,String> parseVariables(String raw) {
        LinkedHashMap<String,String> out=new LinkedHashMap<>();
        if(raw==null)return out;
        String[] rows=raw.split("\\n");
        for(String row:rows){int p=row.indexOf('=');if(p>0){String k=row.substring(0,p);if(isValidVariable(k))out.put(k,row.substring(p+1));}}
        return out;
    }
    public static String serializeVariables(LinkedHashMap<String,String> vars) {
        StringBuilder b=new StringBuilder();
        for(java.util.Map.Entry<String,String> e:vars.entrySet())b.append(e.getKey()).append('=').append(e.getValue().replace("\\n"," ")).append('\\n');
        return b.toString();
    }
    public static List<String> appendHistory(List<String> history,String command,int limit) {
        ArrayList<String> out=new ArrayList<>();
        if(history!=null)for(String s:history)if(s!=null&&!s.trim().isEmpty())out.add(s);
        if(command!=null&&!command.trim().isEmpty())out.add(command.trim());
        while(out.size()>Math.max(1,limit))out.remove(0);
        return out;
    }
    public static String[] taskNames() {
        return new String[]{"environment","android-build","unit-tests","android-lint","dependency-report","project-audit"};
    }
    public static boolean isTask(String task) {
        if(task==null)return false;
        for(String t:taskNames())if(t.equals(task.trim().toLowerCase(Locale.ROOT)))return true;
        return false;
    }
}