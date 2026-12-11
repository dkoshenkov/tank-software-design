package ru.mipt.bit.platformer.input;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;

public class TankControlsTest {
    @Test public void controlTanksRunsStrategiesInOrder() {
        List<String> calls = new ArrayList<>();
        TankControlStrategy first = () -> calls.add("first");
        TankControlStrategy second = () -> calls.add("second");
        TankControls controls = new TankControls(List.of(first, second));

        controls.controlTanks();
        assertEquals(List.of("first", "second"), calls);
        controls.controlTanks();
        assertEquals(List.of("first", "second", "first", "second"), calls);
    }

    @Test public void keepsOriginalStrategiesWhenCallerChangesTheList() {
        List<String> calls = new ArrayList<>();
        List<TankControlStrategy> strategies = new ArrayList<>();
        strategies.add(() -> calls.add("original"));
        TankControls controls = new TankControls(strategies);

        strategies.clear();
        strategies.add(() -> calls.add("replacement"));
        controls.controlTanks();

        assertEquals(List.of("original"), calls);
    }
}
