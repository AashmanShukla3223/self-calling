package com.parallax.selfcalling.util;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Groups the PDUs of one {@code SMS_RECEIVED} broadcast by sender, so a
 * concatenated message is logged and answered once instead of once per part.
 *
 * <p>Pure Java (no Android imports), unit-tested on the JVM. PDU order is kept
 * per sender, and senders keep their first-seen order.
 */
public final class SmsPartAssembler {

    private final LinkedHashMap<String, StringBuilder> bySender = new LinkedHashMap<>();

    /** Adds one PDU body; returns false when the sender is missing. */
    public boolean add(String sender, String body) {
        if (sender == null || sender.isEmpty()) return false;
        StringBuilder sb = bySender.get(sender);
        if (sb == null) {
            sb = new StringBuilder();
            bySender.put(sender, sb);
        }
        if (body != null) sb.append(body);
        return true;
    }

    /** Reassembled messages in first-seen sender order. */
    public Map<String, String> messages() {
        LinkedHashMap<String, String> out = new LinkedHashMap<>(bySender.size());
        for (Map.Entry<String, StringBuilder> e : bySender.entrySet()) {
            out.put(e.getKey(), e.getValue().toString());
        }
        return Collections.unmodifiableMap(out);
    }

    public void clear() {
        bySender.clear();
    }
}
