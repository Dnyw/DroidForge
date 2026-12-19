package app.droidforge;

/** Strict ZIP entry path validation for workspace restore. */
final class BackupPathPolicy {
    static final int MAX_ENTRIES = 2000;
    private BackupPathPolicy() {}

    static boolean isEntryCountAllowed(int count) {
        return count > 0 && count <= MAX_ENTRIES;
    }

    /** Returns a normalized safe relative path, or null when the entry must be rejected. */
    static String normalizeEntry(String raw) {
        if (raw == null || raw.isEmpty() || raw.length() > 240) return null;
        if (raw.startsWith("/") || raw.indexOf('\\') >= 0 || raw.indexOf(':') >= 0) return null;
        boolean directory = raw.endsWith("/");
        String body = directory ? raw.substring(0, raw.length() - 1) : raw;
        if (body.isEmpty()) return null;
        String[] parts = body.split("/", -1);
        for (String part : parts) {
            if (part.isEmpty() || part.equals(".") || part.equals("..") || part.length() > 120) return null;
            for (int i = 0; i < part.length(); i++) {
                char c = part.charAt(i);
                if (c < 0x20 || c == 0x7f) return null;
            }
        }
        return directory ? body + "/" : body;
    }
}
