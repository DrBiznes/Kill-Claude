#!/usr/bin/env bash
# Run a dev client on a machine with no display (Claude cloud sessions). See docs/dev/CLOUD.md.
#   scripts/cloud-client.sh                  the playground
#   KC_PLAYGROUND_SELFTEST=1 scripts/cloud-client.sh   press every button, screenshot, exit
#   scripts/cloud-client.sh runClient        any other Gradle run task, with its -P options
set -euo pipefail
cd "$(dirname "$0")/.."

# A fresh game dir stops at Minecraft's "Welcome" screen, which the playground auto-join never gets past.
# The other settings keep the software renderer usable. An existing options.txt is left alone.
if [ ! -f run/options.txt ]; then
    mkdir -p run
    printf '%s\n' version:3955 onboardAccessibility:false narrator:0 menuBackgroundBlurriness:0 \
        renderDistance:8 graphicsMode:0 pauseOnLostFocus:false tutorialStep:none > run/options.txt
fi

export ALSOFT_DRIVERS=null  # no sound card
exec xvfb-run -a -s "-screen 0 1280x720x24" ./gradlew "${@:-runPlayground}" --console=plain
