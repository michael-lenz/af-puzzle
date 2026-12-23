# Joining af-puzzle

*User guide.*

<a id="doc-97a53e3f"></a>

Part of [The documents of af-puzzle](README.md#doc-ac84ad2f).

This document states what a person or an agent needs to work on af-puzzle beside the rules autofac gives for every project, which autofac's repository holds in `src/autofac/prompts/startup/` (version 1.0.0rc2).
Its reader is a person joining the project and an agent of the project's autofac instance, who uses it to make and check a change.
It ends where the rules for every project begin, and it does not say how a reader of the public repository builds the app.

Its chapters:

- [What this is](#doc-ff6d63a1): the game, the language and the licence.
- [Where things are](#doc-29936acb): the repositories, the directories, the documentation and the shared paths.
- [The toolchain](#doc-ca8e9117): what builds the app and what an agent's job lacks.
- [Which checks run when](#doc-5f22aeff): the check and the release check, and when they run.
- [Run the check and judge a red](#doc-32f2b0c0): the commands of the check, and whether a red at the push is yours.
- [How a change is finished](#doc-c986061c): what a branch carries beside the code.
- [Acceptance tests](#doc-cd249376): how a test of the app as its user meets it is written and run.
- [Releases and milestones](#doc-da2ffe43): how the schedule is cut and what a release is.

## What this is

<a id="doc-ff6d63a1"></a>

Explanation.

Part of [Joining af-puzzle](#doc-97a53e3f).

af-puzzle holds AF Puzzle (ADR-0003), a block puzzle game for Android that is meant for everyone and is the first public demo of what autofac can build (REQ-0028, rationale).
The requirements say what the game does; `pmtk-req list` lists them.
The language of the project is English, and the app is to be localisable (REQ-0029).
The project is licensed under the BSD 2-Clause License, whose text is `LICENSE` (REQ-0032).

## Where things are

<a id="doc-29936acb"></a>

Reference.

Part of [Joining af-puzzle](#doc-97a53e3f).

The code and the documentation lie in the repository `af-puzzle`, and the records of the project in the register `af-puzzle-pm`.

| Path in `af-puzzle` | What it holds |
|---|---|
| `app/` | the Android application, module `app` (ADR-0002) |
| `game/` | the rules of the game, module `game`, a plain Kotlin module without Android (ADR-0002) |
| `acceptance/` | the [acceptance tests](#doc-cd249376), Kotlin files under `acceptance/kotlin/` that are no module of their own (ADR-0015) |
| `gradle/libs.versions.toml` | the versions of the libraries and plugins |
| `agent.Dockerfile` | the toolchain of the agents' jobs and of the checks |
| `README.md`, `docs/` | the documentation |

The documentation of the project is `README.md` and the Markdown files under `docs/`.
The project names no shared path.

A decision is read by its id, for example the module boundary:

```
pmtk-adr show ADR-0002
```

Run it in a clone of the register, and expect the record's text, which opens with `id: ADR-0002`.
This example is not checked automatically: it reads the register, which the checks do not read.

## The toolchain

<a id="doc-ca8e9117"></a>

Reference.

Part of [Joining af-puzzle](#doc-97a53e3f).

`agent.Dockerfile` is the toolchain: it installs the JDK, the Android SDK and Gradle, and fetches the dependencies the Gradle files name into the image.

- Gradle is called as `gradle`, for example `gradle assembleDebug`; the repository holds no Gradle wrapper.
- No emulator runs in an agent's container, so no job runs `connectedAndroidTest`. Tests run on the JVM (ADR-0015).
- The checks run without a network, on the dependencies in the image.
- A Robolectric test needs the Android jar of its API level named in `ROBOLECTRIC_ANDROID_ALL` in `agent.Dockerfile` (ADR-0015); without the jar it fails offline and names it.
- The image build takes each of these jars only if its SHA-256 is the one `ROBOLECTRIC_SHA256` in `agent.Dockerfile` names for it, and fails and names the jar otherwise, also where `ROBOLECTRIC_SHA256` names none for it (ADR-0013).
- The image build takes each file `ARTIFACT_SHA256` in `agent.Dockerfile` names, under the same check of its SHA-256, and Gradle in the image takes those module versions from these files alone (ADR-0013). Another version of Robolectric can ask for other versions in that list.
- The image build asks Maven Central for the files of both lists, and where that fails Google's mirror of it (ADR-0013).
- The image build fails where its build of the empty modules cannot download a dependency, and keeps what it downloaded for the next build.
- A job cannot run Docker, so it cannot build the image from a changed `agent.Dockerfile`.

## Which checks run when

<a id="doc-5f22aeff"></a>

Reference.

Part of [Joining af-puzzle](#doc-97a53e3f).

The project has one check, which runs before the work and before the push: the build of the debug package, the unit tests and the lint of every module.
A job that has `AUTOFAC_CHECKS` set runs the check before the push with `autofac finish`, from the checks the instance declares.
A release candidate takes one further check, `gradle assembleRelease`, which runs on the commit to be released (ADR-0011): [Check the commit](releasing.md#doc-86bfd14c).
For example, a branch that changes only a document under `docs/` runs the check before its push as any branch does.
The check compiles the [acceptance tests](#doc-cd249376) and runs none of them (ADR-0015).
The commands of the check and the classification of a red at the push stand in [Run the check and judge a red](#doc-32f2b0c0).

## Run the check and judge a red

<a id="doc-32f2b0c0"></a>

How-to guide.

Part of [Joining af-puzzle](#doc-97a53e3f); read first: [Which checks run when](#doc-5f22aeff).

These steps run the project's check and tell whether a red at the push is one you did not cause.
You need the [toolchain](#doc-ca8e9117) and a checkout of `af-puzzle`.
In the steps, `<commit>` is the id of the main line's commit you merged, `<task>` the name of the failing task, such as `:app:testDebugUnitTest`, and `<class>` the name of the failing test class.
The commands of steps 2 to 4 are not checked automatically: their values exist only after a red.

### The check and a red at the push

Binding.

1. Run the check in the root of the checkout before the work, and on the branch with the main line merged before the push:

   ```
   gradle assembleDebug testDebugUnitTest lintDebug
   ```

   Expect `BUILD SUCCESSFUL` at the end of the output.
   Treat `BUILD FAILED` as a red, and read the task and the test it names above that line.
2. At a red at the push, check out `<commit>` beside your clone:

   ```
   git worktree add --detach /tmp/af-puzzle-main <commit>
   ```

   Expect a line that starts with `HEAD is now at` and gives the id of `<commit>`.
   Where Git says that `/tmp/af-puzzle-main` already exists, run `git worktree remove /tmp/af-puzzle-main` and repeat this step.
3. Run the failing task there:

   ```
   gradle -p /tmp/af-puzzle-main <task>
   ```

   Expect `BUILD FAILED` with the same test, or the same task where no test fails, if the red is one you did not cause.
4. To run the one failing class of a unit test, add `--tests` to the task:

   ```
   gradle -p /tmp/af-puzzle-main <task> --tests '<class>'
   ```

   Expect the same result as in step 3.
5. Count the red as one you did not cause only if the same test, or the same task where no test fails, is red alone at `<commit>`.
   Treat every other red as one you caused.

## How a change is finished

<a id="doc-c986061c"></a>

Reference.

Part of [Joining af-puzzle](#doc-97a53e3f).

[What a change carries](#what-a-change-carries) states what a finished change holds beside its code.
An id in a comment beside a test names no requirement, since `pmtk-req trace` reads none there (pmtk.ADR-0267).
For example, the test `REQ-0001_the board is a square of the configured size` in `game/src/test/kotlin/space/nullvector/afpuzzle/game/BoardAndPieceTest.kt` shows REQ-0001.

### What a change carries

Binding.

- Put a change on a branch, as the rules for every project say.
- Put the tests of the change on that branch.
- Update on that branch the documentation that the change makes untrue.
- Name each requirement a test shows by its id, in the method name of the test alone (ADR-0015).
- Put the id at the start of the name, joined to the rest by `_`.
- Where a test shows several requirements, put their ids one after the other, each followed by `_`.
- Where a branch changes `agent.Dockerfile`, say in its branch note that no job built the image.

## Acceptance tests

<a id="doc-cd249376"></a>

Reference.

Part of [Joining af-puzzle](#doc-97a53e3f); read first: [The toolchain](#doc-ca8e9117).

An acceptance test is a test under `acceptance/` that meets the app by its screen alone and runs apart from the project's check, on the JVM at API level 36 (ADR-0015).
This chapter is for whoever writes one.
A test of the project's check fails, naming the file, where a file under `acceptance/kotlin/` uses code of `app` or `game`.
A test in a package without a run does not run, and a marked test whose assertion holds fails.
The command `gradle testAcceptance`, run in the root of the checkout, runs them all.
It finishes every run even where a test fails, and runs the tests anew at each call.
It ends with `BUILD SUCCESSFUL`, or with `BUILD FAILED` and the names of the failed tests under `Failed acceptance tests:`.
For example, `acceptance/kotlin/acceptance/delivered/OpenTheAppTest.kt` opens the app and waits for its score:

```kotlin
@RunWith(RobolectricTestRunner::class)
class OpenTheAppTest {
    @get:Rule
    val app = App()

    @Test
    fun the_app_opens_and_shows_its_score() {
        app.open()
        app.await(hasText("Score: 0")).assertIsDisplayed()
    }
}
```

This example is not checked automatically: the project's check compiles the test and does not run it.

`App`, in `acceptance/kotlin/acceptance/App.kt`, is a rule of the test that does what the rules below ask of opening and waiting:

| Call | What it does |
|---|---|
| `app.open()` | opens the app by its launch intent; a failure is no `AssertionError` |
| `app.await(<matcher>)` | gives the one part of the screen that `<matcher>` finds, once it is there; an `AssertionError` where it does not come |
| `asked { <action> }` | runs `<action>`; an exception or a timed-out wait in it becomes an `AssertionError` |
| `app.screen` | the test rule of Compose, which reads and touches the screen |

### What a test is derived from

Binding.

- Derive a test from `README.md`, `docs/building.md`, `docs/configuration.md`, `docs/screen.md`, `docs/storage.md` and, for the meaning of a term, `docs/glossary.md`.
- Derive no test from any other document.

### The rules of a test

Binding.

- Put the test in a Kotlin file under `acceptance/kotlin/`, in a package that begins with `acceptance`.
- Name the requirement the test shows in its method name, in the form [How a change is finished](#doc-c986061c) gives.
- Use the libraries of the tests of `app`.
- Open the app by the launch intent of its application id, `space.nullvector.afpuzzle`.
- Act on the app by touch, and read what is displayed.
- Use no class, function or resource of `app` or `game`.
- Read, write and delete no file of the app but those that [What the app stores](storage.md#doc-733f9613) names.
- Find a part of the screen by its text or its accessibility state.
- Where neither singles a part out, find it by a test tag of [the list](#the-states-and-the-test-tags).
- Assert what is displayed at the part a tag finds, not that the tag is there.

### Configurations and runs

Binding.

- Put a test of the project's own configuration in the package `acceptance.delivered`.
- For other values, write a whole configuration file, `acceptance/configurations/<name>.json`, in the format of [The configuration file](configuration.md#doc-c31525cf).
- Put the tests that use it in the package `acceptance.<name>`.
- Change no build file for a new configuration.
- Put no test in a package that has no run.

### A test that is expected to fail

Binding.

- Mark a test that fails because the app does not do what is asked with `@Test(expected = AssertionError::class)`.
- End its name with `_xfail_` and the id of the finding filed against the app, as in `REQ-9990_a_piece_fills_its_cells_xfail_ISSUE-9990`.
- Remove the mark and the ending once the assertion holds.
- Use no `@Ignore`.
- Check by an assertion what the app is asked to do.
- Turn a timed-out wait for it, and an exception the app throws instead of doing it, into an `AssertionError`.
- Throw another exception where the app does not open or the test cannot be prepared.

### The states and the test tags

Binding.

- Change this list on a branch that changes a state or a tag it names.

A cell of the board has one of these accessibility states:

| State | The cell |
|---|---|
| `Empty` | is empty and not in the preview |
| `Occupied` | is occupied and not in the preview |
| `Piece fits here` | is in the preview of a piece that fits |
| `Piece does not fit here` | is in the preview of a piece that does not fit |

In the tags, `<index>` counts the pieces not yet placed from 0 on the left, and `<row>` and `<column>` count from 0 at the top left, of the board or of the rectangle of a piece.

| Test tag | What it finds |
|---|---|
| `board` | the board |
| `board-<row>-<column>` | a cell of the board |
| `offer-<index>` | a piece of the offer; it stays, unseen, while its piece is dragged |
| `offer-<index>-<row>-<column>` | a cell of a piece of the offer |
| `dragged` | the piece under the finger |
| `dragged-<row>-<column>` | a cell of the piece under the finger |
| `score` | the score |
| `high-score` | the high score above the board |
| `message` | the text of the card for a saved game that cannot be read |
| `game-over` | the words that the game is over |
| `final-score` | the final score on the card |
| `final-high-score` | the high score on the card |
| `notice-button` | the button of a card |

## Releases and milestones

<a id="doc-da2ffe43"></a>

Reference.

Part of [Joining af-puzzle](#doc-97a53e3f).

The milestones are cut by release stage, `alpha`, `beta` and `1.0`, beside a backlog.
Each milestone but the backlog is one release of the app (ADR-0011): [Releasing a milestone](releasing.md#doc-5bb89bee).
For example, a requirement of the milestone `alpha` is one the game needs to be played.

The milestones and their dates are listed by this command:

```
pmtk-schedule list
```

Run it in a clone of the register, and expect one row for each milestone, among them `alpha`, `beta` and `1.0`, with its date in the column `DUE`.
This example is not checked automatically: it reads the register, which the checks do not read.
