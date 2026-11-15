package ru.mipt.bit.platformer.app;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.GridPoint2;
import org.junit.Test;
import ru.mipt.bit.platformer.model.MotionState;
import ru.mipt.bit.platformer.model.TilePosition;
import ru.mipt.bit.platformer.model.bullet.Bullet;
import ru.mipt.bit.platformer.model.obstacle.Tree;
import ru.mipt.bit.platformer.model.tank.Direction;
import ru.mipt.bit.platformer.model.tank.Tank;
import ru.mipt.bit.platformer.rendering.HealthBarDecorator;
import ru.mipt.bit.platformer.rendering.ObjectView;
import ru.mipt.bit.platformer.rendering.ObstacleRenderer;
import ru.mipt.bit.platformer.rendering.TankRenderer;
import ru.mipt.bit.platformer.rendering.TilePositioning;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.IOException;

import static org.junit.Assert.*;

public class SceneGraphicsBuilderTest {
    @Test public void createsTankViewFromMotionState() {
        MotionState tank = new MotionState() {
            public GridPoint2 getTileCoordinates() { return new GridPoint2(0, 0); }
            public GridPoint2 getDestinationTileCoordinates() { return new GridPoint2(1, 0); }
            public float getMovementProgress() { return 0.5f; }
            public float getRotationDegrees() { return 0f; }
        };
        assertTrue(viewFor(tank) instanceof TankRenderer);
    }

    @Test public void wrapsTankViewWithHealthBar() {
        assertTrue(viewFor(new Tank(0, 0)) instanceof HealthBarDecorator);
    }

    @Test public void createsStaticViewsForTreesAndBullets() {
        assertTrue(viewFor(new Tree(2, 0)) instanceof ObstacleRenderer);
        Bullet bullet = new Bullet(new Tank(0, 0), new GridPoint2(1, 0), Direction.RIGHT, 1);
        assertTrue(viewFor(bullet) instanceof ObstacleRenderer);
    }

    private ObjectView viewFor(TilePosition object) {
        return SceneGraphicsBuilder.createView(object, new TextureRegion(), new TextureRegion(),
                new TextureRegion(), new TextureRegion(), new TilePositioning(32, 32), () -> true);
    }

    @Test public void playerAndEnemySpritesHaveMatchingSizesAndDistinctArmorColors() throws IOException {
        BufferedImage player = ImageIO.read(getClass().getResource("/images/tank_blue.png"));
        BufferedImage enemy = ImageIO.read(getClass().getResource("/images/tank_red.png"));
        assertEquals(player.getWidth(), enemy.getWidth());
        assertEquals(player.getHeight(), enemy.getHeight());

        int x = player.getWidth() / 2;
        int y = player.getHeight() / 2;
        Color playerArmor = new Color(player.getRGB(x, y));
        Color enemyArmor = new Color(enemy.getRGB(x, y));
        assertTrue(playerArmor.getBlue() > playerArmor.getRed());
        assertTrue(enemyArmor.getRed() > enemyArmor.getBlue());
    }
}
