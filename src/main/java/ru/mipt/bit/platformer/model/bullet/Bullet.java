package ru.mipt.bit.platformer.model.bullet;

import com.badlogic.gdx.math.GridPoint2;

import ru.mipt.bit.platformer.model.TileBlocker;
import ru.mipt.bit.platformer.model.TilePosition;
import ru.mipt.bit.platformer.model.tank.Direction;

public final class Bullet implements TilePosition {
    private static final double SECONDS_PER_TILE = 0.1;
    private final TileBlocker owner;
    private final Direction direction;
    private final int damage;
    private final GridPoint2 position;
    private double elapsed;

    public Bullet(TileBlocker owner, GridPoint2 position, Direction direction, int damage) {
        if (damage <= 0) {
            throw new IllegalArgumentException("Bullet damage must be positive");
        }
        this.owner = owner;
        this.position = new GridPoint2(position);
        this.direction = direction;
        this.damage = damage;
    }

    public void update(double deltaSeconds) {
        if (!Double.isFinite(deltaSeconds) || deltaSeconds < 0f) {
            throw new IllegalArgumentException("Delta must be finite and nonnegative");
        }
        elapsed += deltaSeconds;
        while (elapsed >= SECONDS_PER_TILE) {
            elapsed -= SECONDS_PER_TILE;
            position.set(direction.getAdjacentTileCoordinates(position));
        }
    }

    public double secondsUntilNextTile() {
        return SECONDS_PER_TILE - elapsed;
    }

    public boolean isOwnedBy(TileBlocker obstacle) {
        return owner == obstacle;
    }

    public int getDamage() {
        return damage;
    }

    @Override
    public GridPoint2 getTileCoordinates() {
        return new GridPoint2(position);
    }
}
