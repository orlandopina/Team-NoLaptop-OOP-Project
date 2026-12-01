package board;

import Pieces.Piece;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * JUnit tests for the Board class.
 */
public class BoardTest {

    /** Board under test, recreated before each test. */
    private Board board;

    /** Creates a fresh board before each test. */
    @BeforeEach
    void setUp() {
        board = new Board();
    }

    /** Checks that starting pieces are in the correct squares. */
    @Test
    void initialPiecesArePlacedCorrectly() {
        assertEquals("wp", board.getPiece(6, 4).toString());
        assertEquals("bp", board.getPiece(1, 4).toString());
        assertEquals("wR", board.getPiece(7, 0).toString());
        assertEquals("bK", board.getPiece(0, 4).toString());
        assertNull(board.getPiece(4, 4));
    }

    /** Checks that the board starts with 32 pieces. */
    @Test
    void boardStartsWith32Pieces() {
        int count = 0;
        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                if (board.getPiece(r, c) != null) {
                    count++;
                }
            }
        }
        assertEquals(32, count);
    }

    /** Checks that a rook cannot jump over a pawn. */
    @Test
    void blockedRookCannotMove() {
        assertFalse(board.movePiece(7, 0, 4, 0));
    }

    /** Checks a legal pawn move and that the board updates. */
    @Test
    void whitePawnMovesE2ToE4() {
        assertTrue(board.movePiece(6, 4, 4, 4));
        assertNull(board.getPiece(6, 4));
        assertEquals("wp", board.getPiece(4, 4).toString());
    }

    /** Checks a diagonal pawn capture. */
    @Test
    void whitePawnCapturesDiagonally() {
        assertTrue(board.movePiece(6, 4, 4, 4));
        assertTrue(board.movePiece(1, 3, 3, 3));
        assertTrue(board.movePiece(4, 4, 3, 3));
        assertEquals("wp", board.getPiece(3, 3).toString());
    }

    /** Checks that moving from an empty square fails. */
    @Test
    void movingEmptySquareFails() {
        assertFalse(board.movePiece(4, 4, 3, 4));
    }

    /** Checks that out-of-bounds positions are handled safely. */
    @Test
    void outOfBoundsIsRejected() {
        assertNull(board.getPiece(8, 0));
        assertFalse(board.movePiece(6, 4, 9, 4));
    }

    /** Plays a list of moves in "e2 e4" form, failing if any is rejected. */
    private void play(String... moves) {
        for (String m : moves) {
            int sr = '8' - m.charAt(1), sf = m.charAt(0) - 'a';
            int tr = '8' - m.charAt(4), tf = m.charAt(3) - 'a';
            assertTrue(board.movePiece(sr, sf, tr, tf), "move " + m + " should be legal");
        }
    }

    /** Checks that pieces must follow their own movement rules. */
    @Test
    void pieceMovementRulesAreEnforced() {
        play("e2 e4");
        // Bishop f1 cannot move like a rook.
        assertFalse(board.movePiece(7, 5, 5, 5));
        // Knight g1 cannot move straight ahead.
        assertFalse(board.movePiece(7, 6, 5, 6));
        // Pawn cannot move three squares.
        assertFalse(board.movePiece(6, 3, 3, 3));
        play("e7 e5");
        // Bishop f1 to c4 is a legal diagonal.
        assertTrue(board.movePiece(7, 5, 4, 2));
        play("b8 c6");
        // Knight g1 to f3 is a legal L-shape.
        assertTrue(board.movePiece(7, 6, 5, 5));
    }

    /** Checks that White moves first and turns alternate. */
    @Test
    void turnsAlternate() {
        assertEquals(0, board.getCurrentTurn());
        // Black cannot move first.
        assertFalse(board.movePiece(1, 4, 3, 4));
        assertEquals("bp", board.getPiece(1, 4).toString());
        play("e2 e4");
        assertEquals(1, board.getCurrentTurn());
        // White cannot move twice in a row.
        assertFalse(board.movePiece(6, 3, 4, 3));
        play("e7 e5");
        assertEquals(0, board.getCurrentTurn());
    }

    /** Checks that an illegal move does not use up the player's turn. */
    @Test
    void illegalMoveKeepsTurn() {
        assertFalse(board.movePiece(7, 5, 5, 5));
        assertEquals(0, board.getCurrentTurn());
        play("e2 e4");
    }

    /** Checks that a rejected move leaves the board unchanged. */
    @Test
    void illegalMoveDoesNotChangeBoard() {
        assertFalse(board.movePiece(7, 5, 5, 5));
        assertEquals("wB", board.getPiece(7, 5).toString());
        assertNull(board.getPiece(5, 5));
        assertFalse(board.getPiece(7, 5).hasMoved());
    }

    /** Checks that check is detected for both colors. */
    @Test
    void checkIsDetected() {
        assertFalse(board.isInCheck(0));
        assertFalse(board.isInCheck(1));
        // Queen h5 attacks the black King on e8 through the open f7 square.
        play("e2 e4", "f7 f6", "d1 h5");
        assertTrue(board.isInCheck(1));
        assertFalse(board.isInCheck(0));
    }

    /** Checks that a player in check must get out of it. */
    @Test
    void cannotIgnoreCheck() {
        play("e2 e4", "f7 f6", "d1 h5");
        // An unrelated pawn move leaves the King in check, so it is rejected.
        assertFalse(board.movePiece(1, 0, 2, 0));
        assertEquals("bp", board.getPiece(1, 0).toString());
        // Blocking with g7-g6 is legal.
        assertTrue(board.movePiece(1, 6, 2, 6));
        assertFalse(board.isInCheck(1));
    }

    /** Checks that a pinned piece cannot move and expose its King. */
    @Test
    void pinnedPieceCannotMove() {
        // Bishop b4 checks the white King on d2; c2-c3 blocks it.
        play("d2 d4", "e7 e5", "e1 d2", "f8 b4");
        assertTrue(board.isInCheck(0));
        play("c2 c3", "a7 a6");
        // The c3 pawn is now pinned: moving it would expose the King.
        assertFalse(board.movePiece(5, 2, 4, 2));
        assertEquals("wp", board.getPiece(5, 2).toString());
    }

    /** Checks that the King cannot step onto an attacked square. */
    @Test
    void kingCannotMoveIntoCheck() {
        // Black queen on a5 controls the d2 square along the a5-e1 diagonal.
        play("d2 d4", "c7 c6", "e2 e3", "d8 a5");
        assertFalse(board.movePiece(7, 4, 6, 3));
        // e2 is safe, so that King move is allowed.
        assertTrue(board.movePiece(7, 4, 6, 4));
    }

    /** Checks that blocking the attacker is a legal way out of check. */
    @Test
    void blockingEscapesCheck() {
        // Bishop b5 checks the black King along the open d7 square.
        play("e2 e4", "d7 d6", "f1 b5");
        assertTrue(board.isInCheck(1));
        // c7-c6 blocks the check.
        assertTrue(board.movePiece(1, 2, 2, 2));
        assertFalse(board.isInCheck(1));
    }
}
