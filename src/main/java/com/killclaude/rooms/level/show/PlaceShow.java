package com.killclaude.rooms.level.show;

import com.killclaude.layout.Wings;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.run.Run;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.PinkPetalsBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A wool goes into the monument: it flies from the hand and grows to fill its socket, the bed blooms outwards from it, a
 * beam goes up, hours light, and rockets go off. The second one also wakes the sundial.
 */
public final class PlaceShow extends Show {
    private static final int LAND = 16, WAKE = 50;
    private static final float BEAM = 26;

    private final Wings.Wing wing;
    private final Site.Dial dial;
    private final Site.Socket socket;
    private final int count;
    private final Vec3 from, to;
    private final Prop wool;
    private final List<BlockPos> sun;
    private Prop beam, core;

    /** @param count how many are in now, this one included */
    public PlaceShow(LiveSite site, String wing, Site.Dial dial, int slot, int count, ServerPlayer player) {
        super(site);
        this.wing = Wings.get(wing);
        this.dial = dial;
        this.socket = dial.sockets().get(slot);
        this.count = count;
        BlockPos o = site.site.origin;
        this.from = player.getEyePosition().subtract(o.getX(), o.getY() + 0.5, o.getZ()).add(player.getLookAngle().scale(0.6));
        this.to = socket.middle();
        this.wool = keep(Prop.item(site, "kc_show_place_" + wing, new ItemStack(this.wing.wool()), from, 0.3f));
        this.sun = count == Run.WOOLS_NEEDED ? new ArrayList<>(dial.sun().keySet()) : List.of();
    }

    /** How it all looks afterwards, at once: for runs that start with wools in. */
    public static void skip(LiveSite site, String wing, Site.Dial dial, int slot, int count) {
        Site.Socket socket = dial.sockets().get(slot);
        after(dial, slot, wing, count).forEach(site::set);
        site.label("wool_" + slot, Wings.get(wing).title(), 0xFFFFFF, socket.middle().add(0, 0.4, 1.5));
    }

    /** Every block a wool changes once its show is over. */
    public static Map<BlockPos, BlockState> after(Site.Dial dial, int slot, String wing, int count) {
        Map<BlockPos, BlockState> out = new LinkedHashMap<>();
        Site.Socket socket = dial.sockets().get(slot);
        Wings.Wing w = Wings.get(wing);
        for (BlockPos cell : socket.cells()) out.put(cell, w.wool().defaultBlockState());
        for (BlockPos soil : socket.bed()) grow(out::put, dial, w, soil);
        for (BlockPos p : socket.band()) out.put(p, band(dial, w, p));
        for (int hour = (count - 1) * 4; hour < Math.min(count * 4, dial.marks().size()); hour++) out.put(dial.marks().get(hour), dial.lit());
        if (count == Run.WOOLS_NEEDED) out.putAll(dial.sun());
        return out;
    }

    private static BlockState band(Site.Dial dial, Wings.Wing wing, BlockPos cell) {
        return dial.tint() == null ? Dyed.block(wing, "concrete") : dial.tint().of(cell, Dyed.dye(wing));
    }

