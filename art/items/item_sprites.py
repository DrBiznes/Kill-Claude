"""Draws the item icons of the items module (docs/m2b/items.md).

16x16 pixel art in the vanilla item manner: dark outline, one light source from the top left. Run from
the repo root; needs Pillow. Edit the grids here and re-run, never the PNGs. Item models are written too.

    python art/items/item_sprites.py

A row of 8 characters is mirrored to 16. '.' is transparent.
"""
import json
from pathlib import Path

from PIL import Image

ASSETS = Path("src/main/resources/assets/killclaude")
# The UI's colours (docs/HUD_AND_UI.md §1): slate outlines, warm greys, ivory paper, clay for orange. Teal is the player's own.
P = {
    "k": (31, 30, 29), "t": (31, 212, 192), "T": (168, 255, 240), "d": (22, 118, 108),
    "r": (206, 62, 58), "R": (246, 158, 142), "m": (126, 32, 36),
    "g": (156, 152, 144), "G": (224, 219, 208), "s": (94, 91, 85), "S": (58, 57, 54),
    "y": (236, 184, 72), "Y": (253, 235, 172), "o": (166, 108, 42),
    "w": (250, 249, 245), "W": (211, 201, 184), "b": (122, 82, 56), "B": (78, 54, 40),
    "l": (126, 186, 92), "L": (194, 230, 150), "e": (62, 112, 58),
    "c": (98, 148, 212), "C": (186, 214, 240), "n": (48, 72, 124),
    "a": (217, 119, 87), "A": (246, 186, 150), "q": (166, 79, 54),
    "v": (156, 116, 204), "V": (214, 190, 242), "u": (88, 56, 130),
}


def draw(path, rows):
    rows = [r + r[::-1] if len(r) == 8 else r for r in rows]
    width = len(rows[0])
    assert all(len(r) == width for r in rows), f"{path}: uneven rows {[len(r) for r in rows]}"
    img = Image.new("RGBA", (width, len(rows)), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != ".":
                img.putpixel((x, y), P[ch] + (255,))
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path)


def item(name, rows, parent="minecraft:item/generated"):
    assert len(rows) == 16, f"{name}: {len(rows)} rows"
    draw(ASSETS / f"textures/item/{name}.png", rows)
    model = {"parent": parent, "textures": {"layer0": f"killclaude:item/{name}"}}
    (ASSETS / f"models/item/{name}.json").write_text(json.dumps(model, indent=2) + "\n")


# Healing: a canister with a window, a sticking plaster, and an arrow up.
HOTFIX = ["................", ".....kkk", ".....kaA", "....kkkk", "...kwwww", "..kwWWWW", "..kwkkkk", "..kwktTT",
          "..kwkttw", "..kwktww", "..kwkttw", "..kwkddd", "..kwkkkk", "..kWgggg", "...kgggg", "....kkkk"]
item("hotfix", HOTFIX)
item("hotfix_empty", [row.translate(str.maketrans("tTd", "SSS")) if y == 7 or y == 11 else row[:5] + row[5:].translate(str.maketrans("tTdw", "SSSs")) if 7 < y < 11 else row
                      for y, row in enumerate(HOTFIX)])
hotfix = ASSETS / "models/item/hotfix.json"
hotfix.write_text(json.dumps(json.loads(hotfix.read_text()) | {
    "overrides": [{"predicate": {"killclaude:empty": 1}, "model": "killclaude:item/hotfix_empty"}]}, indent=2) + "\n")
item("update", [
    "................", "..kkkkkk", ".kAAAAAA", ".kAaaaaa", ".kAaaaaw", ".kAaaaww", ".kAaawww", ".kAawwww",
    ".kAaaaww", ".kAaaaww", ".kAaaaww", ".kAaaaaa", ".kAaaaww", ".kqqqqqq", "..kkkkkk", "................"])
item("patch", [
    "................", "..........kkk...", ".........kAAAk..", "........kAAaAak.",
    ".......kAaAaaak.", "......kwWAaaak..", ".....kwwwWaak...", "....kwwrwwWk....",
    "...kAwrrrwWk....", "..kAaWwrwWk.....", ".kAaAaWwWk......", ".kaAaaaWk.......",
    ".kaaaaak........", "..kaaak.........", "...kkk..........", "................"])

# Grenades: a dark ball with a power sign, and a teal one with a gauge.
item("hard_reset", [
    "......kkkk......", ".....kGgsk.kk...", "......kkkkkyyk..", "....kkssSSkkyk..", "...ksGsSSSSSkyk.", "..ksGsSStSSSSkk.",
    "..ksSStStStSSSk.", ".ksSStSStSStSSk.", ".ksSStSStSStSSk.", ".ksSStSSSSStSSk.", ".kSSStSSSSStSSk.", "..kSSStSSStSSk..",
    "..kSSSStttSSSk..", "...kkSSSSSSkk...", ".....kkkkkk.....", "................"])
item("rate_limiter", [
    "......kk", ".....kGg", "......kk", "....kkdd", "...kddtt", "..kdtTTT", "..kdkkkk", ".kdtkwww", ".kdtkwwr", ".kdtkwrw",
    ".kdtkkkk", "..kdtttt", "..kddttt", "...kkddd", ".....kkk", "................"])

item("zip_bomb", [  # a dark ball with a zip half open, and light inside
    "................", "......kkkkkk....", "....kkSyySSSkk..", "...kSSkkykSSSSk.", "..kGSSyykySSSSSk", "..kGSSSykyySSSSk",
    ".kSGSSykTkySSSSk", ".kSSSykTTTkySSSk", ".kSSSykTTTkySSSk", ".kSSykTTtTTkySSk", ".kSSyktttttkySSk", "..kSSykdddkySSk.",
    "..kSSSyyyyySSSk.", "...kkSSSSSSSkk..", ".....kkkkkkk....", "................"])

item("heart_container", [
    "................", "..kkkk..", ".kyyyyk.", "kyYkkkyk", "kyYkrrkk", "kykrRRrk", "kykrRrrr", "kykrrrrr",
    "kyykrrrr", ".kyykrrr", "..kyykrr", "...kyykr", "....kyyk", ".....kyy", "......kk", "................"])
item("heart_piece", [  # the left half of a container, broken off
    "................", "...kkkk.........", "..kyyyyk........", "..kyYkkkk.......",
    "..kyYkrrk.......", "..kykrRRrk......", "..kykrRrk.......", "..kykrrrrk......",
    "..kyykrrk.......", "...kyykrrk......", "....kyykrk......", ".....kyykk......",
    "......kyyk......", ".......kyk......", "........kk......", "................"])
