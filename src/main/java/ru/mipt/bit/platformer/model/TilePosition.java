package ru.mipt.bit.platformer.model;

import com.badlogic.gdx.math.GridPoint2;

/**
 * Интерфейс чтения позиции в доменной модели.
 * Мир и представления получают координаты клетки
 * в типе {@link GridPoint2} из libGDX.
 */
public interface TilePosition {
    GridPoint2 getTileCoordinates();
}
