package gui;

import Pieces.Queen;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * JUnit tests for the integrated game rules as the GUI uses them:
 * check, checkmate, stalemate, and ending the game.
 */
public class TrackedBoardTest {

    /** Board under test, recreated before each test. */
    private TrackedBoard board;

    /** Creates a fresh board before each test. */
    @BeforeEach
    void setUp() {
        board = new TrackedBoard();
    }

    /** Plays moves written like "e2 e4", failing if any is rejected. */
    private void play(String... moves) {
        for (String m : moves) {
            int sr = '8' - m.charAt(1), sf = m.charAt(0) - 'a';
            int tr = '8' - m.charAt(4), tf = m.charAt(3) - 'a';
            assertTrue(board.movePiece(sr, sf, tr, tf), "move " + m + " should be legal");
        }
    }

    /** A move that gives check is allowed, and the opponent is then in check. */
    @Test
    void checkIsDetectedButGameContinues() {
        play("e2 e4", "f7 f6", "d1 h5");
        assertTrue(board.isInCheck(1));
        assertFalse(board.isCheckmate(1));
        assertFalse(board.isGameOver());
    }

    /** A move that leaves your own King in check is rejected; nothing changes. */
    @Test
    void illegalMoveWhileInCheckIsRejectedWithoutSwitchingTurns() {
        play("e2 e4", "f7 f6", "d1 h5");
        int turnBefore = board.getCurrentTurn();
        int movesBefore = board.getHistory().size();
        // Black is in check; moving an unrelated pawn does not help.
        assertFalse(board.movePiece(1, 0, 2, 0));
        assertEquals(turnBefore, board.getCurrentTurn());
        assertEquals(movesBefore, board.getHistory().size());
        assertNotNull(board.getPiece(1, 0));
        assertNull(board.getPiece(2, 0));
        // Blocking the check with g7-g6 is legal.
        play("g7 g6");
    }

    /** While in check, a move that does not answer the check is rejected. */
    @Test
    void moveThatDoesNotAnswerCheckIsRejected() {
        play("e2 e4", "e7 e5", "g1 f3", "d8 h4", "f3 e5", "h4 e4");
        // The queen on e4 now checks White's King along the open e-file.
        assertTrue(board.isInCheck(0));
        assertFalse(board.movePiece(6, 0, 5, 0)); // a2-a3 does not answer check
        assertEquals(0, board.getCurrentTurn());
    }

    /** Fool's mate: the fastest checkmate, Black wins. */
    @Test
    void foolsMateEndsTheGameWithBlackWinning() {
        play("f2 f3", "e7 e5", "g2 g4", "d8 h4");
        assertTrue(board.isCheckmate(0));
        assertTrue(board.isGameOver());
        assertTrue(board.isCheckmated());
        assertFalse(board.isStalemated());
        assertEquals(1, board.getWinner());
    }

    /** Scholar's mate: White wins. */
    @Test
    void scholarsMateEndsTheGameWithWhiteWinning() {
        play("e2 e4", "e7 e5", "d1 h5", "b8 c6", "f1 c4", "g8 f6", "h5 f7");
        assertTrue(board.isCheckmate(1));
        assertTrue(board.isGameOver());
        assertEquals(0, board.getWinner());
    }

    /** After checkmate no more moves are accepted. */
    @Test
    void noMovesAreAllowedAfterCheckmate() {
        play("f2 f3", "e7 e5", "g2 g4", "d8 h4");
        int movesBefore = board.getHistory().size();
        assertFalse(board.movePiece(6, 0, 5, 0));
        assertEquals(movesBefore, board.getHistory().size());
    }

    /** Undo / Load use replay(), which must also reproduce a finished game. */
    @Test
    void replayReproducesCheckmate() {
        play("f2 f3", "e7 e5", "g2 g4", "d8 h4");
        TrackedBoard copy = TrackedBoard.replay(board.getMoveList());
        assertTrue(copy.isCheckmated());
        assertEquals(1, copy.getWinner());
    }

    /** The shortest known stalemate (Sam Loyd, 19 moves): a draw, no winner. */
    @Test
    void stalemateEndsTheGameAsADraw() {
        play("e2 e3", "a7 a5", "d1 h5", "a8 a6", "h5 a5", "h7 h5", "h2 h4",
             "a6 h6", "a5 c7", "f7 f6", "c7 d7", "e8 f7", "d7 b7", "d8 d3",
             "b7 b8", "d3 h7", "b8 c8", "f7 g6", "c8 e6");
        assertFalse(board.isInCheck(1));
        assertTrue(board.isStalemate(1));
        assertTrue(board.isGameOver());
        assertTrue(board.isStalemated());
        assertFalse(board.isCheckmated());
        assertEquals(-1, board.getWinner());
    }

    /** A pawn that reaches the last row is promoted to a Queen. */
    @Test
    void pawnPromotesToQueen() {
        play("h2 h4", "g7 g5", "h4 g5", "h7 h6", "g5 h6", "a7 a6", "h6 h7",
             "a6 a5", "h7 g8");
        assertTrue(board.getPiece(0, 6) instanceof Queen);
        assertEquals(0, board.getPiece(0, 6).getColor());
    }

    /** Castling works through the integrated board. */
    @Test
    void kingSideCastlingMovesKingAndRook() {
        play("e2 e4", "e7 e5", "g1 f3", "b8 c6", "f1 c4", "g8 f6", "e1 g1");
        assertEquals("wK", board.getPiece(7, 6).toString());
        assertEquals("wR", board.getPiece(7, 5).toString());
        assertEquals(1, board.getCurrentTurn());
    }
}
