package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.meta.Branches;
import com.killclaude.meta.HostedProfile;
import com.killclaude.meta.OwnProfile;
import com.killclaude.meta.ProfileFile;
import com.killclaude.meta.ProfileOfferPayload;
import com.killclaude.meta.ProfilePart;
import com.killclaude.meta.ProfilePartPayload;
import com.killclaude.meta.ProfileSeenPayload;
import com.killclaude.meta.Profiles;
import com.killclaude.meta.Worlds;
import com.mojang.serialization.Codec;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What a player keeps between runs (docs/dev/PROFILE.md): nothing is lost, nothing counts twice, and nobody's data is trusted. */
@GameTestHolder(KillClaude.MODID)
public final class ProfileGameTests {
    private ProfileGameTests() {}

    private static final String BATCH = "profile";
    private static final ProfilePart<Integer> COINS = new ProfilePart<>("coins", 1, Codec.INT, 0);
    private static final ProfilePart<Integer> PETS = new ProfilePart<>("pets", 1, Codec.INT, 0);
    private static final ProfilePart<Integer> NEWER_COINS = new ProfilePart<>("coins", 2, Codec.INT, 0, (from, old) -> IntTag.valueOf(((IntTag) old).getAsInt() * 100));

    private static void same(GameTestHelper helper, Object got, Object want, String what) {
        TestKit.check(helper, want.equals(got), what + ": " + got + ", expected " + want);
    }

    @FunctionalInterface
    private interface Work {
        void in(Path file) throws IOException;
    }

