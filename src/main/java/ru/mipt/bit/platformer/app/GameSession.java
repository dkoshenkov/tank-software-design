package ru.mipt.bit.platformer.app;

import com.badlogic.gdx.utils.Disposable;
import ru.mipt.bit.platformer.world.GameWorld;

import java.util.ArrayList;
import java.util.List;

/**
 * Application. Сессия вызывает {@link GameWorld#update(float)} напрямую,
 * а управление и отрисовку получает от {@link GameSceneBuilder} в виде {@link Runnable}.
 * Для освобождения ресурсов использует {@link Disposable} из libGDX.
 */
public final class GameSession implements Disposable {
    private final GameWorld world;
    private final Runnable updateControls;
    private final Runnable renderScene;
    private final List<Disposable> ownedResources;

    /**
     * @param world игровой мир
     * @param updateControls опрос источников ввода и выполнение команд текущего кадра
     * @param renderScene вызов графического адаптера после обновления мира
     * @param ownedResources ресурсы, которые сессия освобождает при закрытии
     */
    GameSession(GameWorld world, Runnable updateControls,
                Runnable renderScene, List<Disposable> ownedResources) {
        this.world = world;
        this.updateControls = updateControls;
        this.renderScene = renderScene;
        this.ownedResources = new ArrayList<>(ownedResources);
    }

    /**
     * Входной порт приложения. Адаптер игрового цикла вызывает его один раз за кадр.
     * Сессия обрабатывает команды, обновляет мир и запрашивает отрисовку.
     * @param deltaSeconds сколько секунд прошло с прошлого кадра
     */
    public void renderFrame(float deltaSeconds) {
        updateControls.run();
        world.update(deltaSeconds);
        renderScene.run();
    }

    @Override
    public void dispose() {
        while (!ownedResources.isEmpty()) {
            Disposable resource = ownedResources.remove(ownedResources.size() - 1);
            resource.dispose();
        }
    }
}
