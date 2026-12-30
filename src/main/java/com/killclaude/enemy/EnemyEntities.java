package com.killclaude.enemy;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.enemy.boss.AnglerEntity;
import com.killclaude.enemy.boss.BitBucketEntity;
import com.killclaude.enemy.boss.BrainFreezeEntity;
import com.killclaude.enemy.boss.CastleKingEntity;
import com.killclaude.enemy.boss.CatherineWheelEntity;
import com.killclaude.enemy.boss.CollectorArmEntity;
import com.killclaude.enemy.boss.CollectorEntity;
import com.killclaude.enemy.boss.CoreDumperEntity;
import com.killclaude.enemy.boss.DockhandEntity;
import com.killclaude.enemy.boss.EggTimerEntity;
import com.killclaude.enemy.boss.FriendEntity;
import com.killclaude.enemy.boss.GardenerEntity;
import com.killclaude.enemy.boss.HallMonitorEntity;
import com.killclaude.enemy.boss.HighStrikerEntity;
import com.killclaude.enemy.boss.JackEntity;
import com.killclaude.enemy.boss.KeeperEntity;
import com.killclaude.enemy.boss.KeyCapEntity;
import com.killclaude.enemy.boss.MagpieEntity;
import com.killclaude.enemy.boss.MarkEntity;
import com.killclaude.enemy.boss.PartyPopperEntity;
import com.killclaude.enemy.boss.SiphonEntity;
import com.killclaude.enemy.boss.SkipperAnchorEntity;
import com.killclaude.enemy.boss.SkipperEntity;
import com.killclaude.enemy.boss.SproutEntity;
import com.killclaude.enemy.boss.StackerEntity;
import com.killclaude.enemy.boss.StargazerEntity;
import com.killclaude.enemy.boss.StationmasterEntity;
import com.killclaude.enemy.boss.SweeperEntity;
import com.killclaude.enemy.boss.ThermostatEntity;
import com.killclaude.enemy.boss.TutorialEntity;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jetbrains.annotations.Nullable;

/**
 * Every enemy and every boss, one entry each (docs/ENEMIES.md §2). A new one is its class, its entry here, its model and its
 * name: fights, the playground and the live director find it by themselves. Other modules look types up by {@link KcIds} id.
 */
