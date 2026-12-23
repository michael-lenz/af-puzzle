# Releasing a milestone

<a id="doc-5bb89bee"></a>

Part of [The documents of af-puzzle](README.md#doc-ac84ad2f); read first: [Joining af-puzzle](onboarding.md#doc-97a53e3f).

These steps release a milestone `alpha`, `beta` or `1.0` as one version of the app, which a tag on the main line marks (ADR-0011).
You need the right to push a tag to the public repository, a clone of `af-puzzle`, the [toolchain](onboarding.md#doc-ca8e9117) and a clone of the register `af-puzzle-pm`.
No check runs the commands on this page automatically: they release a commit, push a tag or write to the register.

In the steps, `<version>` is the version of the release, `<commit>` the id of the commit to release, `<milestone>` the milestone's key and `<public repository>` the Git remote of the public repository.
Its chapters, in the order of the steps:

- [Set the version](#doc-3aa6b2ab): the version in the register and in the build file.
- [Check the commit](#doc-86bfd14c): what a commit passes before it is released.
- [Tag the commit](#doc-e58860be): the tag and the reached milestone.
- [Publish on F-Droid](#doc-03095b97): what `1.0` and every release after it need beside the tag.

## Set the version

<a id="doc-3aa6b2ab"></a>

How-to guide.

Part of [Releasing a milestone](#doc-5bb89bee).

The milestone and the main line carry the version of the release, which the table under "The versions of the releases", below the steps, gives.

1. In the clone of the register, set the milestone's version:

   ```
   pmtk-schedule set <milestone> version=<version>
   ```

   Expect `<version>` in the column `VERSION` of `pmtk-schedule list`.
   For `alpha`, stop here: the main line already carries its version.
2. File the task `Release <milestone> as <version>` in the register, unless autofac's releaser has filed it.
   Expect the task in the output of `pmtk-task list --open`.
3. On the task's branch, set `versionName` and `versionCode` in `app/build.gradle.kts`, both as literals.
   Expect `git diff` to show the two new values.
4. For `1.0`, add on the same branch the texts and pictures that F-Droid shows of the app, under `fastlane/metadata/android/en-US/`.
   Expect `git status` to list the new files.
5. Merge the branch into the main line before you choose the commit to release.
   Run these commands:

   ```
   git fetch origin
   git grep versionName origin/main -- app/build.gradle.kts
   ```

   Expect a line that holds `<version>`.

Where `pmtk-schedule` refuses the change, do what its message names and run the command again.
Correct a version that is wrong on the main line on a further branch, as long as no tag of it was pushed.

### The versions of the releases

Binding.

Release each milestone under the version and the `versionCode` of this table (ADR-0011).

| Milestone | `<version>`, also `versionName` | `versionCode` |
|---|---|---|
| `alpha` | 0.1.0 | 1 |
| `beta` | 0.2.0 | 2 |
| `1.0` | 1.0.0 | 3 |

Give a release after `1.0` a higher version and the next whole number as `versionCode`.
Never use a version or a `versionCode` twice.

## Check the commit

<a id="doc-86bfd14c"></a>

How-to guide.

Part of [Releasing a milestone](#doc-5bb89bee); read first: [Set the version](#doc-3aa6b2ab).

The commit to release passes the project's check and the check of a release candidate (ADR-0011).

1. Check out the commit of the main line to release:

   ```
   git fetch origin
   git checkout --detach <commit>
   ```

   Expect `git rev-parse HEAD` to print the id of `<commit>`.
2. Run [the project's check](onboarding.md#doc-32f2b0c0) there.
   Expect `BUILD SUCCESSFUL` at the end of the output.
3. Run the check of a release candidate:

   ```
   gradle assembleRelease
   ```

   Expect `BUILD SUCCESSFUL` at the end of the output.
   The command also writes the unsigned package `app/build/outputs/apk/release/app-release-unsigned.apk`.

Where a check ends with `BUILD FAILED`, mend the failure on a branch and merge it.
Then repeat these steps with the new commit.

### What a released commit has passed

Binding.

Release a commit only if both the project's check and `gradle assembleRelease` succeed there (ADR-0011).

## Tag the commit

<a id="doc-e58860be"></a>

How-to guide.

Part of [Releasing a milestone](#doc-5bb89bee); read first: [Check the commit](#doc-86bfd14c).

The tag `v<version>` marks the released commit in the public repository, and the milestone is marked reached.
A person takes these steps, not an agent (ADR-0011).

1. Put the tag on the checked commit and push it:

   ```
   git tag v<version> <commit>
   git push <public repository> v<version>
   ```

   Expect `[new tag]` in the output of the push.
2. Check the tag in the public repository:

   ```
   git ls-remote --tags <public repository> v<version>
   ```

   Expect one line with `<commit>` and `refs/tags/v<version>`.
3. In the clone of the register, mark the milestone reached:

   ```
   pmtk-schedule reach <milestone>
   ```

   Expect a line that starts with `Sent` at the end of the output, and `pmtk-schedule show <milestone>` to give the status `reached`.

Where the push fails, the tag stands in your clone alone: remove the cause the message names and push again, or delete the tag with `git tag -d v<version>`.
Where `pmtk-schedule reach` refuses the milestone, nothing is written: do what its message names and run the command again.
Where it prints `marked reached` and no line that starts with `Sent`, the milestone is marked in your clone alone: remove the cause the message names and run `pmtk sync`, which sends it.
A notice that no requirements baseline exists is no failure.

`alpha` and `beta` are then released, as source and tag alone; whoever wants to play one builds the debug package from the tag.

### A tag that was pushed

Binding.

Never move a tag that was pushed (ADR-0011).
Release a mended commit under a higher version and the next `versionCode`.

## Publish on F-Droid

<a id="doc-03095b97"></a>

How-to guide.

Part of [Releasing a milestone](#doc-5bb89bee); read first: [Tag the commit](#doc-e58860be).

The app is published on F-Droid from `1.0` on, and nowhere else (ADR-0011).
F-Droid builds the package from the tag and signs it with a key of its own.
The project keeps no signing key, and no file of the repository names a signing configuration for the release build.
A person takes these steps, not an agent (ADR-0011).

1. Before the first request, read in F-Droid's documentation, at <https://f-droid.org/docs/>, that it builds from a tag, signs with its own key and reads `fastlane/metadata/`.
   Expect all three to be stated; where one is not, make no request and have the decision ADR-0011 revised.
2. Request F-Droid to take the app in, once, at the release of `1.0`.
   Expect F-Droid to list the app once it has built it, at a time the project does not control.

Where F-Droid asks for a change to the request, change the request.
Where it asks for a change to the repository, make the change on a branch, release the mended commit under a higher version and name the new tag in the request.
Where a change it asks for contradicts ADR-0011, make it only once that decision is revised.
Where F-Droid refuses the app, `1.0` stays released as source and tag alone: file the refusal and its reason as a finding in the register.
Where F-Droid's build of a tag fails, mend the cause and release the mended commit under a higher version.
