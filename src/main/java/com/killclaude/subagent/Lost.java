package com.killclaude.subagent;

import com.killclaude.KcIds;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.meta.Profiles;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.run.Run;
import com.killclaude.run.RunEvent;
import com.killclaude.run.RunEvents;
import com.killclaude.run.RunManager;
import com.killclaude.run.save.SavePart;
import com.killclaude.subagent.quest.Quest;
import com.killclaude.subagent.quest.QuestContext;
import com.killclaude.subagent.quest.QuestRun;
import com.killclaude.subagent.quest.Quests;
import it.unimi.dsi.fastutil.HashCommon;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * The lost Subagent of a layer (docs/SUBAGENTS.md §4). It sits in a quiet corner over a task nobody remembers giving it. Helped, it walks
 * with the party through the main area, and once the last fight is won everybody in the party has one of their own at the ranch.
 */
public final class Lost {
    private Lost() {}

    /** What it is stuck on. */
    public enum Task {
        /** Five flowers. Somebody has to point at each. */
        COUNT,
        /** A letter for the box that stands in sight. */
        LETTER,
        /** It was told to wait. It is easier with somebody. */
        WAIT,
        /** A sandcastle, and five buckets of sand it cannot reach. */
        CASTLE,
        /** Five fires that the wind blows out again. All have to burn at once. */
        FIRES,
        /** A tune of four notes it has forgotten. It sings it, and somebody plays it back. */
        ECHO;

        /** Each world has a task of its own (docs/SUBAGENTS.md §4). A world nobody wrote down here gets one of the first three. */
        static Task of(String world, Random random) {
            Task any = values()[random.nextInt(3)];
            return switch (world) {
                case "terraces" -> COUNT;
                case "sandbox" -> CASTLE;
                case "frontier" -> LETTER;
                case "cold_storage" -> FIRES;
                case "fine_print" -> WAIT;
                default -> any;
            };
        }

        /** What stands on each of the five places round it, or null for nothing. */
        @Nullable BlockState thing() {
            return switch (this) {
                case COUNT -> Blocks.POTTED_CORNFLOWER.defaultBlockState();
                case CASTLE -> Blocks.FLOWER_POT.defaultBlockState();
                case FIRES -> Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false);
                case ECHO -> Blocks.NOTE_BLOCK.defaultBlockState();
                default -> null;
            };
        }

        String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    private static final String FACT = "lost";
    /** One layer in this many has one, besides those that are owed: while somebody lacks a kind, and after that. */
    private static final int ONE_IN_NEW = 2, ONE_IN = 3;
    /** How near somebody has to be for it to be there at all, and to go away again. */
    private static final double THERE = 60, GONE = 80;
    private static final double TALKS = 9, HEARD = 30, BESIDE = 3.5;
    private static final int WAIT_TICKS = 160, LEAVES = 50;
    /** How long a fire burns before the wind has it, how many notes its tune has, and the ticks between two of them. */
    private static final int BURNS = 240, NOTES = 4, BEAT = 14;
    /** The castle, from the ground up. One bucket is one block. */
    private static final List<BlockState> CASTLE = List.of(Blocks.SANDSTONE.defaultBlockState(), Blocks.CUT_SANDSTONE.defaultBlockState(),
            Blocks.CHISELED_SANDSTONE.defaultBlockState(), Blocks.SANDSTONE_WALL.defaultBlockState(), Blocks.END_ROD.defaultBlockState());
    /** Helped, it keeps this near to somebody, and pops to their side from further than that. */
    private static final double FOLLOWS = 3.5, POPS = 20;

    private static @Nullable Here now;
    /** From the playground: the next run has one with this task, and begins beside it. */
    private static @Nullable Task ordered;

    /** From the playground: the next run has the quest for this kind, and begins beside it. */
    private static @Nullable SubagentKind orderedQuest;

    static void orderQuest(@Nullable SubagentKind kind) {
        orderedQuest = kind;
    }

