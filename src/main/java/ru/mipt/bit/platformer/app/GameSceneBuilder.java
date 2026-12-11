package ru.mipt.bit.platformer.app;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.GridPoint2;
import com.badlogic.gdx.utils.Disposable;

import ru.mipt.bit.platformer.input.TankControlStrategy;
import ru.mipt.bit.platformer.input.TankControls;
import ru.mipt.bit.platformer.input.ai.RandomTankController;
import ru.mipt.bit.platformer.input.command.MoveCommand;
import ru.mipt.bit.platformer.input.command.ShootCommand;
import ru.mipt.bit.platformer.input.command.ToggleHealthBarsCommand;
import ru.mipt.bit.platformer.input.keyboard.KeyboardController;
import ru.mipt.bit.platformer.input.keyboard.TankKeyboardController;
import ru.mipt.bit.platformer.level.LevelGenerator;
import ru.mipt.bit.platformer.model.level.LevelBounds;
import ru.mipt.bit.platformer.model.level.LevelLayout;
import ru.mipt.bit.platformer.model.obstacle.Tree;
import ru.mipt.bit.platformer.model.tank.Direction;
import ru.mipt.bit.platformer.model.tank.Tank;
import ru.mipt.bit.platformer.model.tank.TankDefaults;
import ru.mipt.bit.platformer.model.tank.TankStateResolver;
import ru.mipt.bit.platformer.rendering.GameWorldRenderer;
import ru.mipt.bit.platformer.world.CombatSystem;
import ru.mipt.bit.platformer.world.GameWorld;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Random;

import static com.badlogic.gdx.Input.Keys.L;

/**
 * Точка сборки сцены на границе Application и Infrastructure.
 * Получает карту через {@link LevelGenerator}, создаёт контроллеры
 * и подписывает {@link GameWorldRenderer} на события мира.
 * Напрямую использует {@link Input}, {@link GridPoint2} и {@link Disposable} из libGDX.
 */
public final class GameSceneBuilder {
    private static final int RANDOM_TANK_COUNT = 3;

    private final LevelGenerator levelGenerator;
    private final TankStateResolver stateResolver;

    public GameSceneBuilder(LevelGenerator levelGenerator) {
        this(levelGenerator, TankDefaults.BY_HEALTH);
    }

    /**
     * Собирает сцену с выбранным правилом состояния танков.
     * @param levelGenerator генератор карты и начальной позиции игрока
     * @param stateResolver общее правило выбора состояния для игрока и компьютерных танков
     */
    public GameSceneBuilder(LevelGenerator levelGenerator, TankStateResolver stateResolver) {
        this.levelGenerator = levelGenerator;
        this.stateResolver = Objects.requireNonNull(stateResolver);
    }

    public GameSession build(Input input) {
        List<Disposable> ownedResources = new ArrayList<>();
        try {
            return assembleScene(input, ownedResources);
        } catch (RuntimeException | Error failure) {
            disposeFailedScene(ownedResources, failure);
            throw failure;
        }
    }

    private GameSession assembleScene(Input input, List<Disposable> ownedResources) {
        LevelLayout layout = levelGenerator.generate();
        Random random = new Random();

        Tank player = createPlayer(layout);
        List<Tank> computerTanks = spawnComputerTanks(layout, random);

        ToggleHealthBarsCommand toggleHealthBars = new ToggleHealthBarsCommand();
        GameWorld world = createWorld(layout);
        GameWorldRenderer worldRenderer = attachRenderer(world, layout, player, ownedResources, toggleHealthBars);
        populateWorld(world, layout, player, computerTanks);

        TankControls controls = createTankControls(input, player, computerTanks, world, random);
        Runnable inputHandler = createInputHandler(input, controls, toggleHealthBars);
        return new GameSession(world, inputHandler, worldRenderer::render, ownedResources);
    }

    private GameWorld createWorld(LevelLayout layout) {
        GameWorld world = new GameWorld(new LevelBounds(layout.getWidth(), layout.getHeight()));
        new CombatSystem(world);
        return world;
    }

    private GameWorldRenderer attachRenderer(GameWorld world, LevelLayout layout, Tank player,
                                             List<Disposable> ownedResources, ToggleHealthBarsCommand toggleHealthBars) {
        GameWorldRenderer renderer = new SceneGraphicsBuilder()
                .build(layout, player, ownedResources, toggleHealthBars::isVisible);
        world.addListener(renderer);
        return renderer;
    }

    public static TankControls createTankControls(Input input, Tank player, List<Tank> computerTanks,
                                                  GameWorld world, Random random) {
        List<TankControlStrategy> strategies = new ArrayList<>();
        strategies.add(TankKeyboardController.withCommands(input,
                direction -> new MoveCommand(player, direction, world::canMoveTo),
                new ShootCommand(player, world::add)));
        for (Tank tank : computerTanks) {
            List<Runnable> commands = new ArrayList<>();
            for (Direction direction : Direction.values()) {
                commands.add(new MoveCommand(tank, direction, world::canMoveTo));
            }
            commands.add(new ShootCommand(tank, world::add));
            strategies.add(new RandomTankController(() -> tank.isDestroyed() || tank.isMoving(),
                    commands, random, world::getElapsedSeconds));
        }
        return new TankControls(strategies);
    }

    Tank createPlayer(LevelLayout layout) {
        GridPoint2 position = layout.getPlayerPosition();
        return new Tank(position.x, position.y, stateResolver);
    }

    List<Tank> spawnComputerTanks(LevelLayout layout, Random random) {
        List<GridPoint2> positions = new RandomSpawnPositions().select(layout, RANDOM_TANK_COUNT, random);
        List<Tank> tanks = new ArrayList<>();
        for (GridPoint2 position : positions) {
            tanks.add(new Tank(position.x, position.y, stateResolver));
        }
        return tanks;
    }

    private void populateWorld(GameWorld world, LevelLayout layout, Tank player, List<Tank> computerTanks) {
        for (GridPoint2 position : layout.getTreePositions()) {
            world.add(new Tree(position.x, position.y));
        }
        world.add(player);
        computerTanks.forEach(world::add);
    }

    static Runnable createInputHandler(Input input, TankControls controls, ToggleHealthBarsCommand toggleHealthBars) {
        KeyboardController keyboard = new KeyboardController();
        keyboard.bindJustPressed(toggleHealthBars, L);
        return () -> {
            keyboard.handleInput(input, controls::submit);
            controls.controlTanks();
        };
    }

    private void disposeFailedScene(List<Disposable> resources, Throwable failure) {
        while (!resources.isEmpty()) {
            try {
                resources.remove(resources.size() - 1).dispose();
            } catch (RuntimeException | Error disposeFailure) {
                failure.addSuppressed(disposeFailure);
            }
        }
    }
}
