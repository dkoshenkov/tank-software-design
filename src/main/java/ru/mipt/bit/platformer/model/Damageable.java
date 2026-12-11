package ru.mipt.bit.platformer.model;

public interface Damageable extends TilePosition {
    void takeDamage(int damage);
    boolean isDestroyed();
}
