# Build the app from source and install it

<a id="doc-9ac46d72"></a>

How-to guide.

Part of [The documents of af-puzzle](README.md#doc-ac84ad2f).

These steps build the debug package of AF Puzzle from the source and install it on an Android device.

You need Git, a network connection and these tools; the build is tried with the versions named here, on Linux:

- JDK 21.
- Gradle 9.4.1, on the `PATH` as `gradle`, since the repository holds [no Gradle wrapper](onboarding.md#doc-ca8e9117).
- The command line tools of the Android SDK, with `sdkmanager` on the `PATH`, and the environment variable `ANDROID_HOME` set to the directory of the SDK.

To install the package, you also need a device with Android 10 or later (REQ-0031), with USB debugging turned on and connected to the computer.

The project's check runs the command of step 4 automatically.
It does not run the other commands, which need a network connection or a device.

1. Install the packages of the Android SDK that the build names:

   ```
   sdkmanager "platform-tools" "platforms;android-36" "build-tools;36.0.0"
   ```

   Accept each licence the command asks about.
   Expect `sdkmanager --list_installed` to list all three.
   Where a package is missing from that list, the output of the first command names the cause:

   - `license is not accepted`: repeat the step, and answer `y` to each licence.
   - `Failed to find package`: check the network connection. Then repeat the step.
   - `Failed to read or create install properties file`: your user may not write to the directory of the SDK. Give your user the right to write there. Then repeat the step.
2. Clone the repository:

   ```
   git clone https://github.com/michael-lenz/af-puzzle.git
   ```

   Change into the directory of the clone:

   ```
   cd af-puzzle
   ```

   Expect `ls` to show `settings.gradle.kts`.
   Where `git clone` fails, a line that starts with `fatal:` names the cause:

   - `Could not resolve host`: check the network connection. Then repeat the step.
   - `destination path 'af-puzzle' already exists and is not an empty directory`: change into another directory. Then repeat the step.
3. To build a released version instead of the newest source, check out [its tag](releasing.md#doc-e58860be), where `<version>` is the version of the release:

   ```
   git checkout v<version>
   ```

   Expect a line that starts with `HEAD is now at`.
   Where Git answers that the `pathspec` did not match, no such version is released; `git tag` lists those that are.
4. Build the debug package:

   ```
   gradle assembleDebug
   ```

   Expect `BUILD SUCCESSFUL` at the end of the output, and the package in `app/build/outputs/apk/debug/app-debug.apk`.
5. Install the package on the connected device:

   ```
   "$ANDROID_HOME/platform-tools/adb" install -r app/build/outputs/apk/debug/app-debug.apk
   ```

   Expect `Success`, and the app `AF Puzzle` among the apps of the device.
   Opened, it shows [the game screen](screen.md#doc-5559c320).

A failed build ends with `BUILD FAILED`, and the text below `What went wrong` names the cause.
Remove the cause.
Then repeat step 4.
Two causes and what removes them:

- `SDK location not found`: set `ANDROID_HOME` to the directory of the Android SDK.
- A dependency that could not be resolved or downloaded: check the network connection.

A failed installation names its cause too:

- `no devices/emulators found`: connect the device. Turn on USB debugging. Confirm the question the device asks. Then repeat step 5.
- `INSTALL_FAILED_UPDATE_INCOMPATIBLE`: the device holds the app signed with another key, such as a debug package built on another computer. Uninstall that app, which deletes its saved game and its high score. Then repeat step 5.

To test a change to the source, run [the project's check](onboarding.md#doc-32f2b0c0).
