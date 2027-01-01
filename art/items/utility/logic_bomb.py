"""The icons of logic_bomb: a round charge with a teal eye, and the detonator the slot turns into after the last throw."""
import json

from sprite import ASSETS, item

item("logic_bomb_detonator", [
    "................",
    "......kwwk......",
    "......kTTk......",
    "......kttk......",
    "....kkkkkkkk....",
    "...kGGGGGGGGk...",
    "...kgSSSSSSgk...",
    "...kgSTttdSgk...",
    "...kgSttddSgk...",
    "...kgSSSSSSgk...",
    "...kggggggggk...",
    "...kggkggkggk...",
    "...kggggggggk...",
    "....kkkkkkkk....",
    "................",
    "................",
])

item("logic_bomb", [
    "................",
    "..........ww....",
    ".........wTTw...",
    "..........kw....",
    ".......kkkk.....",
    ".....kkSSSSkk...",
    "....kSSggSSSSk..",
    "...kSSgSSSSSSSk.",
    "...kSSSkkkkSSSk.",
    "...kSSktTTtkSSk.",
    "...kSSkttttkSSk.",
    "...kSSSkddkSSSk.",
    "....kSSSkkSSSk..",
    ".....kkSSSSkk...",
    ".......kkkk.....",
    "................",
])
# The slot shows the detonator once the last charge is out (LogicBombClient).
(ASSETS / "models/item/logic_bomb.json").write_text(json.dumps({
    "parent": "minecraft:item/generated",
    "textures": {"layer0": "killclaude:item/logic_bomb"},
    "overrides": [{"predicate": {"killclaude:detonator": 1}, "model": "killclaude:item/logic_bomb_detonator"}],
}, indent=2) + "\n")
