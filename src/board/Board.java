package board;

import Pieces.*;

/**
 * Represents the chessboard for the game. Stores chess pieces, initializes
 * their positions, and handles moving and displaying pieces.
 */
public class Board {

    /**
     * Defines the size of the chessboard.
     */
    private static final int BOARD_SIZE = 8;

    /**
     * Stores all chess pieces in an 8x8 array.
     */
    private final Piece[][] grid;

    // White starts first (0 = White, 1 = Black).
    private int currentTurn = 0;

    /**
     * Creates a chessboard and places the pieces in their starting positions.
     */
    public Board() {
        this.grid = new Piece[BOARD_SIZE][BOARD_SIZE];
        initializeBoard();
    }

    /**
     * Initializes the chessboard with black and white pieces.
     */
    private void initializeBoard() {

        // COLOR = 1 => BLACK
        // COLOR = 0 => WHITE
        // BLACK PIECES
        grid[0][0] = new Rook(1, 0, 0);
        grid[0][7] = new Rook(1, 0, 7);
        grid[0][1] = new Knight(1, 0, 1);
        grid[0][6] = new Knight(1, 0, 6);
        grid[0][2] = new Bishop(1, 0, 2);
        grid[0][5] = new Bishop(1, 0, 5);
        grid[0][3] = new Queen(1, 0, 3);
        grid[0][4] = new King(1, 0, 4);

        for (int c = 0; c < BOARD_SIZE; c++) {
            grid[1][c] = new Pawn(1, 1, c);
        }

        // WHITE PIECES
        grid[7][0] = new Rook(0, 7, 0);
        grid[7][7] = new Rook(0, 7, 7);
        grid[7][1] = new Knight(0, 7, 1);
        grid[7][6] = new Knight(0, 7, 6);
        grid[7][2] = new Bishop(0, 7, 2);
        grid[7][5] = new Bishop(0, 7, 5);
        grid[7][3] = new Queen(0, 7, 3);
        grid[7][4] = new King(0, 7, 4);

        for (int c = 0; c < BOARD_SIZE; c++) {
            grid[6][c] = new Pawn(0, 6, c);
        }
    }

    /**
     * Attempts to move a piece to a new position.
     *
     * @param startRank The starting row.
     * @param startFile The starting column.
     * @param targetRank The destination row.
     * @param targetFile The destination column.
     * @return true if the move succeeds, false otherwise.
     */
    
    public boolean movePiece(int startRank, int startFile, int targetRank, int targetFile) {

    // Check that both positions are inside the board
    if (isOutOfBounds(startRank, startFile) ||
        isOutOfBounds(targetRank, targetFile)) {
        return false;
    }

    // Get the piece being moved
    Piece movingPiece = grid[startRank][startFile];

    // Cannot move an empty square
    if (movingPiece == null) {
        return false;
    }

    // Prevent moving the opponent's pieces.
    if (movingPiece.getColor() != currentTurn) {
    return false;
    }

    // Prevent moving to the same square
    if (startRank == targetRank && startFile == targetFile) {
        return false;
    }

    // Prevent moving onto another piece of the same color
    Piece targetPiece = grid[targetRank][targetFile];

    if (targetPiece != null &&
        targetPiece.getColor() == movingPiece.getColor()) {
        return false;
    }

    // Detect an attempted castling move.
    if (movingPiece instanceof King &&
    startRank == targetRank &&
    Math.abs(targetFile - startFile) == 2) {

    int homeRow = movingPiece.getColor() == 0 ? 7 : 0;

    if (startRank != homeRow || startFile != 4) {
        return false;
    }

    boolean kingSide = targetFile > startFile;

    return performCastle(movingPiece.getColor(), kingSide);
}

    // Prevent capturing the opposing king.
    if (targetPiece instanceof King) {
    return false;
}
     // Verify normal piece movement.
    if (!movingPiece.isValidMove(targetRank, targetFile, grid)) {
        return false;
    }

    // Prevent moves that leave the player's own king in check.
    if (wouldLeaveKingInCheck(startRank, startFile,
                              targetRank, targetFile)) {
        return false;
    }

    // Move the piece to the new square
    grid[targetRank][targetFile] = movingPiece;
    grid[startRank][startFile] = null;

    movingPiece.setPosition(targetRank, targetFile);

    // Pawn promotion: a pawn that reaches the far row becomes a Queen.
    if (movingPiece instanceof Pawn
            && (targetRank == 0 || targetRank == BOARD_SIZE - 1)) {
        grid[targetRank][targetFile] =
                new Queen(movingPiece.getColor(), targetRank, targetFile);
    }

    // Switch to the other player.
    currentTurn = 1 - currentTurn;

    return true;
}


    // Returns the current player's turn.
    public int getCurrentTurn() {
    return currentTurn;
}
    /**
     * Returns the chess piece at a given position.
     *
     * @param rank The row index.
     * @param file The column index.
     * @return The piece at the position, or null if empty.
     */
    public Piece getPiece(int rank, int file) {
        if (isOutOfBounds(rank, file)) {
            return null;
        }

        return grid[rank][file];
    }

    /**
     * Checks whether a position is outside the chessboard.
     *
     * @param row The row index.
     * @param col The column index.
     * @return true if the position is outside the board.
     */
    private boolean isOutOfBounds(int row, int col) {
        return row < 0 || row >= BOARD_SIZE
                || col < 0 || col >= BOARD_SIZE;
    }

