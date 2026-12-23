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
- No emulator runs in an agent's container, so no job runs `connectedAndroidTest`. Tests run on the JVM (ADR-0004).
- The checks run without a network, on the dependencies in the image.
- A Robolectric test needs the Android jar of its API level named in `ROBOLECTRIC_ANDROID_ALL` in `agent.Dockerfile` (ADR-0004); without the jar it fails offline and names it.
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

A change goes on a branch and carries its tests and the documentation it makes untrue, as the rules for every project say.
A test names the requirement it shows, by its id, at the start of its method name, joined to the rest by `_` (ADR-0004).
Several ids stand one after the other, each followed by `_`.
`pmtk-req trace` reads no id from a comment (pmtk.ADR-0267).
For example, the test `REQ-0001_the board is a square of the configured size` in `game/src/test/kotlin/space/nullvector/afpuzzle/game/BoardAndPieceTest.kt` shows REQ-0001.
A branch that changes `agent.Dockerfile` says in its branch note that no job built the image.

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
