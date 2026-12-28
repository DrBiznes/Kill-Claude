package com.killclaude.rooms.content.branches.rink;

import com.killclaude.KcIds;
import com.killclaude.layout.Wings;
import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.SableBridge;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.SiteStamper;
import com.killclaude.run.LoadingBar;
import com.killclaude.run.RunManager;
import com.killclaude.world.ArenaSession;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.RotationSegment;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Standalone playground runner for The Rink's first two rooms (copied from {@code SandboxWalk}):
 * stamps only {@code rink} in {@code killclaude:run}, drives Room 1's curling stone + plate + gate
 * and Room 2's Token-pin fight + stones, and provides one-click return buttons back to the playground.
 */
public final class RinkPlay {
    private RinkPlay() {}

    private static final long SLICE = 40_000_000;
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final String OWNER_R1 = "rink/r1";
    private static final String OWNER_R2 = "rink/r2";
    private static final String PIN_TAG = "kc_rink_pin";
    private static final int MAX_R1_STONES = 4;

    /** Green "Playground" return buttons inside Room 1 (entry) and Room 2 (entry). */
    private static final BlockPos BACK_R1 = new BlockPos(-6, Rink.FEET, 20);
    private static final BlockPos BACK_R2 = new BlockPos(-13, Rink.FEET, 66);

    private static final Map<UUID, String> WAITING = new HashMap<>();
    private static @Nullable SiteStamper work;
    /** What those who wait see, while somebody does. */
    private static @Nullable LoadingBar bar;
    private static boolean stands;
    private static boolean r1PlateLit;
    private static boolean r1PlateWasOccupied;
    private static int r1NewStoneIn = -1;
    private static int r1StoneCounter;
    private static boolean r2PinsActive;
    private static boolean r2Cleared;
    private static int emptyTicks;