    @Override
    protected boolean play() {
        int color = wing.color();
        BlockPos spot = BlockPos.containing(to);
        if (t < LAND) {
            if (t == 0) site.sound(spot, SoundEvents.PHANTOM_FLAP, 0.7f, 1.4f);
            if (t % 2 == 0) {
                double k = ease((t + 2) / (double) LAND);
                wool.pose(from.lerp(to, k).add(0, Math.sin(k * Math.PI) * 1.8, 0), new Quaternionf().rotateY((float) ((1 - k) * Math.PI * 2)), new Vector3f((float) (0.3 + 1.65 * k)), 2);
            }
            particles(dust(color, 1.2f), from.lerp(to, ease(t / (double) LAND)).add(0, Math.sin(ease(t / (double) LAND) * Math.PI) * 1.8, 0), 4, 0.2, 0);
            return false;
        }
        int at = t - LAND;
        if (at == 0) land(spot, color);
        // Up fast, then thinner until it is gone.
        if (at == 2) stretch(1f, BEAM, 10);
        if (at == 40) stretch(0f, BEAM, 14);
        if (at == 56) {
            beam.discard();
            core.discard();
        }
        if (at < 34 && at % 3 == 0) {
            double a = at * 0.5;
            for (int i = 0; i < 3; i++) particles(dust(color, 1.4f), to.add(Math.cos(a + i * 2.1) * 1.7, at * 0.12, Math.sin(a + i * 2.1) * 1.7), 2, 0.05, 0);
        }

        bloom(at);
        // A third of the hours for each wool, one after the other, in step with the victory piece (sound/client/Victory).
        if (at >= 12 && (at - 12) % 6 == 0 && (at - 12) / 6 < 4) {
            int hour = (count - 1) * 4 + (at - 12) / 6;
            if (hour < dial.marks().size()) {
                BlockPos mark = dial.marks().get(hour);
                site.set(mark, dial.lit());
                particles(ParticleTypes.END_ROD, Vec3.atBottomCenterOf(mark.above()), 6, 0.2, 0.04);
                site.sound(mark, SoundEvents.NOTE_BLOCK_BELL.value(), 1f, (float) Math.pow(2, (new int[] {0, 4, 7, 12}[(at - 12) / 6] - 6 + count) / 12.0));
            }
        }
        if (at >= WAKE && at - WAKE < 20 && !sun.isEmpty()) wake(at - WAKE);
        return at >= 80;
    }

    private void land(BlockPos spot, int color) {
        wool.discard();
        for (BlockPos cell : socket.cells()) site.set(cell, wing.wool().defaultBlockState());
        site.label("wool_" + dial.sockets().indexOf(socket), wing.title(), 0xFFFFFF, to.add(0, 0.4, 1.5));
        site.sound(spot, SoundEvents.BEACON_ACTIVATE, 1f, 1f);
        site.sound(spot, SoundEvents.WOOL_PLACE, 1f, 0.6f);
        particles(ParticleTypes.END_ROD, to, 40, 0.7, 0.1);
        burst(to.add(0, 2.5, 0), bang(FireworkExplosion.Shape.LARGE_BALL, color, 0xFFFFFF, true, false));
        beam = keep(Prop.block(site, "kc_show_beam", Dyed.block(wing, "stained_glass"), to.add(0, 1, 0), new Vector3f(0.01f)));
        core = keep(Prop.block(site, "kc_show_beam", Blocks.WHITE_CONCRETE.defaultBlockState(), to.add(0, 1, 0), new Vector3f(0.01f)));
        int n = 4 + count * 3;
        for (int i = 0; i < n; i++) {
            double a = i * 2.4;
            Vec3 start = dial.centre().add(Math.cos(a) * 7, -3, Math.sin(a) * 7);
            FireworkExplosion.Shape shape = switch (i % 4) {
                case 0 -> FireworkExplosion.Shape.LARGE_BALL;
                case 1 -> FireworkExplosion.Shape.STAR;
                case 2 -> FireworkExplosion.Shape.BURST;
                default -> FireworkExplosion.Shape.SMALL_BALL;
            };
            rocket(8 + i * 6, start, Math.cos(a) * 3, Math.sin(a) * 3, 15 + i % 3 * 3, bang(shape, color, i % 2 == 0 ? 0xFFFFFF : 0xFFD866, i % 2 == 0, i % 3 == 0));
        }
    }

    private void stretch(float width, float height, int ticks) {
        float outer = width * 0.9f, inner = width * 0.35f;
        beam.pose(to.add(-outer / 2, 1, -outer / 2), new Quaternionf(), new Vector3f(outer, height, outer), ticks);
        core.pose(to.add(-inner / 2, 1, -inner / 2), new Quaternionf(), new Vector3f(inner, height, inner), ticks);
    }