    static void init(IEventBus bus) {
        RunEvents.listen(Lost::told);
        bus.addListener((ServerTickEvent.Post event) -> {
            Run run = RunManager.current();
            if (now != null && now.run == run) now.tick();
        });
        bus.addListener((ServerStoppedEvent event) -> {
            now = null;
            ordered = null;
            orderedQuest = null;
        });
    }

    static void order(@Nullable Task task) {
        ordered = task;
    }

    private static void told(Run run, RunEvent event) {
        if (event instanceof RunEvent.Began) {
            now = null;
            Task task = ordered;
            ordered = null;
            SubagentKind quest = orderedQuest;
            orderedQuest = null;
            if (!run.counts() && task == null && quest == null) return;
            now = new Here(run, task, quest);
            run.keep(now);
            if (now.decided) now.put();
            return;
        }
        if (now == null || now.run != run) return;
        switch (event) {
            case RunEvent.FightOver fight when fight.won() && fight.fight().equals(Run.EXAM) -> now.won();
            case RunEvent.FinaleBegan finale -> now.away();
            case RunEvent.Over over -> {
                now.closeQuest();
                now.over(over.outcome());
                now.giveBack();
                now.away();
                now = null;
            }
            default -> {}
        }
    }

    /** A click on it. */
    static void asked(LostEntity body, ServerPlayer player) {
        if (now != null && now.body == body && !player.isSpectator()) now.asked(player);
    }

    /** For robots, which can't play a quest: it counts as won. @return false if this layer has no quest */
    public static boolean winQuest(ServerPlayer player) {
        if (now == null || now.quest == null) return false;
        now.done(player, false);
        return true;
    }

    /** On both sides: one of the things a lost one needs somebody for. Our weapons leave the click to it. */
    public static boolean isThing(Level level, BlockPos at) {
        if (level.dimension() != KcIds.RUN) return false;
        BlockState state = level.getBlockState(at);
        if (Quests.ALL.stream().anyMatch(quest -> quest.clicks().contains(state.getBlock()))
                && !level.getEntitiesOfClass(LostEntity.class, new AABB(at).inflate(48), body -> !body.helpedAlready()).isEmpty()) return true;
        boolean round = state.is(Blocks.POTTED_CORNFLOWER) || state.is(Blocks.FLOWER_POT) || state.is(Blocks.CAMPFIRE) || state.is(Blocks.NOTE_BLOCK);
        // Only while it still sits there: one that walks with the party makes nothing of what it passes.
        return round && !level.getEntitiesOfClass(LostEntity.class, new AABB(at).inflate(6), body -> !body.helpedAlready()).isEmpty()
                || state.is(Blocks.BARREL) && level.getBlockState(at.below()).is(Blocks.BIRCH_FENCE);
    }

    // ---- For robots and tests ----------------------------------------------------------------------

    /**
     * What there is in the run that is on, or null while that is not decided.
     *
     * @param spot null if this layer has none
     */
    public record State(@Nullable Site.Lost spot, Task task, boolean helped, @Nullable LostEntity body) {}

    public static @Nullable State state() {
        return now == null || !now.decided ? null : new State(now.spot, now.task, now.helped(), now.body);
    }

    /** For tests: the task a run with this seed would have in that world. */
    public static Task taskOf(String world, long seed) {
        return Task.of(world, new Random(seed));
    }

    /** The tune of {@link Task#ECHO}, as numbers of the places round it, and whether it is being sung just now. */
    public static List<Integer> tune() {
        return now == null ? List.of() : List.copyOf(now.tune);
    }

    public static boolean singing() {
        return now != null && now.run.ticks() < now.sungAt;
    }

    // ---- The one of this layer -------------------------------------------------------------------------

    private static final class Here implements SavePart, QuestContext {
        final Run run;
        private final @Nullable Task wanted;
        private boolean decided;
        /** Null for a layer without one. */
        private @Nullable Site.Lost spot;
        private Task task = Task.COUNT;
        /** The kind it is: its gear shows at once. */
        private SubagentKind kind = SubagentKind.FORK;
        /** Who has it as their ability for the rest of the run, or null. */
        private @Nullable UUID borrower;

