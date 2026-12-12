package ru.mipt.bit.platformer.input.ai;

import ru.mipt.bit.platformer.input.TankControlStrategy;

import java.util.List;
import java.util.Random;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

public final class RandomTankController implements TankControlStrategy {
    private final BooleanSupplier isBlocked;
    private final List<Runnable> commands;
    private final Random random;
    private final Consumer<Runnable> submit;

    public RandomTankController(BooleanSupplier isBlocked, List<Runnable> commands, Random random) {
        this(isBlocked, commands, random, Runnable::run);
    }

    public RandomTankController(BooleanSupplier isBlocked, List<Runnable> commands, Random random,
                                Consumer<Runnable> submit) {
        if (commands.isEmpty()) {
            throw new IllegalArgumentException("At least one command is required");
        }
        this.isBlocked = isBlocked;
        this.commands = List.copyOf(commands);
        this.random = random;
        this.submit = submit;
    }

    @Override
    public void controlTank() {
        if (!isBlocked.getAsBoolean()) {
            submit.accept(commands.get(random.nextInt(commands.size())));
        }
    }
}
