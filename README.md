# Team NoLaptop Chess

A two-player chess game with a Swing GUI and an optional computer opponent,
built for CS 3354.004 (Phase 3: the Phase 1 backend rules integrated with the
Phase 2 GUI).

**Team:** Orlando Pina-Tovar, Bryce Gill, Pratyush Karki, Karsten Salinas

## How to run

Requires a Java Development Kit (JDK 11 or newer) with `javac` and `java` on your PATH.

From the project folder:

```text
# Windows (PowerShell)
javac -d out (Get-ChildItem -Recurse src -Filter *.java).FullName
java -cp out Main

# macOS / Linux
javac -d out $(find src -name "*.java")
java -cp out Main
```

### Run the tests (JUnit 5, included in `lib/`)

```text
# Windows (PowerShell)
javac -d out (Get-ChildItem -Recurse src -Filter *.java).FullName
javac -d out -cp "out;lib/junit-platform-console-standalone-1.14.4.jar" (Get-ChildItem -Recurse test -Filter *.java).FullName
java -jar lib/junit-platform-console-standalone-1.14.4.jar execute -cp out --scan-classpath

# macOS / Linux
javac -d out $(find src -name "*.java")
javac -d out -cp "out:lib/junit-platform-console-standalone-1.14.4.jar" $(find test -name "*.java")
java -jar lib/junit-platform-console-standalone-1.14.4.jar execute -cp out --scan-classpath
```

All 35 tests should pass.

## How to play

- Click a piece, then click its destination square (or drag and drop it).
- White moves first; the label above the board shows whose turn it is.
- Illegal moves (wrong turn, wrong movement, or leaving your own King in check)
  are rejected: the board does not change and the turn does not switch.
- When a King is in check its square turns red and the label shows **CHECK!**
- At checkmate a pop-up announces the winner and the board locks.
- Menu bar: **New Game**, **Save Game**, **Load Game**, **Play vs Computer (Black)**.
  Side panel: move history, captured pieces, and **Undo**.

### Playing against the computer

Choose **Game > Play vs Computer (Black)**. You play White and the computer
replies as Black after a short pause. **Undo** takes back your move and the
computer's reply. Untick the menu item to go back to two human players.

The computer only plays legal moves. It tries every legal move on a private
copy of the game, plays a checkmate in one when it finds it, and otherwise
prefers moves that win material without leaving a piece to be captured in reply.
It looks one move ahead, so it is a beginner-level opponent. It does not castle.

## Implemented features

**Required**

- Normal movement for all six piece types, captures, alternating turns
- Check detection with a visual indicator (red King square + status label)
- Moves that leave your own King in check are rejected
- Checkmate detection, winner announcement, and board lock
- The GUI always reflects the backend state (it reads and updates the same
  `Board` that enforces the rules)

**Optional rules implemented**

- Castling (king side and queen side, with all standard conditions)
- Pawn promotion (automatic promotion to a Queen)
- Stalemate (declared as a draw)

**Extras**

- Move history, captured pieces, Undo, Save/Load game
- Computer opponent (Extra Credit B)

## Architecture

```
ChessGameFrame (window, status label, menus, pop-ups)
 ├─ ChessBoardGUI    (draws the board, handles clicks and drags) ──► Board
 ├─ HistoryPanel     (move list, captured pieces, Undo)
 ├─ ComputerPlayer   (chooses Black's move; reads the game, never changes it)
 └─ TrackedBoard     (extends Board; records moves, detects checkmate/stalemate)
        └─ Board     (grid of Piece, turn order, legality, check, checkmate, castling)
              └─ Piece ◄── Pawn, Rook, Knight, Bishop, Queen, King
```

`TrackedBoard` is the integration point: after each legal move it asks `Board`
whether the player to move is checkmated or stalemated, and notifies
`ChessGameFrame`, which updates the status label and shows the result.
`ComputerPlayer` is called by `ChessGameFrame` when it is the computer's turn;
it works on a copy of the game, then the chosen move goes through the normal
`TrackedBoard.movePiece`, so it follows exactly the same rules as a human.
The full UML class diagram is in the Phase 3 submission PDF.

## Known limitations

- Pawn promotion always promotes to a Queen (no piece-choice dialog).
- En passant is not implemented.
- Draws other than stalemate (threefold repetition, fifty-move rule,
  insufficient material) are not detected.
- The computer does not castle and only looks one move ahead.
- Save files store the list of moves; Undo and Load replay them from the start.

## Project layout

```
src/Pieces/   Piece and its six subclasses
src/board/    Board: rules, check, checkmate, castling
src/gui/      ChessGameFrame, ChessBoardGUI, HistoryPanel, TrackedBoard,
              MoveRecord, ComputerPlayer
src/game/     Game: Phase 1 console version (java -cp out game.Game)
test/         JUnit tests (board rules; check, checkmate, stalemate,
              promotion, castling; computer player)
docs/         Javadoc, AI usage logs (docs/ai-usage), screenshots (docs/images)
```

## AI usage

Per-session AI usage records are in [`docs/ai-usage/`](docs/ai-usage/).
