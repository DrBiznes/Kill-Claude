# Working in a Claude cloud session

Cloud sessions are fresh Linux containers with no screen, GPU or sound card. Checked 2026-12-27: the
mod builds there, all 73 game tests pass, and the playground client runs on Mesa's software renderer.

| Job | Command |
|---|---|
| Build | `./gradlew build` |
| Game tests | `./gradlew runGameTestServer` (about 3 minutes; look for `All N required tests passed`). At the end it lists the slowest |
| Some game tests | `./gradlew runGameTestServer -Ptests=chests,LiftGameTests` (part of a test's, batch's or class's name; about half a minute) |
| Only what failed last time | `./gradlew runGameTestServer -Ptests=failed` |
| A test that fails now and then | `./gradlew runGameTestServer -Ptests=kegs -Ptimes=20` |
| Playground | `scripts/cloud-client.sh` |
| Any other client task, with its options | `scripts/cloud-client.sh roomShots -Proom=level:terraces` |
| One part of the playground self-test | `KC_PLAYGROUND_SELFTEST=1 KC_SELFTEST_ONLY=boards scripts/cloud-client.sh` |
| One whole robot run | `scripts/cloud-client.sh runRunSelfTest -Pruns=1` (about 4 minutes from launch to `DONE`; the seconds in its log are game time) |

**What to run after which change:** [ORCHESTRATION.md](ORCHESTRATION.md) §5a. Test what you changed. The full playground self-test (without `KC_SELFTEST_ONLY`) is only for changes to the playground's own code.

Screenshots from the self-test land in `run/screenshots/`. They are the way to look at a build from a
cloud session. The software renderer is slow, so judge looks there, never frame rate or feel.

`scripts/cloud-client.sh` starts a virtual display and, in a fresh `run/` or run self-test folder (`build/selftest/<seed>/`), writes an `options.txt` that
skips Minecraft's first-launch "Welcome" screen. Without that the playground never opens and the robot hangs.

**A client that dies with `SIGILL` in `libgallium` on the first frame of a world** is on a processor that reports AVX-512 VNNI without the
plain AVX form. `scripts/cloud-client.sh` sees that and sets `GALLIUM_OVERRIDE_CPU_CAPS=avx`. Starting a client another way, set it yourself.

## What the environment must allow

On top of the common package registries, the network settings need these hosts:

- NeoForge and Minecraft: `maven.neoforged.net`, `piston-meta.mojang.com`, `piston-data.mojang.com`,
  `libraries.minecraft.net`, `resources.download.minecraft.net`, `launchermeta.mojang.com`
- Parchment: `maven.parchmentmc.org`
- GeckoLib: `dl.cloudsmith.io`
- Iron's Arms 'n Artifice: `code.redspace.io`
- Sable: `maven.ryanhcode.dev`
- e4mc and Diorama: `api.modrinth.com`, `cdn.modrinth.com`; and `natives.e4mc.link` to test invites

## Not available there

- **Blockbench.** The MCP in `.mcp.json` talks to Blockbench on the user's own machine.
- **`runServer` / `runPlaygroundServer`** stop until the Minecraft EULA is accepted in `run/eula.txt`.
  That is the user's call. The game-test server does not need it.
- **Sound.** Nothing can be heard, so sound changes need a playtest.

## If a build fails to download

`Received status code 429` from Maven Central is a rate limit on the shared cloud network, not a
problem with the build. Wait a minute and run the same command again; finished downloads are kept.
