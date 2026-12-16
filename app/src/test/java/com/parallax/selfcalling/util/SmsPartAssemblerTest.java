package com.parallax.selfcalling.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Map;

/** Regression tests for multipart SMS grouping within one broadcast. */
public class SmsPartAssemblerTest {

    @Test
    public void partsOfOneSenderAreConcatenatedInOrder() {
        SmsPartAssembler a = new SmsPartAssembler();
        assertTrue(a.add("+15551234567", "Hello "));
        assertTrue(a.add("+15551234567", "from "));
        assertTrue(a.add("+15551234567", "the other side"));
        assertEquals("Hello from the other side", a.messages().get("+15551234567"));
    }

    @Test
    public void differentSendersAreKeptSeparate() {
        SmsPartAssembler a = new SmsPartAssembler();
        a.add("111", "first");
        a.add("222", "second");
        a.add("111", " continued");
        Map<String, String> m = a.messages();
        assertEquals(2, m.size());
        assertEquals("first continued", m.get("111"));
        assertEquals("second", m.get("222"));
    }

    @Test
    public void preservesFirstSeenSenderOrder() {
        SmsPartAssembler a = new SmsPartAssembler();
        a.add("222", "b");
        a.add("111", "a");
        StringBuilder order = new StringBuilder();
        for (String sender : a.messages().keySet()) order.append(sender).append(' ');
        assertEquals("222 111 ", order.toString());
    }

    @Test
    public void ignoresMissingSenderAndNullBody() {
        SmsPartAssembler a = new SmsPartAssembler();
        assertFalse(a.add(null, "x"));
        assertFalse(a.add("", "x"));
        assertTrue(a.add("111", null));
        assertEquals("", a.messages().get("111"));
    }

    @Test
    public void clearDropsEverything() {
        SmsPartAssembler a = new SmsPartAssembler();
        a.add("111", "x");
        a.clear();
        assertTrue(a.messages().isEmpty());
    }
}
