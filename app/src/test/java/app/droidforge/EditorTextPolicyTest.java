package app.droidforge;

import org.junit.Test;
import static org.junit.Assert.*;

public class EditorTextPolicyTest {
    @Test public void matchesNestedBracketsInBothDirections() {
        String source = "call([value, {x: 1}])";
        assertEquals(source.indexOf(')'), EditorTextPolicy.findMatchingBracket(source, source.indexOf('(')));
        assertEquals(source.indexOf('{'), EditorTextPolicy.findMatchingBracket(source, source.indexOf('}')));
        assertEquals(source.indexOf('['), EditorTextPolicy.findMatchingBracket(source, source.indexOf(']')));
    }
    @Test public void ignoresBracketsInsideStringsAndComments() {
        String source = "call(\"not ) here\", value) // ] ignored";
        assertEquals(source.lastIndexOf(')'), EditorTextPolicy.findMatchingBracket(source, source.indexOf('(')));
        assertEquals(-1, EditorTextPolicy.findMatchingBracket(source, source.indexOf(']')));
    }
    @Test public void rejectsUnmatchedAndMismatchedBrackets() {
        assertEquals(-1, EditorTextPolicy.findMatchingBracket("([)]", 0));
        assertEquals(-1, EditorTextPolicy.findMatchingBracket("open(", 4));
    }
    @Test public void togglesLineCommentsWithoutChangingIndentation() {
        String source = "  first\n    second\n";
        String commented = EditorTextPolicy.toggleLineComment(source, 0, source.length() - 1, "//");
        assertEquals("  // first\n    // second\n", commented);
        assertEquals(source, EditorTextPolicy.toggleLineComment(commented, 0, commented.length() - 1, "//"));
    }
    @Test public void trimsTrailingWhitespaceAndPreservesLineBreaks() {
        assertEquals("one\ntwo\n", EditorTextPolicy.trimTrailingWhitespace("one  \ntwo\t\n"));
    }
    @Test public void movesCurrentLineAndPreservesFinalNewline() {
        assertEquals("two\none\n", EditorTextPolicy.moveLine("one\ntwo\n", 1, 1));
        assertEquals("one\ntwo\n", EditorTextPolicy.moveLine("two\none\n", 0, 1));
    }
    @Test public void resolvesLinePositions() {
        assertEquals(2, EditorTextPolicy.lineNumberAt("a\nb\nc", 2));
        assertEquals(2, EditorTextPolicy.lineStartForNumber("a\nb\nc", 2));
    }
}
