package app.droidforge;

import org.junit.Test;
import static org.junit.Assert.*;

public class SourceHealthPolicyTest {
    @Test public void reportsLineAndMarkerCounts() {
        String report=SourceHealthPolicy.analyze("TODO task\nFIXME later\nclean");
        assertTrue(report.contains("Lines: 3"));
        assertTrue(report.contains("TODO markers: 1"));
        assertTrue(report.contains("FIXME markers: 1"));
    }
    @Test public void reportsWhitespaceLongLinesAndTabs() {
        String report=SourceHealthPolicy.analyze("ends with space \n"+repeat('x',121)+"\n\tindented");
        assertTrue(report.contains("Trailing whitespace lines: 1"));
        assertTrue(report.contains("Long lines (>120 chars): 1"));
        assertTrue(report.contains("Tab-indented lines: 1"));
    }
    @Test public void handlesEmptyInput() {
        assertEquals("No source text to inspect.",SourceHealthPolicy.analyze(""));
        assertEquals("No source text to inspect.",SourceHealthPolicy.analyze(null));
    }
    private static String repeat(char c,int n) {
        StringBuilder b=new StringBuilder();for(int i=0;i<n;i++)b.append(c);return b.toString();
    }
}