        // Only for the moment. Whoever comes back to the run starts its task again.
        private @Nullable LostEntity body;
        private final Set<Integer> counted = new HashSet<>();
        /** Which fires burn, and until when. */
        private final java.util.Map<Integer, Integer> lit = new java.util.HashMap<>();
        private final List<Integer> tune = new java.util.ArrayList<>();
        private int heard, sungAt;
        private boolean began, settled, atEnd;
        private int waited, leaving, talkAt;

        /** The quest of this layer, or null if it has one of the old tasks or nothing. */
        private @Nullable Quest quest;
        private @Nullable QuestRun played;
        private @Nullable Site.Quest place;
        private final @Nullable SubagentKind wantedQuest;
        private boolean flourish;

        Here(Run run, @Nullable Task wanted, @Nullable SubagentKind wantedQuest) {
            this.run = run;
            this.wanted = wanted;
            this.wantedQuest = wantedQuest;
        }

        @Override
        public Run run() {
            return run;
        }

        @Override
        public LiveSite live() {
            return run.hub();
        }

        @Override
        public Site.Quest spot() {
            return java.util.Objects.requireNonNull(place);
        }

        @Override
        public @Nullable Vec3 pet() {
            return body == null ? null : body.position();
        }

        @Override
        public void say(Component line) {
            if (body != null) body.say(line);
        }

        @Override
        public void done(ServerPlayer who, boolean flourish) {
            if (spot == null || helped()) return;
            this.flourish = flourish;
            done(who);
            closeQuest();
        }

        void closeQuest() {
            if (played != null) played.close();
            played = null;
        }

        /** Takes the quest of this world if one is built. There is always one: whoever earns on purpose needs to find it. */
        private boolean chooseQuest(Random random) {
            List<Quest> built = Quests.ALL.stream().filter(one -> one.ready() && one.world().equals(run.world().id())
                    && (wantedQuest == null || one.kind() == wantedQuest) && live().site.quests.stream().anyMatch(at -> at.id().equals(one.kind().id()))).toList();
            if (built.isEmpty() || wanted != null) return false;
            List<ServerPlayer> party = run.party();
            // Whoever has no Fork yet gets its quest before anything: it is the first pet of all.
            Quest chosen = built.stream().filter(one -> one.kind() == SubagentKind.FORK && party.stream().anyMatch(player -> Profiles.get(player, Herd.PART).all().stream().noneMatch(own -> own.isA() == SubagentKind.FORK))).findFirst().orElse(null);
            // Else what somebody is after, the first in the party first; else what most of them lack.
            if (chosen == null) chosen = party.stream().map(player -> SubagentKind.byId(Profiles.get(player, Wanted.PART).kind()))
                    .flatMap(kind -> built.stream().filter(one -> one.kind() == kind)).findFirst().orElse(null);
            if (chosen == null) {
                SubagentKind lacked = missing(party, random, built.stream().map(Quest::kind).toList());
                chosen = built.stream().filter(one -> one.kind() == lacked).findFirst().orElseThrow();
            }
            start(chosen);
            return true;
        }

        private void start(Quest chosen) {
            quest = chosen;
            kind = chosen.kind();
            place = live().site.quests.stream().filter(at -> at.id().equals(chosen.kind().id())).findFirst().orElseThrow();
            spot = new Site.Lost(place.id(), place.home(), place.home());
            played = chosen.start(this);
        }

        boolean helped() {
            return spot != null && live().facts().has(FACT, spot.id());
        }

        // ---- Whether there is one ------------------------------------------------------------------

