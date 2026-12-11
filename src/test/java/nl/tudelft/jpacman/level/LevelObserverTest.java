
package nl.tudelft.jpacman.level;

import java.util.Arrays;

import nl.tudelft.jpacman.board.BoardFactory;
import nl.tudelft.jpacman.board.Direction;
import nl.tudelft.jpacman.board.Square;
import nl.tudelft.jpacman.npc.Ghost;
import nl.tudelft.jpacman.npc.ghost.GhostFactory;
import nl.tudelft.jpacman.points.DefaultPointCalculator;
import nl.tudelft.jpacman.sprite.PacManSprites;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.AfterEach;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LevelObserverTest {

    private Level level;
    private Player player;
    private Level.LevelObserver observer;

    private void setupLevel(String... map) {

        PacManSprites sprites = new PacManSprites();

        GhostFactory ghostFactory = new GhostFactory(sprites);

        LevelFactory levelFactory = new LevelFactory(
            sprites, ghostFactory, new DefaultPointCalculator()
        );

        BoardFactory boardFactory = new BoardFactory(sprites);

        MapParser parser = new MapParser(levelFactory, boardFactory);

        level = parser.parseMap(Arrays.asList(map));

        player = new Player(
            sprites.getPacmanSprites(),
            sprites.getPacManDeathAnimation()
        );

        observer = mock(Level.LevelObserver.class);

        level.registerPlayer(player);
        level.addObserver(observer);
        level.start();
    }

    @AfterEach
    void cleanup() {
        if (level != null) {
            level.stop();
        }
    }

    // Win boundary: one pellet before the move
    @Test
    void lastPelletEatenNotifiesWonOnce() {

        setupLevel(
            "#######",
            "#P.   #",
            "#######"
        );

        assertEquals(1, level.remainingPellets());

        level.move(player, Direction.EAST);

        assertEquals(0, level.remainingPellets());

        verify(observer, times(1)).levelWon();
        verify(observer, never()).levelLost();
    }

    // Off-point: two pellets before the move
    @Test
    void secondToLastPelletDoesNotNotifyWon() {

        setupLevel(
            "#######",
            "#P..  #",
            "#######"
        );

        assertEquals(2, level.remainingPellets());

        level.move(player, Direction.EAST);

        assertEquals(1, level.remainingPellets());

        verifyZeroInteractions(observer);
    }

    // Moving into a wall must not notify observers
    @Test
    void blockedMoveDoesNotNotifyObserver() {

        setupLevel(
            "#######",
            "#P.   #",
            "#######"
        );

        Square initialSquare = player.getSquare();
        int initialPellets = level.remainingPellets();

        level.move(player, Direction.NORTH);

        assertEquals(initialPellets, level.remainingPellets());
        assertSame(initialSquare, player.getSquare());
        assertEquals(Direction.NORTH, player.getDirection());

        verifyZeroInteractions(observer);
    }

    // Colliding with a ghost kills the only player
    @Test
    void playerDeathNotifiesLostOnce() {

        setupLevel(
            "#######",
            "#P .  #",
            "#######"
        );

        PacManSprites sprites = new PacManSprites();
        GhostFactory ghostFactory = new GhostFactory(sprites);

        Ghost ghost = ghostFactory.createBlinky();
        ghost.occupy(level.getBoard().squareAt(2, 1));

        assertTrue(player.isAlive());

        level.move(player, Direction.EAST);

        assertFalse(player.isAlive());
        assertEquals(1, level.remainingPellets());

        verify(observer, times(1)).levelLost();
        verify(observer, never()).levelWon();
    }
}
