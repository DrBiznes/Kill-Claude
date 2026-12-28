package com.killclaude.world.hub.host;

import com.killclaude.rooms.content.hub.HubHost;
import com.killclaude.rooms.content.hub.HubLayout;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;

/**
 * The small thing Claude is building in the yard (STORY §6: something is always still being built). When it is done he
 * looks at it for a while, takes it down the next time and begins another. How far he is stays with the save. The blocks don't:
 * they are taken away before the world is saved and put back when it opens, so that the land is always as its plan says.
 */
public final class BuildingSite {
    /** @param at from the middle of the site */
    public record Piece(BlockPos at, BlockState block) {}

    /** What he builds, one after the other. */
    public static final List<List<Piece>> THINGS = List.of(plan(BuildingSite::star), plan(BuildingSite::mug), plan(BuildingSite::smile), plan(BuildingSite::birdhouse));
    /** What always lies about there. */
    private static final List<Piece> KIT = List.of(new Piece(new BlockPos(-3, 0, 2), Blocks.CRAFTING_TABLE.defaultBlockState()), new Piece(new BlockPos(-3, 0, -2), Blocks.SPRUCE_PLANKS.defaultBlockState()),
            new Piece(new BlockPos(-3, 1, -2), Blocks.SPRUCE_SLAB.defaultBlockState()));

    private final ServerLevel level;
    private final Progress progress;

    BuildingSite(ServerLevel level) {
        this.level = level;
        progress = level.getDataStorage().computeIfAbsent(new SavedData.Factory<>(Progress::new, Progress::load), "killclaude_claude_site");
        KIT.forEach(this::put);
        for (int i = 0; i < progress.placed; i++) put(thing().get(i));
    }

    /** Leaves the ground bare, as in the plan. */
    void clear() {
        KIT.forEach(this::take);
        for (int i = 0; i < progress.placed; i++) take(thing().get(i));
    }

    private List<Piece> thing() {
        return THINGS.get(Math.floorMod(progress.thing, THINGS.size()));
    }

    boolean finished() {
        return !progress.down && progress.placed == thing().size();
    }

    /** What he has in his hand for the next step. */
    ItemStack next() {
        return progress.down ? new ItemStack(net.minecraft.world.item.Items.IRON_PICKAXE) : finished() ? ItemStack.EMPTY : new ItemStack(thing().get(progress.placed).block().getBlock());
    }

    /** One block more, or one less while he takes the old one down. @return where, or null when somebody stands in the way */
    @org.jetbrains.annotations.Nullable BlockPos step() {
        if (finished()) progress.down = true;
        Piece piece = thing().get(progress.down ? progress.placed - 1 : progress.placed);
        BlockPos at = at(piece);
        if (!progress.down && !level.getEntitiesOfClass(LivingEntity.class, new AABB(at)).isEmpty()) return null;
        if (progress.down) {
            take(piece);
            progress.placed--;
        } else {
            put(piece);
            progress.placed++;
        }
        var sound = piece.block().getSoundType();
        level.playSound(null, at, progress.down ? sound.getBreakSound() : sound.getPlaceSound(), SoundSource.NEUTRAL, 0.8f, sound.getPitch() * 0.8f);
        if (progress.down && progress.placed == 0) {
            progress.down = false;
            progress.thing = (progress.thing + 1) % THINGS.size();
        }
        progress.setDirty();
        return at;
    }

    /** For the playground: far enough on to see what it will be. */
    void nearlyDone() {
        while (progress.down || progress.placed < thing().size() - 16) if (step() == null) return;
    }

    private static BlockPos at(Piece piece) {
        return HubLayout.LAND.world(HubHost.BUILD.offset(piece.at()));
    }

