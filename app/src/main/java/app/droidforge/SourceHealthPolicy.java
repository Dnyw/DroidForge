package app.droidforge;

/** Small, deterministic source-health checks for the mobile editor. */
final class SourceHealthPolicy {
    private SourceHealthPolicy() {}

    static String analyze(String source) {
        if (source == null || source.isEmpty()) return "No source text to inspect.";
        String[] lines = source.split("\\r?\\n", -1);
        int todo=0, fixme=0, trailing=0, longLines=0, tabs=0;
        for (String line : lines) {
            if (line.contains("TODO")) todo++;
            if (line.contains("FIXME")) fixme++;
            if (!line.isEmpty() && Character.isWhitespace(line.charAt(line.length()-1))) trailing++;
            if (line.length() > 120) longLines++;
            if (line.indexOf('\t') >= 0) tabs++;
        }
        StringBuilder out = new StringBuilder("SOURCE HEALTH REPORT\n");
        out.append("Lines: ").append(lines.length).append("\n");
        out.append("TODO markers: ").append(todo).append("\n");
        out.append("FIXME markers: ").append(fixme).append("\n");
        out.append("Trailing whitespace lines: ").append(trailing).append("\n");
        out.append("Long lines (>120 chars): ").append(longLines).append("\n");
        out.append("Tab-indented lines: ").append(tabs).append("\n\n");
        if (todo+fixme+trailing+longLines+tabs == 0) out.append("No tracked style markers found.");
        else out.append("Review the flagged lines in the editor. These are heuristics, not compiler errors.");
        return out.toString();
    }
}
