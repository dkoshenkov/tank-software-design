package ru.mipt.bit.platformer.model.tank;

/** Доменное правило выбора активного состояния танка. */
@FunctionalInterface
public interface TankStateResolver {
    /**
     * Стратегия может учитывать здоровье и внешние условия, например действие бонуса.
     * Танк запрашивает состояние перед записью здоровья, при обновлении движения и при выстреле.
     * Повторный вызов не должен расходовать эффект или менять состояние игры.
     *
     * @param health текущее или проверяемое значение здоровья
     * @param maxHealth начальное здоровье
     * @return активное состояние, отличное от {@code null}
     */
    TankState resolve(int health, int maxHealth);
}
