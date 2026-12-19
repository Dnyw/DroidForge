package app.droidforge;

/** Bounded helpers for displaying untrusted unified-diff text from repository APIs. */
final class DiffTextPolicy {
    private DiffTextPolicy() {}

    static String limitLines(String patch, int maxLines) {
        if (patch == null || patch.isEmpty() || maxLines <= 0) return "";
        String[] lines = patch.split("\\r?\\n", -1);
        int count = Math.min(lines.length, maxLines);
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < count; i++) {
            if (i > 0) out.append('\n');
            String line = lines[i];
            if (line.length() > 600) line = line.substring(0, 600) + "…";
            out.append(line);
        }
        if (lines.length > maxLines) out.append("\\n… diff truncated for mobile preview …");
        return out.toString();
    }

    static int countLinesWithPrefix(String patch, char prefix) {
        if (patch == null || patch.isEmpty()) return 0;
        int count = 0;
        String[] lines = patch.split("\\r?\\n");
        for (String line : lines) if (!line.isEmpty() && line.charAt(0) == prefix) count++;
        return count;
    }
}
