package com.killclaude.combat.gun.own;

import static com.killclaude.dev.TestKit.check;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.killclaude.KillClaude;
import com.killclaude.items.Tier;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.locale.Language;
import net.minecraft.world.level.block.Rotation;
import net.neoforged.neoforge.gametest.GameTestHolder;

/** Every gun of our own has all it needs, one test each: {@code own_gun_<id>} (docs/m1b/gun_rework.md §1). */
@GameTestHolder(KillClaude.MODID)
public final class OwnGunGameTests {
    private OwnGunGameTests() {}

    /** Bones that Iron's Arms moves, puts hands on or puts things at. */
    private static final List<String> BONES = List.of("root", "gun", "grip", "right_arm", "left_arm", "magazine", "attachment_optic", "attachment_muzzle", "attachment_bayonet");
    private static final List<String> ANIMATIONS = List.of("idle", "equip", "fire", "reload");
    private static final String ASSETS = "/assets/killclaude/";

    @GameTestGenerator
    public static Collection<TestFunction> ownGuns() {
        List<TestFunction> tests = new ArrayList<>();
        for (OwnGun gun : OwnGuns.ALL) {
            tests.add(new TestFunction("own_guns", "own_gun_" + gun.id(), KillClaude.MODID + ":empty", Rotation.NONE, 20, 0, true, helper -> {
                List<String> wrong = wrong(gun);
                check(helper, wrong.isEmpty(), gun.id() + ": " + String.join("; ", wrong));
                helper.succeed();
            }));
        }
        return tests;
    }

    private static List<String> wrong(OwnGun gun) {
        List<String> wrong = new ArrayList<>();
        String id = gun.id();
        JsonObject model = json("geo/item/" + id + ".geo.json"), animations = json("animations/item/" + id + ".animation.json");
        if (model == null) wrong.add("no model");
        else {
            Set<String> bones = bones(model);
            for (String bone : BONES) if (!bones.contains(bone)) wrong.add("no bone " + bone);
            boolean lights = bones.contains("charge_1");
            if (lights && gun.charge() == 0) wrong.add("bones charge_1..., and no charge()");
        }
        if (animations == null) wrong.add("no animations");
        else {
            JsonObject all = animations.getAsJsonObject("animations");
            for (String animation : ANIMATIONS) if (!all.has(animation)) wrong.add("no animation " + animation);
            if (all.has(OwnGunItem.LIVING) != gun.moves()) wrong.add(gun.moves() ? "it moves(), and has no animation living" : "an animation living, and moves() says no");
            if (gun.moves() && all.has(OwnGunItem.LIVING) && all.has("idle")) {
                Set<String> both = moved(all.getAsJsonObject(OwnGunItem.LIVING));
                both.retainAll(moved(all.getAsJsonObject("idle")));
                if (!both.isEmpty()) wrong.add("living and idle both move " + both);
            }
        }
        for (String file : new String[] {"textures/item/" + id + ".png", "textures/item/" + id + "_glowmask.png", "models/item/" + id + ".json", "models/item/" + gun.modifier() + "_modifier.json"}) if (!there(ASSETS + file)) wrong.add("no " + file);
        if (gun.tier() == Tier.LEGENDARY && !gun.moves()) wrong.add("a Legendary that does not move");
        if (!there("/" + gun.getClass().getPackageName().replace('.', '/') + "/client/" + gun.getClass().getSimpleName() + "Client.class")) wrong.add("no client class");
        for (String key : new String[] {"item.killclaude." + id, "item.killclaude." + gun.modifier() + "_modifier", "killclaude.modifier." + gun.modifier(), "killclaude.gun." + id, "killclaude.gun." + id + ".desc", "killclaude.gun." + id + ".lore"})
            if (!Language.getInstance().has(key)) wrong.add("no text " + key);
        if (gun.fact().isBlank() || gun.fact().matches(".*\\d.*")) wrong.add("its fact() should say what it is, without numbers");
        int slots = gun.profile().modifierSlots();
        if (slots < gun.modifiers().size()) wrong.add(gun.modifiers().size() + " modifiers and " + slots + " slots");
        return wrong;
    }

    private static Set<String> bones(JsonObject model) {
        Set<String> names = new HashSet<>();
        JsonArray geometry = model.getAsJsonArray("minecraft:geometry");
        for (JsonElement bone : geometry.get(0).getAsJsonObject().getAsJsonArray("bones")) names.add(bone.getAsJsonObject().get("name").getAsString());
        return names;
    }

    private static Set<String> moved(JsonObject animation) {
        return animation.has("bones") ? new HashSet<>(animation.getAsJsonObject("bones").keySet()) : new HashSet<>();
    }

    private static boolean there(String path) {
        return OwnGunGameTests.class.getResource(path) != null;
    }

    private static JsonObject json(String path) {
        try (InputStream in = OwnGunGameTests.class.getResourceAsStream(ASSETS + path)) {
            return in == null ? null : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