# The Token's letter blocks are part of the UI skin: art/gui/ui_sprites.py.

# Passives. A small object each, so they read apart in a full inventory.
item("headroom", [  # a monitor with a lot of empty space
    "................", "kkkkkkkk", "kGGGGGGG", "kGnnnnnn", "kGnnnnnn", "kGnnnnnn", "kGnnnncC", "kGnnnncc",
    "kGnnnnnn", "kGgggggg", "kkkkkkkk", "......ks", "......ks", "....kkgg", "....kkkk", "................"])
item("low_latency", [  # a lightning bolt
    "................", "......kkkkkkk...", ".....kYYYYyk....", ".....kYYyyk.....",
    "....kYYyyk......", "....kYyyykkkk...", "...kYYyyyyyyk...", "...kkkkkYyyk....",
    "......kYyyk.....", ".....kYyyk......", ".....kYyk.......", "....kYyk........",
    "....kyk.........", "....kk..........", "................", "................"])
item("shortcut", [  # a key with the arrow that a shortcut's icon has
    "................", ".kkkkkkkkkkkkkk.", ".kwwwwwwwwwwwWk.", ".kwwwwwddddddWk.", ".kwwwwwwwwtddWk.", ".kwwwwwwwtdwdWk.",
    ".kwwwwwwtdwwdWk.", ".kwwwwwtdwwwdWk.", ".kwwwwtdwwwwwWk.", ".kwwwtdwwwwwwWk.", ".kwwwdwwwwwwwWk.", ".kwwwwwwwwwwwWk.",
    ".kWWWWWWWWWWWWk.", ".kggggggggggggk.", ".kkkkkkkkkkkkkk.", "................"])
item("turbo_button", [  # the button old computers had on the front, pressed in and lit
    "................", ".kkkkkkk", ".kGGGGGG", ".kGggggg", ".kGggkkk", ".kGgkaAA", ".kGkaAAa", ".kGkaAaa",
    ".kGkaaaa", ".kGkqaaa", ".kGgkqqq", ".kGggkkk", ".kGgyYyg", ".kGggggg", ".kkkkkkk", "................"])
item("autocomplete", [  # a tab key with an arrow
    "................", "................", "kkkkkkkk", "kwwwwwww", "kwWWWWWW",
    "kwWWWWWWWkWkWWWk", "kwWWWWWWWkkWkWWk", "kwWkkkkkkkkkkkWk", "kwWWWWWWWkkWkWWk", "kwWWWWWWWkWkWWWk",
    "kwWWWWWW", "kggggggg", "kssssssssssssssk", "kkkkkkkk", "................", "................"])
item("stack_trace", [  # stacked sheets with a red line
    "................", "...kkkkkkkkkkk..", "...kwwwwwwwwwk..", "...kwssssswwwk..",
    "..kkkkkkkkkkkWk.", "..kwwwwwwwwwkWk.", "..kwsssswwwwkWk.", ".kkkkkkkkkkkWk..",
    ".kwwwwwwwwwkWk..", ".kwrrrrrrwwkWk..", ".kwwwwwwwwwkk...", ".kwssssswwwk....",
    ".kwwwwwwwwwk....", ".kkkkkkkkkkk....", "................", "................"])
item("warm_cache", [  # a memory chip on fire
    "......a.........", ".....aa...a.....", ".....aAa.aa.....", "...a.aAAaAa.a...",
    "...aaAYAAYAaa...", "...kkkkkkkkkk...", ".gkssssssssssk..", "..kskkkkkkkksk..",
    ".gkskaaaaaaksk..", "..kskaYYYYaksk..", ".gkskaaaaaaksk..", "..kskkkkkkkksk..",
    ".gkssssssssssk..", "...kkkkkkkkkk...", "....g..g..g.....", "................"])
item("lazy_loading", [  # an hourglass
    "................", "..kkkkkk", "..kboooo", "..kkkkkk", "...kCCCC", "...kCYYY", "....kCYY", ".....kCY",
    ".....kCY", "....kCCY", "...kCCCY", "...kCYYY", "..kkkkkk", "..kboooo", "..kkkkkk", "................"])
item("fine_tune", [  # a tuning dial
    "................", ".....kkk", "...kkGGG", "..kGGggg", ".kGggggg", ".kGggggggggttgk.", "kGggggggggttgggk", "kGgggggggttggggk",
    "kGgggggttTgggssk", "kGggggggttgggssk", ".kgggggg", ".kgggsss", "..kgssss", "...kksss", ".....kkk", "................"])
item("air_gap", [  # two plates with a cloud between them
    "................", ".kkkkkkk", ".kGGGGGG", ".kgggggg", ".kkkkkkk", "................",
    "......kkkk......", "....kkwwwwkkk...", "...kwwwwwwwwwk..", "...kWWwwwwWWWk..", "....kkkkkkkkk...",
    "................", ".kkkkkkk", ".kGGGGGG", ".kssssss", ".kkkkkkk"])
item("gradient_descent", [  # a stepped slope with an arrow running down it
    "................", ".kk.............", ".kVk....t.......", ".kVVk...tt......",
    ".kVvvk...tt.....", ".kVvvvk...tt.t..", ".kVvvvvk...ttt..", ".kVvvvvvk.tttt..",
    ".kVvvvvvvk......", ".kVvvvvvvvk.....", ".kVvvvvvvvvk....", ".kVvvvvvvvvvk...",
    ".kuuuuuuuuuuuk..", ".kkkkkkkkkkkkkk.", "................", "................"])
item("retry", [  # a circular arrow round a bullet
    "................", ".....kkkkkk.....", "...kkllllllkk.k.", "..klLLkkkklllkk.",
    ".klLkk....kkllk.", ".klk..kkk..klllk", "klLk.kYyk.kkkkkk", "klk..kyok.......",
    "klk..kyok..klk..", "kllk.kyok..klk..", ".klk.kkkk.kllk..", ".kllkk..kkllk...",
    "..kelllllleek...", "...kkeeeekk.....", ".....kkkk.......", "................"])
item("zero_shot", [  # a crosshair with a red centre
    "......kk", "......kG", "...kkkkG", "..kGGGkG", ".kGk.kkk", ".kGk....", "kkGk...k", "GGGk..kR",
    "GGGk..kr", "kkGk...k", ".kGk....", ".kGk.kkk", "..kGGGkG", "...kkkkG", "......kG", "......kk"])

