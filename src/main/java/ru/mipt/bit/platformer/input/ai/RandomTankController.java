package ru.mipt.bit.platformer.input.ai;

import ru.mipt.bit.platformer.input.TankControlStrategy;

import java.util.List;
import java.util.Random;
import java.util.function.BooleanSupplier;

public final class RandomTankController implements TankControlStrategy {
    private final BooleanSupplier isMoving;
    private final List<Runnable> commands;
    private final Random random;

    public RandomTankController(BooleanSupplier isMoving, List<Runnable> commands, Random random) {
        if (commands.isEmpty()) {
            throw new IllegalArgumentException("At least one command is required");
        }
        this.isMoving = isMoving;
        this.commands = List.copyOf(commands);
        this.random = random;
    }

    @Override
    public void controlTank() {
        if (!isMoving.getAsBoolean()) {
            commands.get(random.nextInt(commands.size())).run();
        }
    }
}
