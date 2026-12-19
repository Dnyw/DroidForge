package app.droidforge;

import org.junit.Test;
import static org.junit.Assert.*;

public class DiffTextPolicyTest {
    @Test public void limitsPatchLineCount() {
        assertEquals("a\\nb\\n… diff truncated for mobile preview …", DiffTextPolicy.limitLines("a\\nb\\nc", 2));
    }
    @Test public void limitsVeryLongIndividualLines() {
        String result = DiffTextPolicy.limitLines(repeat('x', 700), 2);
        assertEquals(601, result.length());
        assertTrue(result.endsWith("…"));
    }
    @Test public void handlesNullEmptyAndNonPositiveLimits() {
        assertEquals("", DiffTextPolicy.limitLines(null, 5));
        assertEquals("", DiffTextPolicy.limitLines("abc", 0));
    }
    @Test public void countsAddedAndRemovedLines() {
        assertEquals(2, DiffTextPolicy.countLinesWithPrefix("+one\\n+two\\n-old", '+'));
        assertEquals(1, DiffTextPolicy.countLinesWithPrefix("+one\\n+two\\n-old", '-'));
    }
    private static String repeat(char value, int count) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < count; i++) out.append(value);
        return out.toString();
    }
}