    static void init() {
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> tick(event.getServer()));
        NeoForge.EVENT_BUS.addListener(RinkPlay::onUseBlock);
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> resetState());
    }

    private static void resetState() {
        WAITING.clear();
        bar = null;
        work = null;
        stands = false;
        r1PlateLit = false;
        r1PlateWasOccupied = false;
        r1NewStoneIn = -1;
        r1StoneCounter = 0;
        r2PinsActive = false;
        r2Cleared = false;
        emptyTicks = 0;
    }

    static void enter(ServerPlayer player, String arrival) {
        if (RunManager.busy()) {
            player.displayClientMessage(Component.translatable("killclaude.rink.busy"), true);
            return;
        }
        Levels.get(RinkTuning.LEVEL_ID);
        WAITING.put(player.getUUID(), arrival);
        if (bar == null) bar = LoadingBar.of(Wings.get(RinkTuning.LEVEL_ID).title());
        bar.show(player);
        player.displayClientMessage(Component.translatable("killclaude.rink.wait"), true);
    }

    static void resetAll(ServerPlayer player) {
        if (!stands || RunManager.busy()) return;
        ServerLevel level = player.server.getLevel(KcIds.RUN);
        if (level == null) return;
        resetRooms(level, true, true);
        player.displayClientMessage(Component.translatable("killclaude.rink.reset"), true);
    }

    private static @Nullable Site site() {
        return stands ? Levels.get(RinkTuning.LEVEL_ID).join() : null;
    }

    private static boolean inside(ServerPlayer player) {
        Site s = site();
        return s != null && player.level().dimension() == KcIds.RUN && !RunManager.busy() && Levels.at(KcIds.RUN, player.position()) == s;
    }

    private static void tick(MinecraftServer server) {
        if (!WAITING.isEmpty()) build(server);
        if (!stands) return;
        ServerLevel level = server.getLevel(KcIds.RUN);
        if (level == null || RunManager.busy()) {
            if (level != null) cleanup(level);
            return;
        }
        List<ServerPlayer> here = server.getPlayerList().getPlayers().stream().filter(RinkPlay::inside).toList();
        if (here.isEmpty()) {
            if (++emptyTicks == 60) cleanup(level);
            return;
        }
        emptyTicks = 0;
        Site s = site();
        if (s == null) return;

        // Room 1: check curling stone on the round plate.
        tickRoom1(level, s, here);
        // Room 2: auto-spawn pins on arrival and check clear.
        tickRoom2(level, s, here);
    }

    private static void tickRoom1(ServerLevel level, Site s, List<ServerPlayer> here) {
        AABB plate = s.world(Rink.ROOM1_PLATE_BOX);
        boolean occupied = false;
        for (UUID id : PhysicsRegistry.bodies(level, OWNER_R1)) {
            SableBridge.Body info = SableBridge.info(level, id);
            if (info != null && info.box().intersects(plate)) {
                occupied = true;
                break;
            }
        }
        if (occupied && !r1PlateWasOccupied) {
            if (!r1PlateLit) {
                r1PlateLit = true;
                applyStage(level, s, "r1_plate_lit");
                setDoor(level, s, "skate_out", true);
                Vec3 at = s.world(Vec3.atCenterOf(Rink.ROOM1_PLATE));
                level.playSound(null, at.x, at.y, at.z, SoundEvents.STONE_PRESSURE_PLATE_CLICK_ON, SoundSource.BLOCKS, 1.3f, 0.7f);
                level.playSound(null, at.x, at.y, at.z, SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 1.0f, 0.85f);
                here.forEach(p -> p.displayClientMessage(Component.translatable("killclaude.rink.gate_open"), true));
            }
            // A new stone comes each time a stone lands on the plate.
            r1NewStoneIn = 20;
        }
        r1PlateWasOccupied = occupied;
        if (r1NewStoneIn > 0) {
            r1NewStoneIn--;
        } else if (r1NewStoneIn == 0) {
            r1NewStoneIn = -1;
            if (PhysicsRegistry.count(level, OWNER_R1) >= MAX_R1_STONES) {
                resetRoom1Stones(level, s);
            } else {
                spawnStone(level, s.world(Rink.ROOM1_STONE), OWNER_R1, "kc_rink_r1_" + (++r1StoneCounter));
                Vec3 at = s.world(Vec3.atCenterOf(Rink.ROOM1_STONE));
                level.playSound(null, at.x, at.y, at.z, SoundEvents.STONE_PLACE, SoundSource.BLOCKS, 0.9f, 1.1f);
            }
        }
    }

    private static void tickRoom2(ServerLevel level, Site s, List<ServerPlayer> here) {
        if (!r2PinsActive && !r2Cleared) {
            boolean inRoom2 = here.stream().anyMatch(p -> p.getZ() - s.origin.getZ() >= 65.5);
            if (inRoom2) {
                if (PhysicsRegistry.count(level, OWNER_R2) == 0) resetRoom2Stones(level, s);
                spawnPins(level, s);
            }
        }
        if (r2PinsActive) {
            long alive = countPins(level, s);
            if (alive == 0) {
                r2PinsActive = false;
                r2Cleared = true;
                setDoor(level, s, "practice_out", true);
                Vec3 mid = s.world(new Vec3(0.5, Rink.FEET + 1, 83.5));
                level.playSound(null, mid.x, mid.y, mid.z, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.BLOCKS, 0.8f, 1.15f);
                here.forEach(p -> p.displayClientMessage(Component.translatable("killclaude.rink.pins_cleared"), true));
            }
        }
    }

    private static void build(MinecraftServer server) {
        CompletableFuture<Site> plan = Levels.get(RinkTuning.LEVEL_ID);
        ServerLevel level = server.getLevel(KcIds.RUN);
        if (level == null || RunManager.busy()) {
            arrived();
            return;
        }
        if (!plan.isDone()) {
            bar.planning();
            return;
        }
        Site s = plan.join();
        if (!stands) {
            if (work == null) work = new SiteStamper(level, s);
            if (!work.work(SLICE)) {
                bar.building(work.progress());
                return;
            }
            work = null;
            stands = true;
            placeControls(level, s);
            resetRooms(level, true, true);
        }
        WAITING.forEach((id, arrival) -> {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player == null) return;
            Site.Arrival to = s.arrivals.getOrDefault(arrival, s.arrivals.get("in"));
            if ("room_1".equals(arrival) || "in".equals(arrival)) resetRooms(level, true, false);
            if ("room_2".equals(arrival)) {
                resetRoom2Stones(level, s);
                spawnPins(level, s);
            }
            enterAt(player, level, s.world(to.pos()), to.yaw());
        });
        arrived();
    }

    private static void arrived() {
        WAITING.clear();
        bar.hide();
        bar = null;
    }

    /** Enters The Rink keeping whatever weapons the tester picked on the playground range (or Blade if empty). */
    private static void enterAt(ServerPlayer player, ServerLevel level, Vec3 worldPos, float yaw) {
        if (ArenaSession.holdsRunState(player.level())) {
            player.teleportTo(level, worldPos.x, worldPos.y, worldPos.z, Set.of(), yaw, 0.0f);
            player.setDeltaMovement(Vec3.ZERO);
            player.hurtMarked = true;
            player.resetFallDistance();
            return;
        }
        List<ItemStack> carried = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.isEmpty()) carried.add(stack.copy());
        }
        ArenaSession.enter(player, carried.isEmpty() ? null : carried, level, worldPos, yaw);
    }

    private static void resetRooms(ServerLevel level, boolean room1, boolean room2) {
        Site s = site();
        if (s == null) return;
        if (room1) {
            r1PlateLit = false;
            r1PlateWasOccupied = false;
            r1NewStoneIn = -1;
            unstage(level, s, "r1_plate_lit");
            setDoor(level, s, "skate_out", false);
            resetRoom1Stones(level, s);
        }
        if (room2) {
            r2Cleared = false;
            r2PinsActive = false;
            clearPins(level, s);
            setDoor(level, s, "practice_in", true);
            setDoor(level, s, "practice_out", false);
            resetRoom2Stones(level, s);
        }
    }

    private static void resetRoom1Stones(ServerLevel level, Site s) {
        PhysicsRegistry.remove(level, OWNER_R1);
        SableBridge.removeNamed(level, "kc_rink_r1");
        spawnStone(level, s.world(Rink.ROOM1_STONE), OWNER_R1, "kc_rink_r1_" + (++r1StoneCounter));
    }

    private static void resetRoom2Stones(ServerLevel level, Site s) {
        PhysicsRegistry.remove(level, OWNER_R2);
        spawnStone(level, s.world(Rink.ROOM2_STONE_A), OWNER_R2, "kc_rink_r2_a");
        spawnStone(level, s.world(Rink.ROOM2_STONE_B), OWNER_R2, "kc_rink_r2_b");
    }

    static @Nullable UUID spawnStone(ServerLevel level, BlockPos worldPos, String owner, String name) {
        level.setBlock(worldPos, RinkTuning.STONE_BLOCK.defaultBlockState(), FLAGS);
        UUID id = SableBridge.assemble(level, worldPos, worldPos, worldPos, name);
        if (id == null) {
            level.setBlock(worldPos, Blocks.AIR.defaultBlockState(), FLAGS);
            return null;
        }
        SableBridge.setMass(level, id, RinkTuning.STONE_MASS);
        PhysicsRegistry.track(level, owner, id);
        return id;
    }

    private static void spawnPins(ServerLevel level, Site s) {
        clearPins(level, s);
        r2Cleared = false;
        r2PinsActive = true;
        setDoor(level, s, "practice_out", false);
        for (BlockPos local : Rink.ROOM2_PINS) {
            if (!(BuiltInRegistries.ENTITY_TYPE.get(KcIds.TOKEN).create(level) instanceof Mob mob)) continue;
            Vec3 at = s.world(new Vec3(local.getX() + 0.5, local.getY(), local.getZ() + 0.5));
            mob.moveTo(at.x, at.y, at.z, 180.0f, 0.0f);
            mob.yBodyRot = mob.yHeadRot = 180.0f;
            mob.addTag(PIN_TAG);
            mob.addTag(Site.RUN_TAG);
            level.addFreshEntity(mob);
        }
        Vec3 mid = s.world(new Vec3(0.5, Rink.FEET + 1, 83.5));
        level.playSound(null, mid.x, mid.y, mid.z, SoundEvents.SNOW_PLACE, SoundSource.BLOCKS, 1.0f, 0.9f);
    }

    private static long countPins(ServerLevel level, Site s) {
        AABB zone = s.zone().inflate(4);
        return level.getEntities((Entity) null, zone, e -> e.isAlive() && e.getTags().contains(PIN_TAG)).size();
    }

    private static void clearPins(ServerLevel level, Site s) {
        AABB zone = s.zone().inflate(4);
        for (Entity old : level.getEntities((Entity) null, zone, e -> e.getTags().contains(PIN_TAG))) old.discard();
    }

    private static void cleanup(ServerLevel level) {
        PhysicsRegistry.remove(level, OWNER_R1);
        PhysicsRegistry.remove(level, OWNER_R2);
        Site s = site();
        if (s != null) {
            clearPins(level, s);
            SableBridge.removeInside(level, s.zone());
        }
        r2PinsActive = false;
        r1NewStoneIn = -1;
    }

    private static void applyStage(ServerLevel level, Site s, String id) {
        Site.Stage stage = s.stages.get(id);
        if (stage == null) return;
        stage.blocks().forEach((local, state) -> level.setBlock(s.world(local), state, FLAGS));
    }

    private static void unstage(ServerLevel level, Site s, String id) {
        Site.Stage stage = s.stages.get(id);
        if (stage == null) return;
        stage.blocks().keySet().forEach(local -> level.setBlock(s.world(local), s.authored(local), FLAGS));
    }

    private static void setDoor(ServerLevel level, Site s, String id, boolean open) {
        Site.Door door = s.doors.get(id);
        if (door == null) return;
        BlockState state = open ? Blocks.AIR.defaultBlockState() : door.closed();
        for (BlockPos cell : door.cells()) level.setBlock(s.world(cell), state, FLAGS);
    }

    /** Places the green "Playground" exit buttons and Room 2's "New pins" button. */
    private static void placeControls(ServerLevel level, Site s) {
        backButton(level, s.world(BACK_R1), Direction.SOUTH);
        backButton(level, s.world(BACK_R2), Direction.SOUTH);
        // Room 2 east wall button: respawn the ten Token pins any time.
        BlockPos pinBtn = s.world(Rink.ROOM2_PINS_BTN);
        level.setBlockAndUpdate(pinBtn.east(), Blocks.POLISHED_DEEPSLATE.defaultBlockState());
        level.setBlockAndUpdate(pinBtn, Blocks.BIRCH_BUTTON.defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST)
                .setValue(BlockStateProperties.ATTACH_FACE, AttachFace.WALL));
        BlockPos sign = pinBtn.above();
        level.setBlockAndUpdate(sign, Blocks.BIRCH_WALL_SIGN.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
        if (level.getBlockEntity(sign) instanceof SignBlockEntity entity) {
            entity.updateText(text -> text.setMessage(0, Component.literal("New pins"))
                    .setMessage(1, Component.literal("10 Tokens")), true);
        }
    }

    private static void backButton(ServerLevel level, BlockPos button, Direction faces) {
        level.setBlockAndUpdate(button.below(), Blocks.LIME_CONCRETE.defaultBlockState());
        level.setBlockAndUpdate(button, Blocks.STONE_BUTTON.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR));
        BlockPos sign = button.west();
        level.setBlockAndUpdate(sign, Blocks.SPRUCE_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, RotationSegment.convertToSegment(faces)));
        if (level.getBlockEntity(sign) instanceof SignBlockEntity entity) {
            entity.updateText(text -> text.setMessage(0, Component.translatable("killclaude.hub.sign.playground.1"))
                    .setMessage(1, Component.translatable("killclaude.hub.sign.playground.2")), true);
        }
    }

    private static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        Level level = event.getLevel();
        if (level.dimension() != KcIds.RUN || !stands || RunManager.busy()) return;
        Site s = site();
        if (s == null || event.getHand() != InteractionHand.MAIN_HAND || !(event.getEntity() instanceof ServerPlayer player) || !inside(player)) return;
        BlockPos local = event.getPos().subtract(s.origin);
        ServerLevel serverLevel = (ServerLevel) level;
        if (local.equals(BACK_R1) || local.equals(BACK_R2)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            ArenaSession.leave(player);
        } else if (local.equals(Rink.ROOM1_RESET)) {
            resetRoom1Stones(serverLevel, s);
            player.displayClientMessage(Component.translatable("killclaude.rink.stone_reset"), true);
        } else if (local.equals(Rink.ROOM2_RESET)) {
            resetRoom2Stones(serverLevel, s);
            player.displayClientMessage(Component.translatable("killclaude.rink.stone_reset"), true);
        } else if (local.equals(Rink.ROOM2_PINS_BTN)) {
            spawnPins(serverLevel, s);
            player.displayClientMessage(Component.translatable("killclaude.rink.pins_reset"), true);
        }
    }
}
