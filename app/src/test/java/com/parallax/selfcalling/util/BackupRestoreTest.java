package com.parallax.selfcalling.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.parallax.selfcalling.testutil.FakeSharedPreferences;

import org.junit.Before;
import org.junit.Test;

/**
 * Regression tests for backup import validation: a bad file must never
 * overwrite good data, and a good file must restore everything.
 */
public class BackupRestoreTest {

    private static final String OLD_PRESETS =
            "[{\"name\":\"Old\",\"number\":\"111\"}]";

    private FakeSharedPreferences prefs;

    @Before
    public void setUp() {
        prefs = new FakeSharedPreferences();
        prefs.edit()
                .putString("presets", OLD_PRESETS)
                .putInt("active_preset", 0)
                .putString("radio_stations", "[]")
                .apply();
    }

    private static String backup(String presets, String extra) {
        return "{\"version\":1"
                + (presets == null ? "" : ",\"presets\":" + presets)
                + (extra == null ? "" : "," + extra)
                + "}";
    }

    @Test
    public void validBackupRestoresEverything() {
        String json = backup(
                "[{\"name\":\"A\",\"number\":\"+15551234567\"},{\"name\":\"B\",\"number\":\"222\"}]",
                "\"shortcut_sets\":[{\"id\":7,\"name\":\"Morning\",\"steps\":[]}],"
                        + "\"active_preset\":1,"
                        + "\"radio_stations\":[{\"id\":\"r1\",\"name\":\"FM\"}],"
                        + "\"radio_active_station\":\"r1\"");
        assertTrue(BackupRestore.importInto(prefs, json));
        assertTrue(prefs.getString("presets", "").contains("\"A\""));
        assertTrue(prefs.getString("shortcut_sets", "").contains("Morning"));
        assertEquals(1, prefs.getInt("active_preset", -1));
        assertEquals("r1", prefs.getString("radio_active_station", ""));
        assertTrue(prefs.getString("radio_stations", "").contains("FM"));
    }

    @Test
    public void validBackupReplacesOldPresets() {
        assertTrue(BackupRestore.importInto(prefs,
                backup("[{\"name\":\"New\",\"number\":\"999\"}]", null)));
        assertFalse(prefs.getString("presets", "").contains("Old"));
        assertTrue(prefs.getString("presets", "").contains("New"));
    }

    @Test
    public void malformedJsonIsRejectedWithoutTouchingData() {
        assertFalse(BackupRestore.importInto(prefs, "{truncated"));
        assertFalse(BackupRestore.importInto(prefs, ""));
        assertFalse(BackupRestore.importInto(prefs, "[]"));
        assertEquals(OLD_PRESETS, prefs.getString("presets", ""));
        assertEquals(0, prefs.getInt("active_preset", -1));
    }

    @Test
    public void futureVersionIsRejected() {
        assertFalse(BackupRestore.importInto(prefs,
                "{\"version\":2,\"presets\":[{\"name\":\"A\",\"number\":\"1\"}]}"));
        assertEquals(OLD_PRESETS, prefs.getString("presets", ""));
    }

    @Test
    public void presetWithBlankNameIsRejected() {
        assertFalse(BackupRestore.importInto(prefs,
                backup("[{\"name\":\"  \",\"number\":\"123\"}]", null)));
        assertEquals(OLD_PRESETS, prefs.getString("presets", ""));
    }

    @Test
    public void presetWithoutDigitsIsRejected() {
        assertFalse(BackupRestore.importInto(prefs,
                backup("[{\"name\":\"A\",\"number\":\"abc\"}]", null)));
        assertEquals(OLD_PRESETS, prefs.getString("presets", ""));
    }

    @Test
    public void shortcutSetWithoutIdIsRejected() {
        assertFalse(BackupRestore.importInto(prefs,
                backup(null, "\"shortcut_sets\":[{\"name\":\"No id\"}]")));
    }

