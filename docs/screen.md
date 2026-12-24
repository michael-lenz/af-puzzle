# The game screen

<a id="doc-5559c320"></a>

Reference.

Part of [The documents of af-puzzle](README.md#doc-ac84ad2f).

The app opens on one screen that shows the current game: from the top, the current score and the high score, the board and the offer (REQ-0007, REQ-0020, REQ-0022).
The high score stands beside the score, and below it where the screen is too narrow for both in one row.
The player places a piece by dragging it from the offer onto the board and releasing it, the pieces in any order (REQ-0009, REQ-0011).

| Part | What it shows |
|---|---|
| score | the points of the game, as `Score: 0` |
| high score | the highest score a game has ended with, as `High score: 0` before the first one has ended; nothing while it is being read or when it cannot be read (REQ-0022, ADR-0008) |
| board | a square grid of the configured size, each cell empty or occupied |
| offer | the pieces of the offer not yet placed, side by side, all drawn with cells of one size; each was drawn independently of the others, so that an offer can hold the same piece more than once (REQ-0008, ADR-0007) |

For example, the first start of the app with the values of [the configuration file](configuration.md#doc-c31525cf) as delivered shows the score 0, the high score 0, an empty board of 10 × 10 cells and three pieces.
One piece is dragged at a time: a second finger takes no other piece.
While a piece is dragged, it follows the finger, its cells as large as those of the board, and its place in the offer is empty.
Each of its squares is drawn smaller than its cell, so that the preview shows around it where the piece lies on its target.
Its target is where its cells lie nearest on the board's grid, and the board previews it (REQ-0015):

| Target | Preview | On release |
|---|---|---|
| every cell of the piece on an empty cell of the board | a light blue frame in each of those cells, around the piece's square | the piece is placed, as the steps below say (REQ-0012) |
| a cell of the piece on an occupied cell, or some cells outside the board | a red frame in each of its cells on the board | the piece returns to the offer (REQ-0014) |
| every cell of the piece outside the board | none | the piece returns to the offer |

For example, a piece of two cells side by side, dragged so that one cell lies beyond the right edge of the board, shows a red frame around its other square.
A piece that returns to the offer leaves the board and the score as they were.

A valid placement does the following, in this order:

1. The cells the piece covers become occupied, and the piece leaves the offer (REQ-0013).
2. All rows and columns that are now full are cleared at the same time, and every other cell keeps its state, so that nothing moves into the emptied cells (REQ-0016, REQ-0017).
3. The score rises by the points for each cell of the piece and by those for the lines cleared (REQ-0018, REQ-0019), as [the configuration file](configuration.md#doc-c31525cf) sets them.
4. Where the piece was the last one of the offer, new pieces are offered; until then none are (REQ-0010).
5. Where no piece of the offer now fits anywhere on the board, the game ends (REQ-0024).

For example, with the values of the configuration file as delivered, a single cell that fills a row and a column at once clears both and scores 41 points: 1 for the cell and 10 × 2² for the two lines.

The screen has no control that rotates or mirrors a piece (REQ-0006) and nothing that runs against time (REQ-0023).
Opening the app continues the game in progress, and starts a new one where there is none (REQ-0026, ADR-0009).
Until the [saved game](storage.md#doc-733f9613) has been read, the screen shows no score, board or offer.

At the end of a game and for a saved game that cannot be read, a card lies over the screen, and nothing behind it can be touched:

| Case | What the card says | Its button |
|---|---|---|
| no piece of the offer fits the board | `Game over`, the final score and, when it can be read, the high score (REQ-0025) | `New game` starts one |
| the saved game cannot be read | what went wrong: it could not be opened, is damaged, is from another version of the app, or does not fit the rules of this version; a new game has started (REQ-0027) | `OK` closes the card |

For example, a saved game of a board of 8 × 8 cells, opened by a build whose board has 10 × 10, does not fit the rules of this version.

The texts of the screen are string resources in `app/src/main/res/values/strings.xml`, so that they can be translated without a change to the code (REQ-0029): [Add a language to the app](translating.md#doc-6e16e383).
The app is delivered in English (REQ-0029).
The debug package holds two more languages, which the build makes up from the English texts to test the translation: in `en-XA` each text stands in square brackets, and in `ar-XB` it runs from right to left.
For example, in `en-XA` the score begins with `[Šçöŕé:`.
A device offers both among its languages once its developer options are turned on ([Test your app with pseudolocales](https://developer.android.com/guide/topics/resources/pseudolocales)).
