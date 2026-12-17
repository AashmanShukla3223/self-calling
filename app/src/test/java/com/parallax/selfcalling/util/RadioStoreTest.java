package com.parallax.selfcalling.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.parallax.selfcalling.testutil.FakeContext;

import org.json.JSONArray;
import org.junit.Before;
import org.junit.Test;

/** Regression tests for FM station storage: defaults, tuning order, corruption. */
public class RadioStoreTest {

    private FakeContext ctx;

    @Before
    public void setUp() {
        ctx = new FakeContext();
    }

    private static RadioStation station(String id, String name) {
        RadioStation s = new RadioStation();
        s.setId(id);
        s.setName(name);
        return s;
    }

    /** Writes an exact station list, bypassing the default-station seeding. */
    private void store(RadioStation... stations) {
        JSONArray arr = new JSONArray();
        for (RadioStation s : stations) {
            arr.put(s.toJson());
        }
        ctx.prefs("selfcall").edit().putString("radio_stations", arr.toString()).apply();
    }

    @Test
    public void createsADefaultStationWhenEmpty() {
        assertEquals(1, RadioStore.stations(ctx).size());
        assertEquals("My Radio", RadioStore.stations(ctx).get(0).getName());
    }

    @Test
    public void savingAStationKeepsTheSeededDefault() {
        RadioStore.saveStation(ctx, station("a", "FM A"));

        assertEquals(2, RadioStore.stations(ctx).size());
        assertEquals("My Radio", RadioStore.stations(ctx).get(0).getName());
        assertEquals("FM A", RadioStore.find(ctx, "a").getName());
        assertNull(RadioStore.find(ctx, "missing"));
        assertNull(RadioStore.find(ctx, null));
    }

    @Test
    public void activeStationFallsBackToTheFirst() {
        store(station("a", "FM A"), station("b", "FM B"));
        RadioStore.setActiveStation(ctx, "missing");
        assertEquals("FM A", RadioStore.activeStation(ctx).getName());
    }

    @Test
    public void nextStationWrapsAround() {
        store(station("a", "FM A"), station("b", "FM B"));
        RadioStore.setActiveStation(ctx, "a");

        assertEquals("FM B", RadioStore.nextStation(ctx).getName());
        assertEquals("FM A", RadioStore.nextStation(ctx).getName());
    }

    @Test
    public void deletingTheActiveStationSelectsAnother() {
        store(station("a", "FM A"), station("b", "FM B"));
        RadioStore.setActiveStation(ctx, "b");

        RadioStore.deleteStation(ctx, "b");

        assertEquals("FM A", RadioStore.activeStation(ctx).getName());
    }

    @Test
    public void deletingTheLastStationRestoresADefault() {
        store(station("a", "FM A"));
        RadioStore.setActiveStation(ctx, "a");

        RadioStore.deleteStation(ctx, "a");

        assertEquals(1, RadioStore.stations(ctx).size());
        assertEquals("My Radio", RadioStore.activeStation(ctx).getName());
    }

    @Test
    public void oneCorruptStationDoesNotDiscardTheOthers() {
        ctx.prefs("selfcall").edit().putString("radio_stations",
                "[" + station("a", "FM A").toJson() + ",42,"
                        + station("b", "FM B").toJson() + "]").apply();

        assertEquals(2, RadioStore.stations(ctx).size());
    }
}
