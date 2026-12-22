# The game screen

<a id="doc-5559c320"></a>

Reference.

Part of [The documents of af-puzzle](README.md#doc-ac84ad2f).

The app opens on one screen that shows the current game: from the top, the current score, the board and the offer (REQ-0007, REQ-0020).
The screen shows a game and takes no input: a piece cannot yet be placed (TASK-0004).
The game is not stored: it lasts while the app's process holds it (TASK-0005).

| Part | What it shows |
|---|---|
| score | the points of the game, as `Score: 0` |
| board | a square grid of the configured size, each cell empty or occupied |
| offer | the pieces of the offer not yet placed, side by side, all drawn with cells of one size |

For example, a new game with the values of [the configuration file](configuration.md#doc-c31525cf) as delivered shows the score 0, an empty board of 10 × 10 cells and three pieces.
The screen has no control that rotates or mirrors a piece (REQ-0006) and nothing that runs against time (REQ-0023).
Its texts are string resources in `app/src/main/res/values/strings.xml`.
