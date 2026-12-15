package com.parallax.selfcalling.util;

/**
 * Phone-number normalisation and comparison.
 *
 * <p>Pure Java (no Android imports) so it can be unit-tested on the JVM. The rules mirror
 * what the app stores for presets: keep digits plus {@code + * #}, drop extensions and
 * formatting, and treat a leading {@code 00} as an international {@code +} prefix.
 */
public final class PhoneNumbers {

    /** Shortest suffix that still counts as the same subscriber number. */
    private static final int MIN_SUFFIX_MATCH = 7;

    private static final java.util.regex.Pattern EXTENSION =
            java.util.regex.Pattern.compile("(?i)(?:;ext\\.?=|;extension=)\\s*\\d+");
    private static final java.util.regex.Pattern INVALID_CHARS =
            java.util.regex.Pattern.compile("[^0-9+*#]");

    private PhoneNumbers() {
    }

    /** Keeps digits and {@code + * #}; converts a 00-prefixed number to +; "" if no digit. */
    public static String normalize(String raw) {
        if (raw == null) return "";
        String value = raw.trim();
        value = EXTENSION.matcher(value).replaceAll("");
        value = INVALID_CHARS.matcher(value).replaceAll("");
        if (value.startsWith("00") && value.length() >= 8) {
            value = "+" + value.substring(2);
        }
        return hasDigit(value) ? value : "";
    }

    /** Digits only, after normalisation; "" when the input has no digit. */
    public static String digits(String raw) {
        String normalized = normalize(raw);
        StringBuilder sb = new StringBuilder(normalized.length());
        for (int i = 0; i < normalized.length(); i++) {
            char c = normalized.charAt(i);
            if (Character.isDigit(c)) sb.append(c);
        }
        return sb.toString();
    }

    /**
     * Whether two numbers identify the same sender. Exact normalised matches always
     * count; otherwise the digit strings are compared by suffix so national
     * ("9876543210"), trunk-prefixed ("09876543210") and international
     * ("+919876543210") forms of one number match. At least
     * {@link #MIN_SUFFIX_MATCH} digits must agree, so short codes never collide.
     */
    public static boolean matches(String a, String b) {
        String na = normalize(a);
        String nb = normalize(b);
        if (na.isEmpty() || nb.isEmpty()) return false;
        if (na.equals(nb)) return true;

        String da = onlyDigits(na);
        String db = onlyDigits(nb);
        if (suffixMatch(da, db)) return true;

        // Trunk prefixes ("0" before the national number) break a plain suffix
        // comparison; retry without leading zeros.
        String za = stripLeadingZeros(da);
        String zb = stripLeadingZeros(db);
        boolean stripped = !za.equals(da) || !zb.equals(db);
        return stripped && suffixMatch(za, zb);
    }

    private static boolean suffixMatch(String a, String b) {
        int shorter = Math.min(a.length(), b.length());
        if (shorter < MIN_SUFFIX_MATCH) return false;
        return a.endsWith(b) || b.endsWith(a);
    }

    private static String stripLeadingZeros(String digits) {
        int i = 0;
        while (i < digits.length() - 1 && digits.charAt(i) == '0') i++;
        return digits.substring(i);
    }

    private static String onlyDigits(String value) {
        StringBuilder sb = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (Character.isDigit(c)) sb.append(c);
        }
        return sb.toString();
    }

    private static boolean hasDigit(String value) {
        for (int i = 0; i < value.length(); i++) {
            if (Character.isDigit(value.charAt(i))) return true;
        }
        return false;
    }
}
