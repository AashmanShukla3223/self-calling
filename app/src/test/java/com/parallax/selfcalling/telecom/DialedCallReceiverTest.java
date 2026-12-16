package com.parallax.selfcalling.telecom;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Regression tests for which dialed numbers may be re-routed through the app. */
public class DialedCallReceiverTest {

    @Test
    public void ordinaryNumbersAreDialable() {
        assertTrue(DialedCallReceiver.isDialable("5551234"));
        assertTrue(DialedCallReceiver.isDialable("+91 98765 43210"));
        assertTrue(DialedCallReceiver.isDialable("+1-555-123-4567"));
        assertTrue(DialedCallReceiver.isDialable("123,456"));
    }

    @Test
    public void serviceCodesAreNotDialable() {
        assertFalse(DialedCallReceiver.isDialable("*123#"));
        assertFalse(DialedCallReceiver.isDialable("#123"));
        assertFalse(DialedCallReceiver.isDialable("*#06#"));
    }

    @Test
    public void veryShortCodesAreNeverRerouted() {
        // Emergency numbers are short in every locale; leave them to the platform.
        assertFalse(DialedCallReceiver.isDialable("911"));
        assertFalse(DialedCallReceiver.isDialable("112"));
        assertFalse(DialedCallReceiver.isDialable("12"));
        assertTrue(DialedCallReceiver.isDialable("1122"));
    }

    @Test
    public void sipAddressesAndTextAreNotDialable() {
        assertFalse(DialedCallReceiver.isDialable("1234@host"));
        assertFalse(DialedCallReceiver.isDialable("AMAZON"));
        assertFalse(DialedCallReceiver.isDialable(""));
        assertFalse(DialedCallReceiver.isDialable(null));
    }
}