    /** The bed wakes from the socket outwards, all of it in about two seconds. */
    private void bloom(int at) {
        List<BlockPos> bed = socket.bed();
        int span = 44, first = Math.min(bed.size(), bed.size() * at / span), last = Math.min(bed.size(), bed.size() * (at + 1) / span);
        List<BlockPos> band = socket.band();
        for (int i = Math.min(band.size(), band.size() * at / 20); i < Math.min(band.size(), band.size() * (at + 1) / 20); i++) {
            site.set(band.get(i), band(dial, wing, band.get(i)));
            particles(dust(wing.color(), 1.2f), Vec3.atBottomCenterOf(band.get(i).above()), 3, 0.25, 0);
        }
        for (int i = first; i < last; i++) {
            BlockPos soil = bed.get(i), over = dial.tint() == null ? soil.above() : soil;
            grow(site::set, dial, wing, soil);
            particles(dust(wing.color(), 1.3f), Vec3.atCenterOf(over), 4, 0.3, 0);
            if (i % 3 == 0) particles(dial.tint() == null ? ParticleTypes.HAPPY_VILLAGER : ParticleTypes.END_ROD, Vec3.atCenterOf(over), 2, 0.3, 0);
        }
        if (first < last && at % 5 == 0) site.sound(bed.get(first), dial.tint() == null ? SoundEvents.BONE_MEAL_USE : SoundEvents.AMETHYST_BLOCK_CHIME, 0.8f, 0.9f + at * 0.012f);
    }

    /** A flower bed blooms. Any other monument's bed takes the colour as its design says. */
    private static void grow(BiConsumer<BlockPos, BlockState> site, Site.Dial dial, Wings.Wing wing, BlockPos soil) {
        if (dial.tint() != null) {
            site.accept(soil, dial.tint().of(soil, Dyed.dye(wing)));
            return;
        }
        double k = Mix.unit(Mix.hash(77, soil.getX(), soil.getY(), soil.getZ()));
        // No flower is cyan or lime, so there the carpet does more of the work.
        boolean plain = wing.wool() == Blocks.CYAN_WOOL || wing.wool() == Blocks.LIME_WOOL;
        site.accept(soil, Blocks.MOSS_BLOCK.defaultBlockState());
        if (k < (plain ? 0.4 : 0.12)) site.accept(soil.above(), Dyed.block(wing, "carpet"));
        else plant(site, soil.above(), Dyed.flowers(wing)[k < 0.55 ? 0 : k < 0.82 ? 1 : 2]);
    }

    private static void plant(BiConsumer<BlockPos, BlockState> site, BlockPos at, Block kind) {
        BlockState state = kind.defaultBlockState();
        if (kind instanceof PinkPetalsBlock) state = state.setValue(PinkPetalsBlock.AMOUNT, 4);
        // Sunflowers look east by themselves, whatever the block says.
        else if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) state = state.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
        site.accept(at, state);
        if (kind instanceof DoublePlantBlock) site.accept(at.above(), state.setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER));
    }

    private void wake(int at) {
        int n = sun.size();
        for (int i = n * at / 20; i < n * (at + 1) / 20; i++) {
            BlockPos p = sun.get(i);
            site.set(p, dial.sun().get(p));
            if (i % 2 == 0) particles(ParticleTypes.WAX_ON, Vec3.atCenterOf(p), 3, 0.5, 0);
        }
        BlockPos middle = BlockPos.containing(dial.centre());
        if (at == 0) site.sound(middle, SoundEvents.BEACON_POWER_SELECT, 1f, 0.8f);
        if (at == 19) {
            site.sound(middle, SoundEvents.BELL_RESONATE, 1f, 1f);
            site.sound(middle, SoundEvents.TOTEM_USE, 0.5f, 1.3f);
            burst(dial.centre().add(0, 6, -1.5), bang(FireworkExplosion.Shape.LARGE_BALL, 0xFFD866, 0xFFFFFF, true, true));
            particles(ParticleTypes.END_ROD, dial.centre(), 80, 2.5, 0.08);
        }
    }
}
