package ru.mipt.bit.platformer.rendering;

import com.badlogic.gdx.graphics.g2d.Batch;

/**
 * Infrastructure. Внутренний контракт графического адаптера.
 * {@link GameWorldRenderer} передаёт представлению объекта
 * {@link Batch} из libGDX. Домен этот интерфейс не использует.
 */
public interface ObjectView {
    void render(Batch batch);
}
