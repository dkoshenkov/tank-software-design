package ru.mipt.bit.platformer.app;

import com.badlogic.gdx.math.GridPoint2;
import org.junit.Test;
import ru.mipt.bit.platformer.input.TankControls;
import ru.mipt.bit.platformer.input.keyboard.TestInput;
import ru.mipt.bit.platformer.model.level.LevelBounds;
import ru.mipt.bit.platformer.model.level.LevelLayout;
import ru.mipt.bit.platformer.model.obstacle.Tree;
import ru.mipt.bit.platformer.model.tank.Direction;
import ru.mipt.bit.platformer.model.tank.Tank;
import ru.mipt.bit.platformer.model.tank.TankDefaults;
import ru.mipt.bit.platformer.model.tank.TankStateResolver;
import ru.mipt.bit.platformer.world.GameWorld;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static com.badlogic.gdx.Input.Keys.RIGHT;
import static com.badlogic.gdx.Input.Keys.UP;
import static org.junit.Assert.*;

public class GameSceneBuilderTest {
    @Test public void appliesCustomStateRuleToPlayerAndComputerTanks() {
        LevelLayout layout = new LevelLayout(3, 1, new GridPoint2(0, 0), List.of());
        TankStateResolver alwaysHeavy = (health, maxHealth) -> TankDefaults.BY_HEALTH.resolve(0, maxHealth);
        GameSceneBuilder builder = new GameSceneBuilder(() -> layout, alwaysHeavy);

        Tank player = builder.createPlayer(layout);
        List<Tank> computers = builder.spawnComputerTanks(layout, new Random(0));

        assertEquals(100, player.getHealth());
        player.shoot(bullet -> fail("Player ignored the custom state"));
        assertEquals(2, computers.size());
        for (Tank computer : computers) {
            assertEquals(100, computer.getHealth());
            computer.shoot(bullet -> fail("Computer ignored the custom state"));
        }
    }

    @Test public void createsOneComputerTankPerAvailablePositionOnSmallMap() {
        LevelLayout layout = new LevelLayout(3, 1, new GridPoint2(0, 0), List.of());

        List<Tank> tanks = new GameSceneBuilder(() -> layout).spawnComputerTanks(layout, new Random(0));

        assertEquals(2, tanks.size());
        assertEquals(Set.of(new GridPoint2(1, 0), new GridPoint2(2, 0)),
                Set.of(tanks.get(0).getTileCoordinates(), tanks.get(1).getTileCoordinates()));
    }

    @Test public void playerMovesFirstAndAiWaitsUntilContestedCellIsReleased() {
        Tank player = new Tank(0, 0);
        Tank computer = new Tank(2, 0);
        GameWorld world = new GameWorld(List.of(player, computer),
                new LevelBounds(3, 2), List.of(player, computer));
        TestInput input = new TestInput();
        TankControls controls = GameSceneBuilder.createTankControls(
                input.input, player, List.of(computer), world, alwaysChoose(Direction.LEFT));

        input.held.add(RIGHT);
        controls.controlTanks();
        assertEquals(new GridPoint2(1, 0), player.getDestinationTileCoordinates());
        assertFalse(computer.isMoving());
        world.update(2f);

        input.held.clear();
        input.held.add(UP);
        controls.controlTanks();
        assertEquals(new GridPoint2(1, 1), player.getDestinationTileCoordinates());
        assertFalse(computer.isMoving());
        world.update(2f);

        input.held.clear();
        controls.controlTanks();
        world.update(0.4f);
        assertEquals(new GridPoint2(1, 1), player.getTileCoordinates());
        assertEquals(new GridPoint2(1, 0), computer.getTileCoordinates());
    }

    @Test public void keyboardControlsPlayerAndEachComputerGetsItsOwnCommands() {
        Tank player = new Tank(1, 0);
        Tank first = new Tank(0, 1);
        Tank second = new Tank(3, 1);
        GameWorld world = new GameWorld(List.of(player, first, second), new LevelBounds(4, 2),
                List.of(player, first, second));
        TestInput input = new TestInput();
        TankControls controls = GameSceneBuilder.createTankControls(
                input.input, player, List.of(first, second), world, alwaysChoose(Direction.DOWN));

        input.held.add(RIGHT);
        controls.controlTanks();
        world.update(0.2f);
        controls.controlTanks();
        assertEquals(new GridPoint2(0, 1), first.getTileCoordinates());
        assertEquals(new GridPoint2(0, 0), first.getDestinationTileCoordinates());
        world.update(0.2f);

        assertEquals(new GridPoint2(2, 0), player.getTileCoordinates());
        assertEquals(new GridPoint2(0, 0), first.getTileCoordinates());
        assertEquals(new GridPoint2(3, 0), second.getTileCoordinates());
    }

