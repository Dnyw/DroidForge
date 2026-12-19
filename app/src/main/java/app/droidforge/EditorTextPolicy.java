package app.droidforge;

import java.util.ArrayList;

/** Pure text transformations used by the Code Editor Pro toolbar. */
final class EditorTextPolicy {
    private EditorTextPolicy() {}

    static int findMatchingBracket(String text, int cursor) {
        if (text == null || text.isEmpty()) return -1;
        int at = cursor >= 0 && cursor < text.length() && isBracket(text.charAt(cursor))
                ? cursor : cursor > 0 && cursor - 1 < text.length() && isBracket(text.charAt(cursor - 1)) ? cursor - 1 : -1;
        if (at < 0) return -1;
        boolean[] code = codePositions(text);
        if (!code[at]) return -1;
        char current = text.charAt(at);
        ArrayList<Character> stack = new ArrayList<>();
        if (isOpening(current)) {
            for (int i = at; i < text.length(); i++) {
                if (!code[i]) continue;
                char c = text.charAt(i);
                if (isOpening(c)) stack.add(c);
                else if (isClosing(c)) {
                    if (stack.isEmpty() || !matches(stack.get(stack.size() - 1), c)) return -1;
                    stack.remove(stack.size() - 1);
                    if (stack.isEmpty()) return i;
                }
            }
        } else {
            for (int i = at; i >= 0; i--) {
                if (!code[i]) continue;
                char c = text.charAt(i);
                if (isClosing(c)) stack.add(c);
                else if (isOpening(c)) {
                    if (stack.isEmpty() || !matches(c, stack.get(stack.size() - 1))) return -1;
                    stack.remove(stack.size() - 1);
                    if (stack.isEmpty()) return i;
                }
            }
        }
        return -1;
    }

    private static boolean[] codePositions(String text) {
        boolean[] code = new boolean[text.length()];
        int state = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i), next = i + 1 < text.length() ? text.charAt(i + 1) : 0;
            if (state == 0) {
                if (c == '/' && next == '/') { state = 4; i++; continue; }
                if (c == '/' && next == '*') { state = 5; i++; continue; }
                if (c == '#') { state = 4; continue; }
                if (c == '\'') { state = 1; continue; }
                if (c == '"') { state = 2; continue; }
                if (c == '`') { state = 3; continue; }
                code[i] = true;
            } else if (state == 4) {
                if (c == '\n') { state = 0; code[i] = true; }
            } else if (state == 5) {
                if (c == '*' && next == '/') { state = 0; i++; }
            } else {
                char quote = state == 1 ? '\'' : state == 2 ? '"' : '`';
                if (c == '\\') { i++; continue; }
                if (c == quote) state = 0;
            }
        }
        return code;
    }

    private static boolean isBracket(char c) { return isOpening(c) || isClosing(c); }
    private static boolean isOpening(char c) { return c == '(' || c == '[' || c == '{'; }
    private static boolean isClosing(char c) { return c == ')' || c == ']' || c == '}'; }
    private static boolean matches(char open, char close) {
        return open == '(' && close == ')' || open == '[' && close == ']' || open == '{' && close == '}';
    }

    static String toggleLineComment(String text, int selectionStart, int selectionEnd, String marker) {
        if (text == null || text.isEmpty() || marker == null || marker.isEmpty()) return text == null ? "" : text;
        int start = Math.max(0, Math.min(selectionStart, text.length()));
        int end = Math.max(start, Math.min(selectionEnd, text.length()));
        int first = text.lastIndexOf('\n', Math.max(0, start - 1)) + 1;
        int lastProbe = end > start ? end - 1 : start;
        int last = text.lastIndexOf('\n', Math.min(lastProbe, Math.max(0, text.length() - 1))) + 1;
        int blockEnd = text.indexOf('\n', last);
        if (blockEnd < 0) blockEnd = text.length();
        String[] lines = text.substring(first, blockEnd).split("\n", -1);
        boolean allCommented = true;
        for (String line : lines) if (!line.trim().isEmpty() && !line.startsWith(marker, leadingWhitespace(line))) allCommented = false;
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < lines.length; i++) {
            if (i > 0) out.append('\n');
            String line = lines[i];
            if (line.trim().isEmpty()) { out.append(line); continue; }
            int indent = leadingWhitespace(line);
            if (allCommented) {
                if (line.startsWith(marker, indent)) {
                    int removeEnd = indent + marker.length();
                    if (removeEnd < line.length() && line.charAt(removeEnd) == ' ') removeEnd++;
                    out.append(line.substring(0, indent)).append(line.substring(removeEnd));
                } else out.append(line);
            } else out.append(line, 0, indent).append(marker).append(' ').append(line.substring(indent));
        }
        return text.substring(0, first) + out + text.substring(blockEnd);
    }

    private static int leadingWhitespace(String line) {
        int i = 0;
        while (i < line.length() && (line.charAt(i) == ' ' || line.charAt(i) == '\t')) i++;
        return i;
    }

    static String trimTrailingWhitespace(String text) {
        if (text == null || text.isEmpty()) return text == null ? "" : text;
        return text.replaceAll("(?m)[ \\t]+(?=\\r?$)", "");
    }

    static int lineNumberAt(String text, int cursor) {
        int line = 1, limit = Math.max(0, Math.min(cursor, text == null ? 0 : text.length()));
        for (int i = 0; i < limit; i++) if (text.charAt(i) == '\n') line++;
        return line;
    }

    static int lineStartForNumber(String text, int targetLine) {
        if (text == null || targetLine < 1) return 0;
        int line = 1;
        for (int i = 0; i < text.length(); i++) {
            if (line == targetLine) return i == 0 ? 0 : text.lastIndexOf('\n', i - 1) + 1;
            if (text.charAt(i) == '\n') line++;
        }
        return text.length();
    }

    static String moveLine(String text, int cursor, int direction) {
        if (text == null || direction == 0) return text == null ? "" : text;
        String[] lines = text.split("\n", -1);
        int current = lineNumberAt(text, cursor) - 1;
        int target = current + (direction < 0 ? -1 : 1);
        if (current < 0 || current >= lines.length || target < 0 || target >= lines.length) return text;
        String swap = lines[current]; lines[current] = lines[target]; lines[target] = swap;
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < lines.length; i++) { if (i > 0) out.append('\n'); out.append(lines[i]); }
        return out.toString();
    }
}
