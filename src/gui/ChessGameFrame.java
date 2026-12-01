package gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.Toolkit;
import java.awt.event.KeyEvent;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.filechooser.FileNameExtensionFilter;

/**
 * The main game window: connects the GUI to the backend chess rules.
 *
 * Holds the ChessBoardGUI board panel and adds:
 * <ul>
 *   <li>A status label that shows whose turn it is, CHECK, checkmate
 *       (with the winner), or stalemate.</li>
 *   <li>An end-of-game pop-up when a move ends the game by checkmate
 *       or stalemate.</li>
 *   <li>A menu bar: New Game, Save Game, Load Game.</li>
 *   <li>A HistoryPanel with the move list, captured pieces, and Undo.</li>
 * </ul>
 *
 * Run this class (or Main) to play the game.
 */
public class ChessGameFrame extends JFrame {

    /** Line at the top of every save file, used to recognize our files. */
    private static final String SAVE_HEADER = "# Team NoLaptop chess save";

    /** The board currently being played. */
    private TrackedBoard board;

    /** The panel that draws the board (written by teammates, reused unchanged). */
    private ChessBoardGUI boardPanel;

    /** Side panel with move history, captured pieces, and Undo. */
    private final HistoryPanel historyPanel;

    /** Shows whose turn it is above the board. */
    private final JLabel statusLabel = new JLabel(" ", SwingConstants.CENTER);

    /** Shared file chooser so it remembers the last folder used. */
    private final JFileChooser fileChooser = new JFileChooser();

    /**
     * Creates the game window and starts a new game.
     */
    public ChessGameFrame() {
        super("Chess - Team NoLaptop");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        fileChooser.setFileFilter(new FileNameExtensionFilter("Chess save (*.chess)", "chess"));

        historyPanel = new HistoryPanel(this::undo);
        add(historyPanel, BorderLayout.EAST);
        statusLabel.setFont(statusLabel.getFont().deriveFont(Font.BOLD, 16f));
        statusLabel.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        add(statusLabel, BorderLayout.NORTH);
        setJMenuBar(createMenuBar());

        startGame(new TrackedBoard());
        pack();
        setLocationRelativeTo(null);
    }

    /**
     * Builds the menu bar with the Game and Edit menus.
     *
     * @return the menu bar
     */
    private JMenuBar createMenuBar() {
        int shortcut = Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();

        JMenu gameMenu = new JMenu("Game");
        gameMenu.setMnemonic(KeyEvent.VK_G);
        gameMenu.add(menuItem("New Game", KeyEvent.VK_N, shortcut, this::newGame));
        gameMenu.add(menuItem("Save Game...", KeyEvent.VK_S, shortcut, this::saveGame));
        gameMenu.add(menuItem("Load Game...", KeyEvent.VK_O, shortcut, this::loadGame));
        gameMenu.addSeparator();
        gameMenu.add(menuItem("Exit", KeyEvent.VK_Q, shortcut, () -> System.exit(0)));

        JMenu editMenu = new JMenu("Edit");
        editMenu.setMnemonic(KeyEvent.VK_E);
        editMenu.add(menuItem("Undo Move", KeyEvent.VK_Z, shortcut, this::undo));

        JMenuBar bar = new JMenuBar();
        bar.add(gameMenu);
        bar.add(editMenu);
        return bar;
    }

    /**
     * Creates a menu item with a keyboard shortcut.
     *
     * @param text      the item's label
     * @param key       the shortcut key
     * @param modifiers the shortcut modifier keys (Ctrl, or Cmd on a Mac)
     * @param action    what the item does
     * @return the menu item
     */
    private static JMenuItem menuItem(String text, int key, int modifiers, Runnable action) {
        JMenuItem item = new JMenuItem(text);
        item.setAccelerator(KeyStroke.getKeyStroke(key, modifiers));
        item.addActionListener(e -> action.run());
        return item;
    }

    /**
     * Shows a board in the window, replacing the previous one.
     * Used for a new game, after Undo, and after Load Game.
     *
     * @param newBoard the board to play on
     */
    private void startGame(TrackedBoard newBoard) {
        if (boardPanel != null) {
            remove(boardPanel);
        }
        board = newBoard;
        board.setMoveListener(this::onMove);
        boardPanel = new ChessBoardGUI(board);
        add(boardPanel, BorderLayout.CENTER);
        historyPanel.update(board.getHistory());
        updateStatus();
        revalidate();
        repaint();
    }

    /**
     * Updates the label above the board: whose turn it is, whether that
     * player is in check, or how the game ended.
     */
    private void updateStatus() {
        String text;
        Color color = Color.BLACK;
        if (board.isCheckmated()) {
            text = "Checkmate! " + MoveRecord.colorName(board.getWinner()) + " wins";
            color = new Color(170, 20, 20);
        } else if (board.isStalemated()) {
            text = "Stalemate - the game is a draw";
            color = new Color(170, 20, 20);
        } else if (board.isInCheck(board.getCurrentTurn())) {
            text = MoveRecord.colorName(board.getCurrentTurn()) + " to move - CHECK!";
            color = new Color(200, 40, 40);
        } else {
            text = MoveRecord.colorName(board.getCurrentTurn()) + " to move";
        }
        statusLabel.setText(text);
        statusLabel.setForeground(color);
    }