public final class EnemyEntities {
    private EnemyEntities() {}

    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, KillClaude.MODID);
    private static final Map<ResourceLocation, Enemy<?>> ALL = new LinkedHashMap<>();

    public static final Enemy<TokenEntity> TOKEN = Enemy.of("token", TokenEntity::new)
            .size(0.6f, 0.6f, 0.4f).health(TokenEntity.MAX_HP).speed(TokenEntity.MOVE_SPEED)
            .tags(Tag.GROUND, Tag.FODDER, Tag.SWARMER, Tag.LAUNCHABLE).cost(1).first().layers(1, 2, 3, 4)
            .says("Small and quick, comes in groups, hits up close.").add();

    public static final Enemy<CursorEntity> CURSOR = Enemy.of("cursor", CursorEntity::new)
            .size(0.6f, 1.6f, 0.8f).health(CursorEntity.MAX_HP)
            .tags(Tag.FLYING, Tag.NORMAL, Tag.SHOOTER, Tag.TELEPORTS).cost(3).perWave(3).first().layers(1, 2, 3, 4)
            .says("Flies and shoots aimed shots from a distance.").add();

    public static final Enemy<SpinnerEntity> SPINNER = Enemy.of("spinner", SpinnerEntity::new)
            .size(1.0f, 1.4f, 1.0f).shadow(0.6f).health(SpinnerEntity.MAX_HP).immovable()
            .tags(Tag.FIXED, Tag.NORMAL, Tag.BULLET_HELL).cost(5).perWave(1).first().layers(1, 2)
            .says("Big, fills the room with spirals of shots.").add();

    public static final Enemy<PingEntity> PING = Enemy.of("ping", PingEntity::new)
            .size(0.6f, 0.6f, 0.3f).shadow(0.25f).health(PingEntity.MAX_HP)
            .tags(Tag.FLYING, Tag.FODDER, Tag.SHOOTER, Tag.LAUNCHABLE).cost(1).perWave(6).layers(1, 2, 4)
            .says("Hovers over your head in a flock. They take turns with single slow shots, and the one that fired sinks down.").add();

    public static final Enemy<PopUpEntity> POP_UP = Enemy.of("pop_up", PopUpEntity::new)
            .size(0.9f, 0.8f, 0.4f).health(PopUpEntity.MAX_HP)
            .tags(Tag.FLYING, Tag.FODDER, Tag.BURSTER, Tag.LAUNCHABLE, Tag.NO_MODIFIER).cost(1).perWave(5).layers(1, 3, 4)
            .says("A window that swims at you like a jellyfish, swells up and bursts wide. Shot early, it takes its friends with it and one sets off the next.").add();

    public static final Enemy<ScraperEntity> SCRAPER = Enemy.of("scraper", ScraperEntity::new)
            .size(1.2f, 1.1f, 0.7f).shadow(0.7f).health(ScraperEntity.MAX_HP).speed(ScraperEntity.MOVE_SPEED)
            .tags(Tag.GROUND, Tag.NORMAL, Tag.CHARGER).cost(4).perWave(2).layers(1, 3)
            .says("A plough that runs you down in a straight line. Throws its own friends aside and is dazed when it hits a wall.").add();

    // ---- Met on layer 2 first

    public static final Enemy<LinterEntity> LINTER = Enemy.of("linter", LinterEntity::new)
            .size(1.0f, 1.8f, 1.5f).shadow(0.5f).health(LinterEntity.MAX_HP).speed(LinterEntity.MOVE_SPEED)
            .tags(Tag.GROUND, Tag.NORMAL, Tag.BLOCKER, Tag.SHIELDED).cost(4).perWave(2).layers(2, 3)
            .says("Walks at you behind a shield that stops everything from the front, and sends a low wave along the floor. Slow to turn.").add();

    public static final Enemy<UploaderEntity> UPLOADER = Enemy.of("uploader", UploaderEntity::new)
            .size(0.9f, 1.4f, 1.0f).shadow(0.45f).health(UploaderEntity.MAX_HP).speed(UploaderEntity.MOVE_SPEED)
            .tags(Tag.GROUND, Tag.NORMAL, Tag.LOBBER).cost(3).perWave(3).layers(2, 4)
            .says("Keeps far away and lobs parcels over cover onto the floor under you.").add();

    public static final Enemy<SpeculatorEntity> SPECULATOR = Enemy.of("speculator", SpeculatorEntity::new)
            .size(0.9f, 1.5f, 1.1f).shadow(0.45f).health(SpeculatorEntity.MAX_HP).speed(SpeculatorEntity.MOVE_SPEED)
            .tags(Tag.GROUND, Tag.NORMAL, Tag.SHOOTER).cost(3).perWave(3).layers(2, 3)
            .says("Shoots at where you will be if you go on as you are. Stopping or turning makes it miss.").add();

    public static final Enemy<DaemonEntity> DAEMON = Enemy.of("daemon", DaemonEntity::new)
            .size(0.8f, 1.3f, 0.8f).shadow(0.35f).health(DaemonEntity.MAX_HP)
            .tags(Tag.FLYING, Tag.NORMAL, Tag.SUPPORT).cost(4).perWave(1).layers(2, 3)
            .says("Hides behind the others with a cable in up to three of them. They take half damage until it is gone.").add();

    public static final Enemy<LegacyEntity> LEGACY = Enemy.of("legacy", LegacyEntity::new)
            .size(2.4f, 3.6f, 3.0f).shadow(1.4f).health(LegacyEntity.MAX_HP).speed(LegacyEntity.MOVE_SPEED).immovable()
            .tags(Tag.GROUND, Tag.HEAVY, Tag.BLOCKER).cost(10).perWave(1).layers(2, 3, 4)
            .says("Huge and slow. Slams the floor all round it, flattens its own friends too, and is stuck for a moment after.").add();

    public static final Enemy<ForkEntity> FORK = Enemy.of("fork", ForkEntity::new)
            .size(1.0f, 0.9f, 0.6f).shadow(0.6f).health(ForkEntity.MAX_HP).speed(ForkEntity.MOVE_SPEED)
            .tags(Tag.GROUND, Tag.NORMAL, Tag.SWARMER, Tag.SPLITS).cost(3).perWave(3).layers(2, 4)
            .says("Hops up close and snaps twice, left then right. Killed, it falls into two small ones that go on.").add();

    /** What is left of a Fork, twice. No fight buys it, so it has no cost. */
    public static final Enemy<ForkEntity> FORK_HALF = Enemy.of("fork_half", ForkEntity::new)
            .size(0.6f, 0.75f, 0.5f).shadow(0.35f).health(ForkEntity.HALF_HP).speed(ForkEntity.HALF_SPEED)
            .tags(Tag.GROUND, Tag.FODDER, Tag.SWARMER, Tag.LAUNCHABLE).add();

    public static final Enemy<CrawlerEntity> CRAWLER = Enemy.of("crawler", CrawlerEntity::new)
            .size(0.9f, 0.5f, 0.3f).shadow(0.45f).health(CrawlerEntity.MAX_HP).speed(CrawlerEntity.MOVE_SPEED)
            .tags(Tag.GROUND, Tag.NORMAL, Tag.AMBUSHER).cost(2).perWave(2).layers(2)
            .says("Climbs a wall and throws webs that slow you down. Harmless alone, and one hit brings it off the wall.").add();

    // ---- The Sandbox's own.

    public static final Enemy<KiteEntity> KITE = Enemy.of("kite", KiteEntity::new)
            .size(1.2f, 0.5f, 0.25f).shadow(0.5f).health(KiteEntity.MAX_HP)
            .tags(Tag.FLYING, Tag.FODDER, Tag.CHARGER, Tag.LAUNCHABLE).cost(2).perWave(4).layers(2).own("sandbox")
            .says("Circles high and dives at where you stand, one after another. Its nose is stuck in the ground for a while after.").add();

    public static final Enemy<DiggerEntity> DIGGER = Enemy.of("digger", DiggerEntity::new)
            .size(0.8f, 1.4f, 0.6f).shadow(0.4f).health(DiggerEntity.MAX_HP).speed(DiggerEntity.MOVE_SPEED)
            .tags(Tag.GROUND, Tag.NORMAL, Tag.AMBUSHER).cost(3).perWave(3).layers(2).own("sandbox")
            .says("Swims under the sand and comes up under whoever stands still. On hard ground it has to climb out.").add();

    public static final Enemy<BucketEntity> BUCKET = Enemy.of("bucket", BucketEntity::new)
            .size(1.1f, 1.0f, 0.4f).shadow(0.6f).health(BucketEntity.MAX_HP).speed(BucketEntity.MOVE_SPEED)
            .tags(Tag.GROUND, Tag.NORMAL, Tag.LOBBER, Tag.SHIELDED).cost(4).perWave(2).layers(2).own("sandbox")
            .says("A crab under a bucket. Nothing hurts it until it lifts that to throw wet sand, or a blast knocks it off.").add();

    // ---- Cold Storage's own, and The Cache's

    public static final Enemy<DriftEntity> DRIFT = Enemy.of("drift", DriftEntity::new)
            .size(0.7f, 0.9f, 0.6f).shadow(0.4f).health(DriftEntity.MAX_HP).speed(DriftEntity.MOVE_SPEED)
            .tags(Tag.GROUND, Tag.FODDER, Tag.CHARGER, Tag.LAUNCHABLE).cost(2).perWave(4).own("cold_storage")
            .says("Drops on its belly and slides along a line, off a wall once. Hit on its way, it slides into its friends.").add();

    public static final Enemy<ColdStartEntity> COLD_START = Enemy.of("cold_start", ColdStartEntity::new)
            .size(0.9f, 1.7f, 1.4f).shadow(0.6f).health(ColdStartEntity.MAX_HP).speed(ColdStartEntity.MOVE_SPEED)
            .tags(Tag.GROUND, Tag.NORMAL, Tag.AMBUSHER).cost(3).perWave(3).own("cold_storage")
            .says("Stands frozen in a block of ice until somebody comes near or hits it, then jumps at them. Pushed, the block bowls over the others.").add();

    /** Ends the fight on the lighthouse's mountain. No fight buys it: {@code Site.Fight.endsWith}. */
    public static final Enemy<YetiEntity> YETI = Enemy.of("yeti", YetiEntity::new)
            .size(2.2f, 3.4f, 2.9f).shadow(1.3f).health(YetiEntity.MAX_HP).speed(YetiEntity.MOVE_SPEED).immovable()
            .tags(Tag.GROUND, Tag.HEAVY, Tag.CHARGER, Tag.NO_MODIFIER).own("cold_storage")
            .says("A miniboss. Pounds the snow up close, gallops along a line and is winded after, and throws a huge snowball from afar.").add();

    public static final Enemy<EvictorEntity> EVICTOR = Enemy.of("evictor", EvictorEntity::new)
            .size(0.8f, 0.8f, 0.4f).shadow(0.45f).health(EvictorEntity.MAX_HP).speed(EvictorEntity.MOVE_SPEED)
            .tags(Tag.GROUND, Tag.FODDER, Tag.SWARMER, Tag.LOBBER, Tag.LAUNCHABLE).cost(2).perWave(4).own("cache")
            .says("Picks up what lies about, crates and lost Tokens, and throws it at whoever comes near. Hit, it drops it.").add();

    /** The Fine Print's own. On the Cursor's model, in a pencil's yellow, until its own is drawn. */
    public static final Enemy<OutlinerEntity> OUTLINER = Enemy.of("outliner", OutlinerEntity::new)
            .size(0.7f, 1.9f, 1.5f).shadow(0.35f).health(OutlinerEntity.MAX_HP).speed(OutlinerEntity.MOVE_SPEED)
            .tags(Tag.GROUND, Tag.NORMAL, Tag.AMBUSHER).cost(3).perWave(2).own("fine_print")
            .says("A pencil that runs round you and draws a circle on the floor. Closed, everything inside pops up, its friends too. Step out, or hit it while it draws.").add();

    /** The Frontier's own. On the Cursor's model, in leather brown, until its own is drawn. */
    public static final Enemy<DeadlockEntity> DEADLOCK = Enemy.of("deadlock", DeadlockEntity::new)
            .size(0.7f, 1.9f, 1.5f).shadow(0.35f).health(DeadlockEntity.MAX_HP).speed(DeadlockEntity.MOVE_SPEED)
            .tags(Tag.GROUND, Tag.NORMAL, Tag.SHOOTER).cost(3).perWave(2).own("frontier")
            .says("A gunslinger. Stands quite still with a white line to you, then fires once along it, fast. Hit it while it waits and it fumbles: no shot, and two seconds stunned.").add();

    // ---- Met on layer 3 first

    /** One of them on the list, two in the fight: it brings its twin, and the cost is for both. */
    public static final Enemy<RaceConditionEntity> RACE_CONDITION = Enemy.of("race_condition", RaceConditionEntity::new)
            .size(0.6f, 1.7f, 1.4f).shadow(0.35f).health(RaceConditionEntity.MAX_HP).speed(RaceConditionEntity.MOVE_SPEED)
            .tags(Tag.GROUND, Tag.NORMAL, Tag.AMBUSHER, Tag.TELEPORTS).cost(4).perWave(2).layers(3, 4)
            .says("Always two. They appear on both sides of you and cut at once, so step forward or back. Harmless while you keep an eye on your sides.").add();

    /** Never on a layer that has the Spinner: two walls of shots at once are no fun. */
    public static final Enemy<BroadcasterEntity> BROADCASTER = Enemy.of("broadcaster", BroadcasterEntity::new)
            .size(1.2f, 2.2f, 1.5f).shadow(0.65f).health(BroadcasterEntity.MAX_HP).speed(BroadcasterEntity.MOVE_SPEED)
            .tags(Tag.GROUND, Tag.NORMAL, Tag.BULLET_HELL).cost(6).perWave(1).layers(3, 4)
            .says("Walks slowly and sends out rings of shots with one gap beside you. The floor shows the gap first.").add();

    public static final Enemy<CaptchaEntity> CAPTCHA = Enemy.of("captcha", CaptchaEntity::new)
            .size(1.3f, 1.8f, 1.6f).shadow(0.6f).health(CaptchaEntity.MAX_HP).speed(CaptchaEntity.MOVE_SPEED)
            .tags(Tag.GROUND, Tag.NORMAL, Tag.PUZZLE, Tag.SHIELDED).cost(6).perWave(1).layers(3)
            .says("Nothing hurts it until its three panels are hit in order. Easy alone, hard with others about.").add();

    public static final Enemy<GuardrailEntity> GUARDRAIL = Enemy.of("guardrail", GuardrailEntity::new)
            .size(1.5f, 1.2f, 0.9f).shadow(0.75f).health(GuardrailEntity.MAX_HP).speed(GuardrailEntity.MOVE_SPEED)
            .tags(Tag.GROUND, Tag.NORMAL, Tag.BLOCKER).cost(5).perWave(1).layers(3)
            .says("Raises a low wall where you are going. Harmless alone, and the wall is cover from the others.").add();

    // ---- Bosses (docs/BOSSES.md)

    public static final Enemy<StargazerEntity> STARGAZER = Enemy.boss("stargazer", StargazerEntity::new, StargazerEntity.HP_PER_ROUND)
            .size(2.6f, 2.6f, 1.3f).shadow(1.2f).add();

    public static final Enemy<HallMonitorEntity> HALL_MONITOR = Enemy.boss("hall_monitor", HallMonitorEntity::new, HallMonitorEntity.HP_PER_ROUND)
            .size(2.2f, 3.6f, 2.8f).shadow(1.1f).add();

    public static final Enemy<StationmasterEntity> STATIONMASTER = Enemy.boss("stationmaster", StationmasterEntity::new, StationmasterEntity.HP_PER_ROUND)
            .size(2.6f, 3.0f, 1.8f).shadow(1.2f).add();

    public static final Enemy<DockhandEntity> DOCKHAND = Enemy.boss("dockhand", DockhandEntity::new, DockhandEntity.HP_PER_ROUND)
            .size(3.0f, 3.2f, 2.4f).shadow(1.4f).add();

    public static final Enemy<HighStrikerEntity> HIGH_STRIKER = Enemy.boss("high_striker", HighStrikerEntity::new, HighStrikerEntity.HP_PER_ROUND)
            .size(3.0f, 4.0f, 1.8f).shadow(1.4f).add();

    public static final Enemy<GardenerEntity> GARDENER = Enemy.boss("gardener", GardenerEntity::new, GardenerEntity.HP_PER_ROUND)
            .size(2.6f, 5.6f, 1.4f).shadow(1.3f).add();

    public static final Enemy<TutorialEntity> TUTORIAL = Enemy.boss("tutorial", TutorialEntity::new, TutorialEntity.HP_PER_ROUND)
            .size(3.4f, 5.0f, 4.2f).shadow(1.6f).add();

    public static final Enemy<PartyPopperEntity> PARTY_POPPER = Enemy.boss("party_popper", PartyPopperEntity::new, PartyPopperEntity.HP_PER_ROUND)
            .size(2.2f, 3.6f, 2.8f).shadow(1.1f).add();

    public static final Enemy<CatherineWheelEntity> CATHERINE_WHEEL = Enemy.boss("catherine_wheel", CatherineWheelEntity::new, CatherineWheelEntity.HP_PER_ROUND)
            .size(2.4f, 3.0f, 1.5f).shadow(1.1f).add();

    /** On the Hall Monitor's model until it has its own. */
    public static final Enemy<CoreDumperEntity> CORE_DUMPER = Enemy.boss("core_dumper", CoreDumperEntity::new, CoreDumperEntity.HP_PER_ROUND)
            .size(2.8f, 3.0f, 2.4f).shadow(1.4f).standIn("hall_monitor").add();

    /** On the Party Popper's model until it has its own. */
    public static final Enemy<BitBucketEntity> BIT_BUCKET = Enemy.boss("bit_bucket", BitBucketEntity::new, BitBucketEntity.HP_PER_ROUND)
            .size(3.4f, 3.6f, 3.0f).shadow(1.7f).standIn("party_popper").add();

    // The Sandbox's.
    public static final Enemy<EggTimerEntity> EGG_TIMER = Enemy.boss("egg_timer", EggTimerEntity::new, EggTimerEntity.HP_PER_ROUND)
            .size(3.0f, 3.4f, 2.4f).shadow(1.4f).add();

    public static final Enemy<SkipperEntity> SKIPPER = Enemy.boss("skipper", SkipperEntity::new, SkipperEntity.HP_PER_ROUND)
            .size(2.8f, 3.6f, 2.6f).shadow(1.4f).add();

    public static final Enemy<BrainFreezeEntity> BRAIN_FREEZE = Enemy.boss("brain_freeze", BrainFreezeEntity::new, BrainFreezeEntity.HP_PER_ROUND)
            .size(2.4f, 3.6f, 2.6f).shadow(1.2f).add();

    public static final Enemy<JackEntity> JACK = Enemy.boss("jack", JackEntity::new, JackEntity.HP_PER_ROUND)
            .size(2.8f, 4.4f, 3.4f).shadow(1.4f).add();

    /** The Sandbox's last. */
    public static final Enemy<CastleKingEntity> CASTLE_KING = Enemy.boss("castle_king", CastleKingEntity::new, CastleKingEntity.HP_PER_ROUND)
            .size(3.4f, 5.0f, 4.2f).shadow(1.7f).add();
    /** The bosses of The Sandbox's two hidden Hookshot branches, on borrowed models until they have their own. */
    public static final Enemy<SweeperEntity> SWEEPER = Enemy.boss("sweeper", SweeperEntity::new, SweeperEntity.HP_PER_ROUND)
            .size(2.2f, 3.6f, 2.8f).shadow(1.1f).standIn("hall_monitor").add();

    public static final Enemy<StackerEntity> STACKER = Enemy.boss("stacker", StackerEntity::new, StackerEntity.HP_PER_ROUND)
            .size(3.0f, 4.0f, 1.8f).shadow(1.4f).standIn("high_striker").add();

    /** The last ones of the two worlds of layer 3 (docs/BOSSES.md §40 to §43). */
    public static final Enemy<ThermostatEntity> THERMOSTAT = Enemy.boss("thermostat", ThermostatEntity::new, ThermostatEntity.HP_PER_ROUND)
            .size(3.4f, 5.0f, 4.2f).shadow(1.7f).add();
    public static final Enemy<CollectorEntity> COLLECTOR = Enemy.boss("collector", CollectorEntity::new, CollectorEntity.HP_PER_ROUND)
            .size(3.4f, 5.0f, 4.2f).shadow(1.7f).add();

    /** The Frontier's last one (docs/layers/frontier). */
    public static final Enemy<com.killclaude.enemy.boss.ExpressEntity> EXPRESS = Enemy.boss("express", com.killclaude.enemy.boss.ExpressEntity::new, com.killclaude.enemy.boss.ExpressEntity.HP_PER_ROUND)
            .size(3.6f, 4.6f, 4.0f).shadow(2.2f).add();

    /** The Frontier's branch bosses. */
    public static final Enemy<com.killclaude.enemy.boss.PlayerPianoEntity> PLAYER_PIANO = Enemy.boss("player_piano", com.killclaude.enemy.boss.PlayerPianoEntity::new, com.killclaude.enemy.boss.PlayerPianoEntity.HP_PER_ROUND)
            .size(3.4f, 3.6f, 2.6f).shadow(1.6f).add();

    public static final Enemy<com.killclaude.enemy.boss.StampMillEntity> STAMP_MILL = Enemy.boss("stamp_mill", com.killclaude.enemy.boss.StampMillEntity::new, com.killclaude.enemy.boss.StampMillEntity.HP_PER_ROUND)
            .size(5.0f, 5.6f, 4.0f).shadow(2.4f).add();

    public static final Enemy<com.killclaude.enemy.boss.MailHookEntity> MAIL_HOOK = Enemy.boss("mail_hook", com.killclaude.enemy.boss.MailHookEntity::new, com.killclaude.enemy.boss.MailHookEntity.HP_PER_ROUND)
            .size(2.4f, 4.2f, 3.0f).shadow(1.4f).add();

    /** The Cache's branch bosses. */
    public static final Enemy<MagpieEntity> MAGPIE = Enemy.boss("magpie", MagpieEntity::new, MagpieEntity.HP_PER_ROUND)
            .size(2.4f, 3.2f, 2.4f).shadow(1.2f).add();
    public static final Enemy<SiphonEntity> SIPHON = Enemy.boss("siphon", SiphonEntity::new, SiphonEntity.HP_PER_ROUND)
            .size(2.8f, 3.6f, 2.4f).shadow(1.4f).add();
    public static final Enemy<AnglerEntity> ANGLER = Enemy.boss("angler", AnglerEntity::new, AnglerEntity.HP_PER_ROUND)
            .size(2.4f, 3.4f, 2.4f).shadow(1.2f).add();
    /** Cold Storage's branch bosses. */
    public static final Enemy<com.killclaude.enemy.boss.GoalkeeperEntity> GOALKEEPER = Enemy.boss("goalkeeper",
            com.killclaude.enemy.boss.GoalkeeperEntity::new, com.killclaude.enemy.boss.GoalkeeperEntity.HP_PER_ROUND)
            .size(3.0f, 3.0f, 2.2f).shadow(1.5f).add();
    public static final Enemy<com.killclaude.enemy.boss.BoilerEntity> BOILER = Enemy.boss("boiler",
            com.killclaude.enemy.boss.BoilerEntity::new, com.killclaude.enemy.boss.BoilerEntity.HP_PER_ROUND)
            .size(2.8f, 3.2f, 2.4f).shadow(1.4f).add();
    public static final Enemy<com.killclaude.enemy.boss.SkaterEntity> SKATER = Enemy.boss("skater",
            com.killclaude.enemy.boss.SkaterEntity::new, com.killclaude.enemy.boss.SkaterEntity.HP_PER_ROUND)
            .size(2.4f, 3.2f, 1.8f).shadow(1.2f).add();
    public static final Enemy<com.killclaude.enemy.boss.ConciergeEntity> CONCIERGE = Enemy.boss("concierge",
            com.killclaude.enemy.boss.ConciergeEntity::new, com.killclaude.enemy.boss.ConciergeEntity.HP_PER_ROUND)
            .size(2.4f, 3.6f, 2.6f).shadow(1.3f).add();
    public static final Enemy<com.killclaude.enemy.boss.FigureheadEntity> FIGUREHEAD = Enemy.boss("figurehead",
            com.killclaude.enemy.boss.FigureheadEntity::new, com.killclaude.enemy.boss.FigureheadEntity.HP_PER_ROUND)
            .size(2.4f, 4.4f, 3f).shadow(1.3f).add();
    public static final Enemy<com.killclaude.enemy.boss.GrandfatherEntity> GRANDFATHER = Enemy.boss("grandfather",
            com.killclaude.enemy.boss.GrandfatherEntity::new, com.killclaude.enemy.boss.GrandfatherEntity.HP_PER_ROUND)
            .size(1.8f, 4f, 2.8f).shadow(1f).add();

    public static final Enemy<com.killclaude.enemy.boss.PrompterEntity> PROMPTER = Enemy.boss("prompter",
            com.killclaude.enemy.boss.PrompterEntity::new, com.killclaude.enemy.boss.PrompterEntity.HP_PER_ROUND)
            .size(2.6f, 3.4f, 2f).shadow(1.4f).add();

    public static final Enemy<com.killclaude.enemy.boss.SphinxEntity> SPHINX = Enemy.boss("sphinx",
            com.killclaude.enemy.boss.SphinxEntity::new, com.killclaude.enemy.boss.SphinxEntity.HP_PER_ROUND)
            .size(2.6f, 2.8f, 2f).shadow(1.5f).add();

    /** The Tutorial's prisoner. Not an enemy: it has no tags and no cost. */
    public static final Enemy<KeeperEntity> KEEPER = Enemy.of("keeper", KeeperEntity::new)
            .size(0.6f, 0.9f, 0.6f).speed(0.25).sight(64).add();

    /** What the Greenhouse's lessons are given on. Not an enemy either. */
    public static final Enemy<SproutEntity> SPROUT = Enemy.of("sprout", SproutEntity::new)
            .size(2.2f, 5.6f, 4.4f).shadow(0.8f).immovable().add();

    // updateInterval is longer than any projectile lives: velocity is constant, so the client simulates
    // the flight itself from the spawn packet and is never snapped by position corrections.
    public static final DeferredHolder<EntityType<?>, EntityType<EnemyProjectileEntity>> ENEMY_PROJECTILE = ENTITY_TYPES.register(KcIds.ENEMY_PROJECTILE.getPath(),
            () -> EntityType.Builder.<EnemyProjectileEntity>of(EnemyProjectileEntity::new, MobCategory.MISC)
                    .sized(EnemyProjectileEntity.SIZE, EnemyProjectileEntity.SIZE).fireImmune().noSave().noSummon()
                    .clientTrackingRange(8).updateInterval(200).setShouldReceiveVelocityUpdates(true)
                    .build(KcIds.ENEMY_PROJECTILE.toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<PatchEntity>> PATCH = ENTITY_TYPES.register("patch",
            () -> EntityType.Builder.<PatchEntity>of(PatchEntity::new, MobCategory.MISC)
                    .sized(0.5f, 0.1f).fireImmune().noSave().noSummon().clientTrackingRange(8).updateInterval(200).setShouldReceiveVelocityUpdates(false)
                    .build(KcIds.id("patch").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<ParcelEntity>> PARCEL = ENTITY_TYPES.register("parcel",
            () -> EntityType.Builder.<ParcelEntity>of(ParcelEntity::new, MobCategory.MISC)
                    .sized(ParcelEntity.SIZE, ParcelEntity.SIZE).fireImmune().noSave().noSummon()
                    .clientTrackingRange(8).updateInterval(200).setShouldReceiveVelocityUpdates(false)
                    .build(KcIds.id("parcel").toString()));

    /** What a Guardrail raises. */
    public static final DeferredHolder<EntityType<?>, EntityType<BarrierEntity>> BARRIER = ENTITY_TYPES.register("barrier",
            () -> EntityType.Builder.<BarrierEntity>of(BarrierEntity::new, MobCategory.MISC)
                    .sized(BarrierEntity.THICK, BarrierEntity.HEIGHT).fireImmune().noSave().noSummon().clientTrackingRange(8).updateInterval(200).setShouldReceiveVelocityUpdates(false)
                    .build(KcIds.id("barrier").toString()));

    /** The Fine Print's branch bosses. */
    public static final Enemy<com.killclaude.enemy.boss.PaperDragonEntity> PAPER_DRAGON = Enemy.boss("paper_dragon",
            com.killclaude.enemy.boss.PaperDragonEntity::new, com.killclaude.enemy.boss.PaperDragonEntity.HP_PER_ROUND)
            .size(4.6f, 4.2f, 2.0f).shadow(2.4f).add();
    public static final Enemy<com.killclaude.enemy.boss.TallTaleEntity> TALL_TALE = Enemy.boss("tall_tale",
            com.killclaude.enemy.boss.TallTaleEntity::new, com.killclaude.enemy.boss.TallTaleEntity.HP_PER_ROUND)
            .size(1.3f, 1.8f, 1.4f).shadow(0f).add();
    public static final Enemy<com.killclaude.enemy.boss.StaplerEntity> STAPLER = Enemy.boss("stapler",
            com.killclaude.enemy.boss.StaplerEntity::new, com.killclaude.enemy.boss.StaplerEntity.HP_PER_ROUND)
            .size(2.6f, 2.2f, 1.4f).shadow(1.3f).add();

    /** The Fine Print's final boss. */
    public static final Enemy<com.killclaude.enemy.boss.GhostwriterEntity> GHOSTWRITER = Enemy.boss("ghostwriter",
            com.killclaude.enemy.boss.GhostwriterEntity::new, com.killclaude.enemy.boss.GhostwriterEntity.HP_PER_ROUND)
            .size(4.0f, 6.0f, 4.8f).shadow(2.0f).add();

    /** What The Tutorial throws about: its keys and its exclamation marks. */
    public static final DeferredHolder<EntityType<?>, EntityType<KeyCapEntity>> TUTORIAL_KEY = ENTITY_TYPES.register(KcIds.ATK_TUTORIAL_KEY.getPath(),
            () -> EntityType.Builder.<KeyCapEntity>of(KeyCapEntity::new, MobCategory.MISC).sized(KeyCapEntity.SIZE, KeyCapEntity.HEIGHT)
                    .fireImmune().noSave().noSummon().clientTrackingRange(8).updateInterval(20).build(KcIds.ATK_TUTORIAL_KEY.toString()));
    /** What The Concierge throws. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.killclaude.enemy.boss.SuitcaseEntity>> SUITCASE = ENTITY_TYPES.register("suitcase",
            () -> EntityType.Builder.<com.killclaude.enemy.boss.SuitcaseEntity>of(com.killclaude.enemy.boss.SuitcaseEntity::new, MobCategory.MISC).sized(0.9f, 0.45f)
                    .fireImmune().noSave().noSummon().clientTrackingRange(8).updateInterval(1).build("suitcase"));
    public static final DeferredHolder<EntityType<?>, EntityType<MarkEntity>> TUTORIAL_MARK = ENTITY_TYPES.register(KcIds.ATK_TUTORIAL_MARK.getPath(),
            () -> EntityType.Builder.<MarkEntity>of(MarkEntity::new, MobCategory.MISC).sized(1.1f, 1.4f)
                    .fireImmune().noSave().noSummon().clientTrackingRange(8).updateInterval(1).build(KcIds.ATK_TUTORIAL_MARK.toString()));

    /** The Skipper's anchor while it sticks in the deck. */
    public static final DeferredHolder<EntityType<?>, EntityType<SkipperAnchorEntity>> SKIPPER_ANCHOR = ENTITY_TYPES.register("skipper_anchor",
            () -> EntityType.Builder.<SkipperAnchorEntity>of(SkipperAnchorEntity::new, MobCategory.MISC).sized(2.2f, 2f)
                    .fireImmune().noSave().noSummon().clientTrackingRange(8).updateInterval(1).build(KcIds.id("skipper_anchor").toString()));

    /** One arm of The Collector. */
    public static final DeferredHolder<EntityType<?>, EntityType<CollectorArmEntity>> COLLECTOR_ARM = ENTITY_TYPES.register("collector_arm",
            () -> EntityType.Builder.<CollectorArmEntity>of(CollectorArmEntity::new, MobCategory.MISC).sized(1.6f, 4.4f).eyeHeight(2.2f)
                    .fireImmune().noSave().noSummon().clientTrackingRange(8).updateInterval(1).build(KcIds.id("collector_arm").toString()));

    /** A boss that was freed and helps against The Tutorial. */
    public static final DeferredHolder<EntityType<?>, EntityType<FriendEntity>> TUTORIAL_FRIEND = ENTITY_TYPES.register("tutorial_friend",
            () -> EntityType.Builder.<FriendEntity>of(FriendEntity::new, MobCategory.MISC).sized(2.6f, 3.2f)
                    .fireImmune().noSave().noSummon().clientTrackingRange(8).updateInterval(1).build(KcIds.id("tutorial_friend").toString()));

    static void add(Enemy<?> enemy) {
        ALL.put(enemy.id(), enemy);
    }

    /** Everything in the list, bosses included, in its order. */
    public static Collection<Enemy<?>> all() {
        return Collections.unmodifiableCollection(ALL.values());
    }

    /** What fights buy from. */
    public static List<Enemy<?>> forSale() {
        return ALL.values().stream().filter(e -> e.cost() > 0).toList();
    }

    public static @Nullable Enemy<?> of(EntityType<?> type) {
        return ALL.get(EntityType.getKey(type));
    }

    static void registerAttributes(EntityAttributeCreationEvent event) {
        for (Enemy<?> enemy : ALL.values()) event.put(enemy.get(), enemy.attributes());
        event.put(TUTORIAL_MARK.get(), Mob.createMobAttributes().build());
        event.put(SKIPPER_ANCHOR.get(), Mob.createMobAttributes().build());
        event.put(COLLECTOR_ARM.get(), Mob.createMobAttributes().add(Attributes.KNOCKBACK_RESISTANCE, 1).build());
        event.put(TUTORIAL_FRIEND.get(), Mob.createMobAttributes().build());
    }
}
