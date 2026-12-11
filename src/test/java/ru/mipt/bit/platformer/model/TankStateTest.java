package ru.mipt.bit.platformer.model;

import org.junit.Test;
import ru.mipt.bit.platformer.model.bullet.Bullet;
import ru.mipt.bit.platformer.model.tank.Direction;
import ru.mipt.bit.platformer.model.tank.Tank;
import ru.mipt.bit.platformer.model.tank.TankDefaults;
import ru.mipt.bit.platformer.model.tank.TankState;
import ru.mipt.bit.platformer.model.tank.TankStateResolver;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.Assert.*;

public class TankStateTest {
    private static final TankState STOPPED = new TankState() {
        @Override public float movementIncrement(float deltaSeconds, float baseMoveDurationSeconds) {
            return 0f;
        }

        @Override public void shoot(Runnable fire) {
        }
    };

    private static final TankState BOOSTED = new TankState() {
        @Override public float movementIncrement(float deltaSeconds, float baseMoveDurationSeconds) {
            return 2f * deltaSeconds / baseMoveDurationSeconds;
        }

        @Override public void shoot(Runnable fire) {
            fire.run();
        }
    };

    @Test public void usesExternalStatesAtCreationAndAfterDamage() {
        Tank tank = new Tank(0, 0, 1f, 80, 10, (health, maxHealth) -> {
            assertEquals(80, maxHealth);
            return health == 79 ? BOOSTED : STOPPED;
        });
        List<Bullet> shots = new ArrayList<>();
        tank.tryMove(Direction.RIGHT, tile -> true);
        tank.update(0.25f);
        assertEquals(0f, tank.getMovementProgress(), 0f);
        tank.shoot(shots::add);
        assertTrue(shots.isEmpty());

        tank.takeDamage(1);
        tank.update(0.25f);
        assertEquals(0.5f, tank.getMovementProgress(), 0f);
        tank.shoot(shots::add);
        assertEquals(1, shots.size());

        tank.takeDamage(1);
        tank.update(0.25f);
        assertEquals(0.5f, tank.getMovementProgress(), 0f);
        tank.shoot(shots::add);
        assertEquals(1, shots.size());
    }

    @Test public void boostChangesMovementMidStepAndExpiresAtCurrentHealth() {
        AtomicBoolean boostActive = new AtomicBoolean();
        TankStateResolver resolver = (health, maxHealth) ->
                boostActive.get() ? BOOSTED : TankDefaults.BY_HEALTH.resolve(health, maxHealth);
        Tank tank = new Tank(0, 0, 1f, 100, 10, resolver);
        tank.tryMove(Direction.RIGHT, tile -> true);
        tank.update(0.125f);

        boostActive.set(true);
        tank.update(0.125f);
        assertEquals(0.375f, tank.getMovementProgress(), 0f);
        assertEquals(100, tank.getHealth());

        tank.takeDamage(40);
        tank.update(0.125f);
        assertEquals(0.625f, tank.getMovementProgress(), 0f);

        boostActive.set(false);
        tank.update(0.125f);
        assertEquals(0.6875f, tank.getMovementProgress(), 0f);
        assertEquals(60, tank.getHealth());
    }

    @Test public void resolverCanChangeShootingWithoutAHealthChange() {
        AtomicBoolean frozen = new AtomicBoolean(true);
        Tank tank = new Tank(0, 0, 1f, 100, 10,
                (health, maxHealth) -> frozen.get() ? STOPPED : BOOSTED);
        List<Bullet> shots = new ArrayList<>();

        tank.shoot(shots::add);
        assertTrue(shots.isEmpty());

        frozen.set(false);
        tank.shoot(shots::add);
        assertEquals(1, shots.size());

        frozen.set(true);
        tank.shoot(shots::add);
        assertEquals(1, shots.size());
        assertEquals(100, tank.getHealth());
    }

    @Test public void invalidStateCannotLeaveHealthAndBehaviorOutOfSync() {
        Tank tank = new Tank(0, 0, 1f, 80, 10, (health, maxHealth) -> health == 80 ? STOPPED : null);
        assertThrows(NullPointerException.class, () -> tank.takeDamage(1));
        assertEquals(80, tank.getHealth());
        tank.shoot(bullet -> fail("Previous state must remain active"));
    }
}
