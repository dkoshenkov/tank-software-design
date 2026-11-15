package ru.mipt.bit.platformer.world;

import com.badlogic.gdx.math.GridPoint2;
import org.junit.Test;
import ru.mipt.bit.platformer.app.GameSceneBuilder;
import ru.mipt.bit.platformer.input.TankControls;
import ru.mipt.bit.platformer.input.command.ShootCommand;
import ru.mipt.bit.platformer.input.keyboard.TestInput;
import ru.mipt.bit.platformer.model.Damageable;
import ru.mipt.bit.platformer.model.TilePosition;
import ru.mipt.bit.platformer.model.bullet.Bullet;
import ru.mipt.bit.platformer.model.level.LevelBounds;
import ru.mipt.bit.platformer.model.obstacle.Tree;
import ru.mipt.bit.platformer.model.tank.Direction;
import ru.mipt.bit.platformer.model.tank.Tank;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static com.badlogic.gdx.Input.Keys.SPACE;
import static org.junit.Assert.*;

public class ShootingTest {
    private final GameWorld world = new GameWorld(new LevelBounds(12, 3));
    private final List<TilePosition> visible = new ArrayList<>();

    public ShootingTest() {
        new CombatSystem(world);
        world.addListener(new WorldListener() {
            public void objectAdded(TilePosition object) { visible.add(object); }
            public void objectRemoved(TilePosition object) { assertTrue(visible.remove(object)); }
        });
    }

    @Test public void hitsAndRemovesDamageableObstaclesOtherThanTanks() {
        Tank shooter = new Tank(0, 0, 0.4f, 2, 2);
        FragileTree tree = new FragileTree();
        world.add(shooter);
        world.add(tree);

        shooter.shoot(world::add);
        assertEquals(1, tree.health);
        assertEquals(List.of(shooter, tree), visible);
        assertFalse(world.canMoveTo(tree.getTileCoordinates()));

        shooter.shoot(world::add);
        assertTrue(tree.isDestroyed());
        assertEquals(List.of(shooter), visible);
        assertTrue(world.canMoveTo(tree.getTileCoordinates()));
        world.add(tree);
        assertEquals(List.of(shooter), visible);
    }

    @Test public void removesExternallyDestroyedObstacleOnUpdate() {
        FragileTree tree = new FragileTree();
        world.add(tree);
        tree.takeDamage(3);

        world.update(0f);

        assertTrue(visible.isEmpty());
        assertTrue(world.canMoveTo(tree.getTileCoordinates()));
    }

    @Test public void attachingCombatRemovesDestroyedInitialObstacles() {
        FragileTree tree = new FragileTree();
        tree.takeDamage(3);

        GameWorld scene = new GameWorld(List.of(), new LevelBounds(2, 1), List.of(tree));
        new CombatSystem(scene);

        assertTrue(scene.canMoveTo(tree.getTileCoordinates()));
    }

    private static final class FragileTree extends Tree implements Damageable {
        private int health = 3;

        FragileTree() {
            super(1, 0);
        }

        @Override public void takeDamage(int damage) { health -= damage; }
        @Override public boolean isDestroyed() { return health <= 0; }
    }

    @Test public void simultaneousHitsApplyToDamageableObstaclesOncePerBullet() {
        FragileTree tree = new FragileTree();
        Tank shooter = new Tank(0, 0);
        world.add(tree);
        world.add(new Bullet(shooter, new GridPoint2(0, 0), Direction.RIGHT, 1));
        world.add(new Bullet(shooter, new GridPoint2(2, 0), Direction.LEFT, 2));

        world.update(0.1f);

        assertEquals(0, tree.health);
        assertTrue(visible.isEmpty());
        assertTrue(world.canMoveTo(tree.getTileCoordinates()));
    }

    private Tank oneDamageShooter() {
        return new Tank(0, 0, 0.4f, 2, 1);
    }

    @Test public void simultaneousHitsDealBothAmountsOfDamageInEitherRegistrationOrder() {
        Tank shooter = new Tank(0, 0);
        for (boolean reverseOrder : new boolean[]{false, true}) {
            Tank target = new Tank(2, 1);
            Bullet horizontal = new Bullet(shooter, new GridPoint2(1, 1), Direction.RIGHT, 10);
            Bullet vertical = new Bullet(shooter, new GridPoint2(2, 0), Direction.UP, 30);
            world.add(target);
            world.add(reverseOrder ? vertical : horizontal);
            world.add(reverseOrder ? horizontal : vertical);

            world.update(0.1f);

            assertEquals(60, target.getHealth());
            assertEquals(List.of(target), visible);
            world.remove(target);
        }
    }

