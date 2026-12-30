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

    /**
     * @param id   short id, also the lang key suffix: {@code killclaude.gun.<id>} and {@code .lore}
     * @param tags what it is besides a gun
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
    // What our own guns shoot.
    private static final ResourceLocation RUBBER_DUCKS = own("rubber_ducks");
    private static final ResourceLocation WINDOWS = own("windows");
    private static final ResourceLocation LOST = own("lost");
    private static final ResourceLocation SHELLS = own("shells");
    private static final ResourceLocation BEAMS = own("beams");
    private static final ResourceLocation ROCKETS = own("rockets");
    private static final ResourceLocation UPLINK = own("uplink");

    private static ResourceLocation own(String name) {
        return KcIds.id(name + "_modifier");
    }

    private static ResourceLocation mod(String name) {
        return ResourceLocation.fromNamespaceAndPath("irons_artifice", name + "_modifier");
    }

    private static final Map<String, GunBuild> BUILDS = new LinkedHashMap<>();

    /** A gun that drops. Its tier is chosen by hand, from how much it changes a fight (docs/TIERS.md §2). */
    private static void pool(String id, Tier tier, Set<BuildTag> tags, ResourceLocation frame, ResourceLocation... modifiers) {
        BUILDS.put(id, new GunBuild(id, frame, List.of(modifiers), tier, tags));
    }

    static {
        ResourceLocation revolver = GunTuning.BLACKPOWDER_REVOLVER, six = GunTuning.SIX_SHOOTER,
                flintlock = GunTuning.FLINTLOCK, blunderbuss = GunTuning.BLUNDERBUSS, musket = GunTuning.MUSKET,
                arquebus = GunTuning.ARQUEBUS, clockwork = GunTuning.CLOCKWORK_RIFLE,
                tokenStream = GunTuning.TOKEN_STREAM;
        // The six with a signature, a trick no other gun has (arsenal §2).
        pool("token_stream", Tier.COMMON, BuildTag.of(BuildTag.RAPID), tokenStream, STREAMING);
        pool("hot_path", Tier.UNCOMMON, BuildTag.of(BuildTag.RAPID, BuildTag.AREA, BuildTag.EFFECT), six, WILDFIRE, HAIR_TRIGGER);
        pool("breaking_change", Tier.RARE, BuildTag.of(BuildTag.HEAVY, BuildTag.AIR, BuildTag.AREA), blunderbuss, KICKBACK, BLACKPOWDER, LEAD_CORE);
        pool("full_stop", Tier.RARE, BuildTag.of(BuildTag.HEAVY, BuildTag.CRIT), arquebus, PUNCTUATION, STEEL_CORE);
        pool("edge_case", Tier.LEGENDARY, BuildTag.of(BuildTag.AREA, BuildTag.RAPID), revolver, BANK, TRICK_BULLET, TRICK_BULLET, VOLTAIC, HAIR_TRIGGER);
        pool("long_context", Tier.LEGENDARY, BuildTag.of(BuildTag.HEAVY, BuildTag.AREA), musket, LONG_CONTEXT, SCOPE);

        // Our own guns with shots of our own (arsenal §2c).
        pool("duck_launcher", Tier.COMMON, BuildTag.of(BuildTag.HEAVY, BuildTag.AREA), GunTuning.DUCK_LAUNCHER, RUBBER_DUCKS);
        pool("popup_blocker", Tier.UNCOMMON, BuildTag.of(BuildTag.RAPID, BuildTag.AREA), GunTuning.POPUP_BLOCKER, WINDOWS);
        pool("not_found", Tier.LEGENDARY, BuildTag.of(BuildTag.HEAVY), GunTuning.NOT_FOUND, LOST);
        // The big ones (arsenal §2e).
        pool("kernel_panic", Tier.RARE, BuildTag.of(BuildTag.HEAVY, BuildTag.AREA), GunTuning.KERNEL_PANIC, SHELLS);
        pool("beam_search", Tier.RARE, BuildTag.of(BuildTag.RAPID, BuildTag.AREA), GunTuning.BEAM_SEARCH, BEAMS);
        pool("ship_it", Tier.LEGENDARY, BuildTag.of(BuildTag.HEAVY, BuildTag.AREA), GunTuning.SHIP_IT, ROCKETS);
        pool("uplink", Tier.LEGENDARY, BuildTag.of(BuildTag.RAPID, BuildTag.AREA), GunTuning.UPLINK, UPLINK);

        // Iron's Arms' own modifiers and ours, put together. First Token and Stop Sequence never go on a one-shot frame, where
        // every shot would be the first and the last.
        // Common
        pool("hello_world", Tier.COMMON, BuildTag.of(BuildTag.RAPID), revolver, GUN_OIL);
        pool("quick_reply", Tier.COMMON, BuildTag.of(BuildTag.RAPID), six, HAIR_TRIGGER);
        pool("long_poll", Tier.COMMON, BuildTag.of(BuildTag.HEAVY), musket, SCOPE);
        pool("hard_stop", Tier.COMMON, BuildTag.of(BuildTag.HEAVY), flintlock, LEAD_CORE);
        pool("batch_job", Tier.COMMON, BuildTag.of(BuildTag.HEAVY, BuildTag.AREA), blunderbuss, STEEL_CORE);
        pool("steady_state", Tier.COMMON, BuildTag.of(BuildTag.RAPID), clockwork, BUFFER_SPRING);
        pool("straight_line", Tier.COMMON, BuildTag.of(BuildTag.HEAVY), arquebus, ANTIGRAVITY);
        // Uncommon
        pool("live_wire", Tier.UNCOMMON, BuildTag.of(BuildTag.RAPID, BuildTag.AREA), revolver, VOLTAIC, HAIR_TRIGGER);
        pool("deep_copy", Tier.UNCOMMON, BuildTag.of(BuildTag.HEAVY, BuildTag.AREA), musket, STEEL_CORE, LEAD_CORE);
        pool("air_gapped", Tier.UNCOMMON, BuildTag.of(BuildTag.RAPID, BuildTag.AIR), six, WIND_CHAMBER, GUN_OIL);
        pool("cold_cache", Tier.UNCOMMON, BuildTag.of(BuildTag.HEAVY, BuildTag.EFFECT), flintlock, FROZEN_JACKET, GUN_OIL);
        pool("linked_list", Tier.UNCOMMON, BuildTag.of(BuildTag.HEAVY, BuildTag.AREA), arquebus, CHAIN_SHOT, STEEL_CORE);
        pool("pull_request", Tier.UNCOMMON, BuildTag.of(BuildTag.HEAVY), musket, HOOK_SHOT, SCOPE);
        pool("spray_pray", Tier.UNCOMMON, BuildTag.of(BuildTag.RAPID, BuildTag.AREA), clockwork, SCATTERSHOT, GAS_VENT);
        pool("bounce_rate", Tier.UNCOMMON, BuildTag.of(BuildTag.RAPID), revolver, TRICK_BULLET, ANTIGRAVITY);
        pool("heuristic", Tier.UNCOMMON, BuildTag.of(BuildTag.RAPID), six, SEEKING, GUN_OIL);
        pool("autopilot", Tier.UNCOMMON, BuildTag.of(BuildTag.HEAVY), arquebus, REPEATER, GUN_OIL);
        pool("verbose_mode", Tier.UNCOMMON, BuildTag.of(BuildTag.RAPID, BuildTag.AREA), tokenStream, SCATTERSHOT, BUFFER_SPRING);
        pool("keep_alive", Tier.UNCOMMON, BuildTag.of(BuildTag.RAPID), tokenStream, CACHE_HIT);
        pool("remote_call", Tier.UNCOMMON, BuildTag.of(BuildTag.HEAVY), musket, FAR_LOOKUP);
        pool("final_answer", Tier.UNCOMMON, BuildTag.of(BuildTag.RAPID, BuildTag.HEAVY), six, STOP_SEQUENCE);
        pool("random_seed", Tier.UNCOMMON, BuildTag.of(BuildTag.RAPID, BuildTag.CHANCE), clockwork, HIGH_TEMPERATURE, GUN_OIL);
        // Rare
        pool("garbage_collector", Tier.RARE, BuildTag.of(BuildTag.HEAVY, BuildTag.AREA), musket, SINGULARITY, SCOPE, STEEL_CORE);
        pool("spin_up", Tier.RARE, BuildTag.of(BuildTag.RAPID), clockwork, ACCELERATOR, HAIR_TRIGGER, GAS_VENT);
        pool("ghost_in_the_machine", Tier.RARE, BuildTag.of(BuildTag.RAPID, BuildTag.CHANCE), revolver, SOULFIRE, TRICK_BULLET, GUN_OIL);
        pool("packet_storm", Tier.RARE, BuildTag.of(BuildTag.AREA, BuildTag.RAPID), blunderbuss, VOLTAIC, SCATTERSHOT, GAS_VENT);
        pool("freeze_frame", Tier.RARE, BuildTag.of(BuildTag.HEAVY, BuildTag.EFFECT, BuildTag.AREA), arquebus, FROZEN_JACKET, REPEATER, GUN_OIL);
        pool("flame_war", Tier.RARE, BuildTag.of(BuildTag.RAPID, BuildTag.AREA, BuildTag.EFFECT), clockwork, INCENDIARY, SCATTERSHOT, HAIR_TRIGGER);
        pool("infinite_loop", Tier.RARE, BuildTag.of(BuildTag.RAPID, BuildTag.CHANCE), six, ENCHANTED, ENCHANTED, HAIR_TRIGGER);
        pool("cold_start", Tier.RARE, BuildTag.of(BuildTag.HEAVY, BuildTag.EFFECT), revolver, FIRST_TOKEN, FROZEN_JACKET);
        pool("edge_network", Tier.RARE, BuildTag.of(BuildTag.HEAVY), arquebus, FAR_LOOKUP, SCOPE);
        pool("zero_day", Tier.RARE, BuildTag.of(BuildTag.HEAVY, BuildTag.AREA), arquebus, SEEKING, STEEL_CORE, OVERCHARGED, SCOPE, VOLTAIC);
        pool("context_collapse", Tier.RARE, BuildTag.of(BuildTag.HEAVY, BuildTag.AREA), musket, SINGULARITY, BLACKPOWDER, LEAD_CORE, STEEL_CORE);
        pool("monolith", Tier.RARE, BuildTag.of(BuildTag.RAPID, BuildTag.AREA, BuildTag.EFFECT), clockwork, ACCELERATOR, OVERCHARGED, FROZEN_JACKET, VOLTAIC, GUN_OIL);
        pool("stream_of_consciousness", Tier.RARE, BuildTag.of(BuildTag.RAPID, BuildTag.AREA, BuildTag.CHANCE), tokenStream, CACHE_HIT, HIGH_TEMPERATURE, VOLTAIC);
    }

    /** Every build. All of them drop. */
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

    /** A stack of each gun. */
    public static List<ItemStack> rack() {
        return BUILDS.values().stream().map(GunBuilds::create).filter(stack -> !stack.isEmpty()).toList();
    }
}
