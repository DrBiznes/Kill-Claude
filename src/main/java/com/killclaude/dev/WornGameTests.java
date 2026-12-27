package com.killclaude.dev;

import com.google.gson.JsonParser;
import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.items.ItemModule;
import com.killclaude.items.ItemServer;
import com.killclaude.items.Passive;
import com.killclaude.items.RunItems;
import com.killclaude.items.worn.Worn;
import com.killclaude.items.worn.WornSpec;
import com.mojang.authlib.GameProfile;
import com.mojang.serialization.JsonOps;
import io.netty.channel.embedded.EmbeddedChannel;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Items worn on the body (docs/m2b/items.md): every item has a file that reads, and the counts follow the inventory. */
@GameTestHolder(KillClaude.MODID)
public final class WornGameTests {
    private WornGameTests() {}

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "worn")
    public static void everyPassiveIsWorn(GameTestHelper helper) {
        for (Passive passive : Passive.values()) {
            String file = "/assets/killclaude/worn/" + passive.id + ".json";
            try (InputStream in = WornGameTests.class.getResourceAsStream(file)) {
                if (in == null) {
                    helper.fail(passive.id + " has no " + file + ", so nobody would see it on the player");
                    return;
                }
                WornSpec spec = WornSpec.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)))
                        .getOrThrow(error -> new IllegalStateException(file + ": " + error));
                String model = "/assets/" + spec.model().getNamespace() + "/models/" + spec.model().getPath() + ".json";
                helper.assertTrue(WornGameTests.class.getResource(model) != null, file + " names a model that isn't there: " + model);
                helper.assertTrue(spec.model().getPath().startsWith("worn/"), file + ": only models in models/worn/ are loaded");
                helper.assertTrue(spec.places().stream().anyMatch(place -> place.copies() == 1), file + " shows nothing for a single copy");
            } catch (IOException | RuntimeException e) {
                helper.fail(e.toString());
            }
        }
        helper.succeed();
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "worn")
    public static void wornFollowsInventory(GameTestHelper helper) {
        ServerLevel level = helper.getLevel().getServer().getLevel(KcIds.ARENA);
        ServerPlayer player = fakePlayer(level);
        try {
            player.getInventory().add(new ItemStack(ItemModule.item(Passive.HEADROOM), 2));
            player.getInventory().add(new ItemStack(ItemModule.item(Passive.CHECKSUM_RING), 1));
            ItemServer.tick(player);
            expect(helper, player, Passive.HEADROOM, 2);
            expect(helper, player, Passive.CHECKSUM_RING, 1);
            expect(helper, player, Passive.RETRY, 0);
            player.getInventory().clearContent();
            ItemServer.tick(player);
            expect(helper, player, Passive.HEADROOM, 0);
            player.getInventory().add(new ItemStack(ItemModule.item(Passive.RETRY)));
            ItemServer.tick(player);
            expect(helper, player, Passive.RETRY, 1);
            RunItems.reset(player);
            helper.assertTrue(Worn.of(player).isEmpty(), "still worn after the run was reset");
        } finally {
            level.getServer().getPlayerList().remove(player);
        }
        helper.succeed();
    }

    private static void expect(GameTestHelper helper, ServerPlayer player, Passive passive, int copies) {
        List<Integer> counts = Worn.of(player);
        int got = passive.ordinal() < counts.size() ? counts.get(passive.ordinal()) : 0;
        helper.assertTrue(got == copies, passive.id + " worn " + got + " times, expected " + copies);
    }

    private static ServerPlayer fakePlayer(ServerLevel level) {
        GameProfile profile = new GameProfile(UUID.randomUUID(), "kc-worn");
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(profile, false);
        ServerPlayer player = new ServerPlayer(level.getServer(), level, profile, ClientInformation.createDefault());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        net.neoforged.neoforge.network.registration.NetworkRegistry.configureMockConnection(connection);
        level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
        player.teleportTo(level, 0.5, 100, 0.5, 0, 0);
        return player;
    }
}