    @Test public void simultaneousLethalHitsCannotOverflowOrDestroyTheSameTankTwice() {
        Tank shooter = new Tank(0, 0);
        Tank target = new Tank(2, 1);
        world.add(target);
        world.add(new Bullet(shooter, new GridPoint2(1, 1), Direction.RIGHT, Integer.MAX_VALUE));
        world.add(new Bullet(shooter, new GridPoint2(2, 0), Direction.UP, Integer.MAX_VALUE));

        world.update(0.1f);

        assertEquals(Integer.MIN_VALUE, target.getHealth());
        assertTrue(visible.isEmpty());
        assertTrue(world.canMoveTo(target.getTileCoordinates()));
    }

    @Test public void crossingTheOutgoingShotStopsAnIncomingShotBeforeItReachesTheTank() {
        Tank target = new Tank(3, 1);
        world.add(target);
        target.tryMove(Direction.LEFT, world::canMoveTo);
        target.shoot(world::add);
        world.add(new Bullet(new Tank(0, 1), new GridPoint2(1, 1), Direction.RIGHT, 10));

        world.update(0.1f);

        assertEquals(100, target.getHealth());
        assertEquals(List.of(target), visible);
    }

    @Test public void fourDefaultShotsDestroyAFullHealthTank() {
        Tank player = new Tank(0, 0);
        Tank target = new Tank(6, 0);
        world.add(player);
        world.add(target);
        for (int health : new int[]{70, 40, 10}) {
            player.shoot(world::add);
            world.update(0.51f);
            assertEquals(health, target.getHealth());
            assertTrue(world.contains(target));
        }
        player.shoot(world::add);
        world.update(0.51f);
        assertFalse(world.contains(target));
    }

    @Test public void adjacentHitUsesConfiguredDamageAndDeathRequiresNegativeHealth() {
        Tank shooter = new Tank(0, 0, 0.4f, 2, 2);
        Tank target = new Tank(1, 0, 0.4f, 2);
        world.add(shooter);
        world.add(target);
        new ShootCommand(shooter, world::add).run();
        assertEquals(0, target.getHealth());
        assertEquals(List.of(shooter, target), visible);
        assertFalse(world.canMoveTo(new GridPoint2(1, 0)));
        shooter.shoot(world::add);
        assertTrue(target.isDestroyed());
        assertEquals(List.of(shooter), visible);
        assertTrue(world.canMoveTo(new GridPoint2(1, 0)));
        target.tryMove(Direction.UP, world::canMoveTo);
        target.shoot(world::add);
        assertFalse(target.isMoving());
        assertEquals(List.of(shooter), visible);
    }

    @Test public void largeDeltaChecksEveryCellAndStopsAtFirstObstacle() {
        Tank shooter = oneDamageShooter();
        Tree tree = new Tree(3, 0);
        Tank target = new Tank(5, 0, 0.4f, 2);
        world.add(shooter);
        world.add(tree);
        world.add(target);
        shooter.shoot(world::add);
        world.update(10f);
        assertEquals(List.of(shooter, tree, target), visible);
        assertEquals(2, target.getHealth());
        world.remove(tree);
        shooter.shoot(world::add);
        world.update(10f);
        assertEquals(1, target.getHealth());
        assertEquals(List.of(shooter, target), visible);
    }

    @Test public void bulletsDisappearAtMapEdgesIncludingAtSpawn() {
        Tank shooter = new Tank(11, 0);
        world.add(shooter);
        shooter.shoot(world::add);
        assertEquals(List.of(shooter), visible);
        Bullet bullet = new Bullet(shooter, new GridPoint2(10, 1), Direction.RIGHT, 1);
        world.add(bullet);
        world.update(1f);
        assertEquals(List.of(shooter), visible);
    }

    @Test public void bulletsDestroyEachOtherAtSpawnAndDuringFlight() {
        Tank shooter = new Tank(0, 0);
        Bullet first = new Bullet(shooter, new GridPoint2(2, 1), Direction.RIGHT, 1);
        Bullet second = new Bullet(shooter, new GridPoint2(2, 1), Direction.LEFT, 1);
        world.add(first);
        world.add(second);
        assertTrue(visible.isEmpty());
        world.add(new Bullet(shooter, new GridPoint2(0, 1), Direction.RIGHT, 1));
        world.add(new Bullet(shooter, new GridPoint2(5, 1), Direction.LEFT, 1));
        world.update(0.5f);
        assertTrue(visible.isEmpty());
    }

    @Test public void movingOwnerDoesNotAbsorbItsOwnShot() {
        Tank shooter = oneDamageShooter();
        Tank target = new Tank(2, 0, 0.4f, 2);
        world.add(shooter);
        world.add(target);
        shooter.tryMove(Direction.RIGHT, world::canMoveTo);
        target.tryMove(Direction.LEFT, world::canMoveTo);
        shooter.shoot(world::add);
        assertEquals(3, visible.size());
        world.update(0.1f);
        assertEquals(1, target.getHealth());
        assertEquals(2, shooter.getHealth());
        assertEquals(List.of(shooter, target), visible);
    }