    @Test public void movingComputerSkipsSelectionEvenWhenPlayerIsIdle() {
        Tank player = new Tank(0, 0);
        Tank computer = new Tank(1, 0);
        GameWorld world = new GameWorld(List.of(player, computer), new LevelBounds(3, 1),
                List.of(player, computer));
        Random random = new Random() {
            @Override
            public int nextInt(int bound) {
                throw new AssertionError("Moving tank must not select a command");
            }
        };
        TankControls controls = GameSceneBuilder.createTankControls(
                new TestInput().input, player, List.of(computer), world, random);

        computer.tryMove(Direction.RIGHT, world::canMoveTo);
        assertTrue(computer.isMoving());
        controls.controlTanks();
    }

    @Test public void aiPausesOnTheNewTileBeforeIssuingAnotherMove() {
        Tank player = new Tank(3, 0);
        Tank computer = new Tank(0, 0);
        GameWorld world = new GameWorld(List.of(player, computer), new LevelBounds(4, 1),
                List.of(player, computer));
        TankControls controls = GameSceneBuilder.createTankControls(
                new TestInput().input, player, List.of(computer), world, alwaysChoose(Direction.RIGHT));

        controls.controlTanks();
        world.update(0.2f);
        controls.controlTanks();
        assertEquals(new GridPoint2(1, 0), computer.getDestinationTileCoordinates());
        assertEquals(0.5f, computer.getMovementProgress(), 0f);
        world.update(0.2f);
        controls.controlTanks();
        assertFalse(computer.isMoving());
        world.update(0.79f);
        controls.controlTanks();
        assertEquals(new GridPoint2(1, 0), computer.getTileCoordinates());
        assertFalse(computer.isMoving());
        world.update(0.62f);
        controls.controlTanks();
        assertEquals(new GridPoint2(2, 0), computer.getDestinationTileCoordinates());
    }

    @Test public void aiRespectsObstaclesAndMapEdges() {
        Tank tank = new Tank(0, 0);
        Tank player = new Tank(2, 0);
        GameWorld world = new GameWorld(List.of(player, tank), new LevelBounds(3, 1),
                List.of(player, tank, new Tree(1, 0)));
        TankControls controls = GameSceneBuilder.createTankControls(
                new TestInput().input, player, List.of(tank), world, new Random(42));
        for (int i = 0; i < 100; i++) {
            controls.controlTanks();
            world.update(0.4f);
            assertEquals(new GridPoint2(0, 0), tank.getTileCoordinates());
            assertFalse(tank.isMoving());
        }
    }

    @Test public void multipleAiTanksKeepCellsExclusiveOverManyFrames() {
        Tank player = new Tank(1, 1);
        List<Tank> computers = List.of(new Tank(0, 0), new Tank(2, 0), new Tank(1, 2));
        List<Tank> tanks = new ArrayList<>(computers);
        tanks.add(player);
        GameWorld world = new GameWorld(new ArrayList<>(tanks), new LevelBounds(3, 3),
                new ArrayList<>(tanks));
        TankControls controls = GameSceneBuilder.createTankControls(
                new TestInput().input, player, computers, world, new Random(1));
        boolean moved = false;
        for (int frame = 0; frame < 500; frame++) {
            controls.controlTanks();
            for (Tank tank : tanks) {
                if (tank.isDestroyed()) {
                    continue;
                }
                moved |= tank.isMoving();
                for (Tank other : tanks) {
                    if (tank != other && !other.isDestroyed()) {
                        assertFalse(other.occupiesTile(tank.getTileCoordinates()));
                        assertFalse(other.occupiesTile(tank.getDestinationTileCoordinates()));
                    }
                }
                GridPoint2 target = tank.getDestinationTileCoordinates();
                assertTrue(target.x >= 0 && target.x < 3 && target.y >= 0 && target.y < 3);
            }
            world.update(0.1f);
        }
        assertTrue(moved);
    }

    private static Random alwaysChoose(Direction direction) {
        return new Random() {
            @Override
            public int nextInt(int bound) {
                assertEquals(Direction.values().length + 1, bound);
                return direction.ordinal();
            }
        };
    }
}
