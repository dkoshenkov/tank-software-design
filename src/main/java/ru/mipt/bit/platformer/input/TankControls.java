package ru.mipt.bit.platformer.input;

import java.util.List;

public final class TankControls {
    private final List<TankControlStrategy> strategies;

    public TankControls(List<TankControlStrategy> strategies) {
        this.strategies = List.copyOf(strategies);
    }

    public void controlTanks() {
        for (TankControlStrategy strategy : strategies) {
            strategy.controlTank();
        }
    }
}
