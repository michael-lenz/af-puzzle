# af-puzzle

<a id="doc-a0fd7bb7"></a>

The documentation begins here.

af-puzzle holds AF Puzzle, a block puzzle game for Android.
The player drags pieces onto a square board; a row or column that is full is cleared, and the game ends when no piece on offer fits (REQ-0011, REQ-0016, REQ-0024).
The app is made with autofac, whose AI agents work on a project while a person decides; [What this is](docs/onboarding.md#doc-ff6d63a1) says why, and names the licence.

This documentation is for whoever builds the app from source, changes it or releases it, and is what they use to do so.
It covers the app, its source and the work on both.
It ends where autofac and the project's register begin: autofac has a documentation of its own, and an id such as `REQ-0011` or `ADR-0002` names a requirement or a decision in the register.
It holds for the version of the app that lies in the same commit, which `versionName` in `app/build.gradle.kts` names.

Its parts are this file and the directory [docs/](docs/README.md#doc-ac84ad2f), whose introduction lists every document.
To build the app and play it, start with [Build the app from source and install it](docs/building.md#doc-9ac46d72).
The documentation provides units of the types `How-to guide.`, `Reference.` and `Explanation.`

Michael Lenz answers for the documentation.
Report an error in it as an issue at <https://github.com/michael-lenz/af-puzzle/issues>.
Name the document and the sentence in the issue.
