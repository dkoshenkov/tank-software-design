package ru.mipt.bit.platformer.input;

import java.util.ArrayList;
import java.util.List;

public final class TankControls {
    private final List<TankControlStrategy> strategies;
    private final List<Runnable> commands;

    public TankControls(List<TankControlStrategy> strategies) {
        this(strategies, new ArrayList<>());
    }

    public TankControls(List<TankControlStrategy> strategies, List<Runnable> commands) {
        this.strategies = List.copyOf(strategies);
        this.commands = commands;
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