item("tail_call", [  # a winged heel that loops back to its own start
    "................", "....kkkkkk......", "...kTttttTk.....", "..kTtkkkktTk....",
    "..kTk....kTtk...", "..kTk...kkttkkk.", "..kTk..kTtttttk.", "..kTk...kTtttk..",
    "..kTk....kTtk...", "..kTk.....kk....", "..kGGk..........", "..kGGGkkkkkk....",
    "..kGGGGGGGGGk...", "..kggggggggGk...", "..kskkskkskkk...", "...k..k..k......"])

item("drop_table", [  # a table on its way down, and the floor cracking under it
    "......k..k......", ".....ktkktk.....", ".....ktkktk.....", "......k..k......", ".kkkkkkkkkkkkkk.", "kbooooooooooookk",
    "kBbbbbbbbbbbbbBk", ".kkkkkkkkkkkkkk.", "..kbk......kbk..", "..kbk.kttk.kbk..", "..kBk.kttk.kBk..", "...k.kttttk.k...",
    "......kttk......", ".kkkkkkkkkkkkkk.", "kgGgskgGkgGsgGgk", ".kkkk.kk.kk.kkk."])
item("bounce_buffer", [  # a spring on a wall, and the arrow that bounces off it
    "kkkk............", "kggk......kkkk..", "ksskk....kttttk.", "kkkkyk....kktTk.", "kggkokk...ktTtk.", "kggkkyyk.ktTkk..",
    "ksskkoyk.kTk....", "kkkkyokkktk.....", "ksskkoyk.kTk....", "kggkkyyk.ktTkk..", "kggkokk...ktTk..", "kkkkyk.....kttk.",
    "ksskk.......ktk.", "kggk.........k..", "kggk............", "kkkk............"])
item("skip_connection", [  # an arc that jumps over the block in between
    "................", ".....kkkkkk.....", "...kkTTTTTTkk...", "..kTttkkkkttTk..", ".kTtkk....kktTk.", ".kTk........kTk.",
    ".kTk.......kkTkk", ".kTk......kTTTTk", ".ktk.......kTTk.", "kkkkkk.kkkk.kkkk", "kaaAak.kssk.kaAk", "kaaaak.kssk.kaak",
    "kaaaak.kssk.kaak", "kqqqqk.kSSk.kqqk", "kkkkkk.kkkk.kkkk", "................"])
# What makes the Hotfix better.
item("backport", [  # a big heart that hands a small one on
    "................", "..kkk...kkk.....", ".krrrk.krrrk....", "krRRrrkrrrrrk...", "krRrrrrrrrrrk...", "krrrrrrrrrrrk...", "krrrrrrrrrrmk...",
    ".krrrrrrrrmk....", "..krrrrrrkkkkkkk", "...krrrrkrRkrrrk", "....krrmkrRrrrrk", ".....kmkkrrrrrmk", "......k..krrrmk.", "..........krmk..", "...........kk...", "................"])
item("hot_reload", [  # a loading arrow round a white cross
    "................", ".....kkkkkk.....", "...kkaaaaaakk.k.", "..kaAAkkkkaaakk.", ".kaAkk....kkaak.", ".kak..kkkk.kaaak", "kaAk..kwwk.kkkkk",
    "kak.kkkwwkkk....", "kak.kwwwwwwk.kak", "kaak.kkwwkk.kaak", ".kak..kwwk..kak.", ".kaakk.kk.kkaak.", "..kqaaaaaaaaqk..", "...kkqqqqqqkk...", ".....kkkkkk.....", "................"])
item("rollback", [  # a clock that runs backwards
    "................", ".....kkkkkk.....", ".k.kkGGGGGGkk...", ".kkGGGwwwwGGGk..", ".kVkwwwwwwwwGGk.", ".kVVkwwwkwwwwGk.", ".kVVVkwwkwwwwwGk", ".kkkkkkwkwwwwwGk",
    ".kGwwwwwkwwwwwGk", ".kGwwwwwkkkkwwGk", ".kGwwwwwwwwwwwGk", "..kGwwwwwwwwwGk.", "..kGGwwwwwwwGGk.", "...kkGGGGGGGkk..", ".....kkkkkkk....", "................"])

item("attention_head", [  # an orb that is all eye, with its beam
    "....kkkkkk......", "..kkssssSSkk....", ".kssGGGGGgSSk...", ".ksGwwwwwGgSk...", "ksGwwkkkwwGgSk..", "ksGwkttdkwGgSk..",
    "ksGwktTtkwWgSk..", "ksGwkdttkwWgSk..", "ksGwwkkkwwWgSk..", ".kgGwwwwWWgSk...", ".kSggGWWggSSktk.", "..kkSSSSSSkktTtk",
    "....kkkkkk.ktTtk", "............kttk", ".............kk.", "................"])
item("backprop", [  # a hit comes in, turns round and goes back out bigger
    "................", "..........kkkk..", ".........krrrRk.", ".kkkkkkkkkrrrrk.", "kmmmmmmmmrrrrrk.", ".kkkkkkkkkrrrrk.",
    ".........krrrkk.", "...kk.....kkttk.", "..ktk.......ktTk", ".kttkkkkkkkkttTk", "kttTTTTTTTTTTTk.", "ktttttttttttttk.",
    ".kttkkkkkkkkkk..", "..ktk...........", "...kk...........", "................"])
item("swap_space", [  # a pocket with two arrows that change places
    "................", ".kkkkkkkkkkkkkk.", ".kbbbbbbbbbbbBk.", ".kbkkkkkkkkkkBk.", ".kBBBBBBBBBBBBk.", ".kkkkkkkkkkkkkk.",
    ".kbbbbbbbttbbBk.", ".kbttttttTttbBk.", ".kbbbbbbbttbbBk.", ".kbbbaabbbbbbBk.", ".kbaaAaaaaaabBk.", ".kbbbaabbbbbbBk.",
    ".kbbbbbbbbbbbBk.", ".kBBBBBBBBBBBBk.", ".kkkkkkkkkkkkkk.", "................"])
# One for each sort of weapon: finds lean that way.
item("close_reading", [  # a magnifying glass over a blade
    "................", "....kkkkk.......", "...kCCCCCk......", "..kCkgGkCCk.....", "..kCkgGkCCk.....", "..kCkgGkCCk.....",
    "..kCCkgkCCk.....", "...kCCkCCk......", "....kkkkkbk.....", ".........kbk....", "..........kbk...", "...........kbk..",
    "............kbk.", ".............kk.", "................", "................"])
