package ru.mipt.bit.platformer.model.tank;

/**
 * Состояние танка в доменной модели.
 * {@link Tank} делегирует ему расчёт движения и решение о выстреле.
 * Активное состояние выбирает {@link TankStateResolver}.
 */
public interface TankState {
    /**
     * Рассчитывает приращение прогресса движения.
     * @param deltaSeconds прошедшее время в секундах
     * @param baseMoveDurationSeconds базовое время перехода между клетками в секундах
     * @return доля пути, пройденная за интервал, до ограничения прогресса в {@link Tank}
     */
    float movementIncrement(float deltaSeconds, float baseMoveDurationSeconds);

    /**
     * Разрешает или пропускает выстрел в зависимости от состояния.
     * @param fire действие, которое нужно вызвать один раз при разрешённом выстреле
     */
    void shoot(Runnable fire);
}
