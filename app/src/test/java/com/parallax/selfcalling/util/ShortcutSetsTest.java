package com.parallax.selfcalling.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.parallax.selfcalling.testutil.FakeContext;

import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Regression tests for shortcut-set persistence and its corruption tolerance. */
public class ShortcutSetsTest {

    private FakeContext ctx;

    @Before
    public void setUp() {
        ctx = new FakeContext();
    }

    private static ShortcutStep step(String type, String text, int delay) {
        return new ShortcutStep(new Preset("Contact", "1234567890"),
                delay, type, text, 20, 5);
    }

    private static ShortcutSet set(int id, String name) {
        return new ShortcutSet(id, name, new ArrayList<>());
    }

    @Test
    public void savesAndReloadsEveryStepField() {
        ShortcutSet set = new ShortcutSet(7, "Morning", new ArrayList<>(Arrays.asList(
                step(ShortcutStep.TYPE_CALL, "", 0),
                step(ShortcutStep.TYPE_MESSAGE, "Good morning", 30),
                step(ShortcutStep.TYPE_OUTGOING, "", 60))));
        ShortcutSets.save(ctx, Collections.singletonList(set));

        List<ShortcutSet> all = ShortcutSets.all(ctx);
        assertEquals(1, all.size());
        ShortcutSet r = all.get(0);
        assertEquals(7, r.id);
        assertEquals("Morning", r.name);
        assertEquals(3, r.steps.size());
        assertEquals(ShortcutStep.TYPE_MESSAGE, r.steps.get(1).type);
        assertEquals("Good morning", r.steps.get(1).messageText);
        assertEquals(30, r.steps.get(1).delaySec);
        assertEquals(20, r.steps.get(1).ringTimeoutSec);
        assertEquals(5, r.steps.get(1).autoAnswerSec);
        assertEquals("Contact", r.steps.get(1).snapshot.name);
    }

    @Test
    public void getFindsOnlyTheRequestedSet() {
        ShortcutSets.save(ctx, Arrays.asList(
                set(1, "One"), set(2, "Two")));
        assertEquals("Two", ShortcutSets.get(ctx, 2).name);
        assertNull(ShortcutSets.get(ctx, 99));
    }

    @Test
    public void upsertReplacesSameIdAndAppendsNewOnes() {
        ShortcutSets.save(ctx, Collections.singletonList(set(1, "Old")));
        ShortcutSets.upsert(ctx, set(1, "New"));
        ShortcutSets.upsert(ctx, set(2, "Second"));

        List<ShortcutSet> all = ShortcutSets.all(ctx);
        assertEquals(2, all.size());
        assertEquals("New", all.get(0).name);
        assertEquals("Second", all.get(1).name);
    }

    @Test
    public void deleteRemovesOnlyThatSet() {
        ShortcutSets.save(ctx, Arrays.asList(
                set(1, "One"), set(2, "Two")));
        ShortcutSets.delete(ctx, 1);
        assertEquals(1, ShortcutSets.all(ctx).size());
        assertEquals(2, ShortcutSets.all(ctx).get(0).id);
    }

    @Test
    public void nextIdIsPersistentAndIncreases() {
        int first = ShortcutSets.nextId(ctx);
        int second = ShortcutSets.nextId(ctx);
        assertTrue(second > first);
        assertEquals(second + 1, ShortcutSets.nextId(ctx));
    }

    @Test
    public void malformedSetAndStepAreSkipped() {
        ctx.prefs("selfcall").edit().putString("shortcut_sets",
                "[{\"id\":1,\"name\":\"Good\",\"steps\":"
                        + "[{\"snapshot\":{\"name\":\"A\",\"number\":\"1\"}},42]},"
                        + "{\"id\":\"x\",\"name\":\"Bad\"},42]").apply();

        List<ShortcutSet> all = ShortcutSets.all(ctx);
        assertEquals(1, all.size());
        assertEquals("Good", all.get(0).name);
        assertEquals(1, all.get(0).steps.size());
    }
}
