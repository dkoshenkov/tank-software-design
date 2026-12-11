package ru.mipt.bit.platformer.input;

import java.util.function.Consumer;

/**
 * Application. Выходной порт для опроса источника команд.
 * {@link TankControls} вызывает стратегию и передаёт ей приёмник команд текущего кадра.
 */
public interface TankControlStrategy {
    /**
     * Передаёт выбранные команды вызывающему коду,
     * который определяет момент их выполнения.
     * @param submit приёмник команд текущего опроса
     */
    void collectCommands(Consumer<Runnable> submit);

    /** Выполняет команды сразу при автономном вызове стратегии. */
    default void controlTank() {
        collectCommands(Runnable::run);
    }
}
