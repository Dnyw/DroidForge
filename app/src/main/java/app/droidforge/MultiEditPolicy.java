package app.droidforge;

public final class MultiEditPolicy {
    private MultiEditPolicy() { }

    public static int count(String source, String needle) {
        if (source == null || needle == null || needle.isEmpty()) return 0;
        int count = 0;
        int from = 0;
        while ((from = source.indexOf(needle, from)) >= 0) {
            count++;
            from += needle.length();
        }
        return count;
    }

    public static String replaceAll(String source, String needle, String replacement) {
        if (source == null) source = "";
        if (needle == null || needle.isEmpty()) return source;
        return source.replace(needle, replacement == null ? "" : replacement);
    }
}
