# AI Usage — AI Chess Player (Extra Credit B)

## Computer opponent
- Asked: Add a computer opponent that makes legal moves against a human, with
  minimal changes to teammates' files.
- Used or changed: New class `gui/ComputerPlayer.java`. For every legal move it
  plays the move on a private copy of the game, takes checkmate-in-one if
  available, otherwise scores material after the move minus the opponent's
  best recapture, with a small bonus for check, a stalemate penalty when ahead,
  and a little randomness. `ChessGameFrame` got a "Play vs Computer (Black)"
  menu checkbox, a short-delay move trigger, and Undo that takes back both plies.
- Result: Added `ComputerPlayerTest` (5 tests). Computer-vs-computer games never
  produced an illegal move, and the computer beat a random-move player 10/10.
- AI created the commit: No.
