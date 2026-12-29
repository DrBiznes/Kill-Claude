#!/usr/bin/env bash
# Run a dev client on a machine with no display (Claude cloud sessions). See docs/dev/CLOUD.md.
#   scripts/cloud-client.sh                  the playground
#   KC_PLAYGROUND_SELFTEST=1 scripts/cloud-client.sh   press every button, screenshot, exit
#   scripts/cloud-client.sh runClient        any other Gradle run task, with its -P options
set -euo pipefail
cd "$(dirname "$0")/.."

# A fresh game dir stops at Minecraft's "Welcome" screen, which the playground auto-join never gets past.
# The other settings keep the software renderer usable. An existing options.txt is left alone.
# runRunSelfTest plays in a folder of its own, named after the seed (build.gradle).
seed=100
for arg in "$@"; do case "$arg" in -Pseed=*) seed="${arg#-Pseed=}" ;; esac; done
dirs=(run)
case " $* " in *runRunSelfTest*) dirs+=("build/selftest/$seed") ;; esac
case " $* " in *runHubSelfTest*-Pland=won*) dirs+=("build/selftest/hub") ;; *runHubSelfTest*) dirs+=("build/selftest/hub"); rm -rf build/selftest/hub/saves ;; esac
for role in Host Guest Late; do case " $* " in *runLobby$role*) dirs+=("build/lobbytest/${role,,}") ;; esac; done
case " $* " in *runMenuSelfTest*) dirs+=("build/selftest/menu") ;; esac
case " $* " in *runProfileHost*) dirs+=("build/selftest/profile-host") ;; esac
case " $* " in *runProfileGuest*) dirs+=("build/selftest/profile-guest") ;; esac
case " $* " in *runPlaygroundHost*) dirs+=("build/selftest/playground-host") ;; esac
case " $* " in *runPlaygroundGuest*) dirs+=("build/selftest/playground-guest") ;; esac
for dir in "${dirs[@]}"; do
    [ -f "$dir/options.txt" ] && continue
    mkdir -p "$dir"
    printf '%s\n' version:3955 onboardAccessibility:false narrator:0 menuBackgroundBlurriness:0 \
        renderDistance:8 graphicsMode:0 pauseOnLostFocus:false tutorialStep:none > "$dir/options.txt"
done

# Some cloud processors report AVX-512 VNNI without the plain AVX form of it. Mesa's software renderer then writes an instruction
# the processor doesn't have, and the client dies with SIGILL on the first frame of a world. Plain AVX avoids it.
if grep -qm1 avx512_vnni /proc/cpuinfo 2>/dev/null && ! grep -qm1 '\bavx_vnni\b' /proc/cpuinfo; then
    export GALLIUM_OVERRIDE_CPU_CAPS="${GALLIUM_OVERRIDE_CPU_CAPS:-avx}"
fi
export ALSOFT_DRIVERS=null  # no sound card
exec xvfb-run -a -s "-screen 0 ${KC_SCREEN:-1280x720}x24" ./gradlew "${@:-runPlayground}" --console=plain
