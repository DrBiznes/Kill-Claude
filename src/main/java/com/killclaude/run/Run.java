package com.killclaude.run;

import com.killclaude.camera.Films;
import com.killclaude.combat.weapon.MoveServer;
import com.killclaude.director.Economy;
import com.killclaude.director.FightRules;
import com.killclaude.director.LootRolls;
import com.killclaude.director.Pacer;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.boss.BossEntity;
import com.killclaude.enemy.boss.FinalBossEntity;
import com.killclaude.enemy.boss.KeeperEntity;
import com.killclaude.rooms.content.parked.ending.road.PortalHome;
import com.killclaude.follower.WalkingClaude;
import com.killclaude.talk.Talk;
import com.killclaude.items.PackRules;
import com.killclaude.items.RunItems;
import com.killclaude.items.Tokens;
import com.killclaude.layout.FinalBoss;
import com.killclaude.items.tool.ToolServer;
import com.killclaude.layout.Layer;
import com.killclaude.layout.Wings;
import com.killclaude.net.KcNetwork;
import com.killclaude.net.RunScreenPayload;
import com.killclaude.net.RunStatusPayload;
import com.killclaude.net.SayPayload;
import com.killclaude.rooms.finale.FinalBosses;
import com.killclaude.rooms.level.ArrivalSpots;
import com.killclaude.rooms.level.Hints;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.lift.Lift;
import com.killclaude.rooms.level.show.PlaceShow;
import com.killclaude.rooms.level.show.RewardShow;
import com.killclaude.rooms.level.show.TakeShow;
import com.killclaude.run.save.Facts;
import com.killclaude.run.save.NotSaved;
import com.killclaude.run.save.PackTag;
import com.killclaude.run.save.RunSave;
import com.killclaude.run.save.SaveFile;
import com.killclaude.run.save.SavePart;
import com.killclaude.run.save.Saved;
import com.killclaude.run.together.Countdowns;
import com.killclaude.run.together.Gather;
import com.killclaude.watch.Watchers;
import com.killclaude.world.ArenaSession;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;
import com.killclaude.utility.stopbutton.StopButtonItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A run's time in one layer: the main area, three branches on offer, two wools, the final fight. A run through several has one
 * of these for each, made from what the last one gave along. Made by {@link RunManager} once the levels stand. Server thread only.
 */
public final class Run {
    /** Not "exam": wings call their own last fight that. */
    public static final String EXAM = "final_exam";
    public static final int WOOLS_NEEDED = 2;
    /** Ticks between two calls of a bell that waits to be rung. */
    private static final int BELL_CALL = 60;
    /** Ticks without a fight before the dead of the main area come back. */
    private static final int QUIET = 100;
    /** Whoever drops out of a fight with less than this share of their health counts as dead, if somebody else still stands. */
    private static final float NEARLY_DEAD = 1 / 3f;
    /** Before the branches to practise the finale with, separated by slashes. */
    static final String FINALE = "finale/";
    /** The last fight as already won, to see what comes after it. */
    static final String WON = FINALE + "won";
    static final String KEEPER_PREVIEW = FINALE + "keeper_preview";
    /** Before a branch: from its way in, not at its boss. */
    static final String BRANCH = "branch/";
    /** After a branch: one of its arrivals, or with its boss the round that starts with. */
    private static final String PART = "@";
    /** Before an arrival of the main area: a run that starts there. With "+1" after it the first wool is placed as soon as they have looked round. */
    static final String PLACE = "place/";
    private static final int PLACE_WAITS = 100;
    /** Of somebody who has not come back since the run was opened again. Nobody waits for them. */
    private static final int NOT_HERE_YET = -1;
    /** How long a party of ghosts waits for someone whose connection dropped. */
    private static final int WAIT_FOR_THE_LIVING = 20 * 45;

    /** Next: this layer is done and the run goes on in another. Left is not over either: the save stays, and the party can come back. */
    public enum Outcome { WON, WIPED, QUIT, LEFT, NEXT }

    @NotSaved("the world")
    private final ServerLevel level;
    @NotSaved("in the head of the save")
    private final RunChoices choices;
    /** This layer's, from the choices. */
    @NotSaved("in the head of the save")
    private final long seed;
    /** Whether Claude has run off, once somebody said so. See {@link #claudeGone()}. */
    @NotSaved("he is gone in every stage of the ending, and the last fight begins anew")
    private @Nullable Boolean claudeGone;
    @NotSaved("only for practice")
    private @org.jetbrains.annotations.Nullable FinalBoss practisedFinal;
    @NotSaved("only holds what a fight under way needs")
    private final Pacer pacer;
    @NotSaved("made again from the seed")
    private final LiveSite hub;
    @NotSaved("made again from the seed")
    private final Map<String, LiveSite> sites = new LinkedHashMap<>();
    /** Hub slot to wing id. */
    @NotSaved("in the head of the save")
    private final Map<String, String> dealt;
    /** What has happened at the spots of its levels, and what the party has done as a whole. The rest is only the moment. */
    @Saved("facts")
    private final Facts facts;
    @Saved("progress")
    private final Progress progress;
    @NotSaved("whoever set it does so again")
    private @Nullable NextFight nextFight;
    @NotSaved("the director hears it again as soon as he is there")
    private @Nullable Consumer<Says> hears;
    @NotSaved("writes the save")
    private final Saving saving;
    /** What lies on the ground and is somebody's. */
    @Saved("ground")
    private final Ground ground;
    @NotSaved("made again from the seed")
    private final Set<String> livePois = new HashSet<>();
    @NotSaved("whoever is here")
    private final Set<UUID> party = new LinkedHashSet<>();
    @NotSaved("everyone is in the main area")
    private final Map<UUID, LiveSite> where = new HashMap<>();
    /** What was last told about where everybody is. */
    @NotSaved("everyone is in the main area")
    private final Map<UUID, String> places = new HashMap<>();
    /** Players whose connection dropped, and what they had. They can come back until the run ends. */
    @NotSaved("their packs are in the save")
    private final Map<UUID, Away> away = new HashMap<>();
    /** Downed and not brought back yet. Not the same as being a spectator, which anyone testing can switch to. */
    @NotSaved("in the packs")
    private final Set<UUID> ghosts = new HashSet<>();
    /** What last killed each of them, for the screen a lost run ends on. */
    @NotSaved("only for the screen of a run that is over")
    private final Map<UUID, Component> killers = new java.util.HashMap<>();
    @NotSaved("they start over")
    private final Countdowns countdowns = new Countdowns();
    /** The branch on the main area's own map that the party is in, or null. */
    @NotSaved("nothing is saved while this is going on")
    private @Nullable String building;
    /** Ghosts who went down in the main area. They stand up again once it is quiet there; the others wait for a boss or a finished branch. */
    @NotSaved("they are up again in the save")
    private final Set<UUID> fellInMain = new HashSet<>();
    /** Came back in the middle of the fight they had dropped out of: ghosts until it is over, and not until the boss. */
    @NotSaved("nothing is saved while this is going on")
    private final Map<UUID, Benched> benched = new HashMap<>();

    private record Benched(LiveSite site, Set<String> fights, float health) {}

    /** How often the dead have come back. */
    @NotSaved("only compared within one sitting")
    private int revivals;
    @NotSaved("starts over")
    private int quietSince;
    /** The bell was rung and the last fight is on its way. */
    @NotSaved("nothing is saved while this is going on")
    private boolean rung;
    @NotSaved("nothing is saved while this is going on")
    private boolean examStarted;
    @NotSaved("nothing is saved while this is going on")
    private int rungAt;
    @NotSaved("a finished run has no save")
    private @Nullable Outcome outcome;
    /**
     * The last fight is won and the Keeper is out: the layer goes on, clock and all, until somebody talks to them (GAME_DESIGN §2a).
     * Only what leads into a branch is shut.
     */
    @NotSaved("a won layer is saved as the start of its next one")
    private boolean keeperWaits;
    @NotSaved("found again")
    private @Nullable KeeperEntity keeper;
    /** Where the Keeper was last seen, for the bar at the bottom. */
    @NotSaved("found again")
    private @Nullable Vec3 keeperAt;
    /** When somebody last asked the Keeper to go on, and whether everyone was told what to do. */
    @NotSaved("they ask again")
    private int askedAt;
    @NotSaved("told again")
    private boolean keeperTold;
    /** The end was told, and nothing comes after it. */
    @NotSaved("a finished run has no save")
    private boolean overTold;
    @NotSaved("a finished run has no save")
    private int endAt, overAt;
    @NotSaved("the Keeper scene plays only in the finished layer")
    private int keeperDeadline;
    /** What the last boss left and nobody has picked up, looked up once a second, and the tick from which it is a goal. */
    @NotSaved("they lie in the world, and are looked up again")
    private List<ItemEntity> lyingRewards = List.of();
    @NotSaved("only holds the goal back while they fly")
    private int rewardsAt;
    /** The last one standing lost the connection, and only ghosts are here. */
    @NotSaved("about who is connected")
    private boolean onlyGhosts;
    /** Over for now, but it starts again at once from the save. */
    @NotSaved("about who is connected")
    private boolean goingBack;

    /** @param since the tick they dropped out in, or {@link #NOT_HERE_YET} */
    private record Away(RunPack pack, boolean ghost, LiveSite site, Vec3 spot, Set<String> fights, int revivals, int since) {
        Away paid(int tokens) {
            return new Away(pack.paid(tokens), ghost, site, spot, fights, revivals, since);
        }
    }

    /**
     * @param file where to keep it, or null for one that isn't worth keeping
     * @param from the save it goes on from, or null for a new run
     */
    Run(ServerLevel level, RunChoices choices, Site hubSite, Map<String, Site> wingSites, @Nullable SaveFile file, @Nullable RunSave from) {
        this.level = level;
        this.choices = choices;
        this.seed = choices.seed();
        this.dealt = choices.dealt();
        this.pacer = new Pacer(seed);
        this.saving = new Saving(this, file, from, level.registryAccess());
        Random random = new Random(seed ^ 0x90151);
        List<String> pois = new ArrayList<>(hubSite.pois);
        java.util.Collections.shuffle(pois, random);
        livePois.addAll(pois.subList(0, (int) Math.ceil(pois.size() * 0.6)));
        this.progress = new Progress();
        // One that goes on from a save gets its own back.
        progress.temperature = Temperature.next(level.getServer());
        progress.modifiers.addAll(RunModifier.next(level.getServer()));
        this.facts = new Facts();
        this.ground = new Ground(level);
        com.killclaude.combat.loot.WeaponShrine.newLayer(layer(), seed);
        // Before the levels, which set themselves up from it.
        for (SavePart part : List.of(facts, progress, ground, com.killclaude.combat.loot.WeaponShrine.uses(), com.killclaude.combat.loot.Offered.begin(), com.killclaude.meta.unlock.ItemPool.begin(level.getServer()))) keep(part);
        this.quietSince = progress.ticks;
        this.hub = new LiveSite(hubSite, this, level);
        sites.put(hubSite.id, hub);
        wingSites.forEach((id, site) -> sites.put(id, new LiveSite(site, this, level)));
        Set<String> offered = Set.copyOf(dealt.values());
        sites.values().forEach(site -> site.setup(offered));
        for (String slot : hubSite.slots) {
            String wing = dealt.get(slot);
            hub.label("gate_" + slot, wing == null ? Component.translatable("killclaude.wing.closed") : Wings.get(wing).title(),
                    wing == null ? 0x9AA0A6 : Wings.get(wing).color());
        }
    }

    // ---- Saving ----------------------------------------------------------------------------------

    /**
     * From now on this is in every save of the run. If the run goes on from one, the part is loaded before this returns, so call it
     * before using what it holds.
     */
    public void keep(SavePart part) {
        saving.keep(part);
    }

    /** The ids of everything that is kept. */
    public List<String> parts() {
        return saving.parts();
    }

