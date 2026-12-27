package com.killclaude.rooms.finale;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.Stat;
import com.killclaude.combat.StatSheet;
import com.killclaude.director.BossBattle;
import com.killclaude.enemy.boss.FinalBossEntity;
import com.killclaude.enemy.boss.TutorialEntity;
import com.killclaude.rooms.content.onboarding.TutorialArena;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import java.util.List;
import java.util.Random;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/**
 * Every final boss, one entry each, and which of its layer's a run gets (docs/BOSSES.md §1a). A new one is its class, its model,
 * its text and a line here. It can fight on any layer's {@link FinaleFloor}.
 */
public final class FinalBosses {
    private FinalBosses() {}

    /** Tells the entity about the room and the run, before it is added to the world and again if its chunk was reloaded. */
    @FunctionalInterface
    public interface Entrance {
        /** @param branches what the party finished, in that order */
        void enter(FinalBossEntity boss, FinaleFloor floor, List<String> branches);
    }

    /**
     * @param entity also its name in the texts: {@code killclaude.boss.<path>.enter}, {@code .round1} and {@code .round2}
     * @param piers  it needs the four piers
     */
    public record FinalBoss(ResourceLocation entity, int layer, boolean piers, Entrance entrance) {
        public String id() {
            return entity.getPath();
        }

        public Component title() {
            return Component.translatable("entity." + entity.getNamespace() + "." + entity.getPath());
        }
    }

    private static final List<FinalBoss> ALL = List.of(
            new FinalBoss(KcIds.TUTORIAL, 1, true, (boss, floor, branches) -> TutorialArena.enter((TutorialEntity) boss, floor, branches)));

    public static List<FinalBoss> all() {
        return ALL;
    }

    public static @Nullable FinalBoss byId(String id) {
        return ALL.stream().filter(b -> b.id().equals(id)).findFirst().orElse(null);
    }

    /** By the seed alone, so a run that is left and picked up again has the same one, and nothing has to be saved. A layer without one of its own borrows the first. */
    public static FinalBoss pick(int layer, long seed) {
        List<FinalBoss> here = ALL.stream().filter(b -> b.layer() == layer).toList();
        return here.isEmpty() ? ALL.getFirst() : here.get(new Random(seed ^ 0xF17A1L).nextInt(here.size()));
    }

    /**
     * @param mountains mountain shrines used: each makes it half as tough again and hit a quarter harder
     * @param health    its own is multiplied by this, for the difficulty
     */
    public static BossBattle fight(FinalBoss which, LiveSite live, List<String> branches, int party, int mountains, double health, long seed) {
        FinaleFloor floor = new FinaleFloor(live);
        if (which.piers()) floor.raisePiers();
        Site.Boss spec = new Site.Boss(which.entity(), live.site.examFloor.centre(), (site, boss) -> {
            which.entrance().enter((FinalBossEntity) boss, floor, branches);
            if (mountains > 0) Combat.api().stats(boss).setModifier(KcIds.id("mountains"), Stat.DAMAGE, StatSheet.Op.MULTIPLY, 1 + 0.25 * mountains);
        }, (site, round) -> floor.say(Component.translatable("killclaude.boss." + which.id() + ".round" + round)), player -> {});
        return new BossBattle(live, spec, live.site.examSpawns, party, health * (1 + 0.5 * mountains), seed);
    }
}