item("bullet_points", [  # three bullets, each beside its line
    "................", ".kkk............", "kyYYk.kkkkkkkk..", "kyyok.kwwwwwwk..", ".kkk..kkkkkkkk..", "................",
    ".kkk............", "kyYYk.kkkkkkkk..", "kyyok.kwwwwwwk..", ".kkk..kkkkkkkk..", "................", ".kkk............",
    "kyYYk.kkkkkk....", "kyyok.kwwwwk....", ".kkk..kkkkkk....", "................"])
item("spell_check", [  # a wand that ticks a box
    "................", "............kk..", "...........kVVk.", "..........kVvk..", ".kkkkkkkkkuvk...", ".kwwwwwwkuvkk...",
    ".kwwwwwkuvkwk...", ".kwlwwkuvkwwk...", ".kwllkuvkwwwk...", ".kwwllukwwwwk...", ".kwwwlwwwwwwk...", ".kwwwwwwwwwwk...",
    ".kkkkkkkkkkkk...", "................", "................", "................"])
item("site_map", [  # a folded map with a chest marked on it and a dotted way there
    "................", ".kkkk.kkkk.kkkk.", ".kwwwkWWWkwwwwk.", ".kwkwkWWWkwyywk.", ".kwwkkWkWkwyywk.", ".kwwwkkWWkwwwwk.",
    ".kwwwkWkWkwkwwk.", ".kwwwkWWkkkwwwk.", ".kwwwkWWWkwwwwk.", ".kwaakWWWkwwwwk.", ".kwaakWWWkwwwwk.", ".kwwwkWWWkwwwwk.",
    ".kwwwkWWWkwwwwk.", ".kkkk.kkkk.kkkk.", "................", "................"])

# What keeps you alive.
item("checksum_ring", [
    "................", "......kk", ".....kCC", ".....kcc", "......kn", "....kkGG", "...kGGkk", "..kGgk..",
    "..kGk...", "..kGk...", "..kgk...", "..kggk..", "...kgskk", "....kkss", "......kk", "................"])
item("rate_limit_bracelet", [
    "................", "................", "....kkkk", "..kkyYYY", ".kyYykkk", "kyYkk...", "kyyk....", "kyok....",
    "kyyk....", "kyykk...", ".kyyykkk", ".kkoyyrR", "...kkorr", ".....kkk", "................", "................"])
item("heartbeat_pendant", [
    "..k.....", ".kGk....", "..kGk...", "..kgk...", "...kgk..", "....kgk.", ".....kgk", "...kkkky",
    "..krrkkk", ".krRRrkr", ".krRrrrr", ".krrrrrr", "..krrrrr", "...krrrr", "....kkrr", "......kk"])

item("firewall_bracelet", [  # a brick band with a flame on it
    ".......k........", "......kak.......", ".....kaak.k.....", "....kaAak.kk....", "....kaAAakak....", "...kaAYAaaak....", "..kkaAYYAakkk...", ".kqqkaYYakqqqk..",
    "kqAkkkkkkkkkqqk.", "kqk..........kqk", "kqWk........kWqk", "kqqWkkkkkkkkWqqk", ".kqqWqqqWqqqWqk.", "..kkqqqWqqqWkk..", "....kkkkkkkk....", "................"])
item("backoff_anklet", [  # a band, and hits that shrink
    "................", ".kkk............", ".krk............", ".krk.kkk........", ".krk.krk........", ".krk.krk.kkk....", ".krk.krk.krk....", ".kkk.kkk.kkk....",
    "..kkkkkkkkkkkk..", ".kGGGGwwwwGGGGk.", "kGgkkkkkkkkkkgGk", "kGk..........kGk", "kgGkkkkkkkkkkGgk", ".kggttggggttggk.", "..kkkkkkkkkkkk..", "................"])
item("circuit_breaker", [  # a switch that has flipped, with sparks
    "..........k..k..", ".kkkkkkkkkYkkYk.", ".kGGGGGGGkYYkk..", ".kGkkkkkGkkYYk..", ".kGkrrRkGk.kYk..", ".kGkrrrkGkkYk...", ".kGkkkkkGkYk....", ".kGksSskGkk.....",
    ".kGksSskGkkkk...", ".kGksSskGkyyk...", ".kGkkkkkGkoyk...", ".kGGtGGGGkyyk...", ".kgggggggkoyk...", ".kkkkkkkkkyyk...", ".........kkkk...", "................"])
item("failover_necklace", [  # two gems on one chain: the first is out, the second is on
    ".k............k.", "kyk..........kyk", ".kyk........kyk.", ".kyk........kyk.", "..kyk......kyk..", "..kykkkkkkkkyk..", "...kysSSskkyk...", "...ksSkkSsktk...",
    "...kSkssktTtk...", "...kSkskttTttk..", "...ksSkkttttdk..", "....ksskdttdk...", ".....kkkkddk....", "..........kk....", "................", "................"])

item("cascading_failure", [  # a warning sign that has blown its top, and set off the next
    ".......kk.......", "......kYYk...k..", "......kyyk..kak.", ".....kYyyyk.kk..", ".....kykkyk....k", "....kYykkyyk..ka", "....kyykkyyk...k", "...kYyykkyyyk...",
    "...kyyyyyyyyk.k.", "..kYyyykkyyyykak", "..kyyyykkyyyykk.", ".kYyyyyyyyyyyyk.", ".kooooooooooook.", ".kkkkkkkkkkkkkk.", "..rk..kr..rk....", "................"])
item("rounding_ring", [  # an earring with a flat cut at the bottom
    ".....kkkkk......", "....kGgggGk.....", "....kgkkkgk.....", "....kgk.kgk.....", "...kkk...kkk....", "..kYyk....kyyk..", ".kYyk......kyyk.", ".kyk........kyk.",
    ".kyk........kyk.", ".kyk........kyk.", ".kyykkkkkkkkyyk.", ".kooooooooooook.", ".kkkkkkkkkkkkkk.", "...ktk.ktk.ktk..", "....k...k...k...", "................"])
item("grace_period", [  # an umbrella on a pin
    ".......kk.......", "......kGGk......", "....kkttttkk....", "..kkTTttttddkk..", ".kTTttttttttddk.", ".kTtttttttttddk.", "kTttkttkkttktddk", "kttk.kk.kk.kk.kk",
    "kk.....kGk....k.", ".......kGk......", ".......kGk......", ".......kGk......", "....kk.kGk......", "...kbk.kbk......", "....kbbbk.......", ".....kkk........"])

