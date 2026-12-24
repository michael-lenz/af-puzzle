# The configuration file

<a id="doc-c31525cf"></a>

Reference.

Part of [The documents of af-puzzle](README.md#doc-ac84ad2f).

The file `game/src/main/resources/game-config.json` sets the configurable values of the game (REQ-0028, ADR-0005).
It is packed into the app when the app is built, so a change takes effect with the next build.
The file is one JSON object with the five keys below; each is required, and no other key is accepted.

| Key | What it sets | Valid values | Value in the file |
|---|---|---|---|
| `boardSize` | the number of cells along each side of the square board | a whole number from 8 to 10 | 10 |
| `offerSize` | the number of pieces in one offer | a whole number from 1 to 5 | 3 |
| `pointsPerCell` | the points for each placed cell | a whole number from 0 to 2147483647 | 1 |
| `lineBonus` | the line bonus: clearing n lines with one placement scores it times n² | a whole number from 0 to 2147483647 | 10 |
| `pieces` | the catalogue the offers are drawn from | a list of at least one piece | the 19 pieces of REQ-0005, each of weight 1 |

A piece is an object with the two keys `rows` and `weight`, both required, and no other key:

- `rows` draws the shape, one text for each row from the top, `X` a cell of the piece and `.` none. All rows are of equal length. The shape has 1 to 9 cells joined by their edges, no empty row or column at its border, is neither wider nor higher than the board, and stands in the list once.
- `weight` is a whole number from 0 to 2147483647. The chance of a piece at a draw is its weight divided by the sum of all weights, so a piece of weight 0 is never drawn. At least one weight is above 0.

A whole number is written without quotes, fraction or exponent.

This file offers one piece a round on a board of 8 × 8 cells, a single cell three times as often as a corner:

```json
{
  "boardSize": 8,
  "offerSize": 1,
  "pointsPerCell": 1,
  "lineBonus": 20,
  "pieces": [
    { "rows": ["X"], "weight": 3 },
    { "rows": ["X.", "XX"], "weight": 1 }
  ]
}
```

A test of the module `game` reads the file and fails, naming the key and the rule broken, when the file is not valid.
[The project's check](onboarding.md#doc-32f2b0c0) runs that test.
`gradle assembleDebug` alone does not: it builds a package from an invalid file without a warning, and the app in that package does not start (ADR-0005).
It ends as it is opened with an `InvalidConfigException`, whose message names the key and the rule broken as the test does.
