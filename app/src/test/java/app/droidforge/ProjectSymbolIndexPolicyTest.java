package app.droidforge;
import org.junit.Test;
import static org.junit.Assert.*;
public class ProjectSymbolIndexPolicyTest {
 @Test public void extractsDeclarationsAndMarkdownHeadings(){java.util.ArrayList<String> got=ProjectSymbolIndexPolicy.extract("class Main {}\\ndef run():\\n# Overview");assertEquals(3,got.size());assertTrue(got.get(0).contains("Main"));assertTrue(got.get(1).contains("run"));assertTrue(got.get(2).contains("Overview"));}
 @Test public void filtersSymbols(){java.util.ArrayList<String> got=new java.util.ArrayList<>();got.add("Main (line 1)");got.add("Helper (line 9)");assertEquals("• Helper (line 9)",ProjectSymbolIndexPolicy.search(got,"helper",20));}
}
