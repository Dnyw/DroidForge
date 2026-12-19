package app.droidforge;

public final class EditorWorkspacePolicy {
    private EditorWorkspacePolicy() {}
    public static boolean isDirty(String currentText, String savedText) {
        if (currentText == null) currentText = "";
        if (savedText == null) savedText = "";
        return !currentText.equals(savedText);
    }
    public static int clampActiveIndex(int index, int documentCount) {
        if (documentCount <= 0) return -1;
        return Math.max(0, Math.min(index, documentCount - 1));
    }
}
