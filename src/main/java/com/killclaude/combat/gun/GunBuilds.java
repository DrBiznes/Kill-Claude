package com.killclaude.combat.gun;

import static com.killclaude.combat.gun.GunMods.*;

import com.killclaude.KillClaude;
import com.killclaude.combat.gun.own.OwnGun;
import com.killclaude.combat.gun.own.OwnGuns;
import com.killclaude.combat.gun.own.tokenstream.TokenStream;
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
     * @param id     short id, also the lang key suffix: {@code killclaude.gun.<id>} and {@code .lore}
     * @param tags   what it is besides a gun
     * @param colour its own, 0xRRGGBB: its glow and what it leaves in the air, as far as its tier allows ({@code own/GunLadder})
     */
    public record GunBuild(String id, ResourceLocation frame, List<ResourceLocation> modifiers, Tier tier, int colour, Set<BuildTag> tags) {
        public Component name() {
            return Component.translatable("killclaude.gun." + id);
        }
    }

    private static final Map<String, GunBuild> BUILDS = new LinkedHashMap<>();

    /** A gun that drops. Its tier is chosen by hand, from how much it changes a fight (docs/TIERS.md §2). */
    private static void pool(String id, Tier tier, int colour, Set<BuildTag> tags, ResourceLocation frame, ResourceLocation... modifiers) {
        BUILDS.put(id, new GunBuild(id, frame, List.of(modifiers), tier, colour, tags));
    }

    static {
        ResourceLocation revolver = GunTuning.BLACKPOWDER_REVOLVER, six = GunTuning.SIX_SHOOTER,
                flintlock = GunTuning.FLINTLOCK, blunderbuss = GunTuning.BLUNDERBUSS, musket = GunTuning.MUSKET,
                arquebus = GunTuning.ARQUEBUS, clockwork = GunTuning.CLOCKWORK_RIFLE, tokenStream = TokenStream.GUN.itemId();
        // The one on an Iron's Arms frame with a trick no other gun has (arsenal §2).
        pool("hot_path", Tier.UNCOMMON, 0x1E8CFF, BuildTag.of(BuildTag.RAPID, BuildTag.AREA, BuildTag.EFFECT), six, WILDFIRE, HAIR_TRIGGER);

        // Iron's Arms' own modifiers and ours, put together. First Token and Stop Sequence never go on a one-shot frame, where
        // every shot would be the first and the last.
        // Common
        pool("long_poll", Tier.COMMON, 0x9AD0FF, BuildTag.of(BuildTag.HEAVY), musket, SCOPE);
        pool("hard_stop", Tier.COMMON, 0xD8D8E0, BuildTag.of(BuildTag.HEAVY), flintlock, LEAD_CORE);
        pool("batch_job", Tier.COMMON, 0xFFD27A, BuildTag.of(BuildTag.HEAVY, BuildTag.AREA), blunderbuss, STEEL_CORE);
        pool("steady_state", Tier.COMMON, 0xB8F0C8, BuildTag.of(BuildTag.RAPID), clockwork, BUFFER_SPRING);
        pool("straight_line", Tier.COMMON, 0xE8F0FF, BuildTag.of(BuildTag.HEAVY), arquebus, ANTIGRAVITY);
        // Uncommon
        pool("live_wire", Tier.UNCOMMON, 0xFFF04A, BuildTag.of(BuildTag.RAPID, BuildTag.AREA), revolver, VOLTAIC, HAIR_TRIGGER);
        pool("deep_copy", Tier.UNCOMMON, 0x6FA8FF, BuildTag.of(BuildTag.HEAVY, BuildTag.AREA), musket, STEEL_CORE, LEAD_CORE);
        pool("air_gapped", Tier.UNCOMMON, 0xBFF7FF, BuildTag.of(BuildTag.RAPID, BuildTag.AIR), six, WIND_CHAMBER, GUN_OIL);
        pool("linked_list", Tier.UNCOMMON, 0xC9B7FF, BuildTag.of(BuildTag.HEAVY, BuildTag.AREA), arquebus, CHAIN_SHOT, STEEL_CORE);
        pool("pull_request", Tier.UNCOMMON, 0xFF9E6B, BuildTag.of(BuildTag.HEAVY), musket, HOOK_SHOT, SCOPE);
        pool("bounce_rate", Tier.UNCOMMON, 0xA6FF7A, BuildTag.of(BuildTag.RAPID), revolver, TRICK_BULLET, ANTIGRAVITY);
        pool("heuristic", Tier.UNCOMMON, 0xE07BFF, BuildTag.of(BuildTag.RAPID), six, SEEKING, GUN_OIL);
        pool("final_answer", Tier.UNCOMMON, 0xFFFFFF, BuildTag.of(BuildTag.RAPID, BuildTag.HEAVY), six, STOP_SEQUENCE);
        pool("random_seed", Tier.UNCOMMON, 0xFF8AD8, BuildTag.of(BuildTag.RAPID, BuildTag.CHANCE), clockwork, HIGH_TEMPERATURE, GUN_OIL);
        // Rare
        pool("spin_up", Tier.RARE, 0xFF6A2A, BuildTag.of(BuildTag.RAPID), clockwork, ACCELERATOR, HAIR_TRIGGER, GAS_VENT);
        pool("ghost_in_the_machine", Tier.RARE, 0x49F2DA, BuildTag.of(BuildTag.RAPID, BuildTag.CHANCE), revolver, SOULFIRE, TRICK_BULLET, GUN_OIL);
        pool("freeze_frame", Tier.RARE, 0x5FC8FF, BuildTag.of(BuildTag.HEAVY, BuildTag.EFFECT, BuildTag.AREA), arquebus, FROZEN_JACKET, REPEATER, GUN_OIL);
        pool("infinite_loop", Tier.RARE, 0xD9A6FF, BuildTag.of(BuildTag.RAPID, BuildTag.CHANCE), six, ENCHANTED, ENCHANTED, HAIR_TRIGGER);
        pool("cold_start", Tier.RARE, 0x7ADFFF, BuildTag.of(BuildTag.HEAVY, BuildTag.EFFECT), revolver, FIRST_TOKEN, FROZEN_JACKET);
        pool("edge_network", Tier.RARE, 0x2FD0A8, BuildTag.of(BuildTag.HEAVY), arquebus, FAR_LOOKUP, SCOPE);
        pool("stream_of_consciousness", Tier.RARE, 0x1AF2D9, BuildTag.of(BuildTag.RAPID, BuildTag.AREA, BuildTag.CHANCE), tokenStream, CACHE_HIT, HIGH_TEMPERATURE, VOLTAIC);

        // The guns of our own say what they are themselves.
        for (OwnGun gun : OwnGuns.ALL) BUILDS.put(gun.id(), new GunBuild(gun.id(), gun.itemId(), gun.modifiers(), gun.tier(), gun.colour(), gun.tags()));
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
