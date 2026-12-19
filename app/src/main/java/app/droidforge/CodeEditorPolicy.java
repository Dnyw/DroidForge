package app.droidforge;

import java.util.*;
import java.util.regex.*;

public final class CodeEditorPolicy {
    public static final long MAX_SOURCE_BYTES=2L*1024L*1024L;
    private CodeEditorPolicy(){}
    public static final class Symbol {
        public final String name; public final int offset,line;
        public Symbol(String n,int o,int l){name=n;offset=o;line=l;}
    }
    public static boolean isSizeAllowed(long bytes){return bytes>=0&&bytes<=MAX_SOURCE_BYTES;}
    public static String formatBytes(long bytes){if(bytes<1024)return bytes+" B";if(bytes<1048576)return String.format(Locale.ROOT,"%.1f KiB",bytes/1024.0);return String.format(Locale.ROOT,"%.1f MiB",bytes/1048576.0);}
    public static String languageForFilename(String f){
        String n=f==null?"":f.toLowerCase(Locale.ROOT);int d=n.lastIndexOf('.');String x=d<0?"":n.substring(d+1);
        if(x.equals("java"))return "Java";if(x.equals("kt")||x.equals("kts"))return "Kotlin";if(x.equals("py"))return "Python";
        if(Arrays.asList("js","jsx","ts","tsx").contains(x))return "JavaScript/TypeScript";if(x.equals("json"))return "JSON";
        if(x.equals("html")||x.equals("htm"))return "HTML";if(x.equals("css"))return "CSS";if(x.equals("md")||x.equals("markdown"))return "Markdown";
        if(x.equals("xml"))return "XML";if(x.equals("sh")||x.equals("bash"))return "Shell";return "Plain text";
    }
    public static String keywordPattern(String lang){
        String w;
        if("Python".equals(lang))w="and|as|assert|async|await|break|class|continue|def|del|elif|else|except|False|finally|for|from|global|if|import|in|is|lambda|None|nonlocal|not|or|pass|raise|return|True|try|while|with|yield";
        else if("JavaScript/TypeScript".equals(lang))w="async|await|break|case|catch|class|const|continue|default|delete|do|else|export|extends|false|finally|for|from|function|if|import|in|instanceof|let|new|null|return|static|super|switch|this|throw|true|try|typeof|undefined|var|void|while|yield|interface|type|enum";
        else if("JSON".equals(lang))w="true|false|null";
        else if("Kotlin".equals(lang))w="as|break|class|continue|do|else|false|for|fun|if|in|interface|is|null|object|package|return|super|this|throw|true|try|val|var|when|while";
        else if("Shell".equals(lang))w="if|then|else|fi|for|while|do|done|case|esac|function|in|export|local|return";
        else if("CSS".equals(lang))w="important|inherit|initial|unset|none|auto|block|flex|grid|relative|absolute|fixed";
        else if("HTML".equals(lang)||"XML".equals(lang))w="DOCTYPE|html|head|body|script|style|div|span|section|main|header|footer";
        else w="abstract|boolean|break|byte|case|catch|char|class|const|continue|default|do|double|else|enum|extends|final|finally|float|for|if|implements|import|instanceof|int|interface|long|new|package|private|protected|public|return|short|static|super|switch|synchronized|this|throw|throws|try|void|volatile|while|true|false|null";
        return "\\b("+w+")\\b";
    }
    public static List<String> suggestions(String filename,String source,String prefix,int limit){
        String p=prefix==null?"":prefix.toLowerCase(Locale.ROOT);Set<String> words=new LinkedHashSet<>();
        Matcher k=Pattern.compile(keywordPattern(languageForFilename(filename))).matcher("");
        String raw=keywordPattern(languageForFilename(filename)).replace("\\b(","").replace(")\\b","");
        words.addAll(Arrays.asList(raw.split("\\|")));
        Matcher ids=Pattern.compile("[A-Za-z_$][A-Za-z0-9_$]{1,40}").matcher(source==null?"":source);while(ids.find())words.add(ids.group());
        List<String> out=new ArrayList<>();for(String word:words)if(!word.equalsIgnoreCase(prefix==null?"":prefix)&&word.toLowerCase(Locale.ROOT).startsWith(p)){out.add(word);if(out.size()>=Math.max(1,limit))break;}return out;
    }
    public static List<Symbol> findSymbols(String filename,String source){
        List<Symbol> out=new ArrayList<>();if(source==null)return out;String lang=languageForFilename(filename);Pattern p;
        if("Python".equals(lang))p=Pattern.compile("(?m)^\\s*(?:async\\s+)?(?:def|class)\\s+([A-Za-z_][A-Za-z0-9_]*)");
        else if("Markdown".equals(lang))p=Pattern.compile("(?m)^#{1,6}\\s+(.+)$");
        else p=Pattern.compile("(?m)^\\s*(?:(?:public|private|protected|static|final|abstract|suspend|override|internal|open)\\s+)*(?:class|interface|enum|object|fun|function|def)\\s+([A-Za-z_$][A-Za-z0-9_$]*)|^\\s*(?:(?:public|private|protected|static|final|async)\\s+)*[A-Za-z_$][A-Za-z0-9_$<>.?\\[\\]]*\\s+([A-Za-z_$][A-Za-z0-9_$]*)\\s*\\(");
        Matcher m=p.matcher(source);while(m.find()){String name=null;for(int g=1;g<=m.groupCount();g++)if(m.group(g)!=null){name=m.group(g);break;}if(name==null)continue;int line=1;for(int i=0;i<m.start();i++)if(source.charAt(i)=='\n')line++;out.add(new Symbol(name,m.start(),line));if(out.size()>=250)break;}return out;
    }
}
