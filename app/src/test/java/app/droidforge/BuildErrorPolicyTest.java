package app.droidforge;
import org.junit.Test;
import static org.junit.Assert.*;
public class BuildErrorPolicyTest {
 @Test public void extractsCompilerErrorsWithLineNumbers(){java.util.ArrayList<String> e=BuildErrorPolicy.extract("> Task :compile FAILED\nMain.java:9: error: cannot find symbol\nBUILD FAILED",10);assertEquals(2,e.size());assertTrue(e.get(1).contains("Main.java:9"));}
 @Test public void reportsNoMarkers(){assertTrue(BuildErrorPolicy.summarize("BUILD SUCCESSFUL",10).contains("No common"));}
}
