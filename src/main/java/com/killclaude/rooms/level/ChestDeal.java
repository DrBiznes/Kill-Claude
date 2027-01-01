package com.killclaude.rooms.level;

import com.killclaude.combat.Luck;
import com.killclaude.combat.Move;
import com.killclaude.director.Economy;
import com.killclaude.rooms.chest.ChestKind;
import it.unimi.dsi.fastutil.HashCommon;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import org.jetbrains.annotations.Nullable;

/** Which spots of a level hold a chest in one run, and which kind (docs/LOOT.md). The seed alone decides. */
public final class ChestDeal {
    private ChestDeal() {}

    /** Two chests stand at least this far apart, as long as there are spots left for it. The starters stand at some of the {@code NEAR} spots closest to the shrine. */
    private static final double APART = 34;
    private static final int NEAR = 5;

    /**
     * Three in four are small, and they stand at a few of the level's many spots, so that no two runs are the same walk. Some of the open spots nearest the combat shrine always hold small ones, so its pay can be spent right there, and one near the
     * final fight is medical. The best two, a golden and a large one, are in secrets that take two different moves, whatever the party
     * can do so far: moves are found on the way. On a map without those, the golden one is at a hidden spot and the large one at the
     * hardest spot left. Every map has the same chests in all ({@link Economy#CHESTS}), so every layer costs the same to buy out.
     *
     * @param luck  the party's when the layer began ({@link Luck}): more chests, and good ones likelier
     * @param layer of the run, from 1: the deeper, the likelier a Rare or Red weapon chest
     */
    public static Map<Site.ChestSpot, ChestKind> deal(Site site, long seed, double luck, int layer) {
        // Mixed, because neighbouring seeds shuffle almost alike and some spots would never come up.
        Random random = new Random(HashCommon.mix(seed ^ site.id.hashCode() ^ 0xC4E57L));
        List<Site.ChestSpot> rest = new ArrayList<>(site.chestSpots);
        Collections.shuffle(rest, random);
        List<Site.Secret> secrets = new ArrayList<>(site.secrets);
        Collections.shuffle(secrets, random);
        Set<Move> taken = EnumSet.noneOf(Move.class);
        secrets.removeIf(s -> !taken.add(s.move()));
        boolean secret = secrets.size() >= 2;
        // Dealt by share: all but the best two.
        int shared = Economy.CHESTS - Economy.BEST + (int) Math.round(Math.clamp(luck, 0, Economy.MORE_CHESTS));
        // In the open, or hidden: the best two as well, where no secret holds them.
        int count = Math.min(rest.size(), shared + (secret ? 0 : Economy.BEST));
        Map<Site.ChestSpot, ChestKind> out = new LinkedHashMap<>();

        site.shrines.stream().filter(s -> s.kind() == Site.ShrineKind.COMBAT).findFirst().ifPresent(shrine -> rest.stream()
                .filter(c -> c.reach() == Site.Reach.PLAIN).sorted(near(shrine.pos())).limit(NEAR).toList().stream()
                .sorted(Comparator.comparingInt(rest::indexOf)).limit(Economy.STARTERS).toList().forEach(c -> put(out, rest, c, ChestKind.SMALL)));
        if (!secret) rest.stream().filter(c -> c.reach() == Site.Reach.HIDDEN).findFirst().ifPresent(c -> put(out, rest, c, ChestKind.GOLDEN));
        int medical = Math.max(1, (int) Math.round(shared * Economy.MEDICAL_SHARE));
        BlockPos finale = finale(site);
        if (finale != null) {
            // One of the three nearest, not always the same.
            List<Site.ChestSpot> close = rest.stream().filter(c -> c.reach() != Site.Reach.HIDDEN).sorted(near(finale)).limit(3).toList();
            if (!close.isEmpty()) {
                put(out, rest, close.get(random.nextInt(close.size())), ChestKind.MEDICAL);
                medical--;
            }
        }

        List<ChestKind> kinds = new ArrayList<>();
        // The one a secret would hold.
        if (!secret) kinds.add(ChestKind.LARGE);
        for (int i = (int) Math.round(shared * Economy.LARGE_SHARE); i > 0; i--) kinds.add(ChestKind.LARGE);
        for (int i = (int) Math.round(shared * Economy.WEAPON_SHARE); i > 0; i--) kinds.add(ChestKind.WEAPON);
        for (; medical > 0; medical--) kinds.add(ChestKind.MEDICAL);
        // Once the secrets have the golden chest, one out in the open is an event.
        if (secret && !kinds.isEmpty() && random.nextDouble() < Luck.chance(Economy.GOLDEN_IN_THE_OPEN, luck)) kinds.set(0, ChestKind.GOLDEN);
        if (random.nextDouble() < Economy.SECOND_WEAPON_CHEST) kinds.add(ChestKind.WEAPON);
        List<Site.ChestSpot> more = new ArrayList<>();
        for (Site.ChestSpot spot : rest) if (more.size() < count - out.size() && Stream.concat(out.keySet().stream(), more.stream()).allMatch(c -> c.pos().distSqr(spot.pos()) >= APART * APART)) more.add(spot);
        for (Site.ChestSpot spot : rest) if (more.size() < count - out.size() && !more.contains(spot)) more.add(spot);
        // Hardest first, for the best. The sort keeps the shuffled order among equals.
        more.sort(Comparator.comparing(Site.ChestSpot::reach).reversed());
        for (int i = 0; i < more.size(); i++) out.put(more.get(i), i < kinds.size() ? kinds.get(i) : ChestKind.SMALL);

        if (secret) {
            out.put(secrets.get(0).spot(), ChestKind.GOLDEN);
            out.put(secrets.get(1).spot(), ChestKind.LARGE);
        }
        // Their rarity last, from numbers of its own, so that it moves no chest.
        Random rarity = new Random(HashCommon.mix(seed ^ site.id.hashCode() ^ 0x9A7E5L));
        out.replaceAll((spot, kind) -> kind == ChestKind.WEAPON ? Economy.weaponChest(rarity.nextDouble(), layer, luck) : kind);
        return out;
    }

