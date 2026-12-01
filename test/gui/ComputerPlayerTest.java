package gui;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/**
 * JUnit tests for the computer opponent.
 */
public class ComputerPlayerTest {

    /** Plays moves written like "e2 e4" on a game. */
    private static void play(TrackedBoard board, String... moves) {
        for (String m : moves) {
            int sr = '8' - m.charAt(1), sf = m.charAt(0) - 'a';
            int tr = '8' - m.charAt(4), tf = m.charAt(3) - 'a';
            assertTrue(board.movePiece(sr, sf, tr, tf), "move " + m + " should be legal");
        }
    }

    /** The computer's opening move is accepted by the board. */
    @Test
    void firstMoveIsLegal() {
        TrackedBoard game = new TrackedBoard();
        ComputerPlayer cpu = new ComputerPlayer(0, new Random(1));
        int[] m = cpu.chooseMove(game);
        assertNotNull(m);
        assertTrue(game.movePiece(m[0], m[1], m[2], m[3]));
    }

    /** The computer plays a checkmate in one when it has one (scholar's mate). */
    @Test
    void takesCheckmateInOne() {
        TrackedBoard game = new TrackedBoard();
        play(game, "e2 e4", "e7 e5", "d1 h5", "b8 c6", "f1 c4", "g8 f6");
        ComputerPlayer cpu = new ComputerPlayer(0, new Random(1));
        int[] m = cpu.chooseMove(game);
        assertTrue(game.movePiece(m[0], m[1], m[2], m[3]));
        assertTrue(game.isCheckmated());
        assertEquals(0, game.getWinner());
    }

    /** The computer captures a free queen. */
    @Test
    void capturesAHangingQueen() {
        TrackedBoard game = new TrackedBoard();
        // 1.e4 e5 2.Nf3 Qh4?? - the black queen on h4 can simply be taken by the knight.
        play(game, "e2 e4", "e7 e5", "g1 f3", "d8 h4");
        int[] m = new ComputerPlayer(0, new Random(1)).chooseMove(game);
        assertEquals("f3h4",
                MoveRecord.squareName(m[0], m[1]) + MoveRecord.squareName(m[2], m[3]));
    }

    /** With no legal move (already checkmated) the computer returns null. */
    @Test
    void returnsNullWhenCheckmated() {
        TrackedBoard game = new TrackedBoard();
        play(game, "f2 f3", "e7 e5", "g2 g4", "d8 h4");
        assertNull(new ComputerPlayer(0, new Random(1)).chooseMove(game));
    }

    /** Computer vs computer: every chosen move is legal until the game ends. */
    @Test
    void computerVersusComputerNeverMakesAnIllegalMove() {
        for (long seed = 1; seed <= 3; seed++) {
            TrackedBoard game = new TrackedBoard();
            ComputerPlayer white = new ComputerPlayer(0, new Random(seed));
            ComputerPlayer black = new ComputerPlayer(1, new Random(seed + 100));
            for (int ply = 0; ply < 80 && !game.isGameOver(); ply++) {
                ComputerPlayer mover = game.getCurrentTurn() == 0 ? white : black;
                int[] m = mover.chooseMove(game);
                assertNotNull(m, "no move found but game is not over (seed " + seed + ")");
                assertTrue(game.movePiece(m[0], m[1], m[2], m[3]),
                        "computer made an illegal move (seed " + seed + ")");
            }
        }
    }
}
