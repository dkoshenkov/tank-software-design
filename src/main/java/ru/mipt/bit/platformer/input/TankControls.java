package ru.mipt.bit.platformer.input;

import java.util.ArrayList;
import java.util.List;

public final class TankControls {
    private final List<TankControlStrategy> strategies;
    private final List<Runnable> commands;

    public TankControls() {
        this(List.of());
    }

    public TankControls(List<TankControlStrategy> strategies) {
        this(strategies, new ArrayList<>());
    }

    public TankControls(List<TankControlStrategy> strategies, List<Runnable> commands) {
        this.strategies = new ArrayList<>(strategies);
        this.commands = commands;
    }

    public void addStrategy(TankControlStrategy strategy) {
        strategies.add(strategy);
    }

    public void submit(Runnable command) {
        commands.add(command);
    }

    public void controlTanks() {
        commands.clear();
        for (TankControlStrategy strategy : strategies) {
            strategy.controlTank();
        }
        for (Runnable command : commands) {
            command.run();
        }
        commands.clear();
    }
}
