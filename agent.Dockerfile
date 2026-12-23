# syntax=docker/dockerfile:1-labs
#
# The toolchain autofac's agents build and test an Android app with, the file
# [container] dockerfile names. Keep it in the root of the app's repository.
# autofac puts its own layer (Git, pmtk, the backend, the user) over it.
#
# Call Gradle as `gradle ...`, not `./gradlew ...`: the command below is the
# version the project's wrapper names, and it knows the proxy of a job, the
# missing network of autofac's checks and the dependencies in this image.
#
# There is no emulator: autofac passes no /dev/kvm into a container. Unit
# tests, Robolectric, lint and the APK's build work, connectedAndroidTest does not.

FROM ubuntu:24.04

# Match these to the app: compileSdk, buildToolsVersion.
ARG ANDROID_PLATFORM=36
ARG ANDROID_BUILD_TOOLS=36.0.0
# "Command line tools only" on https://developer.android.com/studio
ARG CMDLINE_TOOLS=13114758
ARG CMDLINE_TOOLS_SHA256=7ec965280a073311c339e571cd5de778b9975026cfcbe79f2b1cdcb1e15317ee
# Used only while the project has no gradle/wrapper/gradle-wrapper.properties.
ARG GRADLE_VERSION=9.4.1
# Only with Robolectric: the versions of org.robolectric:android-all-instrumented
# the tests ask for, separated by spaces, such as "15-robolectric-12650502-i7".
# Here the jars of the API levels 29 to 36 (ADR-0004, point 5), as Robolectric
# in gradle/libs.versions.toml asks for them; change the two together.
# Without its jar a Robolectric test fails offline, naming the one it misses.
ARG ROBOLECTRIC_ANDROID_ALL="10-robolectric-5803371-i7 11-robolectric-6757853-i7 12-robolectric-7732740-i7 12.1-robolectric-8229987-i7 13-robolectric-9030017-i7 14-robolectric-10818077-i7 15-robolectric-13954326-i7 16-robolectric-13921718-i7"