        private void decide() {
            List<ServerPlayer> party = run.party();
            // Their profiles say whether one is owed. They come a moment after the player, and nobody waits for one for ever.
            if (party.isEmpty() || !party.stream().allMatch(Profiles::ready) && run.ticks() < 200) return;
            decided = true;
            Random random = new Random(HashCommon.mix(run.seed() ^ 0x105DL));
            if (chooseQuest(random)) {
                put();
                if (wantedQuest != null) beside(party, spot.feet().offset(0, 0, 4), spot.feet());
                return;
            }
            List<Site.Lost> spots = live().site.lost;
            if (spots.isEmpty() || wantedQuest != null) return;
            boolean here = random.nextInt(party.stream().anyMatch(player -> !Profiles.get(player, Herd.PART).everyKind()) ? ONE_IN_NEW : ONE_IN) == 0 || wanted != null || party.stream().anyMatch(player -> Profiles.get(player, Herd.PART).without() >= Herd.CERTAIN);
            Site.Lost at = spots.get(random.nextInt(spots.size()));
            Task any = Task.of(run.world().id(), random);
            if (!here) return;
            spot = at;
            task = wanted != null ? wanted : any;
            kind = missing(party, random, List.of(SubagentKind.values()));
            put();
            if (wanted == null) return;
            beside(party, spot.letterbox(), spot.feet());
        }

        private void beside(List<ServerPlayer> party, BlockPos at, BlockPos facing) {
            Vec3 start = Vec3.atBottomCenterOf(live().site.world(at));
            float yaw = com.killclaude.enemy.KcEnemyEntity.yawOf(facing.getX() - at.getX(), facing.getZ() - at.getZ());
            // Two steps from the letterbox, on the side of the lost one.
            Vec3 from = start.add(com.killclaude.enemy.KcEnemyEntity.dirOfYaw(yaw).scale(2));
            for (ServerPlayer player : party) {
                live().forgetGround(player, from);
                run.teleport(player, from, yaw);
            }
        }

        /** A kind most of the party lacks, or any if nobody lacks one. */
        private static SubagentKind missing(List<ServerPlayer> party, Random random, List<SubagentKind> of) {
            int most = -1;
            List<SubagentKind> out = new java.util.ArrayList<>();
            for (SubagentKind one : of) {
                int lack = (int) party.stream().filter(player -> Profiles.get(player, Herd.PART).all().stream().noneMatch(own -> own.isA() == one)).count();
                if (lack > most) {
                    most = lack;
                    out.clear();
                }
                if (lack == most) out.add(one);
            }
            return out.get(random.nextInt(out.size()));
        }

        /** Its things. They stay when it has gone, and clicking them then does nothing. */
        private void put() {
            if (spot == null) return;
            if (quest != null) {
                if (played != null) played.put();
                return;
            }
            mow(spot.feet(), 4);
            BlockState thing = task.thing();
            if (thing != null) {
                List<BlockPos> round = spot.round();
                for (int i = 0; i < round.size(); i++) {
                    int number = i;
                    live().set(round.get(i), thing);
                    live().onClick(round.get(i), player -> touched(player, number));
                }
                if (task == Task.ECHO) {
                    Random random = new Random(HashCommon.mix(run.seed() ^ 0xEC40L));
                    tune.clear();
                    // Never the same twice in a row: that is hard to hear.
                    while (tune.size() < NOTES) {
                        int note = random.nextInt(round.size());
                        if (tune.isEmpty() || tune.getLast() != note) tune.add(note);
                    }
                }
            } else if (task == Task.LETTER) {
                BlockPos box = spot.letterbox();
                mow(box, 2);
                live().set(box, Blocks.BIRCH_FENCE.defaultBlockState());
                live().set(box.above(), Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.getNearest(Vec3.atLowerCornerOf(spot.feet().subtract(box)).multiply(1, 0, 1))));
                live().onClick(box, this::post);
                live().onClick(box.above(), this::post);
            }
        }

        /** High grass would hide it, and catch the clicks. */
        private void mow(BlockPos middle, int radius) {
            for (BlockPos at : BlockPos.betweenClosed(middle.offset(-radius, -1, -radius), middle.offset(radius, 3, radius))) {
                if (Math.hypot(at.getX() - middle.getX(), at.getZ() - middle.getZ()) > radius + 0.3 || !(live().site.authored(at).getBlock() instanceof BushBlock)) continue;
                live().set(at.immutable(), Blocks.AIR.defaultBlockState());
            }
        }

