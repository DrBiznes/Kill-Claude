package com.killclaude.rooms.level;

import com.killclaude.KillClaude;
import com.killclaude.rooms.sculpt.Sculpt;
import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Puts a site's blocks into the run dimension, a slice per tick. Everything in the site's box that
 * the volume does not name becomes air, so an older version of the level leaves nothing behind.
 * A site that is already there in this exact version is only compared, which also heals whatever a
 * crash in the middle of a run left.
 *
 * <p>Writes go straight to the chunk: nobody can see the site while it is stamped, so there is no one
 * to send changes to and no neighbour to update. A party may be in another level of the same dimension.
 */
public final class SiteStamper {
    private static final TicketType<ChunkPos> AHEAD = TicketType.create("killclaude_stamp", Comparator.comparingLong(ChunkPos::toLong), 100);

    private final ServerLevel level;
    private final Site site;
    private final int[] box;
    private final Deque<ChunkPos> todo = new ArrayDeque<>();
    private final int chunks;
    private int changed;
    private String firstChange = "";
    private long nanos;

    public SiteStamper(ServerLevel level, Site site) {
        this.level = level;
        this.site = site;
        int[] b = site.volume.bounds();
        StampState state = level.getDataStorage().computeIfAbsent(StampState.FACTORY, "killclaude_sites");
        int[] old = state.boxes.getIntArray(site.ground());
        BlockPos o = site.origin;
        box = new int[] {b[0] + o.getX(), b[1] + o.getY(), b[2] + o.getZ(), b[3] + o.getX(), b[4] + o.getY(), b[5] + o.getZ()};
        if (old.length == 6) {
            for (int i = 0; i < 3; i++) {
                box[i] = Math.min(box[i], old[i]);
                box[i + 3] = Math.max(box[i + 3], old[i + 3]);
            }
        }
        box[1] = Math.max(box[1], level.getMinBuildHeight());
        box[4] = Math.min(box[4], level.getMaxBuildHeight() - 1);
        state.boxes.putIntArray(site.ground(), box);
        state.setDirty();
        for (int cx = box[0] >> 4; cx <= box[3] >> 4; cx++) {
            for (int cz = box[2] >> 4; cz <= box[5] >> 4; cz++) todo.add(new ChunkPos(cx, cz));
        }
        chunks = todo.size();
    }

    public Site site() {
        return site;
    }

    /** Blocks that were not as authored. */
    public int changed() {
        return changed;
    }

    /** The first of them, in the site's own coordinates, and what it was put back to. */
    public String firstChange() {
        return firstChange;
    }

    public double progress() {
        return chunks == 0 ? 1 : 1 - todo.size() / (double) chunks;
    }

    /** Works for about this long. @return true when the site stands */
    public boolean work(long budgetNanos) {
        long start = System.nanoTime();
        while (!todo.isEmpty() && System.nanoTime() - start < budgetNanos) stamp(todo.poll());
        nanos += System.nanoTime() - start;
        if (!todo.isEmpty()) return false;
        KillClaude.LOGGER.info("[levels] {} stands: {} chunks, {} blocks changed, {} ms", site.id, chunks, changed, nanos / 1_000_000);
        return true;
    }

    /**
     * At most one chunk, and only once the game has loaded it by itself: loading one here would hold the tick up for much
     * longer than writing it. For a level nobody waits for. @return true when the site stands
     */
    public boolean workQuietly() {
        int asked = 0;
        for (ChunkPos pos : todo) {
            level.getChunkSource().addRegionTicket(AHEAD, pos, 0, pos);
            if (++asked == 4) break;
        }
        ChunkPos head = todo.peek();
        return head == null || level.getChunkSource().getChunkNow(head.x, head.z) == null ? head == null : work(1_000_000);
    }

