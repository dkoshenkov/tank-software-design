package ru.mipt.bit.platformer.model.tank;

/** Начальные параметры танка и стандартное правило выбора состояния. */
public final class TankDefaults {
    static final float MOVE_DURATION_SECONDS = 0.4f;
    static final int HEALTH = 100;
    static final int BULLET_DAMAGE = 30;

    /** Определяет состояние по доле оставшегося здоровья. */
    public static final TankStateResolver BY_HEALTH = DamageState::forHealth;

    private TankDefaults() {
    }
}
