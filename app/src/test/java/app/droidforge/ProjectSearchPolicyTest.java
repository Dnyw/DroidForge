package app.droidforge;
import org.junit.Test;
import static org.junit.Assert.*;
public class ProjectSearchPolicyTest {
 @Test public void countsAndReplacesLiterals(){assertEquals(3,ProjectSearchPolicy.count("A a A","a",false));assertEquals("x x",ProjectSearchPolicy.replace("a a","a","x",true));}
 @Test public void excludesGeneratedFolders(){assertTrue(ProjectSearchPolicy.isExcludedDirectory("node_modules"));assertTrue(ProjectSearchPolicy.isExcludedDirectory(".git"));assertFalse(ProjectSearchPolicy.isExcludedDirectory("src"));}
 @Test public void recognizesTextSources(){assertTrue(ProjectSearchPolicy.isSupportedTextFile("Main.java"));assertTrue(ProjectSearchPolicy.isSupportedTextFile("build.gradle.kts"));assertFalse(ProjectSearchPolicy.isSupportedTextFile("photo.png"));}
}
