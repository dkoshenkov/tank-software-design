package ru.mipt.bit.platformer.model;

import com.badlogic.gdx.math.GridPoint2;

/**
 * Контракт чтения движения в доменной модели.
 * Графический адаптер использует исходную и целевую клетки,
 * прогресс и угол поворота для отрисовки танка.
 */
public interface MotionState extends TilePosition {
    GridPoint2 getDestinationTileCoordinates();
    float getMovementProgress();
    float getRotationDegrees();
}