    /** For the playground: a Shrine of Chance on every layer, to try it. */
    public static volatile boolean alwaysChance;

    /**
     * The small chest whose spot holds a Shrine of Chance this run, or null: most layers have none. Never one of the three beside the
     * combat shrine, whose pay is spent there, and only out in the open.
     */
    public static Site.@Nullable ChestSpot chance(Site site, long seed, Map<Site.ChestSpot, ChestKind> dealt) {
        Random random = new Random(HashCommon.mix(seed ^ site.id.hashCode() ^ 0xC4A2CEL));
        if (random.nextDouble() >= Economy.CHANCE_SHRINE && !alwaysChance) return null;
        List<Site.ChestSpot> starters = site.shrines.stream().filter(s -> s.kind() == Site.ShrineKind.COMBAT).findFirst().map(shrine -> site.chestSpots.stream()
                .filter(c -> c.reach() == Site.Reach.PLAIN).sorted(near(shrine.pos())).limit(NEAR).toList()).orElse(List.of());
        List<Site.ChestSpot> small = dealt.entrySet().stream().filter(e -> e.getValue() == ChestKind.SMALL && e.getKey().reach() == Site.Reach.PLAIN && !starters.contains(e.getKey()))
                .map(Map.Entry::getKey).toList();
        return small.isEmpty() ? null : small.get(random.nextInt(small.size()));
    }

    private static void put(Map<Site.ChestSpot, ChestKind> out, List<Site.ChestSpot> rest, Site.ChestSpot spot, ChestKind kind) {
        out.put(spot, kind);
        rest.remove(spot);
    }

    private static Comparator<Site.ChestSpot> near(BlockPos pos) {
        return Comparator.comparingDouble(c -> c.pos().distSqr(pos));
    }

    private static @Nullable BlockPos finale(Site site) {
        if (site.examFloor != null) return BlockPos.containing(site.examFloor.centre());
        return site.examTrigger == null ? null : BlockPos.containing(site.examTrigger.getCenter());
    }
}
