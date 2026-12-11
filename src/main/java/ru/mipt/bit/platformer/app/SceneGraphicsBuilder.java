package ru.mipt.bit.platformer.app;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.maps.tiled.TiledMapTileLayer;
import com.badlogic.gdx.utils.Disposable;

import ru.mipt.bit.platformer.assets.LevelMapAssets;
import ru.mipt.bit.platformer.model.MotionState;
import ru.mipt.bit.platformer.model.TilePosition;
import ru.mipt.bit.platformer.model.level.LevelLayout;
import ru.mipt.bit.platformer.rendering.GameWorldRenderer;
import ru.mipt.bit.platformer.rendering.LevelMapRenderer;
import ru.mipt.bit.platformer.rendering.ObjectView;
import ru.mipt.bit.platformer.rendering.ObstacleRenderer;
import ru.mipt.bit.platformer.rendering.TankRenderer;
import ru.mipt.bit.platformer.rendering.TilePositioning;

import java.util.ArrayList;
import java.util.List;

public final class SceneGraphicsBuilder {
    public GameWorldRenderer build(LevelLayout layout, List<? extends MotionState> tanks,
                                   List<? extends TilePosition> trees, List<Disposable> ownedResources) {
        LevelMapAssets assets = new LevelMapAssets("level.tmx", layout.getWidth(), layout.getHeight());
        ownedResources.add(assets);
        TilePositioning positioning = createTilePositioning(assets);
        Batch batch = new SpriteBatch();
        ownedResources.add(batch);
        TextureRegion tankTexture = loadTexture("images/tank_blue.png", ownedResources);
        TextureRegion treeTexture = loadTexture("images/greenTree.png", ownedResources);
        List<ObjectView> views = createViews(tanks, trees, positioning, tankTexture, treeTexture);
        LevelMapRenderer mapRenderer = new LevelMapRenderer(batch, assets);
        ownedResources.add(mapRenderer);
        return new GameWorldRenderer(batch, mapRenderer::render, views);
    }

    private TilePositioning createTilePositioning(LevelMapAssets assets) {
        TiledMapTileLayer groundLayer = assets.getGroundLayer();
        return new TilePositioning(groundLayer.getTileWidth(), groundLayer.getTileHeight());
    }

    static List<ObjectView> createViews(List<? extends MotionState> tanks, List<? extends TilePosition> trees,
                                        TilePositioning positioning, TextureRegion tankTexture,
                                        TextureRegion treeTexture) {
        List<ObjectView> views = new ArrayList<>(tanks.size() + trees.size());
        for (MotionState tank : tanks) {
            views.add(new TankRenderer(tank, tankTexture, positioning));
        }
        for (TilePosition tree : trees) {
            views.add(new ObstacleRenderer(tree, treeTexture, positioning));
        }
        return views;
    }

    private TextureRegion loadTexture(String path, List<Disposable> ownedResources) {
        Texture texture = new Texture(path);
        ownedResources.add(texture);
        return new TextureRegion(texture);
    }
}
