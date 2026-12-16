package com.parallax.selfcalling.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;

/** Regression tests for collision-free naming of recordings and imported audio. */
public class UniqueNamesTest {

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    @Test
    public void keepsTheNameWhenItIsFree() {
        assertEquals("a.wav", UniqueNames.uniqueFile(tmp.getRoot(), "a.wav").getName());
    }

    @Test
    public void suffixesBeforeTheExtensionWhenTaken() throws Exception {
        tmp.newFile("a.wav");
        assertEquals("a_1.wav", UniqueNames.uniqueFile(tmp.getRoot(), "a.wav").getName());
        tmp.newFile("a_1.wav");
        assertEquals("a_2.wav", UniqueNames.uniqueFile(tmp.getRoot(), "a.wav").getName());
    }

    @Test
    public void handlesNamesWithoutExtension() throws Exception {
        tmp.newFile("capture");
        assertEquals("capture_1", UniqueNames.uniqueFile(tmp.getRoot(), "capture").getName());
    }

    @Test
    public void neverReturnsAnExistingFile() throws Exception {
        for (int i = 0; i < 5; i++) {
            File f = UniqueNames.uniqueFile(tmp.getRoot(), "r.m4a");
            assertFalse(f.exists());
            assertTrue(f.createNewFile());
        }
        assertEquals(5, tmp.getRoot().listFiles().length);
    }
}
