package com.killclaude.world.locals;

import com.killclaude.items.ItemModule;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundBuilder;
import com.killclaude.playground.PlaygroundEntities;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.Plot;
import com.killclaude.playground.StationButton;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.LocalShop;
import com.killclaude.playground.lab.Hands;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The peoples side by side (docs/LOCALS.md): in front the one who keeps their shop, behind them three at work. The shops themselves are a button away, in a run. */
@PlaygroundStation
public final class LocalsStation extends BasicStation {
    private static final int EACH = 7, WIDTH = EACH * Folk.values().length + 1, DEPTH = 13;
    private static final String[] KEEPERS = {"terraces.keeper", "sandbox.keeper", "cold_storage.keeper", "cache.keeper", "fine_print.keeper", "frontier.sheriff"};
    private static final Act[][] WORK = {{Act.SWEEP, Act.WATER, Act.SIT}, {Act.DIG, Act.LOOK, Act.WALK}, {Act.SWEEP, Act.LOOK, Act.SIT}, {Act.DIG, Act.WATER, Act.WALK}, {Act.READ, Act.IRON, Act.WALK}, {Act.POLISH, Act.SWEEP, Act.WALK}};

    private static boolean scared;

    public LocalsStation() {
        super("locals", "LOCALS", District.WORLDS, 61, Blocks.LIME_TERRACOTTA);
    }

    @Override
    public List<StationButton> buttons() {
        List<StationButton> out = new ArrayList<>(java.util.Arrays.asList(
                StationButton.asPlayer("garden_shed", "Garden Shed", "starts a run", "killclaude run trial locals terraces"),
                StationButton.asPlayer("by_the_bucket", "By the Bucket", "starts a run", "killclaude run trial locals sandbox"),
                StationButton.asPlayer("lost_and_warm", "Lost and Warm", "starts a run", "killclaude run trial locals cold_storage"),
                StationButton.asPlayer("finest_findings", "Finest Findings", "starts a run", "killclaude run trial locals cache"),
                // The Fine Print's, once its land is among the maps.
                Levels.mainAreas().contains("fine_print") ? StationButton.asPlayer("footnote", "The Footnote", "starts a run", "killclaude run trial locals fine_print") : null,
                Levels.mainAreas().contains("frontier") ? StationButton.asPlayer("lint_trap", "The Lint Trap", "starts a run", "killclaude run trial locals frontier") : null,
                StationButton.toggle("hide", "A fight", () -> scared ? "they hide" : "none near", player -> {
                    scared = !scared;
                    all(player.serverLevel()).forEach(l -> l.hide(scared));
                }),
                StationButton.action("glad", "Opus is free", "for a minute", player -> all(player.serverLevel()).forEach(LocalEntity::rejoice))));
        out.removeIf(java.util.Objects::isNull);
        for (LocalShop shop : LocalShop.values()) {
            out.add(StationButton.action(shop.special.id, new ItemStack(ItemModule.item(shop.special)).getHoverName().getString(), "only sold here", player -> Hands.giveAll(player, List.of(new ItemStack(ItemModule.item(shop.special))))));
        }
        return out;
    }

    @Override
    public Vec3i ground() {
        return new Vec3i(WIDTH, 5, DEPTH);
    }

    @Override
    public void build(ServerLevel level, Plot plot) {
        for (int x = 0; x < WIDTH - 1; x++) for (int z = 2; z < DEPTH; z++) {
            level.setBlockAndUpdate(plot.at(x, -1, z), (switch (x / EACH) {
                case 0 -> Blocks.MOSS_BLOCK;
                case 1 -> Blocks.SMOOTH_SANDSTONE;
                case 2 -> Blocks.SNOW_BLOCK;
                case 3 -> Blocks.CUT_SANDSTONE;
                default -> Blocks.STRIPPED_BIRCH_WOOD;
            }).defaultBlockState());
        }
    }

    /** Nobody of them is saved with the world. A minute after they have cheered, somebody new stands there. */
    @Override
    public void keep(ServerLevel level, Plot plot) {
        List<LocalEntity> here = all(level);
        here.stream().filter(l -> l.gladFor() > 1200).forEach(LocalEntity::discard);
        for (Folk folk : Folk.values()) {
            int left = EACH * folk.ordinal();
            put(level, here, folk, 1, Act.IDLE, plot.at(left + 3, 0, 4), null, true);
            for (int i = 0; i < 3; i++) {
                Act act = WORK[folk.ordinal()][i];
                put(level, here, folk, i + 1, act, plot.at(left + 1 + 2 * i, 0, 8), act == Act.WALK ? plot.at(left + 1, 0, 11) : null, false);
            }
        }
    }

    private static void put(ServerLevel level, List<LocalEntity> here, Folk folk, int paint, Act act, BlockPos at, BlockPos to, boolean keeper) {
        Vec3 post = Vec3.atBottomCenterOf(at);
        if (!level.isPositionEntityTicking(at) || here.stream().anyMatch(l -> l.isAlive() && l.folk() == folk && l.act() == act && l.keeper() == keeper)) return;
        LocalEntity local = Locals.LOCAL.get().create(level);
        if (local == null) return;
        local.settle(folk, KEEPERS[folk.ordinal()], paint, act, post, 180, to == null ? null : Vec3.atBottomCenterOf(to), keeper);
        local.hide(scared);
        PlaygroundEntities.add(level, local);
    }

    private static List<LocalEntity> all(ServerLevel level) {
        return List.copyOf(level.getEntities(Locals.LOCAL.get(), LocalEntity::isAlive));
    }
}
