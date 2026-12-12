package ru.mipt.bit.platformer.input;

import org.junit.Test;
import ru.mipt.bit.platformer.input.ai.RandomTankController;
import ru.mipt.bit.platformer.input.command.MoveCommand;
import ru.mipt.bit.platformer.input.keyboard.TankKeyboardController;
import ru.mipt.bit.platformer.input.keyboard.TestInput;
import ru.mipt.bit.platformer.model.bullet.Bullet;
import ru.mipt.bit.platformer.model.tank.Direction;
import ru.mipt.bit.platformer.model.tank.Tank;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicBoolean;

import static com.badlogic.gdx.Input.Keys.RIGHT;
import static com.badlogic.gdx.Input.Keys.SPACE;
import static org.junit.Assert.*;

public class TankControlsTest {
    @Test public void controlTanksRunsStrategiesInOrder() {
        List<String> calls = new ArrayList<>();
        TankControlStrategy first = submit -> calls.add("first");
        TankControlStrategy second = submit -> calls.add("second");
        TankControls controls = new TankControls(List.of(first, second));

        controls.controlTanks();
        assertEquals(List.of("first", "second"), calls);
        controls.controlTanks();
        assertEquals(List.of("first", "second", "first", "second"), calls);
    }

    @Test public void keepsOriginalStrategiesWhenCallerChangesTheList() {
        List<String> calls = new ArrayList<>();
        List<TankControlStrategy> strategies = new ArrayList<>();
        strategies.add(submit -> calls.add("original"));
        TankControls controls = new TankControls(strategies);

        strategies.clear();
        strategies.add(submit -> calls.add("replacement"));
        controls.controlTanks();

        assertEquals(List.of("original"), calls);
    }

    @Test public void customStrategiesCollectBeforeCommandsExecute() {
        TankControls controls = new TankControls();
        List<String> events = new ArrayList<>();
        controls.addStrategy(submit -> {
            events.add("collect first");
            submit.accept(() -> events.add("execute first"));
        });
        controls.addStrategy(submit -> {
            events.add("collect second");
            submit.accept(() -> events.add("execute second"));
        });

        controls.controlTanks();
        assertEquals(List.of("collect first", "collect second", "execute first", "execute second"), events);
    }

    @Test public void keyboardAndShortFormAiDeferTheirActionsUntilEveryStrategyHasChosen() {
        Tank player = new Tank(0, 0);
        Tank enemy = new Tank(0, 1);
        List<Bullet> shots = new ArrayList<>();
        TestInput input = new TestInput();
        input.held.add(RIGHT);
        input.justPressed.add(SPACE);
        TankControls controls = new TankControls();
        controls.addStrategy(new TankKeyboardController(input.input,
                direction -> player.tryMove(direction, tile -> true), () -> player.shoot(shots::add)));
        controls.addStrategy(new RandomTankController(enemy::isMoving,
                List.of(new MoveCommand(enemy, Direction.RIGHT, tile -> true)), new Random(1)));
        controls.addStrategy(submit -> {
            assertFalse(player.isMoving());
            assertFalse(enemy.isMoving());
            assertTrue(shots.isEmpty());
        });

        controls.controlTanks();

        assertTrue(player.isMoving());
        assertTrue(enemy.isMoving());
        assertEquals(1, shots.size());
    }

    @Test public void submissionsBeforeAndDuringAFrameRunOnceInTheirRespectiveFrames() {
        List<String> events = new ArrayList<>();
        TankControls controls = new TankControls();
        controls.submit(() -> {
            events.add("before frame");
            controls.submit(() -> events.add("next frame"));
        });
        controls.addStrategy(submit -> {
            events.add("collect");
            submit.accept(() -> events.add("execute"));
        });

        controls.controlTanks();
        assertEquals(List.of("collect", "before frame", "execute"), events);
        events.clear();
        controls.controlTanks();
        assertEquals(List.of("collect", "next frame", "execute"), events);
    }

    @Test public void failedSelectionDoesNotReplayPartialCommandsOnTheNextFrame() {
        TankControls controls = new TankControls();
        List<String> executed = new ArrayList<>();
        AtomicBoolean firstPoll = new AtomicBoolean(true);
        IllegalStateException failure = new IllegalStateException("Input unavailable");
        controls.addStrategy(submit -> submit.accept(() -> executed.add("move")));
        controls.addStrategy(submit -> {
            if (firstPoll.getAndSet(false)) {
                throw failure;
            }
        });

        assertSame(failure, assertThrows(IllegalStateException.class, controls::controlTanks));
        assertTrue(executed.isEmpty());
        controls.controlTanks();
        assertEquals(List.of("move"), executed);
    }
}