# JDK 21 runs Gradle; 17 is there for a project whose jvmToolchain asks for it.
RUN apt-get update \
 && apt-get install -y --no-install-recommends \
      ca-certificates curl unzip git python3 python3-venv \
      openjdk-21-jdk-headless openjdk-17-jdk-headless fontconfig libfreetype6 \
 && rm -rf /var/lib/apt/lists/*

# The agent's user has no home in /etc/passwd, where Java looks for one, and the
# root file system is read-only: /tmp is the place every JVM can write to.
ENV JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 \
    ANDROID_HOME=/opt/android-sdk \
    ANDROID_USER_HOME=/tmp/.android \
    JAVA_TOOL_OPTIONS=-Duser.home=/tmp
ENV PATH=$PATH:$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools

RUN set -e; \
    curl -fsSL -o /tmp/tools.zip "https://dl.google.com/android/repository/commandlinetools-linux-${CMDLINE_TOOLS}_latest.zip"; \
    echo "${CMDLINE_TOOLS_SHA256}  /tmp/tools.zip" | sha256sum -c -; \
    mkdir -p "$ANDROID_HOME/cmdline-tools"; \
    unzip -q /tmp/tools.zip -d "$ANDROID_HOME/cmdline-tools"; \
    mv "$ANDROID_HOME/cmdline-tools/cmdline-tools" "$ANDROID_HOME/cmdline-tools/latest"; \
    yes | sdkmanager --licenses >/dev/null; \
    sdkmanager "platform-tools" "platforms;android-${ANDROID_PLATFORM}" "build-tools;${ANDROID_BUILD_TOOLS}"; \
    chmod -R a+rX "$ANDROID_HOME"; \
    rm -rf /tmp/tools.zip /tmp/.android

# The SHA-256 of each jar of ROBOLECTRIC_ANDROID_ALL, as <version>=<sum>, from the
# .sha256 file beside the jar on Maven Central (ADR-0013). A version without one
# fails the build.
ARG ROBOLECTRIC_SHA256="\
10-robolectric-5803371-i7=700fb3bb88ff346969b955241b86d2f55d395488bf5df1e8eddfbd003980c78a \
11-robolectric-6757853-i7=7f4accae465a47e75e7591877b98e71fb982a908cffc4ba4b3ca0319cb6a0a10 \
12-robolectric-7732740-i7=ee2dbe28bfe63ddce34a2d631c6168c131f78a4cb58caeb4d832988e936760cb \
12.1-robolectric-8229987-i7=4bcf8fde62de31d0c6d6b98bd667abc9da526d46848d31284b5238ca6192c3ca \
13-robolectric-9030017-i7=1c3fd182c03d47626686ca3b39c4ec5bdb0898b1056f4eb8f96f32c6209a5c04 \
14-robolectric-10818077-i7=3fdac2d463f431c6b8d83b9d0ca739e795de75fffedee648c6761bd4bd864701 \
15-robolectric-13954326-i7=06c4c8602d6db7486266a982bc55834ed6dfebd62a0b88daca204139ecf142cb \
16-robolectric-13921718-i7=16f1f751643d1d3d5592008846bbdfc1e57cff15e6ec303d26584de3b6ac25ec"

# A jar is downloaded only where the builder's cache does not hold it, since Maven
# Central limits the downloads of a file by one address: from Maven Central, and
# where that fails from Google's mirror of it (ADR-0013). The mirror serves this
# step and the one for ARTIFACT_SHA256 below alone.
RUN --mount=type=cache,id=robolectric-android-all,target=/var/cache/robolectric,sharing=locked set -e; \
    mkdir -p /opt/robolectric; \
    for v in $ROBOLECTRIC_ANDROID_ALL; do \
      jar="android-all-instrumented-$v.jar"; \
      sum=""; \
      for entry in $ROBOLECTRIC_SHA256; do \
        if [ "${entry%%=*}" = "$v" ]; then sum="${entry#*=}"; fi; \
      done; \
      [ -n "$sum" ] || { echo "no SHA-256 for $v in ROBOLECTRIC_SHA256" >&2; exit 1; }; \
      cached="/var/cache/robolectric/$jar"; \
      if ! echo "$sum  $cached" | sha256sum -c --status 2>/dev/null; then \
        found=""; \
        for repository in https://repo.maven.apache.org/maven2 \
            https://maven-central.storage-download.googleapis.com/maven2; do \
          if curl -fsSL -o "$cached.part" "$repository/org/robolectric/android-all-instrumented/$v/$jar" \
              && echo "$sum  $cached.part" | sha256sum -c --status; then \
            mv "$cached.part" "$cached"; found=1; break; \
          fi; \
          rm -f "$cached.part"; \
        done; \
        [ -n "$found" ] || { echo "no source gave $jar with the SHA-256 $sum" >&2; exit 1; }; \
      fi; \
      cp "$cached" "/opt/robolectric/$jar"; \
    done; \
    chmod -R a+rX /opt/robolectric

# Single files of Maven Central that Gradle needs, each as <path>=<SHA-256>, the
# path as under a Maven repository (ADR-0013). A module version enters the list
# only if the build already resolves it from Maven Central and Maven Central has
# refused it to an image build or a job; list its .pom with its other files. The
# sums are those of Maven Central.
ARG ARTIFACT_SHA256="\
org/robolectric/nativeruntime-dist-compat/1.0.18/nativeruntime-dist-compat-1.0.18.jar=a6c34d92c990754e5aee076032a36f8e38fcacb5eb878ebe0a324509f3864eef \
org/robolectric/nativeruntime-dist-compat/1.0.18/nativeruntime-dist-compat-1.0.18.pom=fca7dfc0e6a41dde9a3e835218c98628c0a8d4909679eda790ac684354fdfd70"

# Fetched and checked as the jars above, into a directory laid out as a Maven
# repository, from which alone Gradle takes these module versions (below).
RUN --mount=type=cache,id=af-puzzle-artifacts,target=/var/cache/artifacts,sharing=locked set -e; \
    mkdir -p /opt/artifacts; \
    for entry in $ARTIFACT_SHA256; do \
      path="${entry%%=*}"; \
      sum="${entry#*=}"; \
      cached="/var/cache/artifacts/$path"; \
      mkdir -p "${cached%/*}" "/opt/artifacts/${path%/*}"; \
      if ! echo "$sum  $cached" | sha256sum -c --status 2>/dev/null; then \
        found=""; \
        for repository in https://repo.maven.apache.org/maven2 \
            https://maven-central.storage-download.googleapis.com/maven2; do \
          if curl -fsSL -o "$cached.part" "$repository/$path" \
              && echo "$sum  $cached.part" | sha256sum -c --status; then \
            mv "$cached.part" "$cached"; found=1; break; \
          fi; \
          rm -f "$cached.part"; \
        done; \
        [ -n "$found" ] || { echo "no source gave $path with the SHA-256 $sum" >&2; exit 1; }; \
      fi; \
      cp "$cached" "/opt/artifacts/$path"; \
    done; \
    chmod -R a+rX /opt/artifacts

# The project's Gradle files alone, no source: autofac hashes what is copied here
# into the image's tag, so the image is built anew when these change and not at
# every commit. Name buildSrc or build-logic here too where the project has one.
COPY --parents gradle* settings.gradle* **/build.gradle* /opt/prefetch/

