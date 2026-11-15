package ru.mipt.bit.platformer.input.ai;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.*;

public class RandomTankControllerTest {
    @Test public void runsOnlyTheSelectedCommand() {
        List<String> calls = new ArrayList<>();
        Random random = new Random() {
            @Override
            public int nextInt(int bound) {
                assertEquals(2, bound);
                return 1;
            }
        };
        RandomTankController controller = new RandomTankController(() -> false,
                List.of(() -> calls.add("first"), () -> calls.add("second")), random);

        controller.controlTank();

        assertEquals(List.of("second"), calls);
    }

    @Test public void skipsSelectionWhileMovingAndChoosesAgainOnArrival() {
        List<String> calls = new ArrayList<>();
        AtomicBoolean moving = new AtomicBoolean();
        AtomicInteger seconds = new AtomicInteger();
        Random random = new Random() {
            private int next;

            @Override
            public int nextInt(int bound) {
                return next++;
            }
        };
        RandomTankController controller = new RandomTankController(moving::get,
                List.of(() -> calls.add("first"), () -> calls.add("second")), random, seconds::get);

        controller.controlTank();
        moving.set(true);
        seconds.set(2);
        controller.controlTank();
        assertEquals(List.of("first"), calls);

        moving.set(false);
        controller.controlTank();
        assertEquals(List.of("first", "second"), calls);
    }

    @Test public void rejectsEmptyCommands() {
        assertThrows(IllegalArgumentException.class,
                () -> new RandomTankController(() -> false, List.of(), new Random()));
    }
}