    public boolean isSquareAttacked(int rank, int file, int attackerColor) {

    for (int r = 0; r < BOARD_SIZE; r++) {
        for (int c = 0; c < BOARD_SIZE; c++) {

            Piece piece = grid[r][c];

            if (piece == null || piece.getColor() != attackerColor) {
                continue;
            }

            /** Pawns attack diagonally, even if the square is empty.*/ 
            if (piece instanceof Pawn) {

                int direction = attackerColor == 1 ? 1 : -1;

                if (rank - r == direction &&
                    Math.abs(file - c) == 1) {
                    return true;
                }

            } else if (piece.isValidMove(rank, file, grid)) {
                return true;
            }
        }
    }

    return false;
}

    public boolean isInCheck(int color) {

    int opponentColor = 1 - color;

    for (int r = 0; r < BOARD_SIZE; r++) {
        for (int c = 0; c < BOARD_SIZE; c++) {

            Piece piece = grid[r][c];

            if (piece instanceof King &&
                piece.getColor() == color) {

                return isSquareAttacked(r, c, opponentColor);
            }
        }
    }

    return false;
}

    public boolean wouldLeaveKingInCheck(int startRank, int startFile,
                                     int targetRank, int targetFile) {

    Piece movingPiece = grid[startRank][startFile];
    Piece capturedPiece = grid[targetRank][targetFile];

    /** Temporarily move the piece. */
    grid[targetRank][targetFile] = movingPiece;
    grid[startRank][startFile] = null;

    /** Check if the player's king is in danger. */
    boolean inCheck = isInCheck(movingPiece.getColor());

    /** Restore the original board. */
    grid[startRank][startFile] = movingPiece;
    grid[targetRank][targetFile] = capturedPiece;

    return inCheck;
}

    /**
     * Checks whether the given player has at least one legal move, meaning a
     * move that follows the piece's rules and does not leave their own King
     * in check.
     *
     * @param color the player's color (0 = White, 1 = Black)
     * @return true if the player can make any legal move
     */
    public boolean hasLegalMove(int color) {
        for (int r = 0; r < BOARD_SIZE; r++) {
            for (int c = 0; c < BOARD_SIZE; c++) {
                Piece piece = grid[r][c];
                if (piece == null || piece.getColor() != color) {
                    continue;
                }
                for (int tr = 0; tr < BOARD_SIZE; tr++) {
                    for (int tc = 0; tc < BOARD_SIZE; tc++) {
                        if (r == tr && c == tc) {
                            continue;
                        }
                        Piece target = grid[tr][tc];
                        // A King can never be captured, and you cannot
                        // capture your own piece.
                        if (target instanceof King
                                || (target != null && target.getColor() == color)) {
                            continue;
                        }
                        if (piece.isValidMove(tr, tc, grid)
                                && !wouldLeaveKingInCheck(r, c, tr, tc)) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    /**
     * Checkmate: the player is in check and has no legal move.
     *
     * @param color the player's color (0 = White, 1 = Black)
     * @return true if the player has been checkmated
     */
    public boolean isCheckmate(int color) {
        return isInCheck(color) && !hasLegalMove(color);
    }

    /**
     * Stalemate: the player is not in check but has no legal move (a draw).
     *
     * @param color the player's color (0 = White, 1 = Black)
     * @return true if the position is a stalemate for this player
     */
    public boolean isStalemate(int color) {
        return !isInCheck(color) && !hasLegalMove(color);
    }

/** Checks whether the king and rook can castle.*/ 
public boolean canCastle(int color, boolean kingSide) {

    int row = color == 0 ? 7 : 0;
    int rookFile = kingSide ? 7 : 0;

    Piece king = grid[row][4];
    Piece rook = grid[row][rookFile];

    /** Verify that the king and rook exist. */
    if (!(king instanceof King) || !(rook instanceof Rook)) {
        return false;
    }

    /** Verify that both pieces have the same color. */
    if (king.getColor() != color || rook.getColor() != color) {
        return false;
    }

    /** Neither piece can have moved before. */
    if (king.hasMoved() || rook.hasMoved()) {
        return false;
    }

    /** Cannot castle while in check. */
    if (isInCheck(color)) {
        return false;
    }

    int direction = kingSide ? 1 : -1;

    /** Check for pieces between the king and rook. */
    for (int c = 4 + direction; c != rookFile; c += direction) {
        if (grid[row][c] != null) {
            return false;
        }
    }

    /** King cannot pass through check. */
    if (wouldLeaveKingInCheck(row, 4, row, 4 + direction)) {
        return false;
    }

    /** King cannot move into check. */
    if (wouldLeaveKingInCheck(row, 4, row, 4 + 2 * direction)) {
        return false;
    }

    return true;
}

/** Moves the king and rook during castling. */
private boolean performCastle(int color, boolean kingSide) {

    if (!canCastle(color, kingSide)) {
        return false;
    }

    int row = color == 0 ? 7 : 0;

    int rookStart = kingSide ? 7 : 0;
    int kingTarget = kingSide ? 6 : 2;
    int rookTarget = kingSide ? 5 : 3;

    Piece king = grid[row][4];
    Piece rook = grid[row][rookStart];

    /** Clear the original positions. */
    grid[row][4] = null;
    grid[row][rookStart] = null;

    /** Move the king and rook. */
    grid[row][kingTarget] = king;
    grid[row][rookTarget] = rook;

    king.setPosition(row, kingTarget);
    rook.setPosition(row, rookTarget);

    /** Castling counts as one turn. */
    currentTurn = 1 - currentTurn;

    return true;
}
    /**
     * Displays the current chessboard in the console.
     */
    public void printBoard() {

        System.out.println("   A  B  C  D  E  F  G  H");

        for (int r = 0; r < BOARD_SIZE; r++) {

            System.out.print(" " + (8 - r) + " ");

            for (int c = 0; c < BOARD_SIZE; c++) {

                Piece piece = grid[r][c];

                if (piece == null) {
                    System.out.print("## ");
                } else {
                    System.out.print(piece + " ");
                }
            }

            System.out.println();
        }
    }
}