# Gradle itself, the version the wrapper names, checked against Gradle's checksum.
RUN set -e; \
    file=/opt/prefetch/gradle/wrapper/gradle-wrapper.properties; \
    name="gradle-${GRADLE_VERSION}-bin.zip"; \
    if [ -f "$file" ]; then name="$(sed -n 's/^distributionUrl=.*\/\(gradle-[^/]*\.zip\).*$/\1/p' "$file")"; fi; \
    [ -n "$name" ] || { echo "no Gradle version found in $file" >&2; exit 1; }; \
    url="https://services.gradle.org/distributions/$name"; \
    curl -fsSL -o /tmp/gradle.zip "$url"; \
    echo "$(curl -fsSL "$url.sha256")  /tmp/gradle.zip" | sha256sum -c -; \
    unzip -q /tmp/gradle.zip -d /opt; \
    rm /tmp/gradle.zip; \
    mv /opt/gradle-* /opt/gradle; \
    chmod -R a+rX /opt/gradle

# Every run of this Gradle, in the image build, a job or a check, takes the module
# versions of /opt/artifacts, one for each .pom there, from that directory alone
# (ADR-0013).
COPY --chmod=0644 <<'EOF' /opt/gradle/init.d/image-artifacts.gradle
settingsEvaluated { s ->
  def directory = new File('/opt/artifacts')
  def modules = []
  directory.eachFileRecurse(groovy.io.FileType.FILES) { file ->
    if (file.name.endsWith('.pom')) {
      def version = file.parentFile
      def artifact = version.parentFile
      def group = directory.toPath().relativize(artifact.parentFile.toPath()).join('.')
      modules << [group, artifact.name, version.name]
    }
  }
  s.dependencyResolutionManagement.repositories { repositories ->
    repositories.exclusiveContent { content ->
      content.forRepository {
        repositories.maven { name = 'imageArtifacts'; url = directory.toURI() }
      }
      content.filter { filter ->
        modules.each { filter.includeVersion(it[0], it[1], it[2]) }
      }
    }
  }
}
EOF

# The command `gradle`: with a proxy in the environment (a job) it hands it to the
# JVM, which does not read HTTPS_PROXY itself; without one (autofac's checks run
# with no network) it works offline from the dependencies in the image.
COPY --chmod=0755 <<'EOF' /usr/local/bin/gradle
#!/bin/sh
set -eu
export GRADLE_USER_HOME="${GRADLE_USER_HOME:-${HOME:-/tmp}/.gradle}"
if [ -n "$(ls -A /opt/robolectric 2>/dev/null)" ]; then
  export JAVA_TOOL_OPTIONS="${JAVA_TOOL_OPTIONS:-} -Drobolectric.dependency.dir=/opt/robolectric"