        // ---- Its body ----------------------------------------------------------------------------------

        void tick() {
            if (!decided) decide();
            if (borrower != null) keepLent();
            if (spot == null || atEnd || run.finaleBegan()) return;
            boolean helped = helped();
            if (body != null && body.isRemoved()) body = null;
            // It says that it is done before it sets off.
            if (leaving > 0 && --leaving > 0) return;
            List<ServerPlayer> here = live().playersHere().stream().filter(player -> !player.isSpectator()).toList();
            if (helped) {
                follow(here);
                return;
            }
            // A quest goes on wherever in the main area its people are, also far from the lost one.
            if (played != null) played.tick(here);
            if (helped()) return;
            Vec3 home = live().site.world(Vec3.atBottomCenterOf(spot.feet()));
            double near = here.stream().mapToDouble(player -> player.position().distanceTo(home)).min().orElse(Double.MAX_VALUE);
            if (body == null) {
                if (near > THERE) return;
                arrive(home);
            } else if (near > GONE) {
                away();
                return;
            }
            // Pushed or washed off.
            if (body.position().distanceTo(home) > 1.5) body.setPos(home);
            ServerPlayer closest = here.stream().min(java.util.Comparator.comparingDouble(player -> player.distanceToSqr(body))).orElse(null);
            if (closest == null) return;
            if (near < TALKS) body.face(closest.position());
            if (task == Task.WAIT && began) waiting(here);
            if (task == Task.FIRES) wind();
            if (task == Task.LETTER && began && run.ticks() % 10 == 0) {
                Vec3 box = live().site.world(Vec3.atBottomCenterOf(spot.letterbox())).add(0, 2.4, 0);
                live().level.sendParticles(ParticleTypes.END_ROD, box.x, box.y, box.z, 2, 0.15, 0.3, 0.15, 0.01);
            }
            if (run.ticks() < talkAt || body.talking() || near > HEARD) return;
            talkAt = run.ticks() + 200;
            if (quest != null) {
                if (near < TALKS) body.say(Component.translatable("killclaude.quest." + kind.id() + ".mumble"));
                else KitFx.sound(body, SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM, 1.6f, 1.3f);
                return;
            }
            if (near < TALKS) body.say(line("mumble." + task.id(), 1 + body.getRandom().nextInt(3)));
            // Heard before it is seen.
            else KitFx.sound(body, SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM, 1.6f, 1.3f);
        }

        /**
         * Helped, it walks with whoever of the party is nearest, bundle on its back, for as long as somebody is in the main area. It
         * goes into no branch: it waits out of sight and is back beside the first who returns.
         */
        private void follow(List<ServerPlayer> here) {
            if (here.isEmpty()) {
                away();
                return;
            }
            if (body == null) arrive(SubagentEntity.beside(here.getFirst()));
            body.helped();
            ServerPlayer with = here.stream().min(java.util.Comparator.comparingDouble(player -> player.distanceToSqr(body))).orElseThrow();
            double far = body.distanceTo(with);
            if (far > POPS) {
                // Only to somebody who stands, swims or hovers somewhere: not after them while they fall.
                if (!with.onGround() && !with.isInWater() && !with.getAbilities().flying) return;
                body.puff(4);
                body.stand();
                body.setPos(SubagentEntity.beside(with));
                body.puff(4);
            } else if (far > FOLLOWS) {
                body.walkTo(with.position(), far > 8 ? 1.5 : 1.15);
            } else {
                body.stand();
                body.face(with.position());
                if (run.ticks() >= talkAt && !body.talking() && !Fights.on(with)) {
                    talkAt = run.ticks() + 900 + body.getRandom().nextInt(600);
                    body.say(line("home", 1 + body.getRandom().nextInt(3)));
                }
            }
        }

