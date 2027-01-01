package com.killclaude.rooms.content.frontier;

import com.killclaude.KcIds;
import com.killclaude.enemy.boss.ExpressEntity;
import com.killclaude.layout.FinalBoss;
import com.killclaude.layout.Layer;
import com.killclaude.layout.Wings.Wing;
import com.killclaude.rooms.content.frontier.hidden.heist.Heist;
import com.killclaude.rooms.content.frontier.hidden.last_call.LastCall;
import com.killclaude.rooms.content.frontier.hidden.short_fuse.ShortFuse;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/**
 * The Frontier (docs/layers/frontier/README.md), one of the two worlds a run's second layer can be ({@code Layers.ROUTE}).
 * The Derby and Few-Shot are won on the land, Last Call is through the saloon's doors, and until The Express is built another
 * world's last boss waits on the turntable.
 */
public final class FrontierLayer {
    private FrontierLayer() {}

    public static final Wing DERBY = new Wing(FrontierRun.DERBY, null, null, Blocks.ORANGE_WOOL, 0xE08A3C,
            "A horse race round the ranch against Odds-On on his clockwork horse, three heats, each harder. Carrots are the sprint. No fighting: the wool is won by winning heat three.");
    public static final Wing FEW_SHOT = new Wing(FrontierRun.FEW_SHOT, null, null, Blocks.YELLOW_WOOL, 0xE8C63A,
            "A shooting gallery with a lent pea shooter: three rounds of tin targets, each with a score to beat and thirty shots. No fighting: the wool is won by passing round three.");
    public static final Wing LAST_CALL = new Wing(LastCall.ID, LastCall::build, com.killclaude.enemy.EnemyEntities.PLAYER_PIANO.id(), Blocks.BROWN_WOOL, 0x8A5A2B,
            "A bar-room brawl in a saloon. Weapons count for little: the party fights with Tool Use, which grabs and throws the kegs.");

    public static final Wing SHORT_FUSE = new Wing(ShortFuse.ID, ShortFuse::build, com.killclaude.enemy.EnemyEntities.STAMP_MILL.id(), Blocks.RED_WOOL, 0xC0392B,
            "A mine, and the world's puzzle. The party is lent dynamite: throw a lit stick, cut its fuse to 1, 3 or 6 seconds. Blasts break gold-flecked rock, throw an ore cart along its trench and hurt enemies; timing them is the puzzle.");

    public static final Wing HEIST = new Wing(Heist.ID, Heist::build, com.killclaude.enemy.EnemyEntities.MAIL_HOOK.id(), Blocks.GRAY_WOOL, 0x7D8590,
            "A train robbery with the Hookshot, which it lends: a fight in and on two passenger cars, where a red signal arm sweeps one half of the roofs; a puzzle over two gaps, where mail sacks on posts go by, or hooks to swing on, and a weight on a scale says which; and a fight in the dining car. A sack a player hooks can be thrown at enemies. Whoever falls off is put back.");

    /** The locomotive on the turntable. Its levers are the land's ({@link FrontierRun}). */
    public static final FinalBoss EXPRESS = new FinalBoss(KcIds.id("express"), false, (boss, floor, branches) -> ((ExpressEntity) boss).setYard(floor.yard("express")));

    public static final Layer LAYER = new Layer(Frontier.ID, List.of(), (map, buildings) -> Frontier.build(), List.of(DERBY, FEW_SHOT, LAST_CALL, SHORT_FUSE, HEIST), List.of(EXPRESS));
}
