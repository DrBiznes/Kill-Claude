package com.killclaude.combat.gun;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.items.BuildTag;
import com.killclaude.items.Tier;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import org.jetbrains.annotations.Nullable;

/**
 * Pre-built guns (COMBAT §2.2, docs/m1b/arsenal.md §2): an Iron's Arms frame with a fixed modifier set,
 * our name, a lore line and a rarity. Frames and modifiers are Iron's Arms' or our own
 * ({@link OwnGuns}, {@link OwnModifiers}). The table here is mirrored in arsenal.md; change both together.
 */
public final class GunBuilds {
    private GunBuilds() {}

    /** A benched build's tier is its modifier count, one of ours counting as two (arsenal §2). */
    private static Tier tierFor(List<ResourceLocation> modifiers) {
        int n = 0;
        for (ResourceLocation id : modifiers) n += id.getNamespace().equals(KillClaude.MODID) ? 2 : 1;
        return n <= 1 ? Tier.COMMON : n == 2 ? Tier.UNCOMMON : n == 3 ? Tier.RARE : Tier.LEGENDARY;
    }

    /**
     * @param id   short id, also the lang key suffix: {@code killclaude.gun.<id>} and {@code .lore}
     * @param tags what it is besides a gun; benched builds have none
     */
    public record GunBuild(String id, ResourceLocation frame, List<ResourceLocation> modifiers, Tier tier, Set<BuildTag> tags) {
        public Component name() {
            return Component.translatable("killclaude.gun." + id);
        }
    }

    // Modifier ids (Iron's Arms registry names; some differ from their display names).
    private static final ResourceLocation GUN_OIL = mod("gun_oil");
    private static final ResourceLocation HAIR_TRIGGER = mod("hair_trigger");
    private static final ResourceLocation STEEL_CORE = mod("steel_core");
    private static final ResourceLocation LEAD_CORE = mod("lead_core");
    private static final ResourceLocation OVERCHARGED = mod("overcharged_powder");
    private static final ResourceLocation WIND_CHAMBER = mod("wind_chamber");
    private static final ResourceLocation VOLTAIC = mod("voltaic_core");
    private static final ResourceLocation BLACKPOWDER = mod("blackpowder_charge");
    private static final ResourceLocation FROZEN_JACKET = mod("frozen_jacket");
    private static final ResourceLocation INCENDIARY = mod("incendiary_tip");
    private static final ResourceLocation CHAIN_SHOT = mod("chain_shot");
    private static final ResourceLocation HOOK_SHOT = mod("hook_shot");
    private static final ResourceLocation SCATTERSHOT = mod("scattershot");
    private static final ResourceLocation SEEKING = mod("seeking_powder");
    private static final ResourceLocation ANTIGRAVITY = mod("antigravity_powder");
    private static final ResourceLocation TRICK_BULLET = mod("trick_bullet");
    private static final ResourceLocation REPEATER = mod("mechanical_repeater");
    private static final ResourceLocation ACCELERATOR = mod("mechanical_accelerator");
    private static final ResourceLocation ENCHANTED = mod("enchanted_bullet");
    private static final ResourceLocation GAS_VENT = mod("gas_vent");
    private static final ResourceLocation BUFFER_SPRING = mod("buffer_spring");
    private static final ResourceLocation SINGULARITY = mod("singularity_charge");
    private static final ResourceLocation SOULFIRE = mod("soulfire_coin");
    private static final ResourceLocation SCOPE = mod("scope_attachment");

    // Ours (OwnModifiers).
    private static final ResourceLocation HIGH_TEMPERATURE = own("high_temperature");
    private static final ResourceLocation FIRST_TOKEN = own("first_token");
    private static final ResourceLocation STOP_SEQUENCE = own("stop_sequence");
    private static final ResourceLocation FAR_LOOKUP = own("far_lookup");
    private static final ResourceLocation CACHE_HIT = own("cache_hit");

    // Signatures: one gun each.
    private static final ResourceLocation STREAMING = own("streaming");
    private static final ResourceLocation WILDFIRE = own("wildfire");
    private static final ResourceLocation KICKBACK = own("kickback");
    private static final ResourceLocation PUNCTUATION = own("punctuation");
    private static final ResourceLocation BANK = own("bank");
    private static final ResourceLocation LONG_CONTEXT = own("long_context");

