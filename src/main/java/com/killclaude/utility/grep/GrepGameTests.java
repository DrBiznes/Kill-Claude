package com.killclaude.utility.grep;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.loot.WeaponLoot;
import com.killclaude.rooms.chest.ChestKind;
import com.killclaude.rooms.chest.Chests;
import com.killclaude.utility.UtilityItem;
import com.killclaude.utility.UtilityModule;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Grep (docs/UTILITIES.md). */
@GameTestHolder(KillClaude.MODID)
public final class GrepGameTests {
    private GrepGameTests() {}

    private static final String BATCH = "utility_grep";

    /** A player on a floor of their own in the arena, who ticks as a connected one does. */
    private static final class Stage {
        final GameTestHelper helper;
        final ServerLevel level;
        final BlockPos base = new BlockPos(20, 126, -10);
        final ServerPlayer player;
        boolean stays = true;

        Stage(GameTestHelper helper) {
            this.helper = helper;
            level = helper.getLevel().getServer().getLevel(KcIds.ARENA);
            int cx = base.getX() >> 4, cz = base.getZ() >> 4;
            for (int i = cx - 2; i <= cx + 2; i++) {
                for (int j = cz - 2; j <= cz + 3; j++) {
                    level.getChunk(i, j);
                    level.setChunkForced(i, j, true);
                }
            }
            for (int i = -6; i <= 6; i++) {
                for (int j = -5; j <= 14; j++) level.setBlock(base.offset(i, 0, j), Blocks.STONE.defaultBlockState(), 3);
            }
            GameProfile profile = new GameProfile(UUID.randomUUID(), "kc-test");
            CommonListenerCookie cookie = CommonListenerCookie.createInitial(profile, false);
            player = new ServerPlayer(level.getServer(), helper.getLevel(), profile, ClientInformation.createDefault());
            Connection connection = new Connection(PacketFlow.SERVERBOUND);
            new EmbeddedChannel(connection);
            net.neoforged.neoforge.network.registration.NetworkRegistry.configureMockConnection(connection);
            level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
            player.teleportTo(level, base.getX() + 0.5, base.getY() + 1, base.getZ() + 0.5, Set.of(), 0f, 0f);
            player.hasChangedDimension();
            player.setGameMode(GameType.ADVENTURE);
            player.getInventory().clearContent();
        }

        void tick() {
            if (!stays || player.isRemoved()) return;
            Vec3 at = player.position();
            player.doTick();
            if (player.level() == level && !player.position().equals(at)) player.teleportTo(at.x, at.y, at.z);
        }

        /** Ticks the player every tick, then runs {@code step} with the number of ticks passed. */
        void run(java.util.function.IntConsumer step) {
            int[] age = {0};
            helper.startSequence().thenWaitUntil(() -> {
                helper.runAfterDelay(1, () -> {
                    tick();
                    step.accept(++age[0]);
                });
                helper.fail("not done in time");
            });
        }

        /** Fills the slot with a utility and presses LMB on it. */
        void use(int slot, ItemStack stack) {
            player.getInventory().selected = slot;
            player.getInventory().setItem(slot, stack);
            ((UtilityItem) stack.getItem()).press(player, stack, false);
        }

        void done() {
            if (!player.isRemoved()) level.getServer().getPlayerList().remove(player);
            helper.succeed();
        }

        void check(boolean ok, String message) {
            if (ok) return;
            KillClaude.LOGGER.error("[test] FAIL {}", message);
            helper.fail(message);
        }
    }

    /** It finds enemies and the chests they have not opened, hidden ones marked so, and runs 15 s. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 400)
    public static void findsForFifteenSeconds(GameTestHelper helper) {
        Stage s = new Stage(helper);
        Entity token = BuiltInRegistries.ENTITY_TYPE.get(KcIds.TOKEN).create(s.level);
        token.moveTo(Vec3.atBottomCenterOf(s.base.offset(0, 1, 8)));
        ((Mob) token).setNoAi(true);
        s.level.addFreshEntity(token);
        Chests chests = new Chests("grep_test", new Chests.Host() {
            public ServerLevel level() {
                return s.level;
            }

            public List<ServerPlayer> party() {
                return List.of(s.player);
            }

            public boolean here(ServerPlayer player) {
                return true;
            }

            public boolean had(Chests.Spot spot, UUID player) {
                return spot.id().equals("opened");
            }

            public void setHad(Chests.Spot spot, ServerPlayer player) {}

            public int price(Chests.Spot spot) {
                return 0;
            }

            public Component pay(ServerPlayer player, Chests.Spot spot) {
                return null;
            }

            public List<ItemStack> roll(ServerPlayer player, Chests.Spot spot, WeaponLoot.Kind lean) {
                return List.of();
            }
        });
        chests.add(new Chests.Spot("shining", ChestKind.SMALL, s.base.offset(3, 1, 3), Direction.NORTH, true));
        chests.add(new Chests.Spot("hidden", ChestKind.SMALL, s.base.offset(-3, 1, 3), Direction.NORTH, false));
        chests.add(new Chests.Spot("opened", ChestKind.SMALL, s.base.offset(0, 1, 3), Direction.NORTH, true));
        ItemStack grep = new ItemStack(UtilityModule.GREP.get(), 3);
        s.run(age -> {
            if (age == 5) {
                List<GrepPayload.Mark> found = Greps.find(s.player);
                s.check(found.stream().anyMatch(m -> m.kind() == GrepPayload.ENEMY && m.entity() == token.getId()), "the enemy was not found");
                s.check(found.stream().filter(m -> m.kind() == GrepPayload.CHEST).count() == 1, "not the one shining chest");
                s.check(found.stream().filter(m -> m.kind() == GrepPayload.HIDDEN_CHEST).count() == 1, "not the hidden chest");
                s.use(0, grep);
                s.check(Greps.active(s.player) && grep.getCount() == 2, "it did not start, or was not used up");
            }
            if (age == 30) {
                ((UtilityItem) grep.getItem()).press(s.player, grep, false);
                s.check(grep.getCount() == 2, "a second was used up while one ran");
            }
            if (age == Greps.TICKS - 5) s.check(Greps.active(s.player), "it ended early");
            if (age == Greps.TICKS + 10) {
                s.check(!Greps.active(s.player), "it did not end");
                chests.end();
                token.discard();
                s.done();
            }
        });
    }
}
