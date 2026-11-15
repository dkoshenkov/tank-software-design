package ru.mipt.bit.platformer.app;

import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.math.GridPoint2;
import org.junit.Test;
import ru.mipt.bit.platformer.level.FileLevelGenerator;
import ru.mipt.bit.platformer.model.level.LevelLayout;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.Assert.*;

public class RandomSpawnPositionsTest {
    private final RandomSpawnPositions positions = new RandomSpawnPositions();

    @Test public void generatesRequestedCountWithoutOverlapsInsideMap() {
        LevelLayout layout = new LevelLayout(4, 3, new GridPoint2(0, 0), List.of(new GridPoint2(1, 1)));
        for (int seed = 0; seed < 30; seed++) {
            List<GridPoint2> tiles = positions.select(layout, 3, new Random(seed));
            assertEquals(3, tiles.size());
            Set<GridPoint2> occupied = new HashSet<>(layout.getTreePositions());
            occupied.add(layout.getPlayerPosition());
            for (GridPoint2 tile : tiles) {
                assertTrue(tile.x >= 0 && tile.x < 4 && tile.y >= 0 && tile.y < 3);
                assertTrue(occupied.add(tile));
            }
        }
    }

    @Test public void usesOnlyReachableCellsWhenRequestedCountExceedsCapacity() {
        LevelLayout layout = new LevelLayout(4, 1, new GridPoint2(0, 0), List.of(new GridPoint2(2, 0)));
        assertEquals(List.of(new GridPoint2(1, 0)), positions.select(layout, 3, new Random(0)));
        assertTrue(positions.select(layout, 0, new Random(0)).isEmpty());
        LevelLayout full = new LevelLayout(1, 1, new GridPoint2(0, 0), List.of());
        assertTrue(positions.select(full, 3, new Random(0)).isEmpty());
    }

    @Test public void sameSeedReproducesPlacement() {
        LevelLayout layout = new LevelLayout(10, 8, new GridPoint2(0, 0), List.of());
        List<GridPoint2> first = positions.select(layout, 3, new Random(5));
        assertEquals(first, positions.select(layout, 3, new Random(5)));
    }

    @Test public void playerCanReachEveryOpenTileOnTheDefaultLevel() {
        LevelLayout layout = new FileLevelGenerator(new FileHandle("src/main/resources/level.txt")).generate();
        int openTiles = layout.getWidth() * layout.getHeight() - layout.getTreePositions().size();
        List<GridPoint2> reachable = positions.select(layout, openTiles, new Random(0));
        assertEquals(openTiles - 1, reachable.size());
        assertTrue(reachable.contains(new GridPoint2(9, 5)));
    }

    @Test
    public void rejectsNegativeCount() {
        assertThrows(IllegalArgumentException.class, () ->
                positions.select(new LevelLayout(1, 1, new GridPoint2(0, 0), List.of()), -1, new Random()));
    }
}
