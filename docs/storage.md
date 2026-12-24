# What the app stores

<a id="doc-733f9613"></a>

Reference.

Part of [The documents of af-puzzle](README.md#doc-ac84ad2f); read first: [The configuration file](configuration.md#doc-c31525cf), [The game screen](screen.md#doc-5559c320).

The app stores the game in progress and the high score, so that both are there after the app was closed (REQ-0021, REQ-0026).
Each is a JSON file of its own in the app's private storage, in the directory that Android gives the app as `filesDir` (ADR-0006):

| File | What it holds | When it is written | When it is deleted |
|---|---|---|---|
| `game.json` | the board, the pieces left in the offer and the score | when a new game starts, and after every placement that does not end the game | when the game ends, after the high score where that changes; it is kept where the high score cannot be written |
| `high-score.json` | the high score | when a game ends with a higher score, or when the stored high score cannot be read at the end of a game (ADR-0008) | never |

A write replaces the file as a whole, and one that fails or is interrupted leaves the former content.
A file that does not exist means that nothing is stored: no game in progress, or a high score of 0.

For example, an app closed after the third placement of a game has the board, the offer and the score as they were after that placement in `game.json`, and `high-score.json` as the last game that changed it left it.

Each file is one JSON object with the keys below; each key is required, and no other key is accepted.

| File | Key | What it holds | Form |
|---|---|---|---|
| both | `version` | the version of the file's format | a whole number, now 1 |
| `game.json` | `board` | the cells of the board | a list of texts, one for each row from the top, `X` an occupied cell and `.` an empty one |
| `game.json` | `offer` | the pieces not yet placed, from the left | a list of pieces, each a list of texts that draws its shape as `rows` does in [the configuration file](configuration.md#doc-c31525cf) |
| `game.json` | `score` | the score of the game | a whole number, at most 9223372036854775807 |
| `high-score.json` | `highScore` | the high score | a whole number, at most 9223372036854775807 |

A whole number is written as in the configuration file.
A piece is held by its shape and not by a reference to the catalogue, so a saved piece can still be placed after the catalogue changed (ADR-0006).
The same shape can stand in `offer` more than once.

This `game.json` holds a game on a board of 10 × 10 cells after its first placement, that of three cells side by side in the bottom left corner, which scored 3 points:

```json
{
  "version": 1,
  "board": [
    "..........",
    "..........",
    "..........",
    "..........",
    "..........",
    "..........",
    "..........",
    "..........",
    "..........",
    "XXX......."
  ],
  "offer": [
    ["X"],
    ["X.", "XX"]
  ],
  "score": 3
}
```

This `high-score.json` holds a high score of 120 points:

```json
{ "version": 1, "highScore": 120 }
```

The app writes each file on one line without spaces, and reads it with or without line breaks and spaces between its parts.
These two examples are not checked automatically: no test of the project reads this document.

A file that exists cannot be read in these cases (ADR-0006):

| Case | `game.json` | `high-score.json` |
|---|---|---|
| it could not be opened | reading the file fails | reading the file fails |
| it is damaged | it is not one JSON object, a key is missing or is not one of its keys, or a value has not the form above, where that is not a case of a row below | the same |
| it is from another version of the app | `version` is a whole number other than 1, whatever else the object holds | the same |
| it does not fit the rules of this version | the board has not the configured size or holds a full line, the offer holds no piece or more than the configured number, a piece is wider or higher than the board, no piece of the offer fits the board, or the score is below 0 | the high score is below 0 |

For example, `{ "version": 2 }` is from another version of the app in either file, and `{ "version": 1 }` is damaged.
What the app shows in each case for the saved game, and what it shows in place of a high score that cannot be read, [The game screen](screen.md#doc-5559c320) says.
