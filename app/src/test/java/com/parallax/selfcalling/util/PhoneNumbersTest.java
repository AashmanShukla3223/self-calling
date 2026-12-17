package com.parallax.selfcalling.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Regression tests for sender-number normalisation and matching. */
public class PhoneNumbersTest {

    @Test
    public void normalizeKeepsDialableCharacters() {
        assertEquals("+15551234567", PhoneNumbers.normalize("+1 (555) 123-4567"));
        assertEquals("*123#", PhoneNumbers.normalize("*123#"));
    }

    @Test
    public void normalizeConvertsInternationalPrefix() {
        assertEquals("+919876543210", PhoneNumbers.normalize("0091 98765 43210"));
        // Too short to be an international prefix: keep it untouched.
        assertEquals("0012", PhoneNumbers.normalize("0012"));
    }

    @Test
    public void normalizeDropsExtensions() {
        assertEquals("+15551234567", PhoneNumbers.normalize("+1 555 123 4567;ext=89"));
        assertEquals("+15551234567", PhoneNumbers.normalize("+1 555 123 4567;extension=89"));
    }

    @Test
    public void normalizeRejectsTextWithoutDigits() {
        assertEquals("", PhoneNumbers.normalize("AMAZON"));
        assertEquals("", PhoneNumbers.normalize(""));
        assertEquals("", PhoneNumbers.normalize(null));
    }

    @Test
    public void matchesNationalAndInternationalForms() {
        assertTrue(PhoneNumbers.matches("+91 98765 43210", "9876543210"));
        assertTrue(PhoneNumbers.matches("9876543210", "+919876543210"));
    }

    @Test
    public void matchesTrunkPrefixedForm() {
        assertTrue(PhoneNumbers.matches("09876543210", "+91 98765 43210"));
    }

    @Test
    public void matchesExactShortCode() {
        assertTrue(PhoneNumbers.matches("57575", "57575"));
        assertFalse(PhoneNumbers.matches("57575", "57576"));
    }

    @Test
    public void doesNotMatchDifferentSubscribers() {
        assertFalse(PhoneNumbers.matches("9876543210", "1234567890"));
        assertFalse(PhoneNumbers.matches("5551234", "5551235"));
        assertFalse(PhoneNumbers.matches("", "+15551234567"));
    }

    @Test
    public void requiresAtLeastSevenDigitsForSuffixMatch() {
        // 6-digit suffix is too weak to identify a subscriber.
        assertFalse(PhoneNumbers.matches("1234567890", "456789"));
        assertTrue(PhoneNumbers.matches("1234567890", "4567890"));
    }

    @Test
    public void digitsStripsFormattingAndSymbols() {
        assertEquals("15551234567", PhoneNumbers.digits("+1 (555) 123-4567"));
        assertEquals("123", PhoneNumbers.digits("*123#"));
        assertEquals("", PhoneNumbers.digits(null));
    }

    @Test
    public void matchesRequiresADigitOnBothSides() {
        assertFalse(PhoneNumbers.matches("AMAZON", "AMAZON"));
        assertFalse(PhoneNumbers.matches(null, "+15551234567"));
    }

    @Test
    public void matchesSameSubscriberWithDifferentCountryCodeOrTrunkPrefix() {
        assertTrue(PhoneNumbers.matches("+44 7700 900123", "07700900123"));
    }
}
