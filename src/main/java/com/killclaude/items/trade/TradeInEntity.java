package com.killclaude.items.trade;

import com.killclaude.items.Passive;
import com.killclaude.rooms.shrine.ShrineBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Holds the item the machine shows, the same for everybody. Its model moves as the shrines' do. */
public final class TradeInEntity extends ShrineBlockEntity {
    private @Nullable Passive shown;

    public TradeInEntity(BlockPos pos, BlockState state) {
        super(TradeInModule.ENTITY.get(), pos, state);
    }

    /** What it makes, or null if nobody has said yet. */
    public @Nullable Passive shown() {
        return shown;
    }

    public void show(Passive passive) {
        shown = passive;
        setChanged();
        if (level != null) level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    /** The stamp comes down. */
    void press() {
        triggerAnim(MOVES, STRIKE);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        shown = null;
        String id = tag.getString("shown");
        for (Passive passive : Passive.values()) if (passive.id.equals(id)) shown = passive;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (shown != null) tag.putString("shown", shown.id);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
