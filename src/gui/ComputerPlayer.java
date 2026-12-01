package gui;

import Pieces.King;
import Pieces.Piece;
import board.Board;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * A simple computer opponent. It never makes an illegal move.
 *
 * <p>For every legal move it could make, it plays the move on a private copy
 * of the game and scores the result:</p>
 * <ul>
 *   <li>checkmating the opponent wins immediately;</li>
 *   <li>otherwise the score is material (pawn 1, knight/bishop 3, rook 5,
 *       queen 9) after the move, minus the best capture the opponent could
 *       make in reply, so it avoids leaving pieces hanging;</li>
 *   <li>giving check is a small bonus, and stalemating the opponent while
 *       ahead is heavily penalised;</li>
 *   <li>a little randomness breaks ties so games are not identical.</li>
 * </ul>
 *
 * <p>It only uses the public {@link Board} API (getPiece, movePiece,
 * isInCheck, wouldLeaveKingInCheck), so it does not depend on the GUI.</p>
 */
public class ComputerPlayer {

    /** Score used for a move that checkmates the opponent. */
    private static final double CHECKMATE = 10_000;

    /** The color this player controls (0 = White, 1 = Black). */
    private final int color;

    /** Source of the small random tie-breaking. */
    private final Random random;

    /**
     * Creates a computer player.
     *
     * @param color the color it plays (0 = White, 1 = Black)
     */
    public ComputerPlayer(int color) {
        this(color, new Random());
    }

    /**
     * Creates a computer player with a given random source (used by tests).
     *
     * @param color  the color it plays
     * @param random the random source
     */
    public ComputerPlayer(int color, Random random) {
        this.color = color;
        this.random = random;
    }

    /** @return the color this player controls */
    public int getColor() {
        return color;
    }

    /**
     * Chooses a move for the current position.
     *
     * @param game the game being played (its move list is copied, never changed)
     * @return {fromRank, fromFile, toRank, toFile}, or null if there is no legal move
     */
    public int[] chooseMove(TrackedBoard game) {
        List<int[]> candidates = legalMoves(game, color);
        int[] best = null;
        double bestScore = Double.NEGATIVE_INFINITY;

        for (int[] move : candidates) {
            double score = scoreMove(game, move);
            if (score > bestScore) {
                bestScore = score;
                best = move;
            }
        }
        return best;
    }

    /**
     * Scores one candidate move by playing it on a copy of the game.
     *
     * @param game the real game
     * @param move the move to try
     * @return the score (higher is better)
     */
    private double scoreMove(TrackedBoard game, int[] move) {
        Board copy = copyOf(game);
        if (!copy.movePiece(move[0], move[1], move[2], move[3])) {
            return Double.NEGATIVE_INFINITY;
        }
        int opponent = 1 - color;

        // The opponent's possible replies, found without changing the copy.
        List<int[]> replies = legalMoves(copy, opponent);
        boolean opponentInCheck = copy.isInCheck(opponent);

        if (replies.isEmpty()) {
            if (opponentInCheck) {
                return CHECKMATE;
            }
            // Stalemate: a draw. Bad if we are ahead, fine if we are behind.
            return material(copy, color) - material(copy, opponent) > 0 ? -CHECKMATE / 2 : 0;
        }

        double bestReplyGain = 0;
        for (int[] reply : replies) {
            Piece taken = copy.getPiece(reply[2], reply[3]);
            if (taken != null) {
                bestReplyGain = Math.max(bestReplyGain, value(taken));
            }
        }

        double score = material(copy, color) - material(copy, opponent) - bestReplyGain;
        if (opponentInCheck) {
            score += 0.5;
        }
        return score + random.nextDouble() * 0.3;
    }

    /**
     * Lists every legal move for a player: the piece's own movement rule is
     * met, the target is not a friendly piece or a King, and the move does not
     * leave the mover's King in check. Castling is not offered to the computer.
     *
     * @param board the position
     * @param who   the player (0 = White, 1 = Black)
     * @return the moves as {fromRank, fromFile, toRank, toFile}
     */
    private static List<int[]> legalMoves(Board board, int who) {
        List<int[]> moves = new ArrayList<>();
        Piece[][] grid = boardGrid(board);
        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                Piece piece = grid[r][c];
                if (piece == null || piece.getColor() != who) {
                    continue;
                }
                for (int tr = 0; tr < 8; tr++) {
                    for (int tc = 0; tc < 8; tc++) {
                        Piece target = grid[tr][tc];
                        if ((r == tr && c == tc)
                                || (target != null && (target.getColor() == who
                                        || target instanceof King))) {
                            continue;
                        }
                        if (piece.isValidMove(tr, tc, grid)
                                && !board.wouldLeaveKingInCheck(r, c, tr, tc)) {
                            moves.add(new int[] {r, c, tr, tc});
                        }
                    }
                }
            }
        }
        return moves;
    }

    /**
     * Builds the 8x8 array of pieces that Piece.isValidMove expects.
     *
     * @param board the position
     * @return a snapshot of the pieces
     */
    private static Piece[][] boardGrid(Board board) {
        Piece[][] grid = new Piece[8][8];
        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                grid[r][c] = board.getPiece(r, c);
            }
        }
        return grid;
    }

    /**
     * Makes an independent copy of a game by replaying its moves on a new board.
     *
     * @param game the game to copy
     * @return a new board in the same position
     */
    private static Board copyOf(TrackedBoard game) {
        Board copy = new Board();
        for (int[] m : game.getMoveList()) {
            copy.movePiece(m[0], m[1], m[2], m[3]);
        }
        return copy;
    }

    /**
     * Adds up the material of one side.
     *
     * @param board the position
     * @param who   the side
     * @return the total piece value
     */
    private static double material(Board board, int who) {
        double total = 0;
        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                Piece p = board.getPiece(r, c);
                if (p != null && p.getColor() == who) {
                    total += value(p);
                }
            }
        }
        return total;
    }

    /**
     * Returns the value of a piece.
     *
     * @param piece the piece
     * @return 1 pawn, 3 knight or bishop, 5 rook, 9 queen, 0 king
     */
    private static double value(Piece piece) {
        switch (piece.getClass().getSimpleName()) {
            case "Pawn":   return 1;
            case "Knight": return 3;
            case "Bishop": return 3;
            case "Rook":   return 5;
            case "Queen":  return 9;
            default:       return 0;
        }
    }
}