    private static ResourceLocation own(String name) {
        return KcIds.id(name + "_modifier");
    }

    private static ResourceLocation mod(String name) {
        return ResourceLocation.fromNamespaceAndPath("irons_artifice", name + "_modifier");
    }

    private static final Map<String, GunBuild> BUILDS = new LinkedHashMap<>();
    private static final List<GunBuild> POOL = new ArrayList<>();

    /** A gun of the current pool: the ones that drop. Its tier is chosen, not counted. */
    private static void pool(String id, Tier tier, Set<BuildTag> tags, ResourceLocation frame, ResourceLocation... modifiers) {
        GunBuild build = new GunBuild(id, frame, List.of(modifiers), tier, tags);
        BUILDS.put(id, build);
        POOL.add(build);
    }

    private static void build(String id, ResourceLocation frame, ResourceLocation... modifiers) {
        List<ResourceLocation> mods = List.of(modifiers);
        BUILDS.put(id, new GunBuild(id, frame, mods, tierFor(mods), Set.of()));
    }

    static {
        ResourceLocation revolver = GunTuning.BLACKPOWDER_REVOLVER, six = GunTuning.SIX_SHOOTER,
                flintlock = GunTuning.FLINTLOCK, blunderbuss = GunTuning.BLUNDERBUSS, musket = GunTuning.MUSKET,
                arquebus = GunTuning.ARQUEBUS, clockwork = GunTuning.CLOCKWORK_RIFLE,
                tokenStream = GunTuning.TOKEN_STREAM;
        // The pool for playtest two (arsenal §2): six guns, one per frame, each with a trick of its own.
        pool("token_stream", Tier.COMMON, BuildTag.of(BuildTag.RAPID), tokenStream, STREAMING);
        pool("hot_path", Tier.UNCOMMON, BuildTag.of(BuildTag.RAPID, BuildTag.AREA), six, WILDFIRE, HAIR_TRIGGER);
        pool("breaking_change", Tier.RARE, BuildTag.of(BuildTag.HEAVY, BuildTag.AIR, BuildTag.AREA), blunderbuss, KICKBACK, BLACKPOWDER, LEAD_CORE);
        pool("full_stop", Tier.RARE, BuildTag.of(BuildTag.HEAVY, BuildTag.CRIT), arquebus, PUNCTUATION, STEEL_CORE);
        pool("edge_case", Tier.LEGENDARY, BuildTag.of(BuildTag.AREA, BuildTag.RAPID), revolver, BANK, TRICK_BULLET, TRICK_BULLET, VOLTAIC, HAIR_TRIGGER);
        pool("long_context", Tier.LEGENDARY, BuildTag.of(BuildTag.HEAVY, BuildTag.AREA), musket, LONG_CONTEXT, SCOPE);

        // Benched on 2026-12-27: still built and tested, but nothing drops them. To bring one back, make it a pool(...) line.
        // Common
        build("hello_world", revolver, GUN_OIL);
        build("quick_reply", six, HAIR_TRIGGER);
        build("long_poll", musket, SCOPE);
        build("hard_stop", flintlock, LEAD_CORE);
        build("batch_job", blunderbuss, STEEL_CORE);
        build("steady_state", clockwork, BUFFER_SPRING);
        build("straight_line", arquebus, ANTIGRAVITY);
        // Uncommon
        build("live_wire", revolver, VOLTAIC, HAIR_TRIGGER);
        build("deep_copy", musket, STEEL_CORE, LEAD_CORE);
        build("air_gapped", six, WIND_CHAMBER, GUN_OIL);
        build("cold_cache", flintlock, FROZEN_JACKET, GUN_OIL);
        build("linked_list", arquebus, CHAIN_SHOT, STEEL_CORE);
        build("pull_request", musket, HOOK_SHOT, SCOPE);
        build("spray_and_pray", clockwork, SCATTERSHOT, GAS_VENT);
        build("bounce_rate", revolver, TRICK_BULLET, ANTIGRAVITY);
        build("heuristic", six, SEEKING, GUN_OIL);
        build("autopilot", arquebus, REPEATER, GUN_OIL);
        // Rare
        build("garbage_collector", musket, SINGULARITY, SCOPE, STEEL_CORE);
        build("spin_up", clockwork, ACCELERATOR, HAIR_TRIGGER, GAS_VENT);
        build("ghost_in_the_machine", revolver, SOULFIRE, TRICK_BULLET, GUN_OIL);
        build("broadcast_storm", blunderbuss, VOLTAIC, SCATTERSHOT, GAS_VENT);
        build("freeze_frame", arquebus, FROZEN_JACKET, REPEATER, GUN_OIL);
        build("flame_war", clockwork, INCENDIARY, SCATTERSHOT, HAIR_TRIGGER);
        build("infinite_loop", six, ENCHANTED, ENCHANTED, HAIR_TRIGGER);
        // Legendary
        build("zero_day", arquebus, SEEKING, STEEL_CORE, OVERCHARGED, SCOPE, VOLTAIC);
        build("context_collapse", musket, SINGULARITY, BLACKPOWDER, LEAD_CORE, STEEL_CORE);
        build("monolith", clockwork, ACCELERATOR, OVERCHARGED, FROZEN_JACKET, VOLTAIC, GUN_OIL);

        // Our own gun and modifiers. First Token and Stop Sequence never go on a one-shot frame, where
        // every shot would be the first and the last.
        build("verbose_mode", tokenStream, SCATTERSHOT, BUFFER_SPRING);
        build("keep_alive", tokenStream, CACHE_HIT);
        build("remote_call", musket, FAR_LOOKUP);
        build("final_answer", six, STOP_SEQUENCE);
        build("cold_start", revolver, FIRST_TOKEN, FROZEN_JACKET);
        build("random_seed", clockwork, HIGH_TEMPERATURE, GUN_OIL);
        build("edge_network", arquebus, FAR_LOOKUP, SCOPE);
        build("stream_of_consciousness", tokenStream, CACHE_HIT, HIGH_TEMPERATURE, VOLTAIC);
    }

