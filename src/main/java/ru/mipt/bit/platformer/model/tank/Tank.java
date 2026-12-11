package ru.mipt.bit.platformer.model.tank;

import com.badlogic.gdx.math.GridPoint2;

import ru.mipt.bit.platformer.model.Damageable;
import ru.mipt.bit.platformer.model.MotionState;
import ru.mipt.bit.platformer.model.TileBlocker;
import ru.mipt.bit.platformer.model.Updatable;
import ru.mipt.bit.platformer.model.bullet.Bullet;

import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Predicate;

import static com.badlogic.gdx.math.MathUtils.clamp;

/**
 * Domain. Хранит состояние танка и применяет правила движения и получения урона.
 * Использует {@link GridPoint2} и {@code MathUtils.clamp} из libGDX.
 */
public class Tank implements Updatable, MotionState, TileBlocker, Damageable {
    private static final float MOVEMENT_START = 0f;
    private static final float MOVEMENT_COMPLETE = 1f;

    private int health;
    private final int maxHealth;
    private final TankStateResolver stateResolver;
    private final int bulletDamage;
    private final GridPoint2 tileCoordinates;
    private final GridPoint2 destinationTileCoordinates;
    private final float moveDurationSeconds;
    private float movementProgress = MOVEMENT_COMPLETE;
    private Direction direction = Direction.RIGHT;

    public Tank(int tileX, int tileY) {
        this(tileX, tileY, TankDefaults.MOVE_DURATION_SECONDS);
    }

    public Tank(int tileX, int tileY, TankStateResolver stateResolver) {
        this(tileX, tileY, TankDefaults.MOVE_DURATION_SECONDS, TankDefaults.HEALTH,
                TankDefaults.BULLET_DAMAGE, stateResolver);
    }

    public Tank(int tileX, int tileY, float moveDurationSeconds) {
        this(tileX, tileY, moveDurationSeconds, TankDefaults.HEALTH);
    }

    public Tank(int tileX, int tileY, float moveDurationSeconds, int health) {
        this(tileX, tileY, moveDurationSeconds, health, TankDefaults.BULLET_DAMAGE);
    }

    public Tank(int tileX, int tileY, float moveDurationSeconds, int health, int bulletDamage) {
        this(tileX, tileY, moveDurationSeconds, health, bulletDamage, TankDefaults.BY_HEALTH);
    }

    /**
     * Создаёт танк с заданным правилом выбора состояния.
     * Конструкторы без явного правила используют {@link TankDefaults#BY_HEALTH}.
     *
     * @param tileX начальная координата по горизонтали
     * @param tileY начальная координата по вертикали
     * @param moveDurationSeconds базовое время перехода на соседнюю клетку в секундах
     * @param health начальное и максимальное здоровье
     * @param bulletDamage урон одного попадания
     * @param stateResolver правило выбора активного состояния
     */
    public Tank(int tileX, int tileY, float moveDurationSeconds, int health, int bulletDamage,
                TankStateResolver stateResolver) {
        validateParameters(moveDurationSeconds, health, bulletDamage);
        this.bulletDamage = bulletDamage;
        this.maxHealth = health;
        this.stateResolver = Objects.requireNonNull(stateResolver);
        setHealth(health);
        tileCoordinates = new GridPoint2(tileX, tileY);
        destinationTileCoordinates = new GridPoint2(tileCoordinates);
        this.moveDurationSeconds = moveDurationSeconds;
    }

    private static void validateParameters(float moveDurationSeconds, int health, int bulletDamage) {
        if (bulletDamage <= 0) {
            throw new IllegalArgumentException("Bullet damage must be positive");
        }
        if (health < 0) {
            throw new IllegalArgumentException("Initial health must not be negative");
        }
        if (!Float.isFinite(moveDurationSeconds) || moveDurationSeconds <= 0f) {
            throw new IllegalArgumentException("Movement duration must be positive and finite");
        }
    }

    private TankState resolveState(int health) {
        return Objects.requireNonNull(stateResolver.resolve(health, maxHealth), "Missing tank state");
    }

    public void tryMove(Direction direction, Predicate<GridPoint2> canMoveTo) {
        if (isDestroyed() || isMoving()) {
            return;
        }
        this.direction = direction;
        GridPoint2 nextTileCoordinates = direction.getAdjacentTileCoordinates(tileCoordinates);
        if (canMoveTo.test(nextTileCoordinates)) {
            destinationTileCoordinates.set(nextTileCoordinates);
            movementProgress = MOVEMENT_START;
        }
    }

    public void shoot(Consumer<Bullet> registerBullet) {
        if (!isDestroyed()) {
            resolveState(health).shoot(() -> registerBullet.accept(new Bullet(this,
                    direction.getAdjacentTileCoordinates(tileCoordinates), direction, bulletDamage)));
        }
    }

    @Override
    public void takeDamage(int damage) {
        setHealth(healthAfterDamage(damage));
    }

    private void setHealth(int newHealth) {
        // Проверяем новое значение до записи, чтобы при ошибке сохранить прежнее здоровье.
        resolveState(newHealth);
        health = newHealth;
    }

    private int healthAfterDamage(int damage) {
        if (damage <= 0) {
            throw new IllegalArgumentException("Damage must be positive");
        }
        long remainingHealth = (long) health - damage;
        return (int) Math.max(Integer.MIN_VALUE, remainingHealth);
    }

    public int getHealth() {
        return health;
    }

    public int getMaxHealth() {
        return maxHealth;
    }

    @Override
    public boolean isDestroyed() {
        return health < 0;
    }

    @Override
    public void update(float deltaSeconds) {
        float increment = resolveState(health).movementIncrement(deltaSeconds, moveDurationSeconds);
        movementProgress = clamp(movementProgress + increment, MOVEMENT_START, MOVEMENT_COMPLETE);
        if (!isMoving()) {
            tileCoordinates.set(destinationTileCoordinates);
        }
    }

    public boolean isMoving() {
        return movementProgress < MOVEMENT_COMPLETE;
    }

    @Override
    public boolean occupiesTile(GridPoint2 tileCoordinates) {
        return this.tileCoordinates.equals(tileCoordinates)
                || destinationTileCoordinates.equals(tileCoordinates);
    }

    @Override
    public GridPoint2 getTileCoordinates() {
        return new GridPoint2(tileCoordinates);
    }

    @Override
    public GridPoint2 getDestinationTileCoordinates() {
        return new GridPoint2(destinationTileCoordinates);
    }

    @Override
    public float getMovementProgress() {
        return movementProgress;
    }

    @Override
    public float getRotationDegrees() {
        return direction.getRotationDegrees();
    }
}
