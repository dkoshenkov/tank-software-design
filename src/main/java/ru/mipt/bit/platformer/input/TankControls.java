package ru.mipt.bit.platformer.input;

import java.util.ArrayList;
import java.util.List;

/**
 * Application. Собирает команды всех стратегий до начала выполнения.
 * Команды движения и выстрела обращаются к доменной модели напрямую.
 */
public final class TankControls {
    private final List<TankControlStrategy> strategies;
    private final List<Runnable> commands = new ArrayList<>();

    public TankControls() {
        this(List.of());
    }

    public TankControls(List<TankControlStrategy> strategies) {
        this.strategies = new ArrayList<>(strategies);
    }

    public void addStrategy(TankControlStrategy strategy) {
        strategies.add(strategy);
    }

    /**
     * Вход для команд, переданных извне,
     * например для переключения индикаторов здоровья.
     * Команды, поступившие во время обработки кадра, ждут следующего вызова.
     * @param command команда для следующего вызова {@link #controlTanks()}
     */
    public void submit(Runnable command) {
        commands.add(command);
    }

    /**
     * Опрашивает все стратегии через {@link TankControlStrategy#collectCommands}.
     * Затем выполняет очередь на начало кадра и команды стратегий в порядке сбора.
     */
    public void controlTanks() {
        List<Runnable> frameCommands = new ArrayList<>(commands);
        commands.clear();
        collectCommands(frameCommands);
        executeCommands(frameCommands);
    }

    private void collectCommands(List<Runnable> frameCommands) {
        for (TankControlStrategy strategy : strategies) {
            strategy.collectCommands(frameCommands::add);
        }
    }

    private void executeCommands(List<Runnable> frameCommands) {
        for (Runnable command : frameCommands) {
            command.run();
        }
    }
}