    private void put(Piece piece) {
        level.setBlock(at(piece), piece.block(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    private void take(Piece piece) {
        level.setBlock(at(piece), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    // ---- The things -----------------------------------------------------------------------------

    /** From the ground up, and each layer from one end to the other, the way people build. */
    private static List<Piece> plan(java.util.function.Consumer<BiConsumer<BlockPos, BlockState>> draw) {
        java.util.Map<BlockPos, BlockState> cells = new java.util.HashMap<>();
        draw.accept(cells::put);
        List<Piece> out = new ArrayList<>();
        cells.forEach((at, block) -> out.add(new Piece(at, block)));
        out.sort(Comparator.comparing((Piece p) -> p.at().getY()).thenComparing(p -> p.at().getZ()).thenComparing(p -> p.at().getX()));
        return List.copyOf(out);
    }

    /** His own star, on a post. */
    private static void star(BiConsumer<BlockPos, BlockState> out) {
        BlockState clay = Blocks.ORANGE_TERRACOTTA.defaultBlockState();
        for (int x = -1; x <= 1; x++) out.accept(new BlockPos(0, 0, x), Blocks.STONE_BRICKS.defaultBlockState());
        for (int a = -3; a <= 3; a++) {
            out.accept(new BlockPos(0, 4 + a, 0), clay);
            out.accept(new BlockPos(0, 4, a), clay);
            if (Math.abs(a) < 3) {
                out.accept(new BlockPos(0, 4 + a, a), clay);
                out.accept(new BlockPos(0, 4 - a, a), clay);
            }
        }
    }

    /** A cup of tea for somebody very big. */
    private static void mug(BiConsumer<BlockPos, BlockState> out) {
        for (int y = 0; y <= 3; y++) {
            for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
                boolean rim = Math.abs(x) == 2 || Math.abs(z) == 2;
                if (Math.abs(x) == 2 && Math.abs(z) == 2) continue;
                if (rim) out.accept(new BlockPos(x, y, z), (y == 1 ? Blocks.ORANGE_TERRACOTTA : Blocks.WHITE_TERRACOTTA).defaultBlockState());
                else if (y == 0 || y == 2) out.accept(new BlockPos(x, y, z), (y == 0 ? Blocks.WHITE_TERRACOTTA : Blocks.BROWN_TERRACOTTA).defaultBlockState());
            }
        }
        for (int y = 1; y <= 2; y++) out.accept(new BlockPos(0, y, 3), Blocks.WHITE_TERRACOTTA.defaultBlockState());
    }

    /** Two dots and a line: the face the Host Tower has. */
    private static void smile(BiConsumer<BlockPos, BlockState> out) {
        for (int z = -3; z <= 3; z++) for (int y = 0; y <= 5; y++) {
            if (Math.abs(z) == 3 && (y == 0 || y == 5)) continue;
            boolean eye = y == 4 && Math.abs(z) == 1, mouth = y == 1 && Math.abs(z) <= 1 || y == 2 && Math.abs(z) == 2;
            out.accept(new BlockPos(0, y, z), (eye || mouth ? Blocks.BLACK_TERRACOTTA : Blocks.WHITE_TERRACOTTA).defaultBlockState());
        }
    }

    private static void birdhouse(BiConsumer<BlockPos, BlockState> out) {
        for (int y = 0; y <= 2; y++) out.accept(new BlockPos(0, y, 0), Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState());
        for (int y = 3; y <= 5; y++) for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            // The door faces the road.
            if ((x != 0 || z != 0 || y == 3) && !(x == 1 && z == 0 && y == 4)) out.accept(new BlockPos(x, y, z), Blocks.BIRCH_PLANKS.defaultBlockState());
        }
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) out.accept(new BlockPos(x, 6, z), Blocks.WAXED_CUT_COPPER_SLAB.defaultBlockState());
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) out.accept(new BlockPos(x, 6, z), Blocks.WAXED_CUT_COPPER.defaultBlockState());
        out.accept(new BlockPos(0, 7, 0), Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, false));
    }

    private static final class Progress extends SavedData {
        int thing, placed;
        boolean down;

        static Progress load(CompoundTag tag, HolderLookup.Provider registries) {
            Progress out = new Progress();
            out.thing = Math.floorMod(tag.getInt("Thing"), THINGS.size());
            out.placed = Math.clamp(tag.getInt("Placed"), 0, THINGS.get(out.thing).size());
            out.down = tag.getBoolean("Down") && out.placed > 0;
            return out;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.putInt("Thing", thing);
            tag.putInt("Placed", placed);
            tag.putBoolean("Down", down);
            return tag;
        }
    }
}