    /** Goes into the save as it is now, if this is a moment to come back to. Called right before the party goes where nothing is saved. */
    public boolean saveNow() {
        if (outcome != Outcome.NEXT) return saving.now();
        // What the last boss left is theirs already, and the save is of their packs.
        sweepRewards();
        saving.writeNext();
        return true;
    }

    ServerLevel level() {
        return level;
    }

    RunChoices choices() {
        return choices;
    }

    /** As the run begins its next layer. */
    RunSave next() {
        return saving.next();
    }

    /** The party's luck when this layer began: its chests are dealt with it, the same ones whenever the layer is built again. */
    public double luckThen() {
        return progress.luck / 100.0;
    }

    /** For the next layer, which deals its chests before anybody is in it: the luck of whoever is here now. */
    void noteLuck() {
        progress.luckLeaving = (int) Math.round(com.killclaude.combat.Luck.party(party()) * 100);
    }

    /** What everybody takes along into the next layer: all they have but their Tokens, and full health. Not the wools, which belong here. */
    Map<UUID, CompoundTag> packsForNext() {
        Map<UUID, CompoundTag> out = new LinkedHashMap<>();
        for (ServerPlayer player : party()) {
            // What hangs on the cursor goes back into the pack.
            player.closeContainer();
            out.put(player.getUUID(), new PackTag(RunPack.of(player).healed().broke(), false).toTag());
        }
        away.forEach((id, gone) -> out.put(id, new PackTag(gone.pack().healed().broke(), false).toTag()));
        return out;
    }

    /** Told which fight got the rules. */
    public interface Begun {
        void begun(LiveSite site, String fight);
    }

    private record NextFight(FightRules rules, Begun begun) {}

    /** The next ordinary fight goes by these rules, wherever it is. Null takes them back. */
    public void nextFight(@Nullable FightRules rules, @Nullable Begun begun) {
        nextFight = rules == null || begun == null ? null : new NextFight(rules, begun);
    }

    /** For a fight that begins now: each set of rules is for one fight. */
    public FightRules takeRules(LiveSite site, String fight) {
        NextFight next = nextFight;
        nextFight = null;
        if (next == null) return FightRules.NONE;
        next.begun().begun(site, fight);
        return next.rules();
    }

    /** A fight is about to begin: whoever quits in the middle of it comes back to this moment. */
    public void beforeFight(LiveSite site) {
        if (site == hub) saving.now();
    }

    /** Another number whenever something happened that a save should have. */
    int changes() {
        return facts.changes() * 31 + progress.changes();
    }

    /**
     * Everyone here is in the main area and nothing is going on around them: the only moments that are saved. A fight they walked away
     * from doesn't count, or it would keep the rest of the run from being saved. It is whole again for whoever comes back.
     */
    boolean quietNow() {
        List<ServerPlayer> party = party();
        // What hangs on somebody's cursor is in no pack.
        if (party.stream().anyMatch(p -> !p.containerMenu.getCarried().isEmpty())) return false;
        // A stage of the ending is saved as it begins, by the layer or stage before it.
        return outcome == null && !stage() && !examStarted && building == null && !party.isEmpty()
                && party.stream().allMatch(p -> where.get(p.getUUID()) == hub && hub.fightsAround(p.position()).isEmpty());
    }

    /** What everybody has, also those who dropped out, and where they stand in the main area. */
    Map<UUID, CompoundTag> packs() {
        Map<UUID, CompoundTag> out = new LinkedHashMap<>();
        for (ServerPlayer player : party()) {
            // Whoever went down out here would be back in a moment.
            boolean ghost = ghosts.contains(player.getUUID()), soon = ghost && fellInMain.contains(player.getUUID());
            CompoundTag tag = pack(new PackTag(RunPack.of(player), ghost && !soon), footing(hub, player));
            if (soon) tag.putFloat("Health", player.getMaxHealth() * 0.5f);
            out.put(player.getUUID(), tag);
        }
        away.forEach((id, gone) -> out.put(id, pack(new PackTag(gone.pack(), gone.ghost() && gone.revivals() == revivals), gone.site() == hub ? gone.spot() : entryOf(hub))));
        return out;
    }

    private CompoundTag pack(PackTag pack, Vec3 at) {
        CompoundTag tag = pack.toTag();
        Vec3 local = at.subtract(Vec3.atLowerCornerOf(hub.site.origin));
        tag.putDouble("X", local.x);
        tag.putDouble("Y", local.y);
        tag.putDouble("Z", local.z);
        return tag;
    }

    /** Where somebody stood when the run was left, unless there is no standing there now or it would start something at once. */
    private Vec3 spot(CompoundTag tag) {
        // New to this layer.
        if (!tag.contains("X")) return entryOf(hub);
        Vec3 local = new Vec3(tag.getDouble("X"), tag.getDouble("Y"), tag.getDouble("Z")), feet = local.add(0, 0.1, 0);
        for (Site.Building building : hub.site.buildings.values()) if (building.door().contains(feet)) return arrivalOr("gate_" + building.id());
        for (Site.Portal portal : hub.site.portals) {
            if (portal.volume().contains(feet)) return arrivalOr(portal.to().startsWith("wing:") ? "gate_" + portal.to().substring(5) : "in");
        }
        boolean fight = hub.site.fights.stream().anyMatch(f -> !hub.isCleared(f.id()) && f.trigger().contains(feet));
        BlockPos at = BlockPos.containing(feet);
        BlockPos below = BlockPos.containing(local.subtract(0, 0.2, 0));
        boolean stands = open(at) && open(at.above()) && !open(below);
        return fight || !stands ? entryOf(hub) : hub.site.world(local);
    }

    private boolean open(BlockPos local) {
        return hub.site.authored(local).getCollisionShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty();
    }

    private Vec3 arrivalOr(String id) {
        Site.Arrival at = hub.site.arrivals.get(id);
        return at == null ? entryOf(hub) : hub.site.world(at.pos());
    }

    /**
     * Opens the run again for these players. Each has what they had; who wasn't in it before starts with their own set, and who
     * is missing can still come back later.
     *
     * @param crossed they come straight from the layer before
     * @return how many are in
     */
    int reopen(RunSave save, boolean crossed, List<ServerPlayer> players, java.util.function.Function<ServerPlayer, List<ItemStack>> kit) {
        save.players().forEach((id, tag) -> {
            try {
                PackTag pack = PackTag.fromTag(tag);
                away.put(id, new Away(pack.pack(), pack.ghost(), hub, spot(tag), Set.of(), revivals, NOT_HERE_YET));
            } catch (RuntimeException e) {
                com.killclaude.KillClaude.LOGGER.error("[save] the pack of {} could not be read", id, e);
            }
        });
        int drafts = progress.drafts;
        for (ServerPlayer player : players) {
            Away had = away.remove(player.getUUID());
            if (had != null) comeBack(player, had, crossed);
            else if (join(player, kit.apply(player)) && progress.bigChestOpen) bigChestFor(player);
        }
        List<ServerPlayer> party = party();
        progress.drafts = party.size() == 1 ? drafts : 0;
        if (party.isEmpty()) return 0;
        // Ghosts wait for a boss or a finished branch, which nobody here could get to.
        if (party.stream().allMatch(p -> ghosts.contains(p.getUUID()))) {
            for (ServerPlayer player : party) stand(player);
        }
        handOutWools(party.get(0));
        if (!progress.placed.isEmpty()) ambush();
        sites.values().forEach(site -> site.loot().partyIsBack());
        return party.size();
    }

    // ---- What others hear -----------------------------------------------------------------------

    /** Lets everyone know who listens ({@link RunEvents}). Nothing is told of what happens after the end. */
    public void tell(RunEvent event) {
        if (overTold) return;
        overTold = event instanceof RunEvent.Over;
        RunEvents.tell(this, event);
    }

    /** Call it before the loot goes into an inventory, which empties the stacks. */
    public void tellGot(ServerPlayer player, RunEvent.Source source, String spot, int price, List<ItemStack> loot) {
        tell(new RunEvent.Got(player.getUUID(), placeOf(player), source, spot, price, loot.stream().filter(stack -> !stack.isEmpty()).map(RunEvent.Thing::of).toList()));
    }

    /** The branch a player is in, or the map's id for the main area. */
    public String placeOf(ServerPlayer player) {
        LiveSite site = where.getOrDefault(player.getUUID(), hub);
        return site == hub && building != null ? building : site.site.id;
    }

    private void puts(ServerPlayer player, LiveSite site) {
        where.put(player.getUUID(), site);
        tellPlace(player);
    }

    private void tellPlace(ServerPlayer player) {
        String place = placeOf(player);
        if (!place.equals(places.put(player.getUUID(), place))) tell(new RunEvent.Entered(player.getUUID(), place));
    }

    // ---- What levels ask ------------------------------------------------------------------------

    /** Of this run and no other, also after leaving it and coming back. */
    public UUID id() {
        return progress.run;
    }

    /** What this layer is drawn from. In the first one it is the run's own. */
    public long seed() {
        return seed;
    }

    /** The one players see and type in. */
    public long runSeed() {
        return choices.runSeed();
    }

    /** Which layer of the run this is, from 1. The ending counts as part of the last one. */
    public int layer() {
        return choices.depth();
    }

    /** No other layer comes after this one, only the ending. False in the ending itself. */
    public boolean lastLayer() {
        return choices.lastLayer();
    }

    /** This is a stage of the ending and not a layer ({@link Layer#stage}). */
    public boolean stage() {
        return world().stage();
    }

    /** From the moment he runs ahead through the portal home until he climbs out of the mech: no face, no director (docs/STORY.md §2). */
    public boolean claudeGone() {
        return claudeGone != null ? claudeGone : stage();
    }

    public void claudeGone(boolean gone) {
        claudeGone = gone;
    }

    /** The final bosses this run has beaten, by id and in that order. */
    public List<String> beaten() {
        return List.copyOf(progress.beaten);
    }

    /** What this layer is. */
    public Layer world() {
        return choices.world();
    }

    /** The level that is the main area. A layer can have several ({@link Layer#maps}); for its name and for what counts over many runs, use {@link #world}. */
    public String map() {
        return choices.map();
    }

    public Pacer pacer() {
        return pacer;
    }

    /** What has happened at the spots of the levels. A level has its own part of it: {@link LiveSite#facts}. */
    public Facts facts() {
        return facts;
    }

    public LiveSite hub() {
        return hub;
    }

    public Collection<LiveSite> sites() {
        return sites.values();
    }

    public Map<String, String> dealt() {
        return dealt;
    }

    public @Nullable String wingAt(String slot) {
        return dealt.get(slot);
    }

    public boolean livePoi(String id) {
        return livePois.contains(id);
    }

    public BlockState woolBlock(String wing) {
        return Wings.get(wing).wool().defaultBlockState();
    }

    /** Whether the difficulty's clock is ticking: somebody is up and in the main area. */
    boolean clockRunning() {
        return building == null && !stage() && party().stream().anyMatch(p -> !p.isSpectator() && where.get(p.getUUID()) == hub);
    }

    public Countdowns countdowns() {
        return countdowns;
    }

    public @Nullable String building() {
        return building;
    }

    /** Whether this branch's wool was taken. */
    public boolean isDone(String wing) {
        return progress.isDone(wing);
    }

    /** Picked before the run. */
    public Temperature temperature() {
        return progress.temperature;
    }

    /** Whether this rule is on in this run (docs/MODIFIERS.md). */
    public boolean has(RunModifier modifier) {
        return progress.modifiers.contains(modifier);
    }

    /** The rules that are on, in the order of their list. */
    public Set<RunModifier> modifiers() {
        return java.util.Collections.unmodifiableSet(progress.modifiers);
    }

    /** What an enemy's hit on a player is multiplied by now. */
    public double hits() {
        return progress.temperature.hits * Economy.hits(difficulty());
    }

    /** Branches finished in the whole run, on every layer. */
    public int branchesDone() {
        return progress.branches;
    }

