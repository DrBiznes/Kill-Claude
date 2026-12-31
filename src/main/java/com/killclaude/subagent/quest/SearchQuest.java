package com.killclaude.subagent.quest;

import com.killclaude.rooms.level.LiveSite;
import com.killclaude.subagent.SubagentKind;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * docs/SUBAGENTS.md §4: Claude's pencil notes lead to three torn pages on both sides of the book. Each note (a stand with it) says
 * where the next page blew, and each page leaves the next note where it lay. Within two minutes of the first note is the
 * flourish. Marks: note, page, note, page, note, page.
 */
final class SearchQuest implements Quest {
    static final int PAGES = 3, FAST = 2400;
    /** How near is near enough to read a note, and to pick a page up. */
    private static final double READS = 2.5, PICKS = 1.3;
    private static final DustParticleOptions PENCIL = new DustParticleOptions(new Vector3f(0.28f, 0.28f, 0.3f), 1.1f);
    private static final String SHOWN = "search_page";

    @Override
    public SubagentKind kind() {
        return SubagentKind.SEARCH;
    }

    @Override
    public String world() {
        return "fine_print";
    }

    @Override
    public boolean ready() {
        return true;
    }

    @Override
    public Set<Block> clicks() {
        return Set.of(Blocks.LECTERN, Blocks.WHITE_CARPET);
    }

    @Override
    public QuestRun start(QuestContext context) {
        return new Played(context);
    }

    private static final class Played implements QuestRun {
        private final QuestContext context;
        /** The mark that is waiting for a click: even ones are notes, odd ones pages. */
        private int at;
        /** Ticks since the first note was read, and since this mark was put. */
        private int ran, age;
        private boolean reading, closed;

        Played(QuestContext context) {
            this.context = context;
        }

        @Override
        public void put() {
            place(0);
        }

        private BlockPos mark(int number) {
            return context.spot().marks().get(number);
        }

        private void place(int number) {
            at = number;
            age = 0;
            LiveSite live = context.live();
            BlockPos pos = mark(number);
            boolean page = number % 2 == 1;
            live.set(pos, (page ? Blocks.WHITE_CARPET : Blocks.LECTERN).defaultBlockState());
            if (page) live.show(SHOWN, new ItemStack(Items.PAPER), Vec3.atBottomCenterOf(pos).add(0, 0.9, 0), 0.9f);
            live.onClick(pos, player -> clicked(player, number));
        }

        private void clicked(ServerPlayer player, int number) {
            if (closed || number != at) return;
            LiveSite live = context.live();
            BlockPos pos = mark(number);
            if (number % 2 == 0) {
                // A note stays where it is, and can be read again.
                tell(player, "killclaude.quest.search.note" + (number / 2 + 1));
                live.sound(pos, SoundEvents.BOOK_PAGE_TURN, 1, 1.2f);
                if (reading) return;
                reading = true;
                place(number + 1);
                // The note is still there to be read.
                live.onClick(pos, again -> tell(again, "killclaude.quest.search.note" + (number / 2 + 1)));
                return;
            }
            live.onClick(pos, null);
            live.set(pos, live.site.authored(pos));
            live.hide(SHOWN);
            live.sound(pos, SoundEvents.ITEM_PICKUP, 1, 0.8f + number * 0.1f);
            int found = (number + 1) / 2;
            if (found >= PAGES) {
                context.done(player, ran <= FAST);
                return;
            }
            tell(player, "killclaude.quest.search.found" + found);
            reading = false;
            place(number + 1);
        }

        private static void tell(ServerPlayer player, String key) {
            player.displayClientMessage(Component.translatable(key), false);
        }

        @Override
        public void tick(List<ServerPlayer> here) {
            if (closed) return;
            if (ran > 0 || at > 0) ran++;
            LiveSite live = context.live();
            // Walking up to it does as well as a click: with a weapon in hand, a click far from the lost one goes to the weapon.
            int waiting = at;
            Vec3 there = live.site.world(Vec3.atBottomCenterOf(mark(waiting)));
            double near = waiting % 2 == 0 ? READS : PICKS;
            here.stream().filter(player -> player.position().distanceTo(there) <= near).findFirst().ifPresent(player -> clicked(player, waiting));
            if (closed || ++age % 10 != 0) return;
            Vec3 here0 = live.site.world(Vec3.atBottomCenterOf(mark(at)));
            live.level.sendParticles(ParticleTypes.END_ROD, here0.x, here0.y + 1.6, here0.z, 3, 0.2, 0.4, 0.2, 0.01);
            // A few pencil dots from each searcher towards what they are looking for, once the note says there is something.
            if (at % 2 == 0) return;
            for (ServerPlayer player : here) {
                Vec3 way = here0.subtract(player.position()).multiply(1, 0, 1);
                if (way.length() < 8) continue;
                way = way.normalize();
                for (int i = 2; i <= 6; i++) {
                    Vec3 dot = player.position().add(way.scale(i));
                    live.level.sendParticles(player, PENCIL, false, dot.x, dot.y + 0.2, dot.z, 1, 0, 0, 0, 0);
                }
            }
        }

        @Override
        public void close() {
            if (closed) return;
            closed = true;
            LiveSite live = context.live();
            for (int i = 0; i < context.spot().marks().size(); i++) {
                BlockPos pos = mark(i);
                live.onClick(pos, null);
                live.set(pos, live.site.authored(pos));
            }
            live.hide(SHOWN);
        }
    }
}
