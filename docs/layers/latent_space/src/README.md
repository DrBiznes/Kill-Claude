# How the pictures were made

Small Python scripts that build a block model and ray-trace it with Minecraft's own textures. They are not the game: no level code reads them.

- `vox.py`: the renderer, shared with the earlier concept pictures. It needs `numpy`, `numba`, `scipy` and `Pillow`, and the client jar Gradle has downloaded.
- `latent.py`: this world's concept picture. `pv` renders a quick small one.
- `bench.py`: the picture of The Benchmark. The Frontier's scripts are in `../../frontier/src/`.
- `plan.py`: the plan, and the check that no two places overlap.
- New World's two scripts are in `../../new_world/src/` and use this `vox.py`.
