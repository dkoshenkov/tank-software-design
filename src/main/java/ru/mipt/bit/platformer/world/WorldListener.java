package ru.mipt.bit.platformer.world;

import ru.mipt.bit.platformer.model.TilePosition;

/**
 * Выходной порт домена для уведомлений о наполнении мира.
 * При подписке {@link GameWorld} сообщает о существующих
 * объектах, затем передаёт события добавления и удаления.
 * Графический адаптер использует эти события для обновления
 * набора представлений.
 */
public interface WorldListener {
    void objectAdded(TilePosition object);
    void objectRemoved(TilePosition object);
}