# What builds are made of (docs/COMBAT_AND_ITEMS.md §3a).
item("lucky_seed", [  # a seed with a four-leafed clover growing out of it
    "....kkk.kkk.....", "...klllklllk....", "...klLlklLlk....", "...kllllllek....", "....klleelk.....", "...kllleellk....", "...klLlklLlk....", "...kleekkeek....",
    "....kkkekkk.....", ".......kek......", "......kkekk.....", ".....kyyeyok....", "....kyYyyyook...", "....kyYyyyook...", ".....kyyyook....", "......kkkkk....."])
item("memory_leak", [  # a memory chip that drips
    "................", "..k..k..k..k....", ".kgkkgkkgkkgk...", ".kkkkkkkkkkkkk..", ".kssssssssssSk..", ".kskkkkkkkkkSk..", ".kskrrRrrrrkSk..", ".kskkkkkkkkkSk..",
    ".ksssssssssSSk..", ".kkkkkkrkkkkkk..", ".kgkkgkrkgkkgk..", "..k..krrrk..k...", ".....krRrrk.....", ".....krrrmk.....", "......krmk......", ".......kk......."])
item("high_confidence", [  # a gauge that is nearly full
    "................", ".....kkkkkk.....", "...kkrryyllkk...", "..krrrkyyklllk..", ".krrkkkkkkkktlk.", ".krkGGGGGGkttkk.", "kkkGGwwwwkttkGkk", "krkGwwwwkttkwGke",
    "krkGwwwkttkwwGke", "krkGwwktTkwwwGke", "krkGwwkttkwwwGke", "kkkkkkkkkkkkkkkk", ".kGgggggggggggk.", ".kssssssssssssk.", "..kkkkkkkkkkkk..", "................"])
item("positive_feedback", [  # two arrows that chase each other round a plus
    "................", ".....kkkkkk.k...", "...kkttttttktk..", "..kttTkkkkttTtk.", ".kttkk....ktTtk.", ".ktk..kkk.kkkkk.", ".kk..kkwkk......", ".....kwwwk...kk.",
    ".kk..kkwkk..kak.", "......kkk...kak.", ".kkkkk....kkaak.", ".kaAak...kkaak..", ".kaAaakkkkaak...", "..kakaaaaaakk...", "...k.kkkkkk.....", "................"])
item("burn_rate", [  # a graph that only goes up, in flames
    "...........a....", "..........aa.a..", "..........aAaa..", ".kk.....a.aAYa..", ".kGk...aa.kkkk..", ".kGk...aAakrrk..", ".kGk....kkkrrk..", ".kGk.a..krrkrk..",
    ".kGkaaa.krrkrk..", ".kGkkkkkkrrkrk..", ".kGkrrkrkrrkrk..", ".kGkrrkrkrrkrk..", ".kGkkkkkkkkkkkk.", ".kGGGGGGGGGGGGk.", ".kkkkkkkkkkkkkk.", "................"])
item("chain_of_thought", [  # thought bubbles with lightning from one to the next
    "...kkkkk........", "..kwwwwwk.......", ".kwWwwwwwk......", ".kwwwwwwwk......", "..kwwwwwk.......", "...kkkTk..kkkk..", ".....ktTkkwwwwk.", "......kttTwwwwk.",
    ".......kkkwwwwk.", ".....kk.ktkkkk..", "....kwwkttk.....", "...kwwwwTk......", "...kwwwwk.......", "....kwwk........", ".....kk.........", "................"])
item("webhook", [  # a hook on a thread of a web
    "k......k......k.", ".kG....G....Gk..", "..kG...G...Gk...", "...kGGGGGGGk....", "...kGkkTkkGk....", "...kGkkTk.Gk....", "..kGGGkTkGGGk...", "......ktk.......",
    "......ktk.......", "......ktk..k....", "..kk..ktk.ktk...", ".kttk.ktk.......", ".ktTk.ktk.......", "..kttkttk.......", "...kttttk.......", "....kkkk........"])
item("bug_report", [  # a page with a beetle on it
    "..kkkkkkkkkk....", "..kwwwwwwwwkk...", "..kwssssswwkWk..", "..kwwwwwwwwkkkk.", "..kwwkwwkwwwwWk.", "..kwwwkkwwwwwWk.", "..kwkwrrwkwwwWk.", "..kwwkrrkwwwwWk.",
    "..kwkrRrrkwwwWk.", "..kwwrrrrwwwwWk.", "..kwkrrrrkwwwWk.", "..kwwkrrkwwwwWk.", "..kwwwwwwwwwwWk.", "..kwssssssswwWk.", "..kWWWWWWWWWWWk.", "..kkkkkkkkkkkkk."])
item("segfault", [  # a cracked core that bleeds
    "................", "...kkkkkkkkkk...", "..kssssskSSSSk..", ".kskkkkkRkkkkSk.", ".kskmmmkRkmmkSk.", ".kskmrrkRrkmkSk.", ".kskrrkRrrkrkSk.", ".kskkkRRkkkkkSk.",
    ".kskrkrRrkrrkSk.", ".kskmrkrrkrmkSk.", ".kskkkkkrkkkkSk.", "..kSSSSkrkSSSk..", "...kkkkkrkkkk...", ".......krrk.....", ".......krmk.....", "........kk......"])
item("orphan_process", [  # three bolts that fly out of an empty chair of light
    ".......kk.......", "......kTTk......", "......kttk......", ".......tt.......", ".......dt.......", ".......d........", ".......kk.......", "......kvvk......",
    ".....kvVVvk.....", ".....kvVVvk.....", "..d...kvvk...d..", ".ttd...kk...dtt.", "kttd........dttk", "kTTk........kTTk", ".kkk........kkk.", "................"])

# The two bands (docs/COMBAT_AND_ITEMS.md §3a): one ring in gold with a fire on it, one in steel with ice.
item("warm_boot_band", [
    ".......k", "......ka", ".....kaA", "....kaAY", "....kaAY", "....kkaA", "...kyykk", "..kyYkkk",
    "..kyk...", ".kyYk...", ".kyyk...", ".kyyk...", "..kyyk..", "..kkyykk", "....kkoo", "......kk"])
