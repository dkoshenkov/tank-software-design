package ru.mipt.bit.platformer.app;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.GridPoint2;
import org.junit.Test;
import ru.mipt.bit.platformer.model.MotionState;
import ru.mipt.bit.platformer.model.TilePosition;
import ru.mipt.bit.platformer.rendering.ObjectView;
import ru.mipt.bit.platformer.rendering.ObstacleRenderer;
import ru.mipt.bit.platformer.rendering.TankRenderer;
import ru.mipt.bit.platformer.rendering.TilePositioning;

import java.util.List;

import static org.junit.Assert.*;

public class SceneGraphicsBuilderTest {
    @Test public void createsTankViewsBeforeObstacleViewsUsingOnlyModelInterfaces() {
        MotionState tank = new MotionState() {
            public GridPoint2 getTileCoordinates() { return new GridPoint2(0, 0); }
            public GridPoint2 getDestinationTileCoordinates() { return new GridPoint2(1, 0); }
            public float getMovementProgress() { return 0.5f; }
            public float getRotationDegrees() { return 0f; }
        };
        TilePosition tree = () -> new GridPoint2(2, 0);

        List<ObjectView> views = SceneGraphicsBuilder.createViews(List.of(tank), List.of(tree),
                new TilePositioning(32, 32), new TextureRegion(), new TextureRegion());

        assertEquals(2, views.size());
        assertTrue(views.get(0) instanceof TankRenderer);
        assertTrue(views.get(1) instanceof ObstacleRenderer);
    }
}
