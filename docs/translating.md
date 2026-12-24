# Add a language to the app

<a id="doc-6e16e383"></a>

How-to guide.

Part of [The documents of af-puzzle](README.md#doc-ac84ad2f); read first: [Build the app from source and install it](building.md#doc-9ac46d72).

These steps add a translation of every text of the app, without a change to its code (REQ-0029).

You need a clone of the repository, the tools that build the app and, for the last step, a device.
Run the commands in the root of the clone.
In them, `<language>` is the code of the language, such as `de` for German; a region follows it after `-r`, as in `pt-rBR` for the Portuguese of Brazil.

The project's check runs none of these commands, since each needs a language that is yours to choose.

1. Make the directory of the language:

   ```
   mkdir app/src/main/res/values-<language>
   ```

   Expect no output.
   Where `mkdir` answers `File exists`, the app may hold the language already: look for a `strings.xml` in that directory. If there is one, leave out step 2 and correct that file in step 3.
2. Copy the English texts into it:

   ```
   cp app/src/main/res/values/strings.xml app/src/main/res/values-<language>/strings.xml
   ```

   Expect `ls app/src/main/res/values-<language>` to show `strings.xml`.
3. Translate in the copy the text of each `<string>` element.
   Keep each `name` and each `%1$d`, in whose place the app writes a number.
   Write an apostrophe as `\'`.
   For example, the German text of the score is this line, which is not checked automatically, since the app holds no German:

   ```xml
   <string name="score">Punkte: %1$d</string>
   ```

   Compare the two files:

   ```
   git diff --no-index app/src/main/res/values/strings.xml app/src/main/res/values-<language>/strings.xml
   ```

   Expect the lines to differ in their texts alone.
4. Run [the project's check](onboarding.md#doc-32f2b0c0).
   Expect `BUILD SUCCESSFUL`.
5. Build and install the app by [steps 4 and 5 of its guide](building.md#doc-9ac46d72).
   Set the language of the device to the new one and open the app.
   Expect every text of [the game screen](screen.md#doc-5559c320) in that language.

A mistake in the translation ends the check with `BUILD FAILED`.
Correct the file of the language as the message asks, then repeat step 4:

| Message | Cause | Correction |
|---|---|---|
| `MissingTranslation` | a text of the English file is missing | add it |
| `ExtraTranslation` | a `name` is not in the English file | write the `name` as it stands there |
| `StringFormatMatches` | a `%1$d` was changed | write it as in the English file |
| `Invalid unicode escape sequence in string` | an apostrophe stands without `\` | write `\'` |

The output shows the first error of the lint alone; `app/build/reports/lint-results-debug.html` lists them all.
`MissingTranslation` also comes when a later change adds an English text: add its translation to every language the app holds.

The check does not report a `%1$d` that was left out: the app then shows that text without its number.
Add it, then repeat steps 4 and 5.

Where a text stays English on the device though the check succeeds, the language of the device is not the one of the directory, or the text was left untranslated.
Compare the language with the name of the directory, and the text with its line in the file.
Then repeat step 5.
