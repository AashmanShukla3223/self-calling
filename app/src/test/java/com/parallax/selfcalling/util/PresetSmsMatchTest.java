package com.parallax.selfcalling.util;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Regression tests for the per-preset SMS auto-reply decision. */
public class PresetSmsMatchTest {

    private static Preset preset(String message, String keyword) {
        return new Preset("Contact", "1234567890", Preset.VOICE_MIC, null, null,
                false, message, keyword);
    }

    @Test
    public void emptyKeywordMatchesEveryMessage() {
        Preset p = preset("Away right now", "");
        assertTrue(p.smsKeywordMatches("anything at all"));
        assertTrue(p.smsKeywordMatches(""));
    }

    @Test
    public void whitespaceKeywordMatchesEveryMessage() {
        assertTrue(preset("Away", "   ").smsKeywordMatches("hello"));
    }

    @Test
    public void keywordIsACaseInsensitiveSubstring() {
        Preset p = preset("On my way", "busy");
        assertTrue(p.smsKeywordMatches("I am BUSY now"));
        assertTrue(p.smsKeywordMatches("busy"));
        assertFalse(p.smsKeywordMatches("I am free"));
    }

    @Test
    public void autoReplyEnabledOnlyWithANonEmptyMessage() {
        assertFalse(preset(null, "").smsAutoReplyEnabled());
        assertFalse(preset("", "").smsAutoReplyEnabled());
        assertTrue(preset("hi", "").smsAutoReplyEnabled());
    }
}
