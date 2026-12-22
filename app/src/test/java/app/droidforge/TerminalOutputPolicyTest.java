package app.droidforge;
import org.junit.Test;
import static org.junit.Assert.*;
public class TerminalOutputPolicyTest {
 @Test public void searchesCaseInsensitivelyWithLineNumbers(){assertEquals("2: BUILD success",TerminalOutputPolicy.search("hello\\nBUILD success\\nend","build",10));}
 @Test public void reportsNoMatches(){assertEquals("No matching output.",TerminalOutputPolicy.search("abc","xyz",10));}
 @Test public void batchOnlyKeepsAllowlistedCommandsAndLimit(){java.util.ArrayList<String> got=TerminalOutputPolicy.acceptedBatch("help\\nrm -rf /\\ninfo\\npwd",2);assertEquals(2,got.size());assertEquals("help",got.get(0));assertEquals("info",got.get(1));}
}
