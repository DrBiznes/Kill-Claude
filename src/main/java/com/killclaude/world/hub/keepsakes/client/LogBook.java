package com.killclaude.world.hub.keepsakes.client;

import com.killclaude.layout.Layers;
import com.killclaude.meta.Worlds;
import com.killclaude.meta.client.MyProfile;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.HubLighthouse;
import com.killclaude.world.hub.keepsakes.Bestiary;
import com.killclaude.world.hub.keepsakes.RunLog;
import com.killclaude.world.hub.keepsakes.RunLog.End;
import com.killclaude.world.hub.keepsakes.RunLog.Entry;
import com.killclaude.world.hub.study.client.Holo;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChiseledBookShelfBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** The log in the lighthouse: a page of sums, then one for each run, the last one first. On the shelves stands a book for every run. */
public final class LogBook {
    private LogBook() {}

    private static final String KEY = "killclaude.log.";
    private static final double SEEN_FROM = 20;

    static void open() {
        Minecraft.getInstance().setScreen(new BookViewScreen(new BookViewScreen.BookAccess(pages(MyProfile.get(RunLog.PART), MyProfile.get(Worlds.PART), MyProfile.get(Bestiary.PART)))));
    }

    static List<Component> pages(RunLog log, Worlds worlds, Bestiary met) {
        List<Component> out = new ArrayList<>();
        long seconds = worlds.visited().values().stream().mapToLong(Worlds.World::seconds).sum();
        int beaten = met.kinds().values().stream().mapToInt(Bestiary.Seen::beaten).sum();
        MutableComponent first = Component.translatable(KEY + "title").withStyle(ChatFormatting.BOLD);
        if (log.total() == 0) return List.of(first.append(plain("\n\n")).append(Component.translatable(KEY + "empty").withStyle(s -> s.withBold(false))));
        first.append(plain("\n\n"));
        line(first, "runs", log.total());
        line(first, "time", time(seconds));
        line(first, "kills", beaten);
        // The rest is only known of the runs that are still in the book.
        log.entries().stream().filter(e -> e.end() == End.WON).mapToInt(Entry::seconds).min().ifPresent(best -> line(first, "fastest", time(best)));
        first.append(plain("\n")).append(Component.translatable(KEY + "note").withStyle(s -> s.withBold(false).withItalic(true)));
        out.add(first);
        for (int i = 0; i < log.entries().size(); i++) out.add(page(log.entries().get(i), log.total() - i));
        return out;
    }

    private static Component page(Entry run, int number) {
        MutableComponent page = Component.translatable(KEY + "run", number).withStyle(ChatFormatting.BOLD);
        page.append(plain("\n" + DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).format(Instant.ofEpochMilli(run.finished()).atZone(ZoneId.systemDefault())) + "\n"));
        // What is no world of its own is where the last of it happens.
        // A world that has left the game since (The Cache) keeps its name in the lang files, so an old page still says where.
        String gone = "killclaude.map." + run.world();
        Component where = Layers.find(run.world()) != null ? Layers.find(run.world()).title() : Component.translatable(net.minecraft.client.resources.language.I18n.exists(gone) ? gone : KEY + "home");
        page.append(Component.translatable(KEY + "end." + run.end().name().toLowerCase(Locale.ROOT), where).withStyle(s -> s.withBold(false).withColor(run.end() == End.WON ? ChatFormatting.DARK_GREEN : ChatFormatting.DARK_RED)));
        page.append(plain("\n\n"));
        line(page, "layer", run.layer());
        line(page, "took", time(run.seconds()));
        line(page, "kills", run.kills());
        line(page, "downs", run.downs());
        if (run.party() > 1) line(page, "party", run.party());
        return page.append(plain("\n")).append(words(run, number));
    }

    /** What the keeper has to say. The same every time for the same run. */
    private static Component words(Entry run, int number) {
        String by = "entity.killclaude." + run.by();
        boolean known = run.end() == End.LOST && I18n.exists(by) && number % 3 != 0;
        String kind = KEY + "words." + (known ? "by" : run.end().name().toLowerCase(Locale.ROOT)) + ".";
        int many = 0;
        while (I18n.exists(kind + (many + 1))) many++;
        String key = kind + (1 + Math.floorMod(number * 5 + run.kills(), Math.max(1, many)));
        return (known ? Component.translatable(key, Component.translatable(by)) : Component.translatable(key)).withStyle(s -> s.withBold(false).withItalic(true));
    }

    private static void line(MutableComponent page, String what, Object value) {
        page.append(Component.translatable(KEY + what, value).withStyle(s -> s.withBold(false))).append(plain("\n"));
    }

    private static Component plain(String text) {
        return Component.literal(text).withStyle(s -> s.withBold(false));
    }

    private static String time(long seconds) {
        return seconds >= 3600 ? String.format(Locale.ROOT, "%d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60) : String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
    }

    /** Over the empty shelves that really stand there. */
    static void renderShelves(Holo h, MultiBufferSource.BufferSource buffers, Vec3 camera) {
        if (!KeepsakesClient.near(HubLighthouse.LOG, camera, SEEN_FROM)) return;
        int books = MyProfile.get(RunLog.PART).total();
        // Eye level first.
        for (int row : new int[] {1, 0, 2}) for (int i = 0; i < 3 && books > 0; i++) {
            BlockPos at = HubLayout.LAND.world(HubLighthouse.BOOKS.get(row * 3 + i));
            BlockState shelf = Blocks.CHISELED_BOOKSHELF.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.EAST);
            for (int slot = 0; slot < 6 && books > 0; slot++, books--) shelf = shelf.setValue(ChiseledBookShelfBlock.SLOT_OCCUPIED_PROPERTIES.get(slot), true);
            if (!Minecraft.getInstance().level.getBlockState(at).is(Blocks.CHISELED_BOOKSHELF)) return;
            // Lit from in front of it: inside a block it is dark.
            KeepsakesClient.block(h, buffers, shelf, Vec3.atBottomCenterOf(at).add(0, -0.001, 0), 1.004f, 1.002f, KeepsakesClient.light(at.east()));
        }
        buffers.endBatch();
    }
}
