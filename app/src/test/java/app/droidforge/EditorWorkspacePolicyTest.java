package app.droidforge;

import org.junit.Test;
import static org.junit.Assert.*;

public class EditorWorkspacePolicyTest {
    @Test public void dirtyStateComparesCurrentAndSavedText() {
        assertFalse(EditorWorkspacePolicy.isDirty("same", "same"));
        assertTrue(EditorWorkspacePolicy.isDirty("changed", "same"));
    }
    @Test public void nullTextIsTreatedAsEmpty() {
        assertFalse(EditorWorkspacePolicy.isDirty(null, ""));
        assertTrue(EditorWorkspacePolicy.isDirty("x", null));
    }
    @Test public void activeIndexIsClampedSafely() {
        assertEquals(-1, EditorWorkspacePolicy.clampActiveIndex(0, 0));
        assertEquals(0, EditorWorkspacePolicy.clampActiveIndex(-3, 4));
        assertEquals(3, EditorWorkspacePolicy.clampActiveIndex(9, 4));
        assertEquals(2, EditorWorkspacePolicy.clampActiveIndex(2, 4));
    }
}
