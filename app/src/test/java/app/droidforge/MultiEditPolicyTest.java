package app.droidforge;

import org.junit.Test;
import static org.junit.Assert.*;

public class MultiEditPolicyTest {
    @Test public void countsNonOverlappingLiteralOccurrences() {
        assertEquals(3, MultiEditPolicy.count("cat cat scatter", "cat"));
    }

    @Test public void replacesEveryLiteralOccurrence() {
        assertEquals("x + x", MultiEditPolicy.replaceAll("a + a", "a", "x"));
    }

    @Test public void allowsEmptyReplacement() {
        assertEquals("b b", MultiEditPolicy.replaceAll("a b a b", "a ", ""));
    }

    @Test public void emptyNeedleDoesNotChangeText() {
        assertEquals("sample", MultiEditPolicy.replaceAll("sample", "", "x"));
        assertEquals(0, MultiEditPolicy.count("sample", ""));
    }

    @Test public void handlesNullValues() {
        assertEquals("", MultiEditPolicy.replaceAll(null, "a", "b"));
        assertEquals(0, MultiEditPolicy.count(null, "a"));
    }
}