    /** From 1 up: a step for each finished branch, plus a clock that stands still while the party is in one, times the layers (GAME_DESIGN §3). */
    public double difficulty() {
        return Economy.difficulty(progress.temperature.pace, layer(), progress.branches, progress.clock);
    }

    /** How often the layer's final fight was made harder at a mountain shrine. */
    public int mountains() {
        return progress.mountains;
    }

    /** @return false if the final fight has begun and it is too late */
    public boolean raiseMountain() {
        if (examStarted) return false;
        progress.mountains++;
        tell(new RunEvent.MountainRaised(progress.mountains));
        party().forEach(p -> title(p, Component.translatable("killclaude.loot.mountain"), Component.translatable("killclaude.loot.mountain.sub")));
        return true;
    }

    public boolean hadFirstChest(ServerPlayer player) {
        return progress.bought.contains(player.getUUID());
    }

    /** @return true the first time a player opens a weapon chest */
    public boolean firstChest(ServerPlayer player) {
        return progress.bought.add(player.getUUID());
    }

    /** Tokens for everyone in the party, ghosts and those who dropped out too. */
    public void pay(RunEvent.Pay reason, int tokens, Component why) {
        tell(new RunEvent.Paid(reason, tokens));
        away.replaceAll((id, gone) -> gone.paid(tokens + com.killclaude.ranch.food.Meals.moreAway(id, id(), tokens)));
        for (ServerPlayer player : party()) {
            Tokens.add(player, tokens);
            player.sendSystemMessage(Component.translatable("killclaude.loot.pay", tokens, why).withStyle(ChatFormatting.GOLD));
            player.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.6f, 0.8f);
        }
    }

    /** Playtest shortcuts, from the playground's Loot run console. */
    public enum Trial { NONE, LOOT, FINALE, WOOL, LIFT, SHOP, LOCALS, MOVES, MONUMENT }

    void trial(Trial trial) {
        if (trial == Trial.MOVES) {
            for (ServerPlayer player : party()) for (com.killclaude.combat.Move move : com.killclaude.combat.Move.values()) {
                player.getInventory().placeItemBackInInventory(new net.minecraft.world.item.ItemStack(com.killclaude.items.ItemModule.item(com.killclaude.items.Passive.of(move))));
            }
        } else if (trial == Trial.LOOT) {
            party().forEach(p -> Tokens.add(p, 400));
            hub.site.shrines.stream().filter(s -> s.kind() == Site.ShrineKind.COMBAT).findFirst().ifPresent(shrine -> {
                Vec3 at = hub.site.world(shrine.spawns().stream().filter(s -> s.mode() == Site.Mode.GROUND).findFirst().orElseThrow().pos());
                for (ServerPlayer player : party()) {
                    hub.forgetGround(player, at);
                    teleport(player, at, player.getYRot());
                }
            });
        } else if (trial == Trial.FINALE) {
            hub.skip("ambush");
            // A map still being built may have no branches yet.
            List<String> wings = new ArrayList<>(dealt.values());
            while (wings.size() < WOOLS_NEEDED) wings.add("trial_" + wings.size());
            woolsIn(wings.subList(0, WOOLS_NEEDED));
            toBell();
        } else if (trial == Trial.WOOL) {
            skipToWool();
        } else if (trial == Trial.MONUMENT) {
            toMonument();
        } else if (trial == Trial.SHOP) {
            party().forEach(p -> Tokens.add(p, 100));
            hub.site.clerks.stream().filter(c -> c.trade() == Site.Trade.SHOP).findFirst().ifPresent(clerk -> {
                // Far enough off to be waved in.
                Vec3 at = hub.site.world(Vec3.atBottomCenterOf(clerk.pos().relative(clerk.faces(), 13)));
                for (ServerPlayer player : party()) {
                    hub.forgetGround(player, at);
                    teleport(player, at, clerk.faces().getOpposite().toYRot());
                }
            });
        } else if (trial == Trial.LOCALS) {
            party().forEach(p -> Tokens.add(p, 100));
            hub.site.locals.stream().filter(Site.Local::keeper).findFirst().ifPresent(keeper -> {
                // At the edge of their roof, one step down from where they stand.
                Direction out = Direction.fromYRot(keeper.yaw());
                Vec3 at = hub.site.world(Vec3.atBottomCenterOf(keeper.pos().below().relative(out, 6)));
                for (ServerPlayer player : party()) {
                    hub.forgetGround(player, at);
                    teleport(player, at, out.getOpposite().toYRot());
                }
            });
        } else if (trial == Trial.LIFT && !hub.site.lifts.isEmpty()) {
            // Behind the lower wheel, looking up the line.
            Lift lift = hub.site.lifts.get(0);
            Vec3 at = hub.site.world(lift.low().subtract(lift.along().scale(4)).subtract(0, Lift.ROPE, 0));
            for (ServerPlayer player : party()) {
                hub.forgetGround(player, at);
                teleport(player, at, (float) Math.toDegrees(Math.atan2(-lift.along().x, lift.along().z)));
            }
        }
    }

    /** As if the wools of these branches had been placed. */
    private void woolsIn(List<String> wings) {
        for (int i = 0; i < wings.size(); i++) {
            progress.placed.put(i, wings.get(i));
        }
        showPlaced(hub);
    }

    /** The monument and all that hangs on it, as it is with the wools that are in. */
    public void showPlaced(LiveSite live) {
        int count = 0;
        for (Map.Entry<Integer, String> wool : progress.placed.entrySet()) {
            count++;
            if (live.site.dial != null && !wool.getValue().startsWith("trial_")) PlaceShow.skip(live, wool.getValue(), live.site.dial, wool.getKey(), count);
            if (live.site.onWool != null) live.site.onWool.accept(live, count);
        }
    }

    /** Before the monument with every wool of this map won, to place them by hand. Nothing answers the first one. */
    private void toMonument() {
        if (hub.site.monument.size() < 2) return;
        hub.skip("ambush");
        ServerPlayer first = party().get(0);
        for (String wing : dealt.values()) {
            progress.held.add(wing);
            handOver(wing, first);
        }
        Vec3 at = hub.site.world(Vec3.atBottomCenterOf(hub.site.monument.get(1).offset(0, -1, 9)));
        for (ServerPlayer player : party()) {
            hub.forgetGround(player, at);
            teleport(player, at, 180);
        }
    }

    /** Everyone to the bell of the last fight, where the level has one. */
    private void toBell() {
        if (hub.site.examBell == null) return;
        Vec3 at = hub.site.world(Vec3.atBottomCenterOf(hub.site.examBell).with(net.minecraft.core.Direction.Axis.Y, hub.site.examTrigger.minY).add(0, 0, 4));
        for (ServerPlayer player : party()) {
            hub.forgetGround(player, at);
            teleport(player, at, 180);
        }
    }

    public @Nullable LiveSite siteOf(ServerPlayer player) {
        return player.level() == level ? where.get(player.getUUID()) : null;
    }

    public List<ServerPlayer> party() {
        List<ServerPlayer> out = new ArrayList<>();
        for (UUID id : party) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
            if (player != null && player.level() == level) out.add(player);
        }
        return out;
    }

    /** Whoever sees what happens to the party: the party itself, and those who only watch. Never for counting or giving. */
    public List<ServerPlayer> audience() {
        List<ServerPlayer> out = new ArrayList<>(party());
        out.addAll(Watchers.of(level.getServer()));
        return out;
    }

    public boolean has(ServerPlayer player) {
        return party.contains(player.getUUID());
    }

    public Vec3 entryOf(LiveSite site) {
        Site.Arrival in = site.site.arrivals.get("in");
        return site.site.world(in.pos());
    }

    public void teleport(ServerPlayer player, Vec3 to, float yaw) {
        player.stopRiding();
        player.teleportTo(level, to.x, to.y, to.z, Set.of(), yaw, player.getXRot());
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
        player.resetFallDistance();
        for (LiveSite site : sites.values()) site.someoneMoved();
    }

    /** One of Claude's written lines. */
    public void say(Component text) {
        written(Says.written(text));
    }

    /** Help with what they are in the middle of. */
    public void tip(Component text) {
        written(Says.tip(text));
    }

    private void written(Says says) {
        say(says);
        if (hears != null) hears.accept(says);
    }

    /** Whoever wants to know of every written line, so as not to talk over it. */
    public void hears(@Nullable Consumer<Says> listener) {
        hears = listener;
    }

    /** To everybody: in the box by his face, and in the chat. */
    public void say(Says says) {
        SayPayload payload = SayPayload.of(says);
        Component line = Says.chat(says.text(), says.copy());
        audience().forEach(p -> {
            KcNetwork.sendToPlayer(p, payload);
            p.sendSystemMessage(line);
        });
        // Whoever has got into him speaks with his face.
        WalkingClaude claude = WalkingClaude.of(this);
        if (claude != null) claude.talking(40 + says.text().getString().length(), WalkingClaude.Face.valueOf((says.copy() ? Says.Face.SMUG : says.face()).name()));
    }

    public void title(ServerPlayer player, Component title, @Nullable Component sub) {
        player.connection.send(new ClientboundSetTitlesAnimationPacket(8, 45, 15));
        player.connection.send(new ClientboundSetSubtitleTextPacket(sub == null ? Component.empty() : sub));
        player.connection.send(new ClientboundSetTitleTextPacket(title));
    }

    // ---- Joining and moving ---------------------------------------------------------------------

    boolean join(ServerPlayer player, List<ItemStack> kit) {
        Site.Arrival in = hub.site.arrivals.get("in");
        // Each a place of their own, so a party does not start inside one another.
        Vec3 at = hub.site.world(ArrivalSpots.of(hub.site, in, party.size()));
        if (ArenaSession.enter(player, kit, level, at, in.yaw()) != ArenaSession.EnterResult.ENTERED) return false;
        RunItems.reset(player);
        party.add(player.getUUID());
        topUp(player);
        tell(new RunEvent.Arrived(player.getUUID(), false, false));
        puts(player, hub);
        hub.forgetGround(player, at);
        progress.drafts = party.size() == 1 ? 1 : 0;
        ground.giveBack(player);
        title(player, world().title(), world().subtitle());
        return true;
    }

    /** A Stop Button at the start of each layer for whoever has none, once a layer (docs/UTILITIES.md §3). */
    private void topUp(ServerPlayer player) {
        if (progress.supplied.add(player.getUUID())) StopButtonItem.topUp(player);
    }

    /** For somebody who should have been there from the start: with their own set, beside whoever is standing. */
    boolean joinLate(ServerPlayer player, List<ItemStack> kit) {
        ServerPlayer standing = party().stream().filter(p -> !p.isSpectator()).findFirst().orElse(null);
        if (!join(player, kit)) return false;
        if (progress.bigChestOpen) bigChestFor(player);
        // While the others are still at the way in, the place they were given there is beside them already.
        if (standing != null && (where.get(standing.getUUID()) != hub || standing.position().distanceTo(entryOf(hub)) > 8)) {
            LiveSite site = where.get(standing.getUUID());
            Vec3 spot = footing(site, standing);
            puts(player, site);
            site.forgetGround(player, spot);
            teleport(player, spot, standing.getYRot());
        }
        return true;
    }

    /** The branch that practice asks for, without the place in it. */
    static String branchOf(String wanted) {
        String wing = wanted.startsWith(BRANCH) ? wanted.substring(BRANCH.length()) : wanted;
        return wing.contains(PART) ? wing.substring(0, wing.indexOf(PART)) : wing;
    }

    /** Straight to a branch's boss, holding what that needs. */
    void practise(String wing) {
        if (wing.equals(WON) || wing.equals(KEEPER_PREVIEW)) {
            practiseWin(wing.equals(KEEPER_PREVIEW));
            return;
        }
        if (wing.startsWith(FINALE)) {
            // Branches, and maybe the final boss that is wanted.
            List<String> parts = new ArrayList<>(List.of(wing.substring(FINALE.length()).split("/")));
            for (FinalBoss each : FinalBosses.all()) if (parts.remove(each.id())) practisedFinal = each;
            practiseFinale(parts);
            return;
        }
        if (wing.startsWith(PLACE)) {
            String[] parts = wing.substring(PLACE.length()).split("\\+");
            Site.Arrival place = hub.site.arrivals.get(parts[0]);
            if (place == null) return;
            for (ServerPlayer player : party()) {
                Vec3 spot = hub.site.world(place.pos());
                hub.forgetGround(player, spot);
                teleport(player, spot, place.yaw());
            }
            // Once they have looked round, as if that many wools had just been placed.
            if (parts.length > 1) hub.after(PLACE_WAITS, () -> woolsIn(dealt.values().stream().limit(Integer.parseInt(parts[1])).toList()));
            return;
        }
        boolean whole = wing.startsWith(BRANCH);
        // A place inside a branch, or one round of its boss.
        String part = wing.contains(PART) ? wing.substring(wing.indexOf(PART) + 1) : "";
        wing = branchOf(wing);
        LiveSite site = sites.getOrDefault(wing, hub);
        // The buildings share the hub, so each has a spot of its own there.
        Site.Arrival at = whole && !part.isEmpty() ? site.site.arrivals.get(part) : site.site.arrivals.get((whole ? "in" : "boss") + (site == hub ? "_" + wing : ""));
        if (at == null) return;
        progress.wingsEntered = true;
        if (!whole && !part.isEmpty()) site.memory().put("practise_round", Integer.parseInt(part));
        if (!whole || !part.isEmpty()) {
            site.memory().put("practise", wing);
            Site.Loan loan = site.site.tools.get(wing);
            if (loan != null) site.facts().mark("progress", loan.fact());
        }
        for (ServerPlayer player : party()) {
            if (!whole) site.site.bosses.values().forEach(boss -> boss.ready().accept(player));
            Vec3 spot = site.site.world(at.pos());
            puts(player, site);
            site.forgetGround(player, spot);
            teleport(player, spot, at.yaw());
        }
        if (whole && part.isEmpty()) for (ServerPlayer player : audience()) announce(player, Wings.get(wing));
    }

    /** The way down to the last fight, and then nobody is there. */
    private void practiseWin(boolean previewKeeper) {
        progress.wingsEntered = true;
        hub.skip("ambush");
        toBell();
        examStarted = true;
        if (hub.site.onExamStart != null) hub.site.onExamStart.accept(hub);
        hub.after(hub.site.examDelay + 40, () -> {
            // The skipped boss would already have let its Keeper out before the win.
            findKeeper();
            if (previewKeeper && keeper != null) {
                // The bell can be outside speech range. Watch from the floor facing the Keeper.
                Vec3 spot = keeper.position().add(0, 0.1, 7);
                for (ServerPlayer player : party()) {
                    hub.forgetGround(player, spot);
                    player.setXRot(0);
                    teleport(player, spot, 180);
                }
            }
            examWon(hub);
        });
    }

    /** Straight to the layer's last fight, as if these branches were done. */
    private void practiseFinale(List<String> branches) {
        progress.wingsEntered = true;
        hub.skip("ambush");
        woolsIn(branches);
        if (hub.site.examBell != null) {
            toBell();
            return;
        }
        Vec3 spot = hub.site.world(java.util.Objects.requireNonNull(hub.site.examFloor).centre().add(0, 0.1, -13));
        for (ServerPlayer player : party()) {
            hub.forgetGround(player, spot);
            teleport(player, spot, 0);
        }
    }

    /** Takes players through a gate, or back out of a wing. */
    public void travel(LiveSite from, String to, List<ServerPlayer> players) {
        LiveSite site;
        String arrival;
        Wings.Wing wing = null;
        if (to.startsWith("wing:")) {
            wing = Wings.get(dealt.get(to.substring(5)));
            site = sites.get(wing.id());
            arrival = "in";
        } else if (to.equals("back")) {
            site = hub;
            String slot = dealt.entrySet().stream().filter(e -> e.getValue().equals(from.site.id)).map(Map.Entry::getKey).findFirst().orElse(null);
            arrival = slot == null ? "in" : "gate_" + slot;
        } else {
            site = from;
            arrival = to;
        }
        if (wing != null) {
            progress.wingsEntered = true;
            saveNow();
        }
        arrive(site, arrival, players);
        if (wing != null) for (ServerPlayer player : players.size() == party().size() ? audience() : players) announce(player, wing);
    }

    private void announce(ServerPlayer player, Wings.Wing wing) {
        title(player, wing.title(), Component.translatable("killclaude.wing." + wing.id() + ".sub"));
    }

    /** The whole party into a branch that stands on the map. */
    public void enterBuilding(String wing) {
        progress.wingsEntered = true;
        saveNow();
        building = wing;
        List<ServerPlayer> all = party();
        arrive(hub, "in_" + wing, all);
        audience().forEach(player -> announce(player, Wings.get(wing)));
    }

    /** The whole party out of it again, with the branch not done. */
    public void leaveBuilding() {
        String wing = building;
        building = null;
        arrive(hub, "gate_" + wing, party());
    }

    /** Everyone this is true for comes to the side of a player. Ghosts follow by themselves. */
    public void bring(LiveSite site, ServerPlayer to, java.util.function.Predicate<ServerPlayer> who) {
        Vec3 spot = footing(site, to);
        for (ServerPlayer player : party()) {
            if (player == to || player.isSpectator() || !who.test(player)) continue;
            puts(player, site);
            site.forgetGround(player, spot);
            teleport(player, spot, to.getYRot());
        }
    }

    /** Puts these players at one of a level's arrivals. */
    public void arrive(LiveSite site, String arrival, List<ServerPlayer> players) {
        Site.Arrival at = site.site.arrivals.get(arrival);
        if (at == null) throw new IllegalStateException(site.site.id + " has no arrival " + arrival);
        int i = 0;
        for (ServerPlayer player : players) {
            // Two blocks apart where there is room, so a party does not arrive inside one another.
            Vec3 spot = site.site.world(ArrivalSpots.of(site.site, at, i++));
            level.playSound(null, player.blockPosition(), SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 0.8f, 0.6f);
            puts(player, site);
            site.forgetGround(player, spot);
            teleport(player, spot, at.yaw());
        }
    }

    // ---- Wool, big chest ------------------------------------------------------------------------

    public boolean takeWool(LiveSite site, String wing, ServerPlayer player) {
        if (progress.isDone(wing) || !dealt.containsValue(wing) || player.isSpectator()) return true;
        progress.held.add(wing);
        progress.branches++;
        tell(new RunEvent.WoolTaken(wing, player.getUUID()));
        // Nobody goes back for an enemy they left in an earlier room: with the wool in hand the way out is open.
        if (site != hub) site.callOff();
        else if (site.site.buildings.containsKey(wing)) site.callOff(site.site.buildings.get(wing).inside());
        if (wing.equals(building)) {
            building = null;
            party().forEach(this::tellPlace);
        }
        if (hub.site.buildings.containsKey(wing)) hub.openDoor("gate_" + wing);
        reviveAll();
        // Less what its boss paid already.
        int wool = Economy.wool(site.site, wing, layer()) - site.facts().count(BOUNTY, wing);
        if (wool > 0) pay(RunEvent.Pay.BRANCH, wool, Component.translatable("killclaude.wool", Wings.get(wing).title()));
        site.set(site.site.wools.get(wing), Blocks.AIR.defaultBlockState());
        Site.Stand stand = site.site.stands.get(wing);
        if (stand != null) {
            site.play(new TakeShow(site, wing, stand, player, () -> handOver(wing, player)));
        } else {
            branchPassed(Wings.get(wing));
            handOver(wing, player);
        }
        return true;
    }

    /** The wool is in a hand: a line at the top of the screen (client/hud/Passed), no title. What to do with it is the goal line's to say. */
    public void branchPassed(Wings.Wing wing) {
        audience().forEach(p -> KcNetwork.sendToPlayer(p, new RunScreenPayload(RunScreenPayload.Kind.PASSED, wing.color(), wing.title(), List.of())));
    }

    /**
     * The wool itself, into the off hand of whoever took it or, if that hand is full or they have left, of someone else. With no free
     * hand it waits: what counts is that the party took it, and it shows up as soon as a hand is empty. Not once it is on the monument.
     */
    private void handOver(String wing, @Nullable ServerPlayer taker) {
        if (!progress.held.contains(wing)) return;
        Item wool = Wings.get(wing).wool().asItem();
        List<ServerPlayer> all = party();
        if (all.stream().anyMatch(p -> p.getInventory().contains(stack -> stack.is(wool)))) return;
        List<ServerPlayer> order = new ArrayList<>(all);
        if (taker != null && order.remove(taker) && !taker.hasDisconnected()) order.addFirst(taker);
        ServerPlayer to = order.stream().filter(p -> !PackRules.isWool(p.getOffhandItem())).findFirst().orElse(null);
        if (to == null) return;
        ItemStack stack = new ItemStack(wool);
        stack.set(DataComponents.ITEM_NAME, Component.translatable("killclaude.wool", Wings.get(wing).title()));
        // Whatever got into that hand before the rule goes to the pack.
        ItemStack was = to.getOffhandItem();
        to.getInventory().setItem(Inventory.SLOT_OFFHAND, stack);
        if (!was.isEmpty()) PackRules.give(to, was);
        level.playSound(null, to.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.8f, 0.8f);
        level.playSound(null, to.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.5f, 1.4f);
    }

    /** Every wool the party has won and nobody carries, to whoever has a hand free. */
    private void handOutWools(@Nullable ServerPlayer first) {
        for (String wing : List.copyOf(progress.held)) handOver(wing, first);
    }

    /** For looking at the wools without playing for them: to the first sealed wing's stand, with the other wools in hand. */
    private void skipToWool() {
        LiveSite site = sites.values().stream().filter(s -> s != hub && !s.site.stands.isEmpty()).findFirst().orElse(null);
        if (site == null) return;
        ServerPlayer first = party().get(0);
        for (String wing : dealt.values()) {
            if (wing.equals(site.site.id)) continue;
            progress.held.add(wing);
            handOver(wing, first);
        }
        Site.Stand stand = site.site.stands.get(site.site.id);
        Vec3 at = site.site.world(Vec3.atBottomCenterOf(stand.wool().below().relative(stand.front(), 4)));
        for (ServerPlayer player : party()) {
            puts(player, site);
            site.forgetGround(player, at);
            teleport(player, at, stand.front().getOpposite().toYRot());
        }
    }

    /** As if this branch's wool had just been won. For tests. */
    void hold(String wing) {
        progress.held.add(wing);
    }

    /** A wool was won and isn't on the monument yet. */
    public boolean carriesWool() {
        return !progress.held.isEmpty();
    }

    /** What counts is that the party took it, not who carries the item: a lost wool can never end a run. */
    public boolean placeWool(LiveSite site, int slot, ServerPlayer player) {
        if (progress.placed.containsKey(slot) || player.isSpectator()) return true;
        if (progress.held.isEmpty()) {
            player.displayClientMessage(Component.translatable("killclaude.monument.empty"), true);
            return true;
        }
        String wing = progress.held.iterator().next();
        for (String id : progress.held) if (player.getOffhandItem().is(Wings.get(id).wool().asItem()) || player.getMainHandItem().is(Wings.get(id).wool().asItem())) wing = id;
        progress.held.remove(wing);
        progress.placed.put(slot, wing);
        for (ServerPlayer p : party()) removeWool(p.getInventory(), wing);
        // The next one was waiting for a free hand.
        handOutWools(player);
        int count = progress.placed.size();
        tell(new RunEvent.WoolPlaced(wing, count, player.getUUID()));
        site.play(new PlaceShow(site, wing, site.site.dial, slot, count, player));
        // Where a bell starts the last fight, Claude has to say so: nothing opens by itself there.
        say(Component.translatable("killclaude.run.wool" + Math.min(3, count) + (site.site.examBell == null ? "" : ".bell")));
        if (site.site.onWool != null) site.site.onWool.accept(site, count);
        ambush();
        return true;
    }

    /** The first wool on the monument calls something, where the level has an ambush. Also if the run was left before it was won. */
    private void ambush() {
        if (hub.site.fights.stream().anyMatch(fight -> fight.id().equals("ambush"))) hub.after(60, () -> hub.start("ambush"));
    }

    private static void removeWool(Inventory inventory, String wing) {
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (inventory.getItem(i).is(Wings.get(wing).wool().asItem())) inventory.setItem(i, ItemStack.EMPTY);
        }
    }

    /** Opens it for everyone in the party, each with things of their own to choose from. @return false if it already is */
    public boolean openBigChest() {
        if (progress.bigChestOpen) return false;
        progress.bigChestOpen = true;
        party().forEach(this::bigChestFor);
        return true;
    }

    private void bigChestFor(ServerPlayer player) {
        if (!progress.hadBigChest.add(player.getUUID())) return;
        hub.loot().big(player, LootRolls.roll(player, LootRolls.Source.BIG_CHEST, 1, seed ^ player.getUUID().getLeastSignificantBits()));
    }

    public boolean bigChestOpen() {
        return progress.bigChestOpen;
    }

    /** In a place's facts: what the bosses of a branch have paid so far, so that its wool pays the rest and no more. */
    private static final String BOUNTY = "bounty";

    /**
     * A boss of a branch is down: it pays its bounty at once, most of what the end of the branch is worth (docs/LOOT.md, "Income").
     * Where a branch has two, each pays half. A boss fought again in a branch that is done pays nothing.
     */
    public void bossDown(LiveSite site, Site.Fight fight) {
        String wing = Economy.branchOf(site.site, fight);
        if (wing == null || stage() || progress.isDone(wing) || !dealt.containsValue(wing)) return;
        long bosses = site.site.fights.stream().filter(other -> wing.equals(Economy.branchOf(site.site, other))).count();
        int bounty = (int) (Economy.bounty(site.site, wing, layer()) / Math.max(1, bosses));
        if (bounty <= 0) return;
        site.facts().add(BOUNTY, wing, bounty);
        pay(RunEvent.Pay.BOSS, bounty, Component.translatable("killclaude.loot.bounty"));
        for (ServerPlayer player : site.playersHere()) {
            level.sendParticles(player, net.minecraft.core.particles.ParticleTypes.WAX_ON, true, player.getX(), player.getY() + 1, player.getZ(), 24, 0.6, 0.8, 0.6, 0.2);
            player.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7f, 1.6f);
        }
    }

    /** Whether this branch is done: its wool is in somebody's hands or on the monument. */
    public boolean woolTaken(String wing) {
        return progress.isDone(wing);
    }

    public boolean finaleStarted() {
        return examStarted;
    }

    public int woolsPlaced() {
        return progress.placed.size();
    }

    // ---- Rooms, deaths, the exam ----------------------------------------------------------------

    /** @param branch whether it was in one, also in one that stands on the map */
    public void roomCleared(boolean branch, List<ServerPlayer> here) {
        progress.rooms++;
        // A stage of the ending says for itself what was won.
        if (stage()) return;
        if (branch) pay(RunEvent.Pay.ROOM, Economy.pay(Economy.ROOM_PAY, layer()), Component.translatable("killclaude.run.clear"));
        RoomClear.fire(here);
        here.forEach(p -> p.displayClientMessage(Component.translatable("killclaude.run.clear"), true));
        here.forEach(p -> level.playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.5f, 1.3f));
    }

    /** The dead stand up again beside the living: when a branch's boss begins, when the branch is done, and after the last fight. */
    public void reviveAll() {
        revivals++;
        fellInMain.clear();
        revive(p -> true);
    }

    /** Whether a ghost could be stood up by {@link #raise}: never in the finale. */
    public boolean canRaise(ServerPlayer by) {
        return has(by) && !stage() && !examStarted && party().stream().anyMatch(this::raisable);
    }

    private boolean raisable(ServerPlayer player) {
        return player.isSpectator() && ghosts.contains(player.getUUID()) && !benched.containsKey(player.getUUID());
    }

    /**
     * The Sprout Subagent: the ghost nearest to a spot stands up there, where {@code by} is, with half health.
     *
     * @return who, or null if there is none
     */
    public @Nullable ServerPlayer raise(ServerPlayer by, Vec3 at) {
        if (!canRaise(by)) return null;
        ServerPlayer ghost = party().stream().filter(this::raisable).min(java.util.Comparator.comparingDouble(p -> p.position().distanceToSqr(at))).orElseThrow();
        LiveSite site = where.getOrDefault(by.getUUID(), hub);
        puts(ghost, site);
        site.forgetGround(ghost, at);
        teleport(ghost, at, by.getYRot());
        stand(ghost);
        fellInMain.remove(ghost.getUUID());
        return ghost;
    }

    private void revive(java.util.function.Predicate<ServerPlayer> who) {
        List<ServerPlayer> all = party();
        ServerPlayer standing = all.stream().filter(p -> !p.isSpectator()).findFirst().orElse(null);
        for (ServerPlayer player : all) {
            if (!player.isSpectator() || standing == null || !who.test(player)) continue;
            LiveSite site = where.get(standing.getUUID());
            puts(player, site);
            site.forgetGround(player, standing.position());
            teleport(player, standing.position(), standing.getYRot());
            stand(player);
        }
    }

    private void stand(ServerPlayer player) {
        ghosts.remove(player.getUUID());
        player.setGameMode(GameType.ADVENTURE);
        player.setHealth(player.getMaxHealth() * 0.5f);
        tell(new RunEvent.Up(player.getUUID(), placeOf(player)));
    }

    /** What to tell somebody about their death: whoever did it, else how. Null where there is nothing worth saying. */
    public static @Nullable Component killedBy(ServerPlayer player, DamageSource source) {
        net.minecraft.world.entity.Entity by = source.getEntity();
        if (by != null && by != player) return Component.translatable("killclaude.run.killed.by", by.getDisplayName());
        String how = source.is(DamageTypeTags.IS_FALL) ? "fall" : source.is(DamageTypeTags.IS_FIRE) ? "fire"
                : source.is(DamageTypeTags.IS_DROWNING) ? "drown" : source.is(DamageTypeTags.IS_EXPLOSION) ? "explosion"
                : source.is(DamageTypeTags.IS_FREEZING) ? "cold" : source.is(DamageTypes.FELL_OUT_OF_WORLD) ? "void" : null;
        return how == null ? null : Component.translatable("killclaude.run.killed." + how);
    }

    /** Lethal damage. The caller has already cancelled the death. */
    void down(ServerPlayer player, DamageSource source) {
        player.setHealth(1);
        player.removeAllEffects();
        player.clearFire();
        if (outcome != null && !keeperWaits) return;
        if (progress.drafts > 0) {
            progress.drafts--;
            player.setHealth(player.getMaxHealth() * 0.5f);
            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 60, 4));
            level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, player.getX(), player.getY() + 1, player.getZ(), 60, 0.4, 0.8, 0.4, 0.3);
            tell(new RunEvent.Spared(player.getUUID(), placeOf(player)));
            title(player, Component.translatable("killclaude.run.draft"), Component.translatable("killclaude.run.draft.sub"));
            return;
        }
        ghosts.add(player.getUUID());
        Component killer = killedBy(player, source);
        if (killer != null) killers.put(player.getUUID(), killer);
        else killers.remove(player.getUUID());
        tell(new RunEvent.Down(player.getUUID(), placeOf(player)));
        // In the ending they wait until it calls reviveAll.
        if (where.get(player.getUUID()) == hub && building == null && !stage()) {
            fellInMain.add(player.getUUID());
            quietSince = progress.ticks;
        }
        player.setGameMode(GameType.SPECTATOR);
        player.setHealth(player.getMaxHealth());
        audience().forEach(p -> p.sendSystemMessage(Component.translatable(fellInMain.contains(player.getUUID()) ? "killclaude.run.downed.main" : stage() ? "killclaude.run.downed.stage" : "killclaude.run.downed", player.getDisplayName())));
        if (nobodyLeft()) finish(Outcome.WIPED);
        else KcNetwork.sendToPlayer(player, new RunScreenPayload(RunScreenPayload.Kind.DOWN, 0, Component.translatable("killclaude.run.ghost"),
                List.of(Component.translatable(fellInMain.contains(player.getUUID()) ? "killclaude.run.ghost.main" : ghostWaits()))));
    }

    private String ghostWaits() {
        return stage() ? "killclaude.run.ghost.stage" : "killclaude.run.ghost.sub";
    }

    /** Only ghosts, and nobody on the way back who could still save them. */
    private boolean nobodyLeft() {
        return party().stream().allMatch(p -> p.isSpectator() && ghosts.contains(p.getUUID()))
                && away.values().stream().allMatch(gone -> gone.ghost() || gone.since() == NOT_HERE_YET || progress.ticks - gone.since() > WAIT_FOR_THE_LIVING);
    }

    /** Dying ends a run, a lost connection doesn't: ghosts whose last living friend is gone go back to before the branch together. */
    private void nobodyCame() {
        goingBack = onlyGhosts && saving.exists();
        finish(goingBack ? Outcome.LEFT : Outcome.WIPED);
    }

    /** A real run, which is kept until it is over. Practice and the playground's shortcuts are not. */
    public boolean counts() {
        return saving.keeps();
    }

    /** Everyone who dropped out, or has not come back since the run was left, and still can. */
    public Set<UUID> away() {
        return Set.copyOf(away.keySet());
    }

    /** Whether there is a save to come back to. */
    public boolean kept() {
        return saving.exists();
    }

    boolean goingBack() {
        return goingBack;
    }

    /** In the main area there is no boss to wait for: whoever went down there is back once nothing has fought for a while. */
    private void quiet() {
        if (hub.fighting() || building != null || examStarted && !keeperWaits || !clockRunning()) quietSince = progress.ticks;
        if (fellInMain.isEmpty() || progress.ticks - quietSince < QUIET) return;
        revive(p -> fellInMain.contains(p.getUUID()));
        fellInMain.removeIf(id -> !ghosts.contains(id) && !away.containsKey(id));
    }

    /** The fight they left is over, so they play on with the health they had. */
    private void unbench() {
        for (var entry : List.copyOf(benched.entrySet())) {
            Benched bench = entry.getValue();
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(entry.getKey());
            if (player == null || !has(player) || bench.fights().stream().anyMatch(bench.site()::fighting)) continue;
            benched.remove(entry.getKey());
            if (!player.isSpectator()) continue;
            revive(p -> p == player);
            if (!player.isSpectator()) player.setHealth(Math.clamp(bench.health(), 1, player.getMaxHealth()));
        }
    }

    /** The last fight has begun, or the ride down to it. */
    public boolean finaleBegan() {
        return examStarted;
    }

    private void tryExam() {
        if (hub.site.examBell == null || rung) startExam();
    }

    /** The bell that starts the last fight, where a level has one. It takes two rings: there is no way back up. */
    public void ringBell(ServerPlayer player) {
        if (examStarted || outcome != null || player.isSpectator()) return;
        if (progress.placed.size() < WOOLS_NEEDED) {
            player.displayClientMessage(Component.translatable("killclaude.finale.locked", progress.placed.size(), WOOLS_NEEDED), true);
        } else if (!progress.held.isEmpty()) {
            player.displayClientMessage(Component.translatable("killclaude.finale.holding"), true);
        } else if (rungAt == 0 || progress.ticks - rungAt > 100) {
            rungAt = progress.ticks;
            party().forEach(p -> p.displayClientMessage(Component.translatable("killclaude.finale.sure"), true));
        } else if (progress.ticks - rungAt > 5) {
            rung = true;
        }
    }

    private void startExam() {
        if (examStarted || progress.placed.size() < WOOLS_NEEDED || hub.site.examTrigger == null) return;
        var box = hub.site.world(hub.site.examTrigger);
        java.util.function.Predicate<ServerPlayer> in = p -> where.get(p.getUUID()) == hub && box.contains(p.position().add(0, 0.1, 0));
        if (rung && party().stream().noneMatch(p -> !p.isSpectator() && in.test(p))) {
            // Rung from outside, or everyone walked off again.
            rung = false;
            countdowns.forget(EXAM);
            party().forEach(p -> p.displayClientMessage(Component.translatable("killclaude.finale.come"), true));
            return;
        }
        ServerPlayer leader = countdowns.tick(EXAM, Gather.Kind.DOOR, in, finalBoss().title(), true);
        if (leader == null) return;
        saveNow();
        bring(hub, leader, in.negate());
        examStarted = true;
        ground.lastFightBegins();
        tell(new RunEvent.FinaleBegan());
        hub.callOff();
        if (hub.site.onExamStart != null) hub.site.onExamStart.accept(hub);
        if (hub.site.examDelay > 0) hub.after(hub.site.examDelay, this::lastFight);
        else lastFight();
        FinalBoss last = finalBoss();
        audience().forEach(p -> title(p, last.title(), Component.translatable("killclaude.boss." + last.entity().getPath() + ".sub")));
    }

    private void lastFight() {
        if (outcome != null) return;
        int living = (int) party().stream().filter(p -> !p.isSpectator()).count();
        Site.Fight fight = new Site.Fight(EXAM, hub.site.examTrigger, List.of(), List.of(), hub.site.examSpawns, 0, BossEntity.ROUNDS, false, null, null);
        FinalBoss last = finalBoss();
        hub.fight(fight, FinalBosses.fight(last, hub, List.copyOf(progress.placed.values()), Math.max(1, living), progress.mountains, Economy.bossHealth(difficulty()), seed ^ 0xE8A3), last.title());
    }

    /** Who waits at the end of this layer. Null in a stage of the ending. */
    public @Nullable FinalBoss finalBoss() {
        return practisedFinal != null ? practisedFinal : choices.boss();
    }

    public void examWon(LiveSite site) {
        if (site.site.onExamWon != null) site.site.onExamWon.accept(site);
        progress.beaten.add(finalBoss().id());
        reviveAll();
        List<RewardShow.Share> shares = new ArrayList<>();
        List<ServerPlayer> party = party();
        for (ServerPlayer p : party) {
            List<ItemStack> loot = new ArrayList<>();
            loot.addAll(LootRolls.boss(p, seed ^ p.getUUID().getLeastSignificantBits(), progress.mountains + 1));
            loot.removeIf(ItemStack::isEmpty);
            finds(loot);
            tellGot(p, RunEvent.Source.FINALE, "", 0, loot);
            shares.add(new RewardShow.Share(p.getUUID(), party.size() > 1 ? p.getDisplayName() : null, loot));
        }
        finish(choices.last() ? Outcome.WON : Outcome.NEXT);
        keeperWaits = outcome == Outcome.NEXT;
        reward(site, shares);
        if (homeNext()) hub.play(new PortalHome(hub));
    }

    // ---- The Keeper, between two layers ------------------------------------------------------------

    /** The last fight is won, and the party stays in this layer until it talks to the Keeper. */
    public boolean keeperWaits() {
        return keeperWaits;
    }

    /**
     * Somebody talks to the Keeper. Asked twice, as the bell is: there is no way back, and the Tokens stay here.
     *
     * @return whether that was a Keeper of this run
     */
    public boolean askKeeper(ServerPlayer player, KeeperEntity who) {
        if (!has(player) || who.level() != level) return false;
        if (!keeperWaits || player.isSpectator()) return true;
        keeper = who;
        if (waitingForScene()) {
            // What the win shows comes first: Claude and the Keeper have things to say to each other.
            player.displayClientMessage(Component.translatable("killclaude.keeper.busy"), true);
        } else if (askedAt == 0 || progress.ticks - askedAt > 200) {
            askedAt = progress.ticks;
            lyingRewards = rewards();
            // Whoever walked past what the boss left hears of it before the question.
            for (ServerPlayer p : party()) if (hasReward(p)) p.sendSystemMessage(Component.translatable("killclaude.reward.left").withColor(0xFFC21E));
            Talk.say(who, Component.translatable(hasReward(player) ? "killclaude.keeper.ask.reward" : "killclaude.keeper.ask." + Math.min(layer(), 2)));
            party().forEach(p -> p.displayClientMessage(Component.translatable("killclaude.keeper.sure"), true));
        } else if (progress.ticks - askedAt > 5) {
            int farewell = Talk.say(who, Component.translatable("killclaude.keeper.go." + Math.min(layer(), 2)));
            sweepRewards();
            keeperWaits = false;
            reviveAll();
            // From here on nothing hurts them, however long the next layer takes (tick).
            Films.guard(party());
            endAt = progress.ticks + farewell;
        }
        return true;
    }

    // ---- What the last boss leaves (docs/LOOT.md, "The last boss") -------------------------------

    /** Out of the boss and onto the floor around it, where each player picks up their own. */
    private void reward(LiveSite site, List<RewardShow.Share> shares) {
        Vec3 middle = site.site.examFloor != null ? site.site.world(site.site.examFloor.centre()) : entryOf(site);
        net.minecraft.world.phys.AABB around = site.site.examTrigger != null ? site.site.world(site.site.examTrigger).inflate(24) : net.minecraft.world.phys.AABB.ofSize(middle, 96, 96, 96);
        FinalBossEntity boss = level.getEntitiesOfClass(FinalBossEntity.class, around, BossEntity::isAlive).stream().findFirst().orElse(null);
        Vec3 origin = Vec3.atLowerCornerOf(site.site.origin);
        Vec3 feet = boss != null ? boss.position() : middle;
        Vec3 from = feet.add(0, boss != null ? Math.min(4, boss.getBbHeight() * 0.7) : 1.5, 0).subtract(origin);
        List<ServerPlayer> party = party();
        Vec3 toward = party.size() == 1 ? party.get(0).position().subtract(origin) : null;
        double reach = site.site.examFloor != null ? Math.max(2, site.site.examFloor.radius() - 1.5 - feet.subtract(middle).horizontalDistance()) : 0;
        RewardShow show = new RewardShow(site, from, feet.y - origin.y, reach, toward, shares);
        site.play(show);
        // The Keeper has nothing to say before it has landed.
        stay(show.length() + 30);
        for (ServerPlayer p : party) {
            for (RewardShow.Share share : shares) {
                if (!share.who().equals(p.getUUID()) || share.loot().isEmpty()) continue;
                Component things = net.minecraft.network.chat.ComponentUtils.formatList(share.loot(), Component.literal(", "), ItemStack::getDisplayName);
                p.sendSystemMessage(Component.translatable("killclaude.reward.dropped", finalBoss().title(), things).withColor(0xFFC21E));
            }
        }
        rewardsAt = progress.ticks + show.length();
    }

    /** What of it still lies there. */
    private List<ItemEntity> rewards() {
        Vec3 middle = hub.site.examFloor != null ? hub.site.world(hub.site.examFloor.centre()) : entryOf(hub);
        return level.getEntitiesOfClass(ItemEntity.class, net.minecraft.world.phys.AABB.ofSize(middle, 200, 200, 200), e -> e.isAlive() && e.getTags().contains(RewardShow.TAG));
    }

    /** Whether something of this player's is among it. Looked up once a second. */
    private boolean hasReward(ServerPlayer player) {
        return lyingRewards.stream().anyMatch(e -> e.isAlive() && player.getUUID().equals(e.getTarget()));
    }

    /**
     * The party goes on, the run is saved to come back to, or the run ends: nobody loses what they did not pick up. It goes into
     * their pack, or lies at their feet.
     */
    private void sweepRewards() {
        sweepRewards(null);
    }

    /** @param only just this player's, as when they lose the connection, or null for everybody's */
    private void sweepRewards(@Nullable ServerPlayer only) {
        if (rewardsAt == 0) return;
        for (ItemEntity item : rewards()) {
            ServerPlayer owner = item.getTarget() == null ? null : level.getServer().getPlayerList().getPlayer(item.getTarget());
            if (owner == null || owner.level() != level || only != null && owner != only) continue;
            ItemStack stack = item.getItem().copy();
            item.discard();
            if (RewardShow.usedAtOnce(owner, stack)) continue;
            owner.sendSystemMessage(Component.translatable("killclaude.reward.brought", stack.getDisplayName()).withStyle(net.minecraft.ChatFormatting.GRAY));
            com.killclaude.items.PackRules.give(owner, stack);
        }
        if (only == null) lyingRewards = List.of();
    }

    /** The Keeper who waits, once they are out and somebody is near. */
    public @Nullable KeeperEntity keeper() {
        return keeperWaits && keeper != null && keeper.isAlive() ? keeper : null;
    }

    /** The Keeper of this layer, also after they were asked: they show the next world. */
    public @Nullable KeeperEntity guide() {
        return keeper != null && keeper.isAlive() ? keeper : null;
    }

    /** As if the Keeper had been asked twice: for tests that only want to see what comes after. */
    public void goOn() {
        sweepRewards();
        keeperWaits = false;
    }

    /** The Keeper of this layer once they are out, wherever they have walked to. One comes if the fight left none, as when it was skipped. */
    private void tickKeeper() {
        if (progress.ticks % 20 != 0) return;
        lyingRewards = rewards();
        findKeeper();
        if (!keeperTold && !waitingForScene()) {
            keeperTold = true;
            tip(Component.translatable("killclaude.keeper.tip"));
        }
    }

    private void findKeeper() {
        if (keeper == null || !keeper.isAlive()) {
            Vec3 middle = keeperAt != null ? keeperAt : hub.site.examFloor != null ? hub.site.world(hub.site.examFloor.centre()) : entryOf(hub);
            keeper = level.getEntitiesOfClass(KeeperEntity.class, net.minecraft.world.phys.AABB.ofSize(middle, 160, 160, 160)).stream().findFirst().orElse(null);
            if (keeper == null && keeperAt == null && progress.ticks >= endAt) {
                keeper = EnemyEntities.KEEPER.get().create(level);
                if (keeper != null) {
                    keeper.moveTo(middle.x, middle.y, middle.z, 0, 0);
                    keeper.addTag(Site.RUN_TAG);
                    level.addFreshEntity(keeper);
                }
            }
        }
        if (keeper != null && keeper.isAlive()) {
            keeperAt = keeper.position();
            keeper.world(world().id());
        }
    }

    /** Walk over while the loot flies. A late arrival still gets the whole conversation. */
    public boolean readyForKeeper() {
        if (outcome == null) return !finaleStarted(); // A Keeper placed directly by a playground test.
        return progress.ticks >= rewardsAt && !keeperSceneExpired();
    }

    public boolean keeperSceneExpired() {
        return outcome != null && progress.ticks >= keeperDeadline;
    }

    public void keeperSpoke(int readingTicks) {
        keeperDeadline = keeperDeadline(progress.ticks, readingTicks);
    }

    /** Thirty seconds to reach the Keeper, then each line's actual reading time and three seconds to resume if interrupted. */
    static int keeperDeadline(int now, int readingTicks) {
        return now + (readingTicks == 0 ? 20 * 30 : readingTicks + 20 * 3);
    }

    /** Keep the original deadline for bringing out a missing Keeper. Never strand a party if Claude gets stuck. */
    private boolean waitingForScene() {
        WalkingClaude claude = WalkingClaude.of(this);
        return waitingForScene(progress.ticks, keeperDeadline, endAt, guide() != null, claude != null && claude.talked());
    }

    static boolean waitingForScene(int now, int deadline, int earliest, boolean keeperPresent, boolean finished) {
        return now < earliest || keeperPresent && !finished && now < deadline;
    }

    /** Whether the ending comes after this layer: Claude goes ahead then. */
    public boolean homeNext() {
        return choices.lastLayer() && !choices.last();
    }

    /**
     * This stage of the ending is over: the party goes on to the next one after so many ticks. After the last stage the run is won
     * now, and they go home then. What they see and hear meanwhile is up to the stage.
     */
    public void finishStage(int ticks) {
        if (!stage() || outcome != null) return;
        reviveAll();
        finish(choices.last() ? Outcome.WON : Outcome.NEXT);
        endAt = progress.ticks + ticks;
    }

    /** After the win: nobody is taken on before so many ticks from now. */
    public void stay(int ticks) {
        if (outcome == Outcome.NEXT) endAt = Math.max(endAt, progress.ticks + ticks);
    }

    /** Ticks from the win to the way home: longer where somebody still has a walk ahead of them. */
    private int ending() {
        int ticks = hub.site.examFloor != null && hub.site.examFloor.keeperGoes() != null ? 240 : 140;
        return homeNext() ? Math.max(ticks, PortalHome.LENGTH) : ticks;
    }

    void finish(Outcome how) {
        // On the way to the next layer one can still leave, or give the run up. While the Keeper waits one can still die.
        if (outcome != null && !(outcome == Outcome.NEXT && (how == Outcome.LEFT || how == Outcome.QUIT || how == Outcome.WIPED && keeperWaits))) return;
        outcome = how;
        if (how != Outcome.NEXT) keeperWaits = false;
        // First of all, so that nothing that goes wrong from here on keeps a finished run.
        if (how == Outcome.NEXT) saving.writeNext();
        else if (how != Outcome.LEFT) saving.delete();
        // Winning the last part of a run is beating the game. Practice is not.
        if (how == Outcome.WON && counts()) {
            com.killclaude.world.Home.saveClaude(level.getServer());
            party().forEach(com.killclaude.world.hub.Hub::won);
        }
        if (how != Outcome.NEXT) tell(new RunEvent.Over(how));
        overAt = progress.ticks;
        keeperDeadline = keeperDeadline(overAt, 0);
        endAt = progress.ticks + (how == Outcome.QUIT || how == Outcome.LEFT ? 0 : how == Outcome.WON || how == Outcome.NEXT ? ending() : 80);
        if (how == Outcome.LEFT || stage() && (how == Outcome.WON || how == Outcome.NEXT)) return;
        String key = "killclaude.run.end." + how.name().toLowerCase(java.util.Locale.ROOT);
        for (ServerPlayer player : audience()) {
            // Their own banner (client/hud/RunOver), not a title: it stays until the way out. A layer passed is a line at the top (client/hud/Passed).
            // Under a loss, what killed them. Whoever never went down, as a watcher, gets the verdict alone.
            Component killer = killers.get(player.getUUID());
            List<Component> under = how != Outcome.WIPED ? List.of(Component.translatable(key + ".sub")) : killer == null ? List.of() : List.of(killer);
            if (how != Outcome.QUIT) KcNetwork.sendToPlayer(player, new RunScreenPayload(RunScreenPayload.Kind.OVER, how.ordinal(),
                    how == Outcome.NEXT ? Component.translatable("killclaude.run.passed.layer", world().title()) : Component.translatable(key), under));
            level.playSound(null, player.blockPosition(), how == Outcome.WON || how == Outcome.NEXT ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.WITHER_DEATH,
                    SoundSource.PLAYERS, 0.5f, 1f);
        }
    }

    public @Nullable Outcome outcome() {
        return outcome;
    }

    public void addKills(int n) {
        progress.kills += n;
    }

    public void countChest(List<ItemStack> loot) {
        progress.chests++;
        finds(loot);
    }

    private void finds(List<ItemStack> loot) {
        for (ItemStack stack : loot) if (!stack.isStackable() && progress.finds.size() < 12) progress.finds.add(stack.getHoverName().copy());
    }

    // ---- Tick and end ---------------------------------------------------------------------------

    /** @return true when the run is over and should be put away */
    boolean tick() {
        progress.ticks++;
        // Two or more who share the chests have Tokens to spare (docs/MODIFIERS.md §3). Alone Greed changes nothing.
        com.killclaude.combat.loot.WeaponShrine.setStep(has(RunModifier.GREED) && party().size() + away.size() > 1 ? Economy.REROLL_STEP_GREED : Economy.REROLL_STEP);
        List<ServerPlayer> party = party();
        if (party.isEmpty()) return true;
        pacer.tick(party);
        countdowns.begin(party);
        if (clockRunning()) progress.clock++;
        for (LiveSite site : sites.values()) site.tick();
        // The Keeper has their answer: they are on the way to the next layer.
        if (outcome == Outcome.NEXT && !keeperWaits && !stage()) Films.guard(party);
        if (keeperWaits) tickKeeper();
        else if (outcome != null) {
            if (progress.ticks < endAt) return false;
            if (outcome == Outcome.WON && !stage()) {
                if (keeper == null) findKeeper();
                if (waitingForScene()) return false;
            }
            // No Keeper to ask, as before the ending: what the boss left comes along.
            if (outcome == Outcome.NEXT || outcome == Outcome.WON) sweepRewards();
            return true;
        }
        // The last one standing may have lost the connection.
        if (nobodyLeft()) {
            nobodyCame();
            return false;
        }
        if (party.stream().anyMatch(p -> !p.isSpectator())) onlyGhosts = false;
        tryExam();
        quiet();
        unbench();
        if (progress.ticks % BELL_CALL == 0) callToBell();
        if (progress.ticks % 20 == 0 && !progress.held.isEmpty()) handOutWools(null);
        for (ServerPlayer player : party) {
            // Looked up instead of handed out and taken back: whichever way somebody left a branch, its move stays there.
            LiveSite site = where.getOrDefault(player.getUUID(), hub);
            MoveServer.lend(player, site.site.lends.getOrDefault(placeOf(player), Set.of()));
            lendTool(player);
            // Ghosts fly near the living, not off through the rock.
            if (!player.isSpectator()) continue;
            party.stream().filter(p -> !p.isSpectator() && p.distanceToSqr(player) > 40 * 40).findFirst()
                    .ifPresent(p -> teleport(player, p.position(), p.getYRot()));
        }
        saving.tick();
        return false;
    }

    /** Looked up instead of handed out and taken back: whichever way somebody left a branch, its tool stays there. */
    private void lendTool(ServerPlayer player) {
        LiveSite site = where.getOrDefault(player.getUUID(), hub);
        Site.Loan loan = site.site.tools.get(placeOf(player));
        ToolServer.lend(player, loan != null && site.facts().has("progress", loan.fact()) ? loan.tool() : null);
    }

    /** The bell swings by itself once it can be rung, under a column of light, and tells whoever comes near what to do. */
    private void callToBell() {
        BlockPos bell = hub.site.examBell;
        if (bell == null || examStarted || progress.placed.size() < WOOLS_NEEDED || !progress.held.isEmpty()) return;
        BlockPos at = hub.site.world(bell);
        level.blockEvent(at, Blocks.BELL, 1, net.minecraft.core.Direction.NORTH.get3DDataValue());
        hub.sound(bell, SoundEvents.BELL_BLOCK, 2f, 1f);
        Vec3 top = Vec3.atBottomCenterOf(at).add(-0.5, 3, 0);
        for (ServerPlayer p : party()) {
            if (where.get(p.getUUID()) != hub) continue;
            for (int i = 0; i < 24; i++) level.sendParticles(p, ParticleTypes.END_ROD, true, top.x, top.y + i, top.z, 2, 0.15, 0.4, 0.15, 0.005);
            // Not over the question the first ring asks.
            if (p.position().distanceToSqr(Vec3.atCenterOf(at)) < 14 * 14 && (rungAt == 0 || progress.ticks - rungAt > 100)) {
                p.displayClientMessage(Component.translatable("killclaude.finale.ready", Component.keybind("key.use")), true);
            }
        }
    }

    /**
     * Where this player should go next, for the locator bar (HUD_AND_UI §2a): back to the enemies of a fight they left open, out of a branch whose wool is taken,
     * with a wool to the monument, and otherwise to the bell once enough are placed, the big chest and the branches
     * not done yet. Inside a branch the way on is the branch's own business.
     */
    public List<Locator.Mark> goals(ServerPlayer player) {
        LiveSite site = siteOf(player);
        if (site != null && outcome != null && progress.ticks >= rewardsAt && hasReward(player)) {
            // Their own first: the Keeper waits.
            return lyingRewards.stream().filter(e -> e.isAlive() && player.getUUID().equals(e.getTarget()))
                    .map(e -> Locator.Mark.goal(Locator.Kind.CHEST, level.dimension(), e.position().add(0, 0.5, 0), Component.translatable("killclaude.goal.reward"), 0xFFC21E)).toList();
        }
        if (site != null && keeperWaits && keeperAt != null && keeperTold) {
            return List.of(Locator.Mark.goal(Locator.Kind.EXIT, level.dimension(), keeperAt.add(0, 1, 0), Component.translatable("killclaude.goal.keeper"), 0xD97757));
        }
        if (site == null || examStarted || outcome != null) return List.of();
        List<Vec3> behind = site.leftBehind(player);
        if (!behind.isEmpty()) {
            return behind.stream().map(at -> Locator.Mark.goal(Locator.Kind.GUARDIAN, level.dimension(), at, Component.translatable("killclaude.goal.enemy"), 0xFFFFFF)).toList();
        }
        if (site != hub) {
            if (!progress.isDone(site.site.id)) return List.of();
            Vec3 back = nearestWayBack(site, player);
            return back == null ? List.of() : List.of(Locator.Mark.goal(Locator.Kind.EXIT, level.dimension(), back, Component.translatable("killclaude.goal.back"), 0xFFFFFF));
        }
        if (!progress.held.isEmpty() && hub.site.monument.size() > 1) {
            return List.of(goal(Locator.Kind.MONUMENT, Vec3.atCenterOf(hub.site.monument.get(1)), Component.translatable("killclaude.goal.monument"), 0xFFFFFF));
        }
        List<Locator.Mark> out = new ArrayList<>();
        if (progress.placed.size() >= WOOLS_NEEDED && hub.site.examTrigger != null) {
            out.add(hub.site.examBell == null
                    ? goal(Locator.Kind.GUARDIAN, hub.site.examTrigger.getCenter(), Component.translatable("killclaude.goal.exam"), 0xFFFFFF)
                    : goal(Locator.Kind.BELL, Vec3.atCenterOf(hub.site.examBell), Component.translatable("killclaude.goal.bell"), 0xFFFFFF));
        }
        Vec3 chest = progress.placed.isEmpty() || progress.bigChestOpen ? null : hub.loot().bigChest();
        if (chest != null) {
            // It may be on its way somewhere.
            out.add(Locator.Mark.goal(Locator.Kind.CHEST, level.dimension(), chest, Component.translatable("killclaude.goal.chest"), 0xFFFFFF));
        }
        dealt.forEach((slot, id) -> {
            Vec3 at = hub.site.labels.get("gate_" + slot);
            if (at != null && !progress.placed.containsValue(id)) out.add(goal(Locator.Kind.BRANCH, at, Wings.get(id).title(), Wings.get(id).color()));
        });
        return out;
    }

    /** For the pause screen (HUD_AND_UI §6) and the line under the minimap (§2o). */
    RunStatusPayload status(ServerPlayer player) {
        List<RunStatusPayload.Branch> branches = new ArrayList<>();
        for (String id : dealt.values()) {
            RunStatusPayload.Wool wool = progress.placed.containsValue(id) ? RunStatusPayload.Wool.PLACED
                    : !progress.held.contains(id) ? RunStatusPayload.Wool.THERE
                    : player.getInventory().contains(stack -> stack.is(Wings.get(id).wool().asItem())) ? RunStatusPayload.Wool.YOURS : RunStatusPayload.Wool.TAKEN;
            branches.add(new RunStatusPayload.Branch(Wings.get(id).title(), wool));
        }
        return new RunStatusPayload(world().title(), stage() ? 0 : layer(), temperature().brief(), RunModifier.ids(progress.modifiers), progress.ticks, branches, Optional.ofNullable(next(player)));
    }

    /**
     * What {@link #goals} says, in words, and one thing only. The pause screen and the line under the minimap both show it.
     * Inside a branch that lists its steps it is the goal of the step the party is at ({@link Hints}).
     */
    private @Nullable Component next(ServerPlayer player) {
        LiveSite site = siteOf(player);
        String next = "killclaude.pause.next.";
        if (keeperWaits) return Component.translatable(next + "keeper");
        if (site == null || examStarted || outcome != null || stage()) return null;
        if (site != hub) {
            if (progress.isDone(site.site.id)) return Component.translatable(next + "back");
            Component step = stepGoal(site, player);
            if (step != null) return step;
            // No steps of its own: at least it says where you are.
            return dealt.containsValue(site.site.id) ? Component.translatable(next + "wool.in", Wings.get(site.site.id).title()) : Component.translatable(next + "wool");
        }
        if (!progress.held.isEmpty()) return Component.translatable(next + "monument");
        // A branch that is a building in the main area, while they stand in it.
        Component step = stepGoal(site, player);
        if (step != null) return step;
        // The first wool on the monument opens it, and nothing else says so.
        if (!progress.placed.isEmpty() && !progress.bigChestOpen && hub.loot().bigChest() != null) return Component.translatable(next + "chest");
        if (progress.placed.size() < WOOLS_NEEDED) return Component.translatable(next + (progress.placed.isEmpty() ? "branch" : "another"));
        // Enough for the last fight, and a branch is still to be had.
        return Component.translatable(next + (hub.site.examBell == null ? "exam" : "bell") + (progress.placed.size() < dealt.size() ? ".or_branch" : ""));
    }

    private static @Nullable Component stepGoal(LiveSite site, ServerPlayer player) {
        Hints.Now now = Hints.at(site, player);
        return now == null ? null : now.goal();
    }

    /** The door to a teammate in another part of the layer: their branch's gate, or from inside a branch the nearest way out. Null when one of them is nowhere. */
    @Nullable Vec3 wayTo(ServerPlayer viewer, ServerPlayer other) {
        LiveSite here = siteOf(viewer), there = siteOf(other);
        if (here == null || there == null) return null;
        if (here != hub) return nearestWayBack(here, viewer);
        return dealt.entrySet().stream().filter(e -> e.getValue().equals(there.site.id)).map(e -> hub.site.labels.get("gate_" + e.getKey()))
                .filter(java.util.Objects::nonNull).map(hub.site::world).findFirst().orElse(null);
    }

    /** What the part of the layer they are in is called. */
    Component whereabouts(ServerPlayer player) {
        LiveSite site = siteOf(player);
        return site == null || site == hub ? Component.translatable("killclaude.map." + Layer.of(hub.site.id)) : Wings.get(site.site.id).title();
    }

    private static @Nullable Vec3 nearestWayBack(LiveSite site, ServerPlayer player) {
        return site.site.portals.stream().filter(p -> p.to().equals("back")).map(p -> site.site.world(p.volume().getCenter()))
                .min(java.util.Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
    }

    private Locator.Mark goal(Locator.Kind kind, Vec3 local, Component label, int colour) {
        return Locator.Mark.goal(kind, level.dimension(), hub.site.world(local), label, colour);
    }

    /** Out because the connection is gone. What they had is kept for as long as the run lasts. */
    void dropped(ServerPlayer player) {
        LiveSite site = where.get(player.getUUID());
        // Puts what they had on the cursor back into the pack.
        player.closeContainer();
        sweepRewards(player);
        // The last one out, so nobody is left to save for.
        if (party().stream().allMatch(p -> p == player)) saveNow();
        else onlyGhosts |= !player.isSpectator() && party().stream().allMatch(p -> p == player || p.isSpectator());
        if ((outcome == null || outcome == Outcome.NEXT) && site != null && player.level() == level) {
            away.put(player.getUUID(), new Away(RunPack.of(player), player.isSpectator() || gaveUp(site, player), site, footing(site, player),
                    site.fightsAround(player.position()), revivals, progress.ticks));
        }
        leave(player);
        tell(new RunEvent.Dropped(player.getUUID()));
        audience().forEach(p -> p.sendSystemMessage(Component.translatable("killclaude.run.dropped", player.getDisplayName())));
    }

    /** Leaving a fight must not be better than dying in it. */
    private boolean gaveUp(LiveSite site, ServerPlayer player) {
        return player.getHealth() < player.getMaxHealth() * NEARLY_DEAD && !site.fightsAround(player.position()).isEmpty()
                && party().stream().anyMatch(p -> p != player && !p.isSpectator());
    }

    /** Where someone can be put who should be with this player, or back where they were. */
    private Vec3 footing(LiveSite site, ServerPlayer player) {
        // The island of the finale sinks: ground remembered from before is up in the air by now.
        boolean here = player.onGround() && com.killclaude.physics.SableBridge.bodyUnder(player) == null || examStarted;
        return here ? player.position() : site.lastGround(player);
    }

    /** Lets back in whoever dropped out and has logged in again, wherever that led them. */
    void comeBack() {
        for (UUID id : List.copyOf(away.keySet())) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
            // A second for the login to put them in their place first: that is where the run sends them afterwards.
            if (player == null || player.tickCount < 20 || outcome != null || Watchers.chose(id)) continue;
            comeBack(player, away.remove(id), false);
        }
    }

    /**
     * With whoever is still standing, or where they were if nobody is. Someone who left in the middle of a fight watches the
     * rest of it as a ghost, so leaving is no way out of one; but if only they can still win it, they are back in it.
     *
     * @param arriving nobody was away: the whole party comes from the layer before
     */
    private void comeBack(ServerPlayer player, Away had, boolean arriving) {
        ServerPlayer standing = party().stream().filter(p -> !p.isSpectator()).findFirst().orElse(null);
        LiveSite site = standing == null ? had.site() : where.get(standing.getUUID());
        Vec3 spot = standing == null ? had.spot() : footing(site, standing);
        if (arriving) {
            // A new layer: everyone at its way in, each on a place of their own.
            site = hub;
            spot = hub.site.world(ArrivalSpots.of(hub.site, hub.site.arrivals.get("in"), party.size()));
        }
        float yaw = arriving ? hub.site.arrivals.get("in").yaw() : player.getYRot();
        switch (ArenaSession.enter(player, List.of(), level, spot, yaw)) {
            case ENTERED -> {}
            case ALREADY_INSIDE -> teleport(player, spot, yaw);
            default -> {
                return;
            }
        }
        party.add(player.getUUID());
        site.forgetGround(player, spot);
        had.pack().giveTo(player);
        ground.giveBack(player);
        topUp(player);
        List<Item> held = progress.held.stream().map(wing -> Wings.get(wing).wool().asItem()).toList();
        Stream.concat(Wings.all().stream(), dealt.values().stream().map(Wings::get)).filter(wing -> !held.contains(wing.wool().asItem()))
                .forEach(wing -> removeWool(player.getInventory(), wing.id()));
        if (progress.bigChestOpen) bigChestFor(player);
        boolean midFight = standing != null && !Collections.disjoint(had.fights(), had.site().fightsAround(had.spot()));
        // A ghost would have stood up again with the others in the meantime.
        boolean ghost = had.ghost() && revivals == had.revivals() || midFight;
        if (ghost) {
            if (!had.ghost() || revivals != had.revivals()) benched.put(player.getUUID(), new Benched(had.site(), had.fights(), had.ghost() ? player.getMaxHealth() * 0.5f : had.pack().health()));
            ghosts.add(player.getUUID());
            player.setGameMode(GameType.SPECTATOR);
        }
        tell(new RunEvent.Arrived(player.getUUID(), true, ghost));
        puts(player, site);
        if (!ghost && had.ghost()) player.setHealth(player.getMaxHealth() * 0.5f);
        for (LiveSite other : sites.values()) other.someoneMoved();
        if (arriving) {
            title(player, world().title(), world().subtitle());
            return;
        }
        title(player, Component.translatable("killclaude.run.back"), ghost ? Component.translatable(ghostWaits()) : world().title());
        audience().forEach(p -> p.sendSystemMessage(Component.translatable("killclaude.run.returned", player.getDisplayName())));
    }

    void joinedLevel(net.minecraft.world.entity.item.ItemEntity item) {
        ground.joined(item);
    }

    void leftLevel(net.minecraft.world.entity.item.ItemEntity item) {
        ground.left(item);
    }

    /** One player out, everything they had before given back. */
    void leave(ServerPlayer player) {
        party.remove(player.getUUID());
        ghosts.remove(player.getUUID());
        where.remove(player.getUUID());
        places.remove(player.getUUID());
        RunItems.reset(player);
        MoveServer.forget(player);
        if (ArenaSession.hasStash(player)) ArenaSession.restore(player);
    }

    /** The levels as they were, with the party still in this dimension: their next layer takes them from here. */
    void handOver() {
        for (ServerPlayer player : party()) {
            int tokens = Tokens.balance(player);
            if (tokens > 0) player.sendSystemMessage(Component.translatable("killclaude.run.tokens_stay", tokens, world().title()).withStyle(ChatFormatting.GRAY));
            player.stopRiding();
            player.removeAllEffects();
            player.clearFire();
            player.setGameMode(GameType.ADVENTURE);
        }
        sites.values().forEach(LiveSite::end);
    }

    /** The next layer needs this ground: what the run did there is taken out now. The last fight is over, so nobody is there any more. */
    void giveUp(String ground) {
        sites.values().stream().filter(live -> live.site.ground().equals(ground)).forEach(LiveSite::end);
    }

    /** Everyone out, results in chat, and the levels as they were. */
    void end() {
        List<ServerPlayer> players = party();
        // The game is closing, or the last one lost the connection.
        if (outcome == null || outcome == Outcome.NEXT) tell(new RunEvent.Over(Outcome.LEFT));
        for (ServerPlayer player : players) leave(player);
        sites.values().forEach(LiveSite::end);
        if (goingBack) {
            players.forEach(p -> p.sendSystemMessage(Component.translatable("killclaude.run.going_back").withStyle(ChatFormatting.GOLD)));
            return;
        }
        int seconds = progress.ticks / 20;
        Outcome shown = outcome == null || outcome == Outcome.NEXT ? Outcome.LEFT : outcome;
        for (ServerPlayer player : players) {
            Component title = Component.translatable("killclaude.results.title", Component.translatable("killclaude.results." + shown.name().toLowerCase(java.util.Locale.ROOT)), world().title());
            List<Component> lines = new ArrayList<>();
            lines.add(Component.translatable("killclaude.results.line", String.format("%d:%02d", seconds / 60, seconds % 60), progress.woolsBefore + progress.placed.size(), progress.rooms, progress.kills, progress.chests));
            lines.addAll(com.killclaude.stats.Summary.lines(this, player));
            if (!progress.finds.isEmpty()) {
                Component list = net.minecraft.network.chat.ComponentUtils.formatList(progress.finds, Component.literal(", "));
                lines.add(Component.translatable("killclaude.results.finds", list).withStyle(ChatFormatting.GRAY));
            }
            if (outcome == Outcome.LEFT) lines.add(Component.translatable("killclaude.run.left").withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable("killclaude.results.seed", String.valueOf(runSeed())).withStyle(ChatFormatting.DARK_GRAY));
            // The chat keeps it, and whoever won or lost reads it as a page (client/menu/ResultsScreen).
            player.sendSystemMessage(title.copy().withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            lines.forEach(player::sendSystemMessage);
            if (shown == Outcome.WON || shown == Outcome.WIPED) KcNetwork.sendToPlayer(player, new RunScreenPayload(RunScreenPayload.Kind.RESULTS, shown.ordinal(), title, lines));
        }
    }

    public int ticks() {
        return progress.ticks;
    }

    /** The same without the goodbye: a decided run goes on for some seconds. */
    public int played() {
        return outcome == null ? progress.ticks : overAt;
    }
}
