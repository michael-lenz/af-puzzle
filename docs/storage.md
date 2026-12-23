# What the app stores

<a id="doc-733f9613"></a>

Reference.

Part of [The documents of af-puzzle](README.md#doc-ac84ad2f); read first: [The game screen](screen.md#doc-5559c320).

The app stores the game in progress and the high score, so that both are there after the app was closed (REQ-0021, REQ-0026).
Each is a JSON file of its own in the app's private storage (ADR-0006):

| File | What it holds | When it is written | When it is deleted |
|---|---|---|---|
| `game.json` | the board, the pieces left in the offer and the score | when a new game starts, and after every placement that does not end the game | when the game ends, after the high score where that changes; it is kept where the high score cannot be written |
| `high-score.json` | the high score | when a game ends with a higher score, or when the stored high score cannot be read at the end of a game (ADR-0008) | never |

A write replaces the file as a whole, and one that fails or is interrupted leaves the former content.
Each file also holds `version`, the version of its format, which is 1.

For example, an app closed after the third placement of a game has the board, the offer and the score as they were after that placement in `game.json`, and `high-score.json` as the last game that changed it left it.