    /** Every block that is not as authored, without putting any back. For checks. */
    public Map<BlockPos, BlockState> differences() {
        Map<BlockPos, BlockState> out = new HashMap<>();
        BlockPos o = site.origin;
        for (int cx = box[0] >> 4; cx <= box[3] >> 4; cx++) {
            for (int cz = box[2] >> 4; cz <= box[5] >> 4; cz++) {
                LevelChunk chunk = level.getChunk(cx, cz);
                for (int sy = box[1] >> 4; sy <= box[4] >> 4; sy++) {
                    BlockState[] want = site.volume.sectionAt(cx - (o.getX() >> 4), sy - (o.getY() >> 4), cz - (o.getZ() >> 4));
                    LevelChunkSection have = chunk.getSection(level.getSectionIndexFromSectionY(sy));
                    if (want == null && have.hasOnlyAir()) continue;
                    for (int i = 0; i < 4096; i++) {
                        BlockState state = want == null || want[i] == null ? Sculpt.AIR : want[i], is = have.getBlockState(i & 15, i >> 8, i >> 4 & 15);
                        if (is != state) out.put(new BlockPos(cx * 16 + (i & 15), sy * 16 + (i >> 8), cz * 16 + (i >> 4 & 15)).subtract(o), is);
                    }
                }
            }
        }
        return out;
    }

    private void stamp(ChunkPos pos) {
        LevelChunk chunk = level.getChunk(pos.x, pos.z);
        BlockPos o = site.origin;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        boolean aligned = (o.getX() & 15) == 0 && (o.getY() & 15) == 0 && (o.getZ() & 15) == 0;
        if (!aligned) throw new IllegalStateException("Site origins sit on section corners: " + site.id);
        // Bottom up, so heightmaps and light settle as they would for a builder.
        for (int sy = box[1] >> 4; sy <= box[4] >> 4; sy++) {
            BlockState[] want = site.volume.sectionAt(pos.x - (o.getX() >> 4), sy - (o.getY() >> 4), pos.z - (o.getZ() >> 4));
            LevelChunkSection have = chunk.getSection(level.getSectionIndexFromSectionY(sy));
            if (want == null && have.hasOnlyAir()) continue;
            for (int i = 0; i < 4096; i++) {
                BlockState state = want == null || want[i] == null ? Sculpt.AIR : want[i];
                int x = i & 15, y = i >> 8, z = i >> 4 & 15;
                BlockState was = have.getBlockState(x, y, z);
                if (was == state) continue;
                chunk.setBlockState(at.set(pos.getMinBlockX() + x, SectionPos.sectionToBlockCoord(sy) + y, pos.getMinBlockZ() + z), state, false);
                if (changed++ == 0) firstChange = at.subtract(o).toShortString() + " from " + was + " to " + state;
            }
        }
        for (var entry : site.volume.blockEntities().long2ObjectEntrySet()) {
            BlockPos world = site.world(BlockPos.of(entry.getLongKey()));
            if (world.getX() >> 4 != pos.x || world.getZ() >> 4 != pos.z) continue;
            BlockEntity entity = level.getBlockEntity(world);
            if (entity == null) continue;
            entity.loadWithComponents(entry.getValue(), level.registryAccess());
            entity.setChanged();
        }
        if (site.biome != null) tint(chunk);
        chunk.setUnsaved(true);
    }

    /** Gives the chunk the site's biome. Whoever is sent the chunk later gets it too. */
    private void tint(LevelChunk chunk) {
        Holder<Biome> biome = level.registryAccess().registryOrThrow(Registries.BIOME).getHolder(site.biome).orElse(null);
        // The game-test server has no datapack biomes of ours.
        if (biome == null || chunk.getSection(0).getNoiseBiome(0, 0, 0).is(site.biome)) return;
        for (LevelChunkSection section : chunk.getSections()) section.fillBiomesFromNoise((x, y, z, sampler) -> biome, Climate.empty(), 0, 0, 0);
    }

    /** The box each site last filled, so a level that shrank is cleaned up. */
    static final class StampState extends SavedData {
        static final SavedData.Factory<StampState> FACTORY = new SavedData.Factory<>(StampState::new, StampState::load);

        CompoundTag boxes = new CompoundTag();

        static StampState load(CompoundTag tag, HolderLookup.Provider registries) {
            StampState state = new StampState();
            state.boxes = tag.getCompound("boxes");
            return state;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.put("boxes", boxes);
            return tag;
        }
    }
}