        private void arrive(Vec3 at) {
            body = new LostEntity(SubagentModule.LOST.get(), live().level);
            body.look(kind, SubagentSkin.CLAY);
            body.moveTo(at, 0, 0);
            if (task == Task.LETTER && !began && !helped()) body.showHeld(new ItemStack(Items.PAPER));
            live().level.addFreshEntity(body);
            body.puff(5);
        }

        private void away() {
            if (body == null) return;
            body.puff(6);
            body.discard();
            body = null;
        }

        private static Component line(String what, int number) {
            return Component.translatable("killclaude.lost." + what + "." + number);
        }

        // ---- Its task ----------------------------------------------------------------------------------

        private void asked(ServerPlayer player) {
            if (leaving > 0 || atEnd) return;
            if (helped()) {
                lend(player);
                return;
            }
            if (quest != null) {
                body.say(Component.translatable("killclaude.quest." + kind.id() + ".ask", Component.keybind("key.use")));
                if (played != null) played.asked(player);
                return;
            }
            boolean first = !began;
            began = true;
            if (task == Task.LETTER && first) {
                body.showHeld(ItemStack.EMPTY);
                body.play("give");
                player.displayClientMessage(Component.translatable("killclaude.lost.letter.have"), true);
            }
            body.say(Component.translatable("killclaude.lost.ask." + task.id()));
            if (task == Task.ECHO && run.ticks() >= sungAt) sing(30);
        }

        /** Clicked once helped: it is the player's ability for the rest of the run, or goes back. One player at a time. */
        private void lend(ServerPlayer player) {
            if (borrower == null) {
                borrower = player.getUUID();
                Subagents.lend(player, kind);
                body.say(Component.translatable("killclaude.lost.lent", kind.title(), Component.keybind("key.use")));
            } else if (borrower.equals(player.getUUID())) {
                borrower = null;
                Subagents.unlend(player);
                body.say(Component.translatable("killclaude.lost.back"));
            } else {
                body.say(Component.translatable("killclaude.lost.taken"));
            }
        }

        /** Also after a lost connection or a restart. */
        private void keepLent() {
            if (run.ticks() % 20 != 0) return;
            run.party().stream().filter(player -> player.getUUID().equals(borrower) && !player.isSpectator()).forEach(player -> {
                Subagents.Pet pet = Subagents.of(player);
                if (pet == null || !pet.borrowed) Subagents.lend(player, kind);
            });
        }

        /** The run is over: whoever had it gets their own back. */
        private void giveBack() {
            if (borrower == null) return;
            run.party().stream().filter(player -> player.getUUID().equals(borrower)).forEach(Subagents::unlend);
            borrower = null;
        }

        private void touched(ServerPlayer player, int number) {
            if (helped() || body == null || leaving > 0) return;
            switch (task) {
                case CASTLE -> bucket(player, number);
                case FIRES -> light(player, number);
                case ECHO -> note(player, number);
                default -> count(player, number);
            }
        }

