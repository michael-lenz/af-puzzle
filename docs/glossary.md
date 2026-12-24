# The glossary

<a id="doc-c2980fa2"></a>

Reference.

Part of [The documents of af-puzzle](README.md#doc-ac84ad2f).

This glossary gives each term of af-puzzle the one meaning it has in the project's documentation and in the records of its register.
It covers the terms of the game and those of the work on the app.
It ends where the terms of autofac begin, such as the kinds of its records and the roles of its agents, which autofac's own glossary defines.
A requirement or a decision named in an entry is what the entry rests on, and counts where the two differ.

| Term | Meaning |
|---|---|
| acceptance test | a test under `acceptance/` that meets the app by its screen alone and runs apart from the project's check (ADR-0015): [Acceptance tests](onboarding.md#doc-cd249376) |
| accessibility state | the words by which a part of the screen tells an accessibility service, such as a screen reader, the state it is in, as `Occupied` for a cell of the board: [Acceptance tests](onboarding.md#doc-cd249376) |
| AF Puzzle | the app this project makes, a block puzzle (ADR-0003); af-puzzle is the project and its repository |
| agent | an AI model that autofac runs to work on the project |
| autofac | the software that runs the agents which work on this project, while a person decides |
| backlog | the milestone of the requirements that no release is planned for yet |
| block puzzle | a game in which the player places pieces on a board to fill lines, which are then cleared; here always the game REQ-0001 to REQ-0025 describe, in which no piece falls and no time runs |
| board | the square grid of cells on which the player places the pieces (REQ-0001) |
| card | the panel with a text and one button that lies over the screen at the end of a game and for a saved game that cannot be read: [The game screen](screen.md#doc-5559c320) |
| catalogue | the set of all pieces that a draw can give, each with its weight (REQ-0005); [the configuration file](configuration.md#doc-c31525cf) sets it |
| cell | one square place of the board, empty or occupied (REQ-0002), or one of the equal squares a piece consists of (REQ-0004); where the text does not say of which, it is a cell of the board |
| clear | to empty every cell of a full line (REQ-0016) |
| configuration file | the file that sets the configurable values of the game (REQ-0028): [The configuration file](configuration.md#doc-c31525cf) |
| debug package | the installable file of the app that `gradle assembleDebug` builds, meant for trying the app |
| draw | the random choice of a piece from the catalogue for an offer (REQ-0008); of the text form of a shape in the configuration file, to draw means to picture it |
| final score | the score of a game at its end (REQ-0025) |
| game | one play from an empty board to the point where no piece of the offer fits (REQ-0003, REQ-0024); with "the" and no particular play in view, the block puzzle itself; as `game` in code type, the module that holds its rules (ADR-0002) |
| game in progress | a game that has started and has not ended (REQ-0026) |
| high score | the highest score with which a game has ended, as the app stores it (REQ-0021) |
| line | a row or a column of the board; it is full when all its cells are occupied (REQ-0016) |
| line bonus | the configurable number of points from which the score for cleared lines is reckoned (REQ-0019) |
| main line | the branch `main` of the repository, which holds what has been merged |
| milestone | a stage of the project's schedule; each but the backlog is one release (ADR-0011): [Releases and milestones](onboarding.md#doc-da2ffe43) |
| offer | the pieces drawn together for the player to place, or those of them not yet placed (REQ-0007, REQ-0010) |
| piece | a fixed shape of cells joined by their edges, which the player places as a whole (REQ-0004); each orientation of a shape is a piece of its own (REQ-0005) |
| placement | the release of a dragged piece at its target (REQ-0011); it is valid when every cell of the piece lies on an empty cell of the board, and invalid otherwise (REQ-0012) |
| preview | the marking on the board that shows the target of a piece while it is dragged (REQ-0015) |
| project's check | the commands that every branch passes before it is pushed: [Run the check and judge a red](onboarding.md#doc-32f2b0c0) |
| register | the repository `af-puzzle-pm`, which holds the project's records, such as its requirements and decisions |
| release | a version of the app that a tag on the main line marks (ADR-0011): [Releasing a milestone](releasing.md#doc-5bb89bee); of a piece, the end of its dragging, when the player lifts the finger (REQ-0011) |
| release candidate | a commit of the main line that is checked in order to be released (ADR-0011): [Check the commit](releasing.md#doc-86bfd14c) |
| round | the span from one offer to the next (REQ-0007) |
| saved game | the game in progress as the app has stored it on the device (REQ-0026, ADR-0006) |
| score | the points a game has given so far, for placed cells and for cleared lines (REQ-0018, REQ-0019) |
| target | the cells on which a dragged piece would lie if it were released at that moment (REQ-0015); it can lie partly or wholly outside the board |
| test tag | a name the code gives a part of the screen, by which a test finds it and which the player does not see (ADR-0015): [Acceptance tests](onboarding.md#doc-cd249376) |
| toolchain | the tools that build and check the app: [The toolchain](onboarding.md#doc-ca8e9117) |
| weight | the number that sets how often a piece is drawn in proportion to the others (REQ-0008) |
