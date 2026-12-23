# The game screen

<a id="doc-5559c320"></a>

Reference.

Part of [The documents of af-puzzle](README.md#doc-ac84ad2f).

The app opens on one screen that shows the current game: from the top, the current score and the high score, the board and the offer (REQ-0007, REQ-0020, REQ-0022).
The high score stands beside the score, and below it where the screen is too narrow for both in one row.
The player places a piece by dragging it from the offer onto the board and releasing it, the pieces in any order (REQ-0009, REQ-0011).
The app stores the game in progress after every placement and the high score at the end of a game, so that both are there after the app was closed (REQ-0021, REQ-0026, ADR-0006).

| Part | What it shows |
|---|---|
| score | the points of the game, as `Score: 0` |
| high score | the highest score a game has ended with, as `High score: 0` before the first one has ended; nothing while it is being read or when it cannot be read (REQ-0022, ADR-0008) |
| board | a square grid of the configured size, each cell empty or occupied |
| offer | the pieces of the offer not yet placed, side by side, all drawn with cells of one size |

For example, the first start of the app with the values of [the configuration file](configuration.md#doc-c31525cf) as delivered shows the score 0, the high score 0, an empty board of 10 × 10 cells and three pieces.
While a piece is dragged, it follows the finger, its cells as large as those of the board, and its place in the offer is empty.
Each of its squares is drawn smaller than its cell, so that the preview shows around it where the piece lies on its target.
Its target is where its cells lie nearest on the board's grid, and the board previews it (REQ-0015):

| Target | Preview | On release |
|---|---|---|
| every cell of the piece on an empty cell of the board | a light blue frame in each of those cells, around the piece's square | the piece is placed, and the score rises |
| a cell of the piece on an occupied cell, or some cells outside the board | a red frame in each of its cells on the board | the piece returns to the offer (REQ-0014) |
| every cell of the piece outside the board | none | the piece returns to the offer |

For example, a piece of two cells side by side, dragged so that one cell lies beyond the right edge of the board, shows a red frame around its other square.
The screen has no control that rotates or mirrors a piece (REQ-0006) and nothing that runs against time (REQ-0023).
Opening the app continues the game in progress, and starts a new one where there is none (REQ-0026, ADR-0009).
Until the saved game has been read, the screen shows no score, board or offer.

At the end of a game and for a saved game that cannot be read, a card lies over the screen, and nothing behind it can be touched:

| Case | What the card says | Its button |
|---|---|---|
| no piece of the offer fits the board | `Game over`, the final score and, when it can be read, the high score (REQ-0025) | `New game` starts one |
| the saved game cannot be read | what went wrong: it could not be opened, is damaged, is from another version of the app, or does not fit the rules of this version; a new game has started (REQ-0027) | `OK` closes the card |

For example, a saved game of a board of 8 × 8 cells, opened by a build whose board has 10 × 10, does not fit the rules of this version.

Its texts are string resources in `app/src/main/res/values/strings.xml`.
