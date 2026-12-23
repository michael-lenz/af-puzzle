# The game screen

<a id="doc-5559c320"></a>

Reference.

Part of [The documents of af-puzzle](README.md#doc-ac84ad2f).

The app opens on one screen that shows the current game: from the top, the current score, the board and the offer (REQ-0007, REQ-0020).
The player places a piece by dragging it from the offer onto the board and releasing it, the pieces in any order (REQ-0009, REQ-0011).
The game is not stored: it lasts while the app's process holds it (TASK-0005).

| Part | What it shows |
|---|---|
| score | the points of the game, as `Score: 0` |
| board | a square grid of the configured size, each cell empty or occupied |
| offer | the pieces of the offer not yet placed, side by side, all drawn with cells of one size |

For example, a new game with the values of [the configuration file](configuration.md#doc-c31525cf) as delivered shows the score 0, an empty board of 10 × 10 cells and three pieces.
While a piece is dragged, it follows the finger, its cells as large as those of the board, and its place in the offer is empty.
Its target is where its cells lie nearest on the board's grid, and the board previews it (REQ-0015):

| Target | Preview | On release |
|---|---|---|
| every cell of the piece on an empty cell of the board | those cells in light blue | the piece is placed, and the score rises |
| a cell of the piece on an occupied cell, or some cells outside the board | its cells on the board in red | the piece returns to the offer (REQ-0014) |
| every cell of the piece outside the board | none | the piece returns to the offer |

For example, a piece of two cells side by side, dragged so that one cell lies beyond the right edge of the board, shows its other cell in red.
The screen has no control that rotates or mirrors a piece (REQ-0006) and nothing that runs against time (REQ-0023).
Its texts are string resources in `app/src/main/res/values/strings.xml`.