fi
proxy="${HTTPS_PROXY:-${https_proxy:-}}"
if [ -n "$proxy" ]; then
  proxy="${proxy#*://}"
  proxy="${proxy%%/*}"
  direct="$(printf %s "${NO_PROXY:-${no_proxy:-}}" | tr , '|')"
  set -- "-Dhttps.proxyHost=${proxy%:*}" "-Dhttps.proxyPort=${proxy##*:}" \
    "-Dhttp.proxyHost=${proxy%:*}" "-Dhttp.proxyPort=${proxy##*:}" \
    "-Dhttp.nonProxyHosts=$direct" "$@"
else
  set -- --offline "$@"
fi
exec "${GRADLE_BIN:-/opt/gradle/bin/gradle}" --no-daemon "$@"
EOF

# A task for every module that downloads whatever its configurations name.
COPY <<'EOF' /opt/prefetch.init.gradle
allprojects { p ->
  p.tasks.register('autofacPrefetch') {
    doLast {
      p.configurations.findAll { it.canBeResolved }.each { c ->
        try {
          c.incoming.artifactView { it.lenient(true) }.files.files
        } catch (Exception e) {
          println "autofacPrefetch: ${p.path}:${c.name} passed over: ${e.message}"
        }
      }
    }
  }
}
EOF

# The dependencies, into a cache Gradle reads and never writes. The first run has
# to succeed. The second builds an empty stand-in of each module, for what
# the Android plugin and Kotlin download only as they work; it may fail where the
# project needs its real sources, and says so. A download that fails in it, such
# as one Maven Central refuses with 429, fails the image build: the first run
# passes over what it cannot fetch, and the image would lack it. What was
# downloaded stays in a cache of the image builder, so that the next build
# fetches only what is still missing.
RUN --mount=type=cache,id=af-puzzle-gradle,target=/var/cache/gradle-prefetch,sharing=locked set -e; \
    mkdir -p /opt/prefetch /opt/gradle-cache/modules-2; \
    cd /opt/prefetch; \
    if ls settings.gradle* >/dev/null 2>&1; then \
      export GRADLE_USER_HOME=/var/cache/gradle-prefetch; \
      n=0; \
      for build in $(find . -name 'build.gradle*'); do \
        n=$((n + 1)); \
        src="$(dirname "$build")/src/main"; \
        mkdir -p "$src/kotlin"; \
        echo '<manifest/>' > "$src/AndroidManifest.xml"; \
        printf 'package autofac.prefetch%s\n\ninternal class Prefetch\n' "$n" > "$src/kotlin/Prefetch.kt"; \
      done; \
      /opt/gradle/bin/gradle --no-daemon --no-configuration-cache -I /opt/prefetch.init.gradle autofacPrefetch; \
      status=0; \
      /opt/gradle/bin/gradle --no-daemon --no-configuration-cache --continue assembleDebug testDebugUnitTest lintDebug \
        > /tmp/stand-in.log 2>&1 || status=$?; \
      cat /tmp/stand-in.log; \
      if grep -E "Could not (download|GET|HEAD) " /tmp/stand-in.log; then \
        echo "the stand-in build could not download what the lines above name; the image would lack it" >&2; \
        exit 1; \
      fi; \
      rm /tmp/stand-in.log; \
      [ "$status" = 0 ] || echo "WARNING: the stand-in build failed; check the image with a build of the app without network" >&2; \
      rm -rf /opt/gradle-cache/modules-2; \
      cp -r "$GRADLE_USER_HOME/caches/modules-2" /opt/gradle-cache/modules-2; \
      find /opt/gradle-cache \( -name '*.lock' -o -name gc.properties \) -delete; \
    else \
      echo "no settings.gradle in the build context: no dependencies fetched" >&2; \
    fi; \
    rm -rf /opt/prefetch /tmp/.android; \
    chmod -R a+rX /opt/gradle-cache

ENV GRADLE_RO_DEP_CACHE=/opt/gradle-cache