    @Test public void collectsAllCommandsBeforeExecutingAndDeadAiCannotShoot() {
        Tank player = new Tank(0, 0, 0.4f, 2, 3);
        Tank enemy = new Tank(1, 0, 0.4f, 2);
        world.add(player);
        world.add(enemy);
        TestInput input = new TestInput();
        input.justPressed.add(SPACE);
        Random chooseShoot = new Random() {
            @Override public int nextInt(int bound) {
                assertEquals("AI chooses before player's shot executes", 2, enemy.getHealth());
                return bound - 1;
            }
        };
        TankControls controls = GameSceneBuilder.createTankControls(
                input.input, player, List.of(enemy), world, chooseShoot);
        controls.controlTanks();
        assertTrue(enemy.isDestroyed());
        assertEquals(List.of(player), visible);
        input.justPressed.clear();
        controls.controlTanks();
        assertEquals(List.of(player), visible);
    }

    @Test public void randomAiCanShootAndKeyboardFiresOnlyOnPress() {
        Tank player = new Tank(0, 0);
        Tank enemy = new Tank(5, 1);
        world.add(player);
        world.add(enemy);
        TestInput input = new TestInput();
        Random chooseShoot = new Random() {
            @Override public int nextInt(int bound) { return bound - 1; }
        };
        TankControls controls = GameSceneBuilder.createTankControls(
                input.input, player, List.of(enemy), world, chooseShoot);
        input.held.add(SPACE);
        controls.controlTanks();
        assertEquals(3, visible.size());
        assertEquals(new GridPoint2(6, 1), visible.get(2).getTileCoordinates());
        input.justPressed.add(SPACE);
        controls.controlTanks();
        assertEquals(4, visible.size());
        assertEquals(new GridPoint2(1, 0), visible.get(3).getTileCoordinates());
        input.justPressed.clear();
        world.update(2f);
        controls.controlTanks();
        assertEquals(3, visible.size());
        assertEquals(new GridPoint2(6, 1), visible.get(2).getTileCoordinates());
    }

    @Test public void hitDisablesAiShotAlreadyCollectedForThisFrame() {
        Tank player = new Tank(0, 0, 0.4f, 100, 86);
        Tank enemy = new Tank(1, 0);
        world.add(player);
        world.add(enemy);
        TestInput input = new TestInput();
        input.justPressed.add(SPACE);
        Random chooseShoot = new Random() {
            @Override public int nextInt(int bound) { return bound - 1; }
        };

        GameSceneBuilder.createTankControls(
                input.input, player, List.of(enemy), world, chooseShoot).controlTanks();

        assertEquals(14, enemy.getHealth());
        assertEquals(List.of(player, enemy), visible);
    }

    @Test public void bulletsFlyingTogetherDoNotHitEachOthersPreviousPositions() {
        Tank shooter = new Tank(0, 0);
        Bullet first = new Bullet(shooter, new GridPoint2(0, 1), Direction.RIGHT, 1);
        Bullet second = new Bullet(shooter, new GridPoint2(1, 1), Direction.RIGHT, 1);
        world.add(first);
        world.add(second);
        world.update(0.3f);
        assertEquals(List.of(first, second), visible);
        assertEquals(new GridPoint2(3, 1), first.getTileCoordinates());
        assertEquals(new GridPoint2(4, 1), second.getTileCoordinates());
    }

    @Test public void hitsTheReservedDestinationOfAMovingTank() {
        Tank shooter = oneDamageShooter();
        Tank target = new Tank(2, 1, 0.4f, 2);
        world.add(shooter);
        world.add(target);
        target.tryMove(Direction.DOWN, world::canMoveTo);
        shooter.shoot(world::add);
        world.update(0.1f);
        assertEquals(1, target.getHealth());
        assertEquals(List.of(shooter, target), visible);
    }

    @Test public void hitsDepartingTankBeforeItsMovementFinishesWithinOneFrame() {
        float expectedProgress = 0.1f / 0.4f + 0.3f / 0.8f;
        assertDepartingTankAfterShot(0f, 1, expectedProgress, 0.4f);
        assertDepartingTankAfterShot(0f, 1, expectedProgress, 0.1f, 0.1f, 0.1f, 0.1f);
    }

    @Test public void hitsDepartingTankDuringSixteenMillisecondFrame() {
        float expectedProgress = 0.395f / 0.4f + 0.006f / 0.8f;
        assertDepartingTankAfterShot(0.295f, 1, expectedProgress, 0.09f, 0.016f);
        assertDepartingTankAfterShot(0.295f, 1, expectedProgress, 0.09f, 0.01f, 0.006f);
    }

