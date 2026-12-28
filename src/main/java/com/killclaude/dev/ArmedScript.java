package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.then;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.arsenal.ActionItem;
import com.killclaude.combat.melee.MeleeItem;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.rooms.block.ClickBlock;
import com.killclaude.rooms.block.ValveBlock;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import com.killclaude.run.kits.StartingSet;
import com.killclaude.world.Playground;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Everything a main area wants clicked, with the real mouse button and a sword or a grenade in hand, for {@link PlaygroundSelfTest}. */
final class ArmedScript {
    private ArmedScript() {}

    private static final Set<BlockPos> CLICKED = new HashSet<>();
    private static boolean listening;

    static void clicks(Map<String, PlacedButton> buttons) {
        if (!listening) NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, ArmedScript::onUse);
        listening = true;
        for (String map : Levels.mainAreas()) {
            then(0, p -> {
                var refused = RunManager.startTrial(p.server, List.of(p), map, StartingSet.BLADE, Run.Trial.NONE);
                if (refused != null) KillClaude.LOGGER.error("[selftest] FAIL armed {}: {}", map, refused.getString());
            });
            RunScripts.until("armed " + map, 1200, p -> p.level().dimension() == KcIds.RUN && RunManager.current() != null);
            then(60, p -> p.setInvulnerable(true));
            int[] tally = new int[2];
            List<BlockPos> spots = new ArrayList<>();
            Map<BlockPos, String> names = new LinkedHashMap<>();
            then(0, p -> {
                Site site = RunManager.current().hub().site;
                // One of each kind: the six bells of a clock are all the same. Valves and blocks of ours send clicks of their own.
                Set<String> kinds = new HashSet<>();
                for (Site.Interact i : site.interacts) {
                    BlockState state = p.level().getBlockState(site.world(i.pos()));
                    if (!(state.getBlock() instanceof ValveBlock || state.getBlock() instanceof ClickBlock) && !state.isAir() && kinds.add(i.id().replaceAll("[0-9]", "") + state.getBlock())) names.put(site.world(i.pos()), i.id());
                }
                site.zips.forEach(z -> names.put(site.world(z.handle()), "zip"));
                spots.addAll(names.keySet());
            });
            for (Predicate<Item> kind : List.<Predicate<Item>>of(item -> item instanceof MeleeItem, item -> item instanceof ActionItem action && !(item instanceof MeleeItem) && action.hasSecondary())) {
                // More rounds than any main area has spots; the ones left over do nothing.
                for (int i = 0; i < 16; i++) {
                    int n = i;
                    then(i == 0 ? 40 : 1, p -> {
                        if (n >= spots.size()) return;
                        // Every time, because what is used up is gone from the hand.
                        BuiltInRegistries.ITEM.stream().filter(kind).findFirst().ifPresent(item -> p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item)));
                        stand(p, spots.get(n), names.get(spots.get(n)));
                    });
                    // A boss steps into the picture otherwise, or the director holds out a card.
                    RunScripts.until("armed " + map + ", the crosshair on spot " + n, 100, p -> {
                        if (n >= spots.size() || !stood) return true;
                        p.serverLevel().getEntitiesOfClass(Entity.class, p.getBoundingBox().inflate(12), e -> e instanceof Mob || e instanceof Interaction).forEach(Entity::discard);
                        return spots.get(n).equals(PlaygroundSelfTest.crosshair);
                    });
                    then(2, p -> {
                        CLICKED.clear();
                        if (n < spots.size() && stood) PlaygroundSelfTest.walk = "r";
                    });
                    then(3, p -> PlaygroundSelfTest.walk = "");
                    then(5, p -> {
                        if (n >= spots.size() || !stood) return;
                        boolean ok = CLICKED.contains(spots.get(n)) && !p.getMainHandItem().isEmpty();
                        tally[ok ? 0 : 1]++;
                        KillClaude.LOGGER.info("[selftest] {} {}: {} ({}) with {}", ok ? "PASS" : "FAIL", map, names.get(spots.get(n)), p.level().getBlockState(spots.get(n)).getBlock(), p.getMainHandItem().getItem());
                    });
                }
            }
            then(0, p -> KillClaude.LOGGER.info("[selftest] {} armed {}: {} clicks arrived, {} did not", tally[0] > 0 && tally[1] == 0 ? "PASS" : "FAIL", map, tally[0], tally[1]));
            then(0, p -> RunManager.quit());
            RunScripts.until("armed " + map + " leaving", 600, p -> Playground.isPlayground(p.level()) && !RunManager.busy());
            then(40, p -> {});
        }
    }

    private static boolean stood;

    /** Puts the player where they see the block within arm's reach, looking at it. */
    private static void stand(ServerPlayer player, BlockPos target, String name) {
        Vec3 middle = player.level().getBlockState(target).getShape(player.level(), target).isEmpty() ? target.getCenter()
                : player.level().getBlockState(target).getShape(player.level(), target).bounds().getCenter().add(Vec3.atLowerCornerOf(target));
        stood = false;
        for (BlockPos feet : BlockPos.withinManhattan(target, 3, 3, 3)) {
            Vec3 at = Vec3.atBottomCenterOf(feet), eye = at.add(0, player.getEyeHeight(), 0);
            if (eye.distanceTo(middle) > 4 || !player.level().getBlockState(feet.below()).isFaceSturdy(player.level(), feet.below(), net.minecraft.core.Direction.UP)) continue;
            if (!player.level().noCollision(player.getDimensions(player.getPose()).makeBoundingBox(at))) continue;
            Vec3 way = middle.subtract(eye);
            var hit = player.level().clip(new ClipContext(eye, eye.add(way.normalize().scale(4.5)), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
            if (hit.getType() != HitResult.Type.BLOCK || !hit.getBlockPos().equals(target)) continue;
            player.teleportTo(player.serverLevel(), at.x, at.y, at.z, (float) Math.toDegrees(Math.atan2(-way.x, way.z)), (float) Math.toDegrees(-Math.atan2(way.y, way.horizontalDistance())));
            stood = true;
            return;
        }
        KillClaude.LOGGER.info("[selftest] armed: nowhere to stand for {} at {}, left out", name, target.toShortString());
    }

    /** Only the arrival counts: it goes no further, so that nothing in the level changes. */
    private static void onUse(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide() || event.getLevel().dimension() != KcIds.RUN) return;
        CLICKED.add(event.getPos().immutable());
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }
}
