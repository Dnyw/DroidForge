package app.droidforge;

import org.junit.Test;
import static org.junit.Assert.*;

public class BackupPathPolicyTest {
    @Test public void acceptsSafeRelativePaths() {
        assertEquals("src/main/Main.java", BackupPathPolicy.normalizeEntry("src/main/Main.java"));
        assertEquals("assets/", BackupPathPolicy.normalizeEntry("assets/"));
        assertEquals(".gitignore", BackupPathPolicy.normalizeEntry(".gitignore"));
    }

    @Test public void rejectsTraversalAndAbsolutePaths() {
        assertNull(BackupPathPolicy.normalizeEntry("../outside.txt"));
        assertNull(BackupPathPolicy.normalizeEntry("src/../../outside.txt"));
        assertNull(BackupPathPolicy.normalizeEntry("/absolute.txt"));
        assertNull(BackupPathPolicy.normalizeEntry("C:/outside.txt"));
    }

    @Test public void rejectsAmbiguousOrUnsafeSegments() {
        assertNull(BackupPathPolicy.normalizeEntry("src//Main.java"));
        assertNull(BackupPathPolicy.normalizeEntry("src/./Main.java"));
        assertNull(BackupPathPolicy.normalizeEntry("src\\\\Main.java"));
        assertNull(BackupPathPolicy.normalizeEntry("bad:name.txt"));
        assertNull(BackupPathPolicy.normalizeEntry("bad\\u0001name.txt"));
    }

    @Test public void rejectsEmptyAndOversizedPaths() {
        assertNull(BackupPathPolicy.normalizeEntry(""));
        assertNull(BackupPathPolicy.normalizeEntry(null));
        assertNull(BackupPathPolicy.normalizeEntry(repeat('a', 241)));
        assertNull(BackupPathPolicy.normalizeEntry("folder/" + repeat('b', 121)));
    }

    @Test public void enforcesEntryCountLimitIncludingDirectories() {
        assertFalse(BackupPathPolicy.isEntryCountAllowed(0));
        assertTrue(BackupPathPolicy.isEntryCountAllowed(1));
        assertTrue(BackupPathPolicy.isEntryCountAllowed(2000));
        assertFalse(BackupPathPolicy.isEntryCountAllowed(2001));
    }

    private static String repeat(char c, int count) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < count; i++) out.append(c);
        return out.toString();
    }
}