item("cold_boot_band", [
    ".......k", "......kw", ".....kwC", "....kwCc", "....kCcc", "....kkcn", "...kGGkk", "..kGwkkk",
    "..kGk...", ".kGwk...", ".kGgk...", ".kggk...", "..kggk..", "..kkggkk", "....kkss", "......kk"])

# Legendaries that make a smaller item more (§3c).
item("fan_out", [  # one goes in, three fly out
    ".......k", "kkkk..kT", "kTTtk.kT", "kTttk.kt", "kttkk.kt", "kkktdkkt", "...kddkt", "....kddd",
    ".....kdd", "......kd", ".....kka", "....kaaA", "....kaaa", "....kqqa", ".....kkk", "........"])
item("broadcast_storm", [  # a coil that strikes to all sides
    "..T.....", "...Tkkkk", "...kkGGG", ".TTkGgww", "...kkggg", "..T.kkkk", ".T...kaA", ".....kqq",
    ".....kaA", ".....kqq", ".....kaA", ".....kqq", "...kkkkk", "..kgGGGG", "..ksssss", "..kkkkkk"])
item("blast_radius", [  # a bomb in the middle of what it does
    "...y...y", ".y..y.yy", "..yyyyYY", ".yyYYaaa", "..yYaakk", "y.yaakss", ".yyaksSS", "yyYakSSS",
    "yyYakSSS", ".yyakSSS", "y.yaakSS", "..yYaakk", ".yyYYaaa", "..yyyyYY", ".y..y.yy", "...y...y"])
item("critical_path", [  # steps that lead to the one that counts
    "..........kkkkk.", ".........krrrrrk", ".........krwwwrk", ".........krwRwrk", ".........krwwwrk", ".........krrrrrk", "....kkk..tkkkkk.", "...kGGGkttk.....",
    "...kGtGttk......", "...kGGGkk.......", "...tkkk.........", "..ttk...........", "kkttk...........", "kGGGk...........", "kGgGk...........", "kkkkk..........."])
item("cherry_pick", [  # the two best ones
    "........kkkkk...", ".......keelllk..", "......kekklllk..", ".....kek.kekk...", "....kek..kek....", "....kek...kek...", "...kek....kek...", "..kkkkk..kkkkk..",
    ".krrrrrkkrrrrrk.", "krRwrrrkrRwrrrrk", "krRrrrrkrRrrrrrk", "krrrrrmkrrrrrrmk", "krrrrmmkrrrrrmmk", ".krmmmkkkrmmmmk.", "..kkkk...kkkkk..", "................"])

# What the worlds' own shops sell and nobody else (docs/LOCALS.md §4).
item("pretraining", [  # a seedling in a terracotta pot, reading
    "................", "...kk.....kk....", "..kLlk...kllk...", "..kllLk.klLlk...", "...klllkllek....", "....kkkekkk.....", "......kek.......", "......kek.......",
    "..kkkkkkkkkkk...", "..kAaaaaaaaqk...", "..kkkkkkkkkkk...", "...kAaaaaaqk....", "...kaawwaaqk....", "...kaawwaqqk....", "....kaaaaqk.....", "....kkkkkkk....."])
item("overfitting", [  # a bucket with far too much of one thing in it
    "......kkk.......", ".....kYyok......", "...kkkyyokkk....", "..kYyokkkYyok...", "..kyyokYykyyok..", ".kkkkkyyyokkkk..", ".kccccccccccnk..", ".kkkkkkkkkkkkk..",
    ".kkCccccccnkk...", ".k.kCccccnk.k...", ".k.kCccccnk.k...", "..kkCccccnkk....", "...kCccccnk.....", "....kCccnk......", "....kkkkkk......", "................"])
item("frozen_weights", [  # a dumbbell in a block of ice
    "................", ".kkkkkkkkkkkkkk.", ".kwCCCCCCCCCCck.", ".kCwCCCCCCCCcck.", ".kCCkkCCCCkkcck.", ".kCkGskCCkGskck.", ".kCkGskkkkGskck.", ".kCkGsgggggskck.",
    ".kCkGskkkkGskck.", ".kCkGskCCkGskck.", ".kCCkkCCCCkkcck.", ".kCCCCCCCCwCcck.", ".kCCCCCCCwCCcck.", ".kcccccccccccnk.", ".kkkkkkkkkkkkkk.", "................"])
item("token_limit", [  # a jar of coins, full to the line
    "....kkkkkkkk....", "....kbbbbbBk....", "....kkkkkkkk....", "...kwC....Cwk...", "..kwC......Ck...", "..krrrrrrrrrk...", "..kCYyoYyoYck...", "..kCyyoyyoyck...",
    "..kCoYyoYyock...", "..kCoyyoyyock...", "..kCYyoYyoYck...", "..kCyyoyyoyck...", "..kCoYyoYyock...", "...kCyyoyyck....", "....kkkkkkk.....", "................"])
item("regularization", [  # a sheet with one of everything on it, each ticked off, and its corner folded
    "................", "..kkkkkkkkk.....", "..kwwwwwwwWk....", "..kwrwwkwwWWk...", "..kwwwkwwkkkkk..", "..kwwwwwwwwwWk..", "..kwcwwkwwwwWk..", "..kwwwkwwwwwWk..",
    "..kwwwwwwwwwWk..", "..kwlwwkwwwwWk..", "..kwwwkwwwwwWk..", "..kwwwwwwwwwWk..", "..kwywwkwwwwWk..", "..kwwwkwwWWWWk..", "..kkkkkkkkkkkk..", "................"])

# Items 2.0, the first new ones: each the same object as its worn model (art/items/worn/wave1.js).
item("overheat", [  # a heat sink, red hot
    "................", "...a....a....a..", "..a....a....a...", "...a....a....a..", "................", ".krk.krk.krk.krk", ".krk.krk.krk.krk",
    ".krk.krk.krk.krk", ".kak.kak.kak.kak", ".kak.kak.kak.kak", ".kyk.kyk.kyk.kyk", "kkkkkkkkkkkkkkkk", "ksssssssssssssSk", "kSSSSSSSSSSSSSSk",
    "kkkkkkkkkkkkkkkk", "................"])
item("first_impression", [  # a first-place rosette
    "................", ".....kkkkkk.....", "....kyYYYYyk....", "...kyYyyyyyok...", "..kyYyyBByyyok..", "..kyYyBBByyyok..", "..kyYyyBByyyok..",
    "..kyyyyBByyyok..", "..kyyyBBBByyok..", "...koyyyyyyok...", "....koooooo k...".replace(" ", "o"), ".....kkkkkk.....", "....krrk.krrk...", "...krrk...krrk..",
    "...kkk.....kkk..", "................"])
