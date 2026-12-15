package com.parallax.selfcalling.util;

/**
 * Pure bookkeeping for the per-part results of a multipart SMS.
 *
 * <p>A state is a compact string with one character per part: {@code 0} pending,
 * {@code 1} succeeded, {@code 2} failed. Every method is pure (returns a new state),
 * so the aggregation is unit-testable; {@link com.parallax.selfcalling.sms.SmsStatusReceiver}
 * persists the state between callbacks.
 */
public final class SmsPartTracker {

    private SmsPartTracker() {
    }

    /** Records the result of one part; a failure for a part is final. */
    public static String record(String state, int index, int count, boolean ok) {
        if (count <= 0 || index < 0 || index >= count) return state;
        char[] chars = new char[count];
        java.util.Arrays.fill(chars, '0');
        if (state != null) {
            int n = Math.min(state.length(), count);
            for (int i = 0; i < n; i++) {
                char c = state.charAt(i);
                if (c == '0' || c == '1' || c == '2') chars[i] = c;
            }
        }
        char result = ok ? '1' : '2';
        if (chars[index] != '2') chars[index] = result;
        return new String(chars);
    }

    /** Whether every part has reported a result. */
    public static boolean isComplete(String state) {
        if (state == null || state.isEmpty()) return false;
        for (int i = 0; i < state.length(); i++) {
            if (state.charAt(i) == '0') return false;
        }
        return true;
    }

    /** Whether every part succeeded (implies {@link #isComplete(String)}). */
    public static boolean isSuccess(String state) {
        if (!isComplete(state)) return false;
        for (int i = 0; i < state.length(); i++) {
            if (state.charAt(i) != '1') return false;
        }
        return true;
    }

    /** Whether any part has already failed. */
    public static boolean hasFailure(String state) {
        if (state == null) return false;
        return state.indexOf('2') >= 0;
    }
}