    /** The guns that drop, by rarity. */
    public static List<GunBuild> pool() {
        return Collections.unmodifiableList(POOL);
    }

    /** Every build, benched ones included. */
    public static List<GunBuild> all() {
        return Collections.unmodifiableList(new ArrayList<>(BUILDS.values()));
    }

    public static @Nullable GunBuild get(String id) {
        return BUILDS.get(id);
    }

    /** The build id stamped on this stack, or null for a plain gun. */
    public static @Nullable String buildId(ItemStack stack) {
        return stack.isEmpty() ? null : stack.get(GunModule.GUN_BUILD.get());
    }

    public static boolean isBuild(ItemStack stack) {
        return buildId(stack) != null;
    }

    /** A fresh gun of this build, full magazine, modifiers baked. Empty if Iron's Arms is missing a piece. */
    public static ItemStack create(GunBuild build) {
        ItemStack stack = GunKit.gun(build.frame());
        if (stack.isEmpty()) return stack;
        if (!ArtificeBridge.bakeModifiers(stack, build.modifiers())) {
            KillClaude.LOGGER.warn("Gun build {} could not be baked", build.id());
            return ItemStack.EMPTY;
        }
        stack.set(GunModule.GUN_BUILD.get(), build.id());
        stack.set(DataComponents.ITEM_NAME, build.name());
        stack.set(DataComponents.RARITY, build.tier().rarity());
        stack.set(DataComponents.LORE, new ItemLore(List.of(
                Component.translatable("killclaude.gun." + build.id() + ".lore").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC))));
        return stack;
    }

    public static ItemStack create(String id) {
        GunBuild build = get(id);
        return build == null ? ItemStack.EMPTY : create(build);
    }

    /** A stack of each gun in the pool, or of each benched one. */
    public static List<ItemStack> rack(boolean benched) {
        List<ItemStack> out = new ArrayList<>();
        for (GunBuild build : BUILDS.values()) {
            if (POOL.contains(build) == benched) continue;
            ItemStack stack = create(build);
            if (!stack.isEmpty()) out.add(stack);
        }
        return out;
    }
}
