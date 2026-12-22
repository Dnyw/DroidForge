package app.droidforge;

public final class EditorDiffPolicy {
    private EditorDiffPolicy() { }

    public static String summary(String left, String right) {
        String[] a = (left == null ? "" : left).split("\\n", -1);
        String[] b = (right == null ? "" : right).split("\\n", -1);
        int same = 0;
        int changed = 0;
        int max = Math.max(a.length, b.length);
        for (int i = 0; i < max; i++) {
            if (i < a.length && i < b.length && a[i].equals(b[i])) same++;
            else changed++;
        }
        return "LINE COMPARISON  ·  " + changed + " differing line position(s)  ·  " + same + " matching";
    }
}