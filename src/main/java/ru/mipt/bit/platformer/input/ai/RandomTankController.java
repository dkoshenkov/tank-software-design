package ru.mipt.bit.platformer.input.ai;

import ru.mipt.bit.platformer.input.TankControlStrategy;

import java.util.List;
import java.util.Random;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleSupplier;

/**
 * Application. Реализует {@link TankControlStrategy} для компьютерного танка.
 * Выбирает из готовых команд.
 * В игровой сессии время поступает из мира, конструктор
 * без источника времени напрямую использует {@link System#nanoTime()}.
 */
public final class RandomTankController implements TankControlStrategy {
    private static final double MIN_DECISION_INTERVAL_SECONDS = 1.2;
    private static final double MAX_DECISION_INTERVAL_SECONDS = 1.8;
    private final BooleanSupplier isBlocked;
    private final List<Runnable> commands;
    private final Random random;
    private final DoubleSupplier timeSeconds;
    private double nextDecisionAt = Double.NEGATIVE_INFINITY;

    public RandomTankController(BooleanSupplier isBlocked, List<Runnable> commands, Random random) {
        this(isBlocked, commands, random, () -> System.nanoTime() / 1_000_000_000.0);
    }

    public RandomTankController(BooleanSupplier isBlocked, List<Runnable> commands, Random random,
                                DoubleSupplier timeSeconds) {
        if (commands.isEmpty()) {
            throw new IllegalArgumentException("At least one command is required");
        }
        this.isBlocked = isBlocked;
        this.commands = List.copyOf(commands);
        this.random = random;
        this.timeSeconds = timeSeconds;
    }

    @Override
    public void collectCommands(Consumer<Runnable> submit) {
        double now = timeSeconds.getAsDouble();
        if (canDecide(now)) {
            scheduleNextDecision(now);
            submit.accept(commands.get(random.nextInt(commands.size())));
        }
    }

    private boolean canDecide(double now) {
        return !isBlocked.getAsBoolean() && now >= nextDecisionAt;
    }

    private void scheduleNextDecision(double now) {
        nextDecisionAt = now + MIN_DECISION_INTERVAL_SECONDS
                + random.nextDouble() * (MAX_DECISION_INTERVAL_SECONDS - MIN_DECISION_INTERVAL_SECONDS);
    }
}
