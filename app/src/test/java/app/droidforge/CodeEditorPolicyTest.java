package app.droidforge;
import org.junit.Test;
import java.util.List;
import static org.junit.Assert.*;
public class CodeEditorPolicyTest {
 @Test public void detectsLanguages(){assertEquals("Java",CodeEditorPolicy.languageForFilename("Main.java"));assertEquals("Python",CodeEditorPolicy.languageForFilename("tool.py"));assertEquals("JavaScript/TypeScript",CodeEditorPolicy.languageForFilename("app.tsx"));assertEquals("Plain text",CodeEditorPolicy.languageForFilename("README"));}
 @Test public void enforcesSizeBoundary(){assertTrue(CodeEditorPolicy.isSizeAllowed(0));assertTrue(CodeEditorPolicy.isSizeAllowed(CodeEditorPolicy.MAX_SOURCE_BYTES));assertFalse(CodeEditorPolicy.isSizeAllowed(CodeEditorPolicy.MAX_SOURCE_BYTES+1));assertFalse(CodeEditorPolicy.isSizeAllowed(-1));}
 @Test public void completionUsesLocalIdentifiers(){List<String>x=CodeEditorPolicy.suggestions("Main.java","public class Main { String message; }","Str",20);assertTrue(x.contains("String"));}
 @Test public void findsPythonAndMarkdownSymbols(){assertEquals("hello",CodeEditorPolicy.findSymbols("a.py","def hello():\n    pass").get(0).name);assertEquals("Overview",CodeEditorPolicy.findSymbols("a.md","# Overview").get(0).name);}
}
