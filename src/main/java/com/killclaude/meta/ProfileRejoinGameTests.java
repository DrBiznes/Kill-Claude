package com.killclaude.meta;

import com.killclaude.KillClaude;
import com.mojang.serialization.Codec;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Somebody who leaves the host's game and comes back (docs/dev/PROFILE.md). Here, because it goes through {@link Profiles}. */
@GameTestHolder(KillClaude.MODID)
public final class ProfileRejoinGameTests {
    private ProfileRejoinGameTests() {}

    private static final ProfilePart<Integer> COINS = new ProfilePart<>("coins", 1, Codec.INT, 0);

    /** Their game joins the host: it offers its profile and takes what comes back. */
    private static void join(OwnProfile own, UUID player) {
        HostedProfile host = Profiles.of(player);
        List<ProfilePartPayload> sent = new ArrayList<>();
        host.joined();
        own.offer(payload -> {
            if (payload instanceof ProfileOfferPayload offer) host.offered(offer.id(), offer.data(), offer.session(), offer.seq());
            else host.complete(false, sent::add);
        });
        // The list grows while a change is made to somebody who is here.
        for (ProfilePartPayload payload : List.copyOf(sent)) {
            ProfileSeenPayload answer = own.receive(payload);
            if (answer != null) host.seen(answer.id(), answer.session(), answer.seq());
        }
    }

    /** What is earned for somebody who left with nothing owed to them is theirs when they come back. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "profile")
    public static void profileEarnedWhileAway(GameTestHelper helper) {
        UUID player = UUID.randomUUID();
        try {
            Path folder = Files.createTempDirectory("kc_profile");
            Path path = folder.resolve("me.dat");
            try (ProfileFile file = new ProfileFile(path)) {
                OwnProfile own = new OwnProfile(file);
                Profiles.change(player, COINS, n -> n + 5);
                join(own, player);
                Profiles.left(player);
                Profiles.change(player, COINS, n -> n + 100);
                join(own, player);
                int got = own.get(COINS);
                if (got != 105) helper.fail("coins after coming back: " + got + ", expected 105");
            } finally {
                Profiles.left(player);
                try (var left = Files.list(folder)) {
                    for (Path each : left.toList()) Files.delete(each);
                }
                Files.delete(folder);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        helper.succeed();
    }
}
