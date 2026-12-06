package org.dimdev.dimdoors.world;

import static org.junit.Assert.assertTrue;

import java.lang.reflect.Field;

import org.junit.Test;

public class LimboSkyProviderTest {

    private static final int STEP_MS = 10;

    /** Blinks the eye starts in that many milliseconds, watched or not, from the clock at start. */
    private static int blinks(LimboSkyProvider eye, long start, int ms, boolean watched) {
        int count = 0;
        boolean wasOpen = true;
        for (long now = start; now < start + ms; now += STEP_MS) {
            eye.blink(now, watched);
            boolean isOpen = eye.openness() >= 1;
            if (wasOpen && !isOpen) count++;
            wasOpen = isOpen;
        }
        return count;
    }

    @Test
    public void blinksAsBeforeWhenUnwatched() {
        // A blink every 4 to 14 seconds
        int count = blinks(new LimboSkyProvider(), 0, 120_000, false);
        assertTrue("unwatched blinks in 2 minutes: " + count, count >= 8 && count <= 30);
    }

    @Test
    public void seldomBlinksWhileWatched() {
        // About one due blink in five happens while watched
        int count = blinks(new LimboSkyProvider(), 0, 600_000, true);
        assertTrue("watched blinks in 10 minutes: " + count, count > 0 && count < 30);
    }

    @Test
    public void blinksSoonAfterTheWatcherLooksAway() throws Exception {
        Field held = LimboSkyProvider.class.getDeclaredField("blinkHeld");
        held.setAccessible(true);
        for (int trial = 0; trial < 50; trial++) {
            LimboSkyProvider eye = new LimboSkyProvider();
            long now = 0;
            while (!held.getBoolean(eye)) {
                eye.blink(now, true);
                now += STEP_MS;
                assertTrue("never held a blink", now < 600_000);
            }
            long lookedAway = now;
            do {
                eye.blink(now, false);
                now += STEP_MS;
            } while (eye.openness() >= 1);
            long after = now - STEP_MS - lookedAway;
            assertTrue("held blink came " + after + " ms after looking away", after >= 300 && after <= 1500 + STEP_MS);
        }
    }
}
