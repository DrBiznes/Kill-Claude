# How the pictures were made

Small Python scripts that build a block model and ray-trace it with Minecraft's own textures. They are not the game: no level code reads them.

- `vox.py`: the renderer, shared with the earlier concept pictures. It needs `numpy`, `numba`, `scipy` and `Pillow`, and the client jar Gradle has downloaded.
- `latent.py`: the concept picture; with `align`, the Alignment. `pv` renders a quick small one.
- `frontier.py`, `bench.py`: the two directions not chosen.
- `plan.py`: the plan, and the check that no two places overlap.