    @Test
    public void nonObjectRadioStationIsRejected() {
        assertFalse(BackupRestore.importInto(prefs,
                backup(null, "\"radio_stations\":[42]")));
    }

    @Test
    public void activePresetIsClampedToImportedList() {
        assertTrue(BackupRestore.importInto(prefs, backup(
                "[{\"name\":\"A\",\"number\":\"1\"},{\"name\":\"B\",\"number\":\"2\"}]",
                "\"active_preset\":99")));
        assertEquals(1, prefs.getInt("active_preset", -1));
    }

    @Test
    public void backupWithoutSectionsLeavesDataAlone() {
        assertTrue(BackupRestore.importInto(prefs, "{\"version\":1}"));
        assertEquals(OLD_PRESETS, prefs.getString("presets", ""));
    }

    @Test
    public void exportIncludesStoredSections() {
        String json = BackupRestore.exportFrom(prefs);
        assertTrue(json.contains("presets"));
        assertTrue(json.contains("version"));
        assertTrue(json.contains("Old"));
    }

    @Test
    public void exportedBackupCanBeImportedAgain() {
        assertTrue(BackupRestore.importInto(prefs, BackupRestore.exportFrom(prefs)));
        assertTrue(prefs.getString("presets", "").contains("Old"));
    }

    @Test
    public void exportKeepsGoodSectionsWhenOneStoredValueIsCorrupt() {
        prefs.edit()
                .putString("presets", "{not json")
                .putString("shortcut_sets", "[{\"id\":1,\"name\":\"Kept\",\"steps\":[]}]")
                .putString("radio_stations", "[{\"id\":\"r1\",\"name\":\"FM\"}]")
                .apply();

        String json = BackupRestore.exportFrom(prefs);

        assertFalse("corrupt section must be omitted, not exported empty",
                json.contains("\"presets\""));
        assertTrue(json.contains("Kept"));
        assertTrue(json.contains("r1"));

        // Restoring that backup leaves the corrupt section alone instead of
        // replacing it with an empty list.
        FakeSharedPreferences target = new FakeSharedPreferences();
        target.edit().putString("presets", OLD_PRESETS).apply();
        assertTrue(BackupRestore.importInto(target, json));
        assertEquals(OLD_PRESETS, target.getString("presets", ""));
        assertTrue(target.getString("shortcut_sets", "").contains("Kept"));
    }

    @Test
    public void importFailureIsAtomicAcrossAllSections() {
        prefs.edit()
                .putString("shortcut_sets", "[{\"id\":1,\"name\":\"OldSet\",\"steps\":[]}]")
                .apply();
        assertFalse(BackupRestore.importInto(prefs, backup(
                "[{\"name\":\"A\",\"number\":\"1\"}]",
                "\"shortcut_sets\":[{\"name\":\"No id\"}]")));
        assertEquals(OLD_PRESETS, prefs.getString("presets", ""));
        assertTrue(prefs.getString("shortcut_sets", "").contains("OldSet"));
    }

    @Test
    public void shortcutSetWithNullIdIsRejected() {
        assertFalse(BackupRestore.importInto(prefs,
                backup(null, "\"shortcut_sets\":[{\"id\":null,\"name\":\"X\"}]")));
        assertEquals(OLD_PRESETS, prefs.getString("presets", ""));
    }

    @Test
    public void wrongTypeForActivePresetIsRejectedWithoutWrites() {
        assertFalse(BackupRestore.importInto(prefs,
                "{\"presets\":[{\"name\":\"A\",\"number\":\"1\"}],\"active_preset\":\"first\"}"));
        assertEquals(OLD_PRESETS, prefs.getString("presets", ""));
        assertEquals(0, prefs.getInt("active_preset", -1));
    }

    @Test
    public void legacyBackupWithoutVersionIsAccepted() {
        assertTrue(BackupRestore.importInto(prefs,
                "{\"presets\":[{\"name\":\"Legacy\",\"number\":\"123\"}]}"));
        assertTrue(prefs.getString("presets", "").contains("Legacy"));
    }
}
