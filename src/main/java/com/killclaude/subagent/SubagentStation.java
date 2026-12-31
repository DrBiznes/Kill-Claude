package com.killclaude.subagent;

import com.killclaude.KcIds;
import com.killclaude.enemy.KcEnemy;
import com.killclaude.items.ItemModule;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundBuilder;
import com.killclaude.playground.PlaygroundEntities;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.Plot;
import com.killclaude.playground.StationButton;
import com.killclaude.world.ArenaSpawner;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Calls each Subagent and gives it something to use F on. The Search finds nothing here: it needs a run. It then goes along everywhere, so the other boards and a run can be tried with it. */
@PlaygroundStation
public final class SubagentStation extends BasicStation {
    private static final int WIDTH = 25, HEIGHT = 8, DEPTH = 28, SHOW_Z = 5;

    /** What the next one called looks like, and the one that is here at once. */
    private static SubagentSkin skin = SubagentSkin.CLAY;
    /** What the next one wears: 0 is nothing, then one world's outfit. */
    private static int outfit;

    public SubagentStation() {
        super("subagents", "SUBAGENTS", District.PLOTS, 9, Blocks.TERRACOTTA);
    }

    @Override
    public List<StationButton> buttons() {
        List<StationButton> out = new ArrayList<>();
        for (SubagentKind kind : SubagentKind.values()) out.add(call(kind));
        out.addAll(List.of(
                StationButton.toggle("skin", "Next skin", () -> skin.title().getString(), player -> {
                    skin = SubagentSkin.byNumber(skin.ordinal() + 1);
                    Subagents.paint(player, skin);
                }),
                StationButton.toggle("dress", "Next outfit", () -> outfit == 0 ? "nothing" : GearSet.values()[outfit - 1].name().toLowerCase(Locale.ROOT), player -> {
                    outfit = (outfit + 1) % (GearSet.values().length + 1);
                    Subagents.dress(player, wears());
                }),
                StationButton.action("use", "Use it", "as F does", Subagents::use),
                StationButton.action("ready", "Ready again", "no wait", Subagents::ready),
                StationButton.action("home", "Send it home", "", Subagents::sendHome),
                StationButton.action("things", "Drop things", "for Black Hole", this::things),
                StationButton.action("fight", "Small fight", "4 enemies", this::fight),
                StationButton.action("clear", "End the fight", "", player -> clear(player.serverLevel())),
                StationButton.action("hurt", "Hurt me", "for Sprout", player -> player.setHealth(player.getMaxHealth() / 2)),
                StationButton.toggle("hush", "Its lines", () -> Subagents.hushed() ? "hushed" : "on", player -> Subagents.hush(!Subagents.hushed()))));
        return out;
    }

    private static StationButton call(SubagentKind kind) {
        return StationButton.action(kind.id(), "Call " + kind.title().getString(), "", player -> Subagents.call(player, kind, skin, wears(), null));
    }

    private static Outfit wears() {
        if (outfit == 0) return Outfit.NONE;
        GearSet set = GearSet.values()[outfit - 1];
        return new Outfit(piece(set, Clothes.Slot.HAT), piece(set, Clothes.Slot.SCARF), piece(set, Clothes.Slot.BACK), "");
    }

    private static Clothes piece(GearSet set, Clothes.Slot slot) {
        return Stream.of(Clothes.values()).filter(c -> c.set() == set && c.slot() == slot).findFirst().orElseThrow();
    }

    private Vec3 spot(double x, double z) {
        return Vec3.atLowerCornerOf(PlaygroundBuilder.plot(this).origin()).add(x, 0.1, z);
    }

    private void into(ServerPlayer player) {
        PlaygroundBuilder.plot(this).put(player, WIDTH / 2.0, 0, 9, 0);
    }

    /** Tokens, bread and an arrow too far off to come by themselves. */
    private void things(ServerPlayer player) {
        into(player);
        ServerLevel level = player.serverLevel();
        for (int i = 0; i < 6; i++) {
            ItemStack stack = i == 2 ? new ItemStack(Items.BREAD, 2) : i == 4 ? new ItemStack(ItemModule.PATCH.get()) : new ItemStack(ItemModule.TOKEN_COIN.get(), 2);
            Vec3 at = spot(6 + i * 2.6, 19 + i % 2);
            ItemEntity item = new ItemEntity(level, at.x, at.y, at.z, stack, 0, 0.1, 0);
            if (stack.is(ItemModule.TOKEN_COIN.get())) item.setNeverPickUp();
            level.addFreshEntity(item);
        }
    }

    private void fight(ServerPlayer player) {
        clear(player.serverLevel());
        into(player);
        ResourceLocation[] who = {KcIds.TOKEN, KcIds.TOKEN, KcIds.CURSOR, KcIds.TOKEN};
        for (int i = 0; i < who.length; i++) ArenaSpawner.spawnAt(player.serverLevel(), who[i], spot(5 + i * 5, 23));
    }

    private void clear(ServerLevel level) {
        for (Entity e : level.getEntities((Entity) null, AABB.of(PlaygroundBuilder.plot(this).box()).inflate(6), e -> e instanceof KcEnemy && !PlaygroundEntities.isFixture(e))) e.discard();
    }

    // ---- The ground: every skin on a step at the back of the board, a field, and a fence around it -------

    @Override
    public Vec3i ground() {
        return new Vec3i(WIDTH, HEIGHT, DEPTH);
    }

    @Override
    public void build(ServerLevel level, Plot plot) {
        for (int x = 0; x < WIDTH; x++) {
            for (int z = 0; z < DEPTH; z++) {
                boolean edge = (x == 0 || x == WIDTH - 1 || z == DEPTH - 1) && z > SHOW_Z + 1;
                if (edge) level.setBlock(plot.at(x, 0, z), Blocks.SPRUCE_FENCE.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        for (int i = 0; i < SubagentSkin.values().length; i++) level.setBlock(shelf(plot, i), Blocks.SMOOTH_SANDSTONE_SLAB.defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    private static BlockPos shelf(Plot plot, int i) {
        return plot.at(1 + i * 2, 0, SHOW_Z);
    }

    /** They are never saved, so whoever is missing is put back. */
    @Override
    public void keep(ServerLevel level, Plot plot) {
        for (int i = 0; i < SubagentSkin.values().length; i++) {
            Vec3 at = Vec3.atBottomCenterOf(shelf(plot, i)).add(0, 0.5, 0);
            if (!level.getEntitiesOfClass(SubagentEntity.class, new AABB(at, at).inflate(0.5), PlaygroundEntities::isFixture).isEmpty()) continue;
            SubagentEntity show = new SubagentEntity(SubagentModule.SUBAGENT.get(), level);
            show.look(SubagentKind.byNumber(i), SubagentSkin.byNumber(i));
            show.setNoAi(true);
            show.moveTo(at.x, at.y, at.z, 180, 0);
            show.yBodyRot = show.yHeadRot = 180;
            PlaygroundEntities.add(level, show);
        }
    }
}