    /**
     * Called after every move: updates the history panel and status label,
     * and announces the result if the move ended the game.
     *
     * @param move the move that was just made
     */
    private void onMove(MoveRecord move) {
        historyPanel.update(board.getHistory());
        updateStatus();
        if (board.isGameOver()) {
            // Let the board finish redrawing first, so the final position is
            // shown behind the pop-up.
            SwingUtilities.invokeLater(this::announceResult);
        }
    }

    /**
     * Shows a pop-up announcing the winner (checkmate) or a draw (stalemate).
     * The window stays open: the board is locked, and the player can start a
     * new game, undo the last move, or load a saved game.
     */
    private void announceResult() {
        if (board.isCheckmated()) {
            String winner = MoveRecord.colorName(board.getWinner());
            String loser = MoveRecord.colorName(1 - board.getWinner());
            JOptionPane.showMessageDialog(this,
                    "Checkmate! The " + loser + " King cannot escape.\n\n"
                            + winner + " wins the game.",
                    "Game Over - " + winner + " Wins",
                    JOptionPane.INFORMATION_MESSAGE);
        } else if (board.isStalemated()) {
            JOptionPane.showMessageDialog(this,
                    "Stalemate! " + MoveRecord.colorName(board.getCurrentTurn())
                            + " has no legal move but is not in check.\n\n"
                            + "The game is a draw.",
                    "Game Over - Draw",
                    JOptionPane.INFORMATION_MESSAGE);
        }
    }

    /**
     * Feature 1: starts a new game, putting every piece back in its
     * starting position and clearing the history.
     */
    private void newGame() {
        if (!board.getHistory().isEmpty()) {
            int choice = JOptionPane.showConfirmDialog(this,
                    "Start a new game? The current game will be lost unless you saved it.",
                    "New Game", JOptionPane.OK_CANCEL_OPTION);
            if (choice != JOptionPane.OK_OPTION) {
                return;
            }
        }
        startGame(new TrackedBoard());
    }

    /**
     * Feature 3: takes back the last move, putting back any piece it captured.
     * The board is rebuilt by replaying every move except the last one.
     */
    private void undo() {
        List<int[]> moves = board.getMoveList();
        if (moves.isEmpty()) {
            Toolkit.getDefaultToolkit().beep();
            return;
        }
        moves.remove(moves.size() - 1);
        startGame(TrackedBoard.replay(moves));
    }

    /**
     * Feature 1: saves the game to a text file, one move per line (e.g. "e2 e4").
     */
    private void saveGame() {
        fileChooser.setSelectedFile(new File("my-game.chess"));
        if (fileChooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = fileChooser.getSelectedFile();
        if (!file.getName().contains(".")) {
            file = new File(file.getPath() + ".chess");
        }

        List<String> lines = new ArrayList<>();
        lines.add(SAVE_HEADER);
        for (MoveRecord move : board.getHistory()) {
            lines.add(move.toSaveString());
        }
        try {
            Files.write(file.toPath(), lines, StandardCharsets.UTF_8);
            JOptionPane.showMessageDialog(this,
                    "Game saved (" + board.getHistory().size() + " moves) to:\n" + file,
                    "Save Game", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException ex) {
            showError("Could not save the game:\n" + ex.getMessage());
        }
    }

    /**
     * Feature 1: loads a saved game and restores the board exactly as it was.
     */
    private void loadGame() {
        if (fileChooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = fileChooser.getSelectedFile();
        try {
            List<int[]> moves = readSaveFile(file);
            startGame(TrackedBoard.replay(moves));
            if (board.isGameOver()) {
                announceResult();
            }
        } catch (IOException ex) {
            showError("Could not read the file:\n" + ex.getMessage());
        } catch (IllegalArgumentException ex) {
            showError("This is not a valid saved game:\n" + ex.getMessage());
        }
    }

    /**
     * Reads the moves from a save file.
     *
     * @param file the file to read
     * @return the moves as {fromRank, fromFile, toRank, toFile} arrays
     * @throws IOException              if the file cannot be read
     * @throws IllegalArgumentException if the file is not in the save format
     */
    private static List<int[]> readSaveFile(File file) throws IOException {
        List<String> lines = Files.readAllLines(file.toPath(), StandardCharsets.UTF_8);
        if (lines.isEmpty() || !lines.get(0).trim().equals(SAVE_HEADER)) {
            throw new IllegalArgumentException("Missing \"" + SAVE_HEADER + "\" header.");
        }
        List<int[]> moves = new ArrayList<>();
        for (int i = 1; i < lines.size(); i++) {
            String line = lines.get(i).trim().toLowerCase();
            if (line.isEmpty()) {
                continue;
            }
            if (!line.matches("[a-h][1-8] [a-h][1-8]")) {
                throw new IllegalArgumentException("Line " + (i + 1) + ": \"" + line + "\"");
            }
            moves.add(new int[] {
                '8' - line.charAt(1), line.charAt(0) - 'a',
                '8' - line.charAt(4), line.charAt(3) - 'a'
            });
        }
        return moves;
    }

    /**
     * Shows an error message.
     *
     * @param message the message
     */
    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Error", JOptionPane.ERROR_MESSAGE);
    }

    /**
     * Opens the chess game window.
     *
     * @param args command-line arguments (unused)
     */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new ChessGameFrame().setVisible(true));
    }
}