    /** A folder of its own, gone afterwards. */
    private static void inFolder(GameTestHelper helper, Work work) {
        try {
            Path folder = Files.createTempDirectory("kc_profile");
            try {
                work.in(folder.resolve("me.dat"));
            } finally {
                try (var left = Files.list(folder)) {
                    for (Path path : left.toList()) Files.delete(path);
                }
                Files.delete(folder);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        helper.succeed();
    }

    /** A player's game and a host, with a connection between them that can be cut. */
    private static final class Link {
        final OwnProfile own;
        final HostedProfile host;
        /** What the host sent and hasn't arrived. */
        final List<ProfilePartPayload> under = new ArrayList<>();
        boolean answers = true;

        Link(OwnProfile own, HostedProfile host, boolean copy) {
            this.own = own;
            this.host = host;
            host.joined();
            own.offer(payload -> {
                if (payload instanceof ProfileOfferPayload offer) host.offered(offer.id(), offer.data(), offer.session(), offer.seq());
                else host.complete(copy, under::add);
            });
        }

        void arrive() {
            for (ProfilePartPayload payload : List.copyOf(under)) {
                ProfileSeenPayload answer = own.receive(payload);
                if (answers && answer != null) host.seen(answer.id(), answer.session(), answer.seq());
            }
            under.clear();
        }

        void cut() {
            under.clear();
            host.left();
        }
    }

    /** What a guest earns at a friend's is in their own game afterwards, and other parts stay as they were. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH)
    public static void profileComesHome(GameTestHelper helper) {
        inFolder(helper, path -> {
            try (ProfileFile file = new ProfileFile(path)) {
                Link friend = new Link(new OwnProfile(file), new HostedProfile(UUID.randomUUID()), false);
                friend.host.change(COINS, n -> n + 5);
                friend.host.change(PETS, n -> n + 1);
                friend.arrive();
                same(helper, friend.own.get(COINS), 5, "seen at once");
                friend.cut();

                Link home = new Link(new OwnProfile(file), new HostedProfile(UUID.randomUUID()), false);
                same(helper, home.host.get(COINS), 5, "the own host knows");
                home.host.change(COINS, n -> n + 1);
                home.arrive();
                OwnProfile again = new OwnProfile(file);
                same(helper, again.get(COINS), 6, "coins on the disk");
                same(helper, again.get(PETS), 1, "pets on the disk");
            }
        });
    }

    /** Changes that got lost with a connection, or were made while the player was away, are made up for, once each. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH)
    public static void profileLostConnection(GameTestHelper helper) {
        inFolder(helper, path -> {
            try (ProfileFile file = new ProfileFile(path)) {
                HostedProfile host = new HostedProfile(UUID.randomUUID());
                host.change(COINS, n -> n + 1);
                Link link = new Link(new OwnProfile(file), host, false);
                link.arrive();
                same(helper, link.own.get(COINS), 1, "changed before the profile was here");
                // This one arrives, but the host never hears of it.
                link.answers = false;
                host.change(COINS, n -> n + 10);
                link.arrive();
                // These two don't arrive.
                host.change(COINS, n -> n + 100);
                host.change(PETS, n -> n + 1);
                TestKit.check(helper, host.left(), "something is owed");
                link.cut();
                host.change(COINS, n -> n + 1000);

                // One message arrives and the other doesn't: only what is missing comes again.
                Link back = new Link(new OwnProfile(file), host, false);
                same(helper, back.under.size(), 2, "one message for each part");
                back.under.removeLast();
                back.arrive();
                back.cut();
                Link last = new Link(new OwnProfile(file), host, false);
                last.arrive();
                same(helper, last.own.get(PETS), 1, "pets");
                same(helper, last.own.get(COINS), 1111, "coins after two lost connections");
                TestKit.check(helper, !host.left(), "nothing is owed any more");
            }
        });
    }

    /** In the playground everything works and nothing is kept. Only there it can be cleared. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH)
    public static void profileCopy(GameTestHelper helper) {
        inFolder(helper, path -> {
            try (ProfileFile file = new ProfileFile(path)) {
                Link real = new Link(new OwnProfile(file), new HostedProfile(UUID.randomUUID()), false);
                real.host.change(COINS, n -> 7);
                real.arrive();
                TestKit.check(helper, !real.host.clear(), "real progress can't be cleared");

                Link copy = new Link(real.own, new HostedProfile(UUID.randomUUID()), true);
                copy.host.change(COINS, n -> n + 1);
                copy.arrive();
                same(helper, copy.own.get(COINS), 8, "the copy changes");
                TestKit.check(helper, copy.host.clear(), "a copy can be cleared");
                copy.arrive();
                same(helper, copy.own.get(COINS), 0, "the copy is empty");
                same(helper, new OwnProfile(file).get(COINS), 7, "the real one");
                TestKit.check(helper, copy.own.receive(new ProfilePartPayload("coins", new byte[0], UUID.randomUUID(), 1, true)) == null, "a host can't take a part away");
                same(helper, new OwnProfile(file).get(COINS), 7, "still the real one");
            }
        });
    }

    /** A damaged file costs the last change, and a newer game's file and parts are left as they are. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH)
    public static void profileFiles(GameTestHelper helper) {
        inFolder(helper, path -> {
            try (ProfileFile file = new ProfileFile(path)) {
                same(helper, file.read(), ProfileFile.Content.NONE, "nothing there yet");
                Link link = new Link(new OwnProfile(file), new HostedProfile(UUID.randomUUID()), false);
                for (int i = 1; i <= 3; i++) {
                    int now = i;
                    link.host.change(COINS, n -> now);
                    link.arrive();
                    file.flush();
                }
                byte[] good = Files.readAllBytes(path);
                byte[] bad = good.clone();
                bad[bad.length / 2] ^= 0x10;
                for (byte[] damaged : List.of(bad, new byte[0], java.util.Arrays.copyOf(good, good.length - 6), new byte[] {1, 2, 3})) {
                    Files.write(path, damaged);
                    same(helper, new OwnProfile(file).get(COINS), 2, "the one before a damaged file of " + damaged.length);
                    TestKit.check(helper, Files.exists(path.resolveSibling("me.dat.broken")), "the damaged one is put aside");
                }
                Files.write(path, good);
                same(helper, new OwnProfile(file).get(COINS), 3, "the good one again");

                // A part from a newer build: it can't be read, what is earned counts for now, and the file keeps it.
                Link newer = new Link(new OwnProfile(file), new HostedProfile(UUID.randomUUID()), false);
                newer.host.change(NEWER_COINS, n -> n + 1);
                newer.arrive();
                same(helper, newer.own.get(NEWER_COINS), 301, "an older part is brought up to date");
                Link older = new Link(new OwnProfile(file), new HostedProfile(UUID.randomUUID()), false);
                older.host.change(COINS, n -> n + 4);
                older.host.change(PETS, n -> 2);
                older.arrive();
                same(helper, older.own.get(COINS), 4, "for now");
                OwnProfile after = new OwnProfile(file);
                same(helper, after.get(NEWER_COINS), 301, "the newer part is untouched");
                same(helper, after.get(PETS), 2, "the others are kept");

                CompoundTag future = new CompoundTag();
                future.putInt("Format", 99);
                net.minecraft.nbt.NbtIo.writeCompressed(future, path);
                byte[] theirs = Files.readAllBytes(path);
                Link guest = new Link(new OwnProfile(file), new HostedProfile(UUID.randomUUID()), false);
                guest.host.change(COINS, n -> 1);
                guest.arrive();
                file.flush();
                TestKit.check(helper, java.util.Arrays.equals(theirs, Files.readAllBytes(path)), "a newer game's file was changed");
            }
        });
    }

    /** What a guest sends is only data: too big, too many, nonsense or numbers out of range do no harm. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH)
    public static void profileDistrust(GameTestHelper helper) {
        HostedProfile host = new HostedProfile(UUID.randomUUID());
        host.joined();
        host.offered("Bad Id", new byte[] {10, 0, 0, 0}, new UUID(0, 0), 0);
        host.offered("coins", new byte[] {9, 9, 9}, new UUID(0, 0), 0);
        host.offered("pets", new byte[64 * 1024], new UUID(0, 0), 0);
        // Lists in lists in lists.
        byte[] deep = new byte[20_000];
        java.util.Arrays.fill(deep, (byte) 9);
        host.offered("deep", deep, new UUID(0, 0), 0);
        List<ProfilePartPayload> sent = new ArrayList<>();
        host.complete(false, sent::add);
        same(helper, host.get(COINS), 0, "nonsense");
        same(helper, host.get(PETS), 0, "too big");
        host.offered("coins", new byte[] {10, 0, 0, 0}, new UUID(0, 0), 0);
        same(helper, host.get(COINS), 0, "too late");
        ProfilePart<String> text = new ProfilePart<>("text", 1, Codec.STRING, "");
        host.change(text, t -> "x".repeat(30_000));
        same(helper, host.get(text), "", "more than a part may hold");
        TestKit.check(helper, sent.isEmpty(), "nothing to send");

        Worlds.World silly = new Worlds.World(-5, Integer.MAX_VALUE, Long.MAX_VALUE, -1, Optional.empty());
        same(helper, silly.visits(), 0, "visits below nothing");
        TestKit.check(helper, silly.beaten() <= 1_000_000 && silly.seconds() + 3600 > 0 && silly.lastPlayed() == 0, "numbers in their range: " + silly);
        same(helper, new Worlds(Map.of("../../x", silly, "sandbox", Worlds.World.NEW)).visited().keySet(), java.util.Set.of("sandbox"), "ids");
        helper.succeed();
    }

    /** The first part: a run counts one visit however often it is gone on with. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH)
    public static void profileWorlds(GameTestHelper helper) {
        ServerPlayer player = TestKit.fakePlayer(helper.getLevel());
        try {
            TestKit.check(helper, Profiles.ready(player), "a player without a game of their own is ready");
            UUID id = player.getUUID(), run = UUID.randomUUID();
            Worlds.visit(id, "terraces", run);
            Worlds.played(id, "terraces", 90);
            Worlds.visit(id, "terraces", run);
            Worlds.beaten(id, "terraces");
            Worlds.visit(id, "terraces", UUID.randomUUID());
            Worlds.World world = Profiles.get(player, Worlds.PART).get("terraces");
            same(helper, List.of(world.visits(), world.beaten(), world.seconds()), List.of(2, 1, 90L), "visits, beaten, seconds");
            TestKit.check(helper, Math.abs(System.currentTimeMillis() - world.lastPlayed()) < 60_000, "last played just now");
            TestKit.check(helper, !Profiles.get(player, Worlds.PART).hasVisited("sandbox"), "not been there");
            Branches.finish(id, "load_test");
            Branches.finish(id, "load_test");
            same(helper, Profiles.get(player, Branches.PART).finished(), java.util.Set.of("load_test"), "finished branches");
            CompoundTag list = new CompoundTag();
            net.minecraft.nbt.ListTag ids = new net.minecraft.nbt.ListTag();
            for (String branch : List.of("new_one", "new_one", "../x")) ids.add(net.minecraft.nbt.StringTag.valueOf(branch));
            list.putInt("V", 1);
            list.put("D", ids);
            same(helper, Branches.PART.read(list), new Branches(java.util.Set.of("new_one")), "a guest's list, with one twice and one that is no id");
            TestKit.check(helper, !Profiles.clearCopy(player), "this is no copy");
        } finally {
            TestKit.leave(player);
        }
        helper.succeed();
    }
}