item("static_charge", [  # a Leyden jar, sparking
    "......kyk.......", "......kyk....T..", "..T....k....T...", "...T.kkkkk..TT..", "..TT.kbbbk...T..", "...T.kkkkk..T...", "....kCwCCck.....",
    "....kCwCTck.....", "....kCwTCck.....", "....kCCTTck.....", "....kyyyTyk.....", "....kyYyyok.....", "....kyYyyok.....", "....kyYyyok.....",
    ".....kkkkk......", "................"])
item("frost_byte", [  # a clapper board gone frosty
    "................", "..kkk...........", "..kwwkkk........", "..kkwwkkwkkk....", "....kkkwwkkwwk..", ".......kkkwwkkk.", ".kkkkkkkkkkkkkk.",
    ".kwwkkwwkkwwkkk.", ".kkkkkkkkkkkkkk.", ".knnnnnnnnCnCnk.", ".knCCCCCnnnCCCk.", ".knnnnnnnnCCwCk.", ".knCCCnnnnnCCCk.", ".knnnnnnnnCnCnk.",
    ".kkkkkkkkkkkkkk.", "................"])
item("heap_space", [  # a gold memory chip with a heart on it
    "................", "....g.g..g.g....", "....g.g..g.g....", "...kkkkkkkkkk...", ".ggkYYYYYYYYkgg.", "...kYyrryrrok...", ".ggkYrRrrrrrkgg.",
    "...kYrrrrrrrk...", "...kYyrrrrrok...", ".ggkYyyrrryokgg.", "...kYyyyryyok...", ".ggkooooooookgg.", "...kkkkkkkkkk...", "....g.g..g.g....",
    "....g.g..g.g....", "................"])
item("checkpoint", [  # a save flag
    "................", "...kyk..........", "...kkktttk......", "...kGkTTtttkk...", "...kGkTttttttkk.", "...kGktttttttttk", "...kGktttttttkk.",
    "...kGkddtttkk...", "...kGkdddk......", "...kGkkk........", "...kGk..........", "...kGk..........", "...kGk..........", "..kkkkk.........",
    ".ksssssk........", ".kkkkkkk........"])
item("unit_test", [  # a test tube that passed
    "...kkkk.........", "...kbbk.........", "..kwwwwk........", "...kCCk.........", "...kwCk.........", "...kwCk......lk.", "...kwCk.....lLk.",
    "...kwCk....lLk..", "...kLlk.lklLk...", "...kLlk.lLlLk...", "...kLlk..lLk....", "...kLlk...k.....", "...kLlk.........", "....kk..........",
    "................", "................"])
item("mark_sweep", [  # a small bin with a red drop on it
    "................", "......kkkk......", ".....ks..sk.....", "..kkkkkkkkkkkk..", "..kGGGGGGGGggk..", "..kkkkkkkkkkkk..", "...kGgsgrgsgk...",
    "...kGgsrrgsgk...", "...kGgrRrrsgk...", "...kGgrrrrsgk...", "...kGgsrrgsgk...", "...kGgsgsgsgk...", "...kggsgsgsgk...", "....kkkkkkkk....",
    "................", "................"])
item("payload", [  # a shell marked with a blast
    ".......kk.......", "......kaak......", ".....kAaaqk.....", "....kAaaaaqk....", "....kkkkkkkk....", "....kAaaaaqk....", "....kAaYaaqk....",
    "....kaYYYaqk....", "....kYYwYYqk....", "....kaYYYaqk....", "....kAaYaaqk....", "....kkkkkkkk....", "....kyYyyyok....", "...kyYyyyyyok...",
    "...kkkkkkkkkk...", "................"])
item("jump_table", [  # a table on a spring
    "................", "................", ".kkkkkkkkkkkkkk.", ".kyooooooooooBk.", ".kobbbbbbbbbbBk.", ".kkkkkkkkkkkkkk.", "..kBk.kggk.kBk..",
    "..kBk..kggkkBk..", "..kBk..kggkkBk..", "..kBk.kggk.kBk..", "..kBk..kggkkBk..", "..kBk.kggk.kBk..", "..kBkkssssskBk..", "..kkk.kkkkk.kkk.",
    "................", "................"])
item("return_call", [  # a boomerang, and the way back
    "................", ".kkk........kkk.", ".kTTk......kTTk.", ".kTttk....kttTk.", "..kttk....kttk..", "..kGGk....kGGk..", "...kttk..kttk...", "...kttk..kttk...", "....kttkkttk....", "....kttttttk....", ".....kttttk.....", "......kddk......", "...t...kk...t...", "...tt......tt...", "....dttttttd....", "................"])
item("load_balancer", [  # a balance with a spark on each pan
    ".......kk.......", "......kYyk......", ".kkkkkkyykkkkkk.", ".kyyyyyyyyyyyok.", ".kkkkkkyokkkkkk.", "..g.g..yo..g.g..", "..g.g..yo..g.g..",
    ".g...g.yo.g...g.", ".g.T.g.yo.g.T.g.", "kyTTyykyokyTTyyk", ".koook.yo.koook.", "..kkk..yo..kkk..", ".......yo.......", ".....kkyokk.....",
    "....kyyyyyok....", "....kkkkkkkk...."])
item("exception_handler", [  # a red handle to pull when it goes wrong
    "................", "..kkkkkkkkkkkk..", "..kykkyykkyykk..", "..kkyykkyykkyk..", "..kkkkkkkkkkkk..", "..kGwwwwwwwwgk..", "..kGwkkkkkkwgk..",
    "..kGrrrrrrrrgk..", ".krRRRRRRrrrrmk.", ".krrrrrrrrrrrmk.", "..kGmmkrrkmmgk..", "..kGwwkrrkwwgk..", "..kGwwkmmkwwgk..", "..kGggkkkkgggk..",
    "..kkkkkkkkkkkk..", "................"])
item("hang_time", [  # a stopwatch with wings
    "................", "......kkkk......", "......kyok......", ".......kk.......", "kk...kkyykk...kk", "kwkkkyywwyykkkwk", "kwwwkywwtwwykwww",
    "kkwwkywwtwwykwwk", ".kwwkywwtttykwk.", ".kkwkywwwwwykwk.", "..kkkyywwwyykkk.", "....kkkyyyokk...", "......kkkkk.....", "................",
    "................", "................"])