        /** One bucket is one more block on its castle. */
        private void bucket(ServerPlayer player, int number) {
            if (!counted.add(number)) return;
            BlockPos at = spot.round().get(number);
            Vec3 from = live().site.world(Vec3.atBottomCenterOf(at));
            live().set(at, Blocks.AIR.defaultBlockState());
            live().level.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, Blocks.SAND.defaultBlockState()), from.x, from.y + 0.3, from.z, 12, 0.2, 0.2, 0.2, 0);
            // Two steps off, where it is in nobody's way to a bucket.
            BlockPos castle = spot.feet().offset(2, counted.size() - 1, -2);
            live().set(castle, CASTLE.get(counted.size() - 1));
            live().sound(castle, SoundEvents.SAND_PLACE, 1, 0.8f + counted.size() * 0.1f);
            body.face(live().site.world(Vec3.atBottomCenterOf(castle)));
            if (counted.size() == spot.round().size()) done(player);
            else body.say(line("castle", counted.size()));
        }

        private void light(ServerPlayer player, int number) {
            boolean burnt = lit.put(number, run.ticks() + BURNS) != null;
            if (burnt) return;
            fire(number, true);
            live().sound(spot.round().get(number), SoundEvents.FLINTANDSTEEL_USE, 1, 1);
            if (lit.size() == spot.round().size()) done(player);
            else if (!body.talking()) body.say(line("fires", lit.size()));
        }

        private void fire(int number, boolean burns) {
            live().set(spot.round().get(number), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, burns));
        }

        /** The wind has every fire in the end, unless all five burn. */
        private void wind() {
            if (lit.isEmpty() || helped()) return;
            for (var fire = lit.entrySet().iterator(); fire.hasNext(); ) {
                var one = fire.next();
                if (run.ticks() < one.getValue()) continue;
                fire.remove();
                fire(one.getKey(), false);
                live().sound(spot.round().get(one.getKey()), SoundEvents.FIRE_EXTINGUISH, 0.6f, 1.2f);
                if (body != null && !body.talking()) body.say(Component.translatable("killclaude.lost.fires.out"));
            }
        }

        /** It sings its tune: each note sounds where it belongs. */
        private void sing(int after) {
            heard = 0;
            sungAt = run.ticks() + after + tune.size() * BEAT;
            for (int i = 0; i < tune.size(); i++) {
                int number = tune.get(i);
                live().after(after + i * BEAT, () -> {
                    if (body == null || helped()) return;
                    sound(number);
                    body.face(live().site.world(Vec3.atBottomCenterOf(spot.round().get(number))));
                });
            }
        }

        private void sound(int number) {
            Vec3 at = live().site.world(Vec3.atBottomCenterOf(spot.round().get(number)));
            live().sound(spot.round().get(number), SoundEvents.NOTE_BLOCK_BELL.value(), 1.5f, (float) Math.pow(2, (number * 3 - 6) / 12.0));
            live().level.sendParticles(ParticleTypes.NOTE, at.x, at.y + 1.3, at.z, 0, number / 5.0, 0, 0, 1);
            live().level.sendParticles(ParticleTypes.END_ROD, at.x, at.y + 1.1, at.z, 6, 0.2, 0.2, 0.2, 0.01);
        }

        private void note(ServerPlayer player, int number) {
            if (!began) {
                asked(player);
                return;
            }
            if (run.ticks() < sungAt) return;
            sound(number);
            if (tune.get(heard) != number) {
                body.say(Component.translatable("killclaude.lost.echo.wrong"));
                sing(50);
                return;
            }
            heard++;
            if (heard == tune.size()) done(player);
            else body.say(line("echo", heard));
        }

        private void count(ServerPlayer player, int number) {
            if (helped() || body == null || leaving > 0) return;
            Vec3 at = live().site.world(Vec3.atBottomCenterOf(spot.round().get(number)));
            if (!counted.add(number)) {
                body.say(Component.translatable("killclaude.lost.count.again"));
                return;
            }
            live().level.sendParticles(ParticleTypes.HAPPY_VILLAGER, at.x, at.y + 0.6, at.z, 6, 0.2, 0.2, 0.2, 0);
            live().sound(spot.round().get(number), SoundEvents.NOTE_BLOCK_CHIME.value(), 0.8f, 0.8f + counted.size() * 0.12f);
            if (counted.size() == spot.round().size()) done(player);
            else body.say(line("count", counted.size()));
        }

        private void post(ServerPlayer player) {
            if (helped() || leaving > 0) return;
            if (!began) {
                player.displayClientMessage(Component.translatable("killclaude.lost.letter.empty"), true);
                return;
            }
            live().sound(spot.letterbox(), SoundEvents.BOOK_PAGE_TURN, 1, 0.8f);
            done(player);
        }

        private void waiting(List<ServerPlayer> here) {
            ServerPlayer beside = here.stream().filter(player -> player.distanceTo(body) < BESIDE).findFirst().orElse(null);
            if (beside == null) return;
            waited++;
            talkAt = run.ticks() + 100;
            if (waited == WAIT_TICKS / 2) body.say(Component.translatable("killclaude.lost.wait.half"));
            if (waited >= WAIT_TICKS) done(beside);
        }

        private void done(ServerPlayer player) {
            live().facts().mark(FACT, spot.id());
            live().facts().mark(FACT, spot.id(), player);
            run.tell(new RunEvent.Helped(player.getUUID(), spot.id()));
            leaving = LEAVES;
            if (body != null) {
                body.say(Component.translatable(quest != null ? "killclaude.quest." + kind.id() + ".done" : "killclaude.lost.done." + task.id()));
                body.hearts();
            }
            live().level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, net.minecraft.sounds.SoundSource.PLAYERS, 0.6f, 1.4f);
            run.say(Component.translatable("killclaude.lost.helped", player.getDisplayName()));
        }

        // ---- The end --------------------------------------------------------------------------------------

        private Set<UUID> everybody() {
            Set<UUID> all = new LinkedHashSet<>(run.away());
            run.party().forEach(player -> all.add(player.getUUID()));
            return all;
        }

        /** The last fight of the layer is won, whatever becomes of the run. */
        private void won() {
            if (settled || live().site.lost.isEmpty()) return;
            settled = true;
            atEnd = true;
            if (helped()) {
                String layer = run.world().id();
                for (UUID player : everybody()) Herd.find(player, run.seed() ^ player.getLeastSignificantBits(), layer, kind, flourish);
                run.say(Component.translatable("killclaude.lost.yours"));
                run.party().stream().filter(player -> !player.isSpectator()).findFirst().ifPresent(player -> {
                    if (body == null || body.isRemoved()) arrive(SubagentEntity.beside(player));
                    body.stand();
                    body.face(player.position());
                    body.say(Component.translatable("killclaude.lost.won"));
                    body.hearts();
                });
            } else if (spot == null) {
                everybody().forEach(Herd::none);
            }
        }

        private void over(Run.Outcome how) {
            if (settled || how == Run.Outcome.LEFT || live().site.lost.isEmpty()) return;
            settled = true;
            if (helped()) everybody().forEach(Herd::owe);
            else if (decided && spot == null && how == Run.Outcome.WIPED) everybody().forEach(Herd::none);
        }

        // ---- In the save ------------------------------------------------------------------------------------

        @Override
        public String id() {
            return "lost_subagent";
        }

        @Override
        public CompoundTag save(HolderLookup.Provider registries) {
            CompoundTag tag = new CompoundTag();
            if (!decided) return tag;
            tag.putString("Spot", spot == null ? "" : spot.id());
            tag.putString("Task", task.id());
            tag.putString("Kind", kind.id());
            tag.putBoolean("Quest", quest != null);
            tag.putBoolean("Flourish", flourish);
            if (borrower != null) tag.putUUID("Borrower", borrower);
            return tag;
        }

        @Override
        public void load(CompoundTag tag, int version, HolderLookup.Provider registries) {
            if (!tag.contains("Spot")) return;
            String at = tag.getString("Spot");
            Task what = Task.valueOf(tag.getString("Task").toUpperCase(Locale.ROOT));
            // A spot of another build: then this layer has none.
            spot = live().site.lost.stream().filter(one -> one.id().equals(at)).findFirst().orElse(null);
            task = what;
            SubagentKind saved = SubagentKind.byId(tag.getString("Kind"));
            if (saved != null) kind = saved;
            if (tag.hasUUID("Borrower")) borrower = tag.getUUID("Borrower");
            flourish = tag.getBoolean("Flourish");
            if (tag.getBoolean("Quest")) {
                Quest built = Quests.of(kind);
                if (built != null && built.ready() && live().site.quests.stream().anyMatch(one -> one.id().equals(kind.id()))) start(built);
                else spot = null;
            }
            decided = true;
        }
    }
}
