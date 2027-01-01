package com.killclaude.sound;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Sounds with a name of our own (docs/SOUND.md §4). What each one is made of stands in {@code sounds.json}, so it can be changed without
 * touching code, together with its subtitle {@code killclaude.subtitle.<name>}, whose text is in {@code lang/en_us/music.json}.
 */
public final class KcSounds {
    private KcSounds() {}

    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, KillClaude.MODID);

    public static final DeferredHolder<SoundEvent, SoundEvent> JUKEBOX_CHANGE = sound("jukebox.change"), JUKEBOX_STOP = sound("jukebox.stop");

    /** Enemies by what they are made of, see {@code EnemyVoice}. */
    public static final DeferredHolder<SoundEvent, SoundEvent> CRYSTAL_HURT = sound("enemy.crystal.hurt"), CRYSTAL_DEATH = sound("enemy.crystal.death"),
            SCREEN_HURT = sound("enemy.screen.hurt"), SCREEN_DEATH = sound("enemy.screen.death"), METAL_HURT = sound("enemy.metal.hurt"), METAL_DEATH = sound("enemy.metal.death"),
            WOOD_HURT = sound("enemy.wood.hurt"), WOOD_DEATH = sound("enemy.wood.death"), CLOTH_HURT = sound("enemy.cloth.hurt"), CLOTH_DEATH = sound("enemy.cloth.death"),
            SAND_HURT = sound("enemy.sand.hurt"), SAND_DEATH = sound("enemy.sand.death"), ICE_HURT = sound("enemy.ice.hurt"), ICE_DEATH = sound("enemy.ice.death");
    /** Under every death: it switches off. */
    public static final DeferredHolder<SoundEvent, SoundEvent> ENEMY_OFF = sound("enemy.off");

    /** The same warning for the same kind of attack: something comes down, along a line, out of the air, or out of itself. */
    public static final DeferredHolder<SoundEvent, SoundEvent> WARN_SLAM = sound("warn.slam"), WARN_LINE = sound("warn.line"), WARN_THROW = sound("warn.throw"), WARN_BLAST = sound("warn.blast");

    /** Hop Count: soft throws and glassy clicks, no beeps. */
    public static final DeferredHolder<SoundEvent, SoundEvent> HOP_CAST = sound("wand.hop.cast"), HOP_BOUNCE = sound("wand.hop.bounce"), HOP_HIT = sound("wand.hop.hit"), HOP_FLOOD = sound("wand.hop.flood");

    public static final DeferredHolder<SoundEvent, SoundEvent> BOSS_ENTER = sound("boss.enter"), BOSS_NAME = sound("boss.name"), BOSS_FREED = sound("boss.freed"), BOSS_FREED_ECHO = sound("boss.freed.echo");

    /** An achievement's toast: two soft notes, the second a fifth up (docs/SOUND.md §4). Played twice, once for each note. */
    public static final DeferredHolder<SoundEvent, SoundEvent> ACHIEVEMENT = sound("ui.achievement");

    /** What the guns of ours share ({@code combat/gun/own}): a hit of a Rare or better, and a payoff that is one step away, lost, or here. */
    public static final DeferredHolder<SoundEvent, SoundEvent> GUN_IMPACT = sound("gun.kit.impact"), GUN_CHARGED = sound("gun.kit.charged"), GUN_LOST = sound("gun.kit.lost"), GUN_PAYOFF = sound("gun.kit.payoff");

    /** A sound of one gun, {@code gun.<gun>.<name>}, for that gun's own folder. */
    public static DeferredHolder<SoundEvent, SoundEvent> gun(String gun, String name) {
        return sound("gun." + gun + "." + name);
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(KcIds.id(name)));
    }

    static void init(IEventBus modBus) {
        SOUNDS.register(modBus);
    }

    public static List<String> names() {
        return SOUNDS.getEntries().stream().map(sound -> sound.getId().getPath()).toList();
    }
}