    @Test public void missesTankThatLeavesBeforeTheBulletArrives() {
        assertDepartingTankAfterShot(0.35f, 2, 1f, 0.4f);
        assertDepartingTankAfterShot(0.35f, 2, 1f, 0.1f, 0.1f, 0.1f, 0.1f);
    }

    private void assertDepartingTankAfterShot(float elapsedBeforeShot, int expectedHealth,
                                              float expectedProgress, float... frames) {
        GameWorld scene = new GameWorld(new LevelBounds(12, 3));
        new CombatSystem(scene);
        Tank shooter = oneDamageShooter();
        Tank target = new Tank(2, 0, 0.4f, 2);
        scene.add(shooter);
        scene.add(target);
        target.tryMove(Direction.UP, scene::canMoveTo);
        scene.update(elapsedBeforeShot);
        shooter.shoot(scene::add);
        for (float frame : frames) {
            scene.update(frame);
        }
        assertEquals(expectedHealth, target.getHealth());
        assertEquals(expectedProgress, target.getMovementProgress(), 0.00001f);
        assertEquals(new GridPoint2(2, expectedProgress == 1f ? 1 : 0), target.getTileCoordinates());
    }

    @Test public void lateSubscriptionReplaysObjectsOnceAndCanUnsubscribe() {
        Tree tree = new Tree(0, 0);
        world.add(tree);
        List<TilePosition> added = new ArrayList<>();
        WorldListener listener = new WorldListener() {
            public void objectAdded(TilePosition object) { added.add(object); }
            public void objectRemoved(TilePosition object) { fail("Unsubscribed listener"); }
        };
        world.addListener(listener);
        world.addListener(listener);
        world.add(tree);
        assertEquals(List.of(tree), added);
        world.removeListener(listener);
        world.remove(tree);
        assertTrue(visible.isEmpty());
    }

    @Test public void collisionNotifiesAllListenersOfAdditionBeforeRemoval() {
        List<String> events = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            final int listener = i;
            world.addListener(new WorldListener() {
                public void objectAdded(TilePosition object) { events.add(listener + ":add"); }
                public void objectRemoved(TilePosition object) { events.add(listener + ":remove"); }
            });
        }
        world.add(new Bullet(new Tank(0, 0), new GridPoint2(-1, 0), Direction.LEFT, 1));
        assertEquals(List.of("0:add", "1:add", "0:remove", "1:remove"), events);
    }

    @Test public void destroyedTankIsRejectedAndExternallyDestroyedTankIsRemoved() {
        Tank dead = new Tank(1, 0, 0.4f, 0);
        dead.takeDamage(1);
        world.add(dead);
        assertTrue(visible.isEmpty());
        Tank target = new Tank(2, 0, 0.4f, 0);
        world.add(target);
        target.takeDamage(1);
        world.update(0f);
        assertTrue(visible.isEmpty());
        assertTrue(world.canMoveTo(new GridPoint2(2, 0)));
    }

    @Test public void attachingCombatNormalizesExistingObjects() {
        GameWorld scene = new GameWorld(new LevelBounds(3, 1));
        Tank dead = new Tank(0, 0, 0.4f, 0);
        dead.takeDamage(1);
        Tank target = new Tank(1, 0, 0.4f, 2);
        Bullet bullet = new Bullet(new Tank(0, 0), new GridPoint2(1, 0), Direction.RIGHT, 1);
        scene.add(dead);
        scene.add(target);
        scene.add(bullet);
        List<TilePosition> objects = new ArrayList<>();
        scene.addListener(new WorldListener() {
            public void objectAdded(TilePosition object) { objects.add(object); }
            public void objectRemoved(TilePosition object) { assertTrue(objects.remove(object)); }
        });

        new CombatSystem(scene);

        assertEquals(List.of(target), objects);
        assertEquals(1, target.getHealth());
        assertTrue(scene.canMoveTo(new GridPoint2(0, 0)));
    }

    @Test public void tankRegisteredOnlyAsUpdatableBlocksAndReceivesDamage() {
        Tank target = new Tank(1, 0, 0.4f, 2);
        GameWorld scene = new GameWorld(List.of(target), new LevelBounds(3, 1), List.of());
        new CombatSystem(scene);
        assertFalse(scene.canMoveTo(new GridPoint2(1, 0)));
        oneDamageShooter().shoot(scene::add);
        assertEquals(1, target.getHealth());
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsNonFiniteDelta() { world.update(Float.NaN); }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsNegativeDelta() { world.update(-1f); }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsNonPositiveDamage() {
        new Bullet(new Tank(0, 0), new GridPoint2(1, 0), Direction.RIGHT, 0);
    }
}
