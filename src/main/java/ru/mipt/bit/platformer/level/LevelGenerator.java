package ru.mipt.bit.platformer.level;

import ru.mipt.bit.platformer.model.level.LevelLayout;

/**
 * Application. Выходной порт получения карты при сборке сцены. {@link FileLevelGenerator}
 * читает файл через libGDX, {@link RandomLevelGenerator} строит карту в памяти.
 * Оба возвращают доменный объект {@link LevelLayout}.
 */
public interface LevelGenerator {
    LevelLayout generate();
}