# Items 2.0, the second wave: each the same object as its worn model (art/items/worn/wave2.js).
item("last_token", [  # the last cartridge, hung on a chain
    "......kGk.......", ".....kG.Gk......", "......kGk.......", ".......k........", "......kyk.......", ".....kyYok......", "....kyYyyok.....",
    "....kyYyyok.....", "....kkkkkkk.....", "....kyYyyok.....", "....kyYkkkk.....", "....kyYyk.......", "....kyYyyok.....", "....koooook.....",
    "...kooooooook...", "...kkkkkkkkkk..."])
item("recursion", [  # a spiral that goes on into itself
    "................", ".kkkkkkkkkkkkkk.", ".kVvvvvvvvvvvuk.", ".kvkkkkkkkkkkkk.", ".kvk............", ".kvk.kkkkkkkkkk.", ".kvk.kVvvvvvvuk.",
    ".kvk.kvkkkkkkvk.", ".kvk.kvk.kTk.vk.", ".kvk.kvk.ktk.vk.", ".kvk.kvkkkkkkvk.", ".kvk.kvvvvvvvvk.", ".kvk.kkkkkkkkkk.", ".kvkkkkkkkkkkkk.",
    ".kuvvvvvvvvvvvk.", ".kkkkkkkkkkkkkk."])
item("flush", [  # a valve wheel on its pipe
    "................", ".....kkkkkk.....", "...kkRrrrrrkk...", "..krRkkrrkkrmk..", ".krk..krrk..kmk.", ".krk..krrk..kmk.", ".krkkkkGGkkkkmk.",
    ".krrrrGggGrrrmk.", ".krkkkkGGkkkkmk.", ".krk..krrk..kmk.", "..krkkkrrkkkmk..", "...kkmmmmmmkk...", ".....kkggkk.....", "......kggk......",
    "....kkkggkkk....", "....kssssssk...."])
item("follow_through", [  # the arc a blade leaves
    "................", "......kkkkk.....", "....kkTTTTtk....", "......kkGGGtk...", ".kkk....kkGGtk..", "..........kGGtk.", ".kkkk......kGtk.",
    "...........kGtk.", ".kkk.......kGtk.", "..........kGGtk.", ".........kGGtk..", "......kkGGGtk...", "....kkGGGttk....", "......kkkkk.....",
    "................", "................"])
item("thermal_throttle", [  # a thermometer dial, gone blue
    "................", ".....kkkkkk.....", "...kkGGGGGGkk...", "..kGwwwwwwwwgk..", ".kGwcwwwwwwrwgk.", ".kGwwcwwwwwwwgk.", ".kGccwcwwwwwrgk.",
    ".kGwwwwcwwwwwgk.", ".kGwwwwwkkwwwgk.", "..kGwwwwkkwwgk..", "...kkgggggggk...", ".....kkCckk.....", "......kCck......", ".....kCccnk.....",
    ".....kcccnk.....", "......kkkk......"])
item("root_access", [  # a gold key whose bit is a hash
    "................", "..........kkkk..", ".........kyYYyk.", "........kyYkkyok", "........kyk..kok", "........kyyk.kok", ".........kyyyok.",
    "........kyokkk..", ".......kyok.....", "..k.k.kyok......", ".kykykyok.......", "kyyyyyok........", ".kykykok........", "kyyyyyk.........",
    ".kokok..........", "..k.k..........."])
item("under_load", [  # a pressure gauge with the needle in the red
    "................", ".....kkkkkk.....", "...kkyyyyyykk...", "..kyYwwwwrrrok..", ".kyYwwwwwwrrrok.", ".kywwkwwwwwrrok.", ".kywwwwwwwrkrok.",
    ".kywkwwwwrkwwok.", ".kywwwwwkkwwwok.", "..kywwwkkwwwok..", "...kkooooookk...", ".....kkkkkk.....", "......kggk......", "....kkkggkkk....",
    "....kGgggggk....", "....kkkkkkkk...."])
item("package_manager", [  # a parcel tied with teal tape
    "................", "................", ".....kkkkkkkkk..", "....kooottooook.", "...kooottooooBk.", "..kkkkkttkkkkbk.", "..koooottoookbk.",
    "..koooottoookbk.", "..kttttttttttbk.", "..koooottoookbk.", "..kowwottoookbk.", "..koooottoookk..", "..kkkkkkkkkkk...", "................",
    "................", "................"])
item("deep_freeze", [  # a jagged crystal with light breaking through it
    ".......kk.......", "......kwCk......", "......kwCk......", "..kk.kwCCck.....", "..kCkkwCCck.kk..", "..kCckwCwck.kCk.", "...kckCwCck.kck.",
    "...kkkCCwckkcnk.", ".kk.kCCCwckkcnk.", ".kCkkCCwccckcnk.", "..kCkCwccccknk..", "..kcckcwcccknk..", "...kcccwcccnk...", "....kkccccnkk...",
    "...kssssssssk...", "...kkkkkkkkkk..."])
item("power_surge", [  # a coil throwing arcs
    "..T....kk....T..", "...T..kTTk..T...", "..T..kTwwTk..T..", "TTT..kTwwTk..TTT", "......kTTk......", "....kkkkkkkk....", "...kyyyyyyyok...",
    "....kkkkkkkk....", "...kyyyyyyyok...", "....kkkkkkkk....", "...kyyyyyyyok...", "....kkkkkkkk....", ".....kgGgsk.....", "....kkkkkkkk....",
    "...kSsssssssk...", "...kkkkkkkkkk..."])
item("terminal_velocity", [  # a plumb weight falling, its tip white hot
    "..a....kk....a..", "..a...kGGk...a..", "..a...kkkk...a..", "..A..kyYyok..A..", ".....kyYyok.....", ".kk.kyYyyyok.kk.", ".kakkyYyyyokkak.",
    ".kaakyYyyyokaak.", ".kkkkyYyyyokkkk.", "....kyYyyyok....", ".....kyYyok.....", ".....kaAAak.....", "......kAYk......", "......kYwk......",
    ".......kk.......", "................"])
item("double_dispatch", [  # one arrow, and its ghost
    "........kk......", "........ktk.....", ".kkkkkkkkttk....", ".kTttttttttTk...", ".kkkkkkkkttk....", "........ktk.....", "........kk......",
    "................", "..........dd....", "..........d.d...", "...ddddddddd.d..", "...d...........d", "...ddddddddd.d..", "..........d.d...",
    "..........dd....", "................"])
