package com.killclaude.rooms.chest;

import com.killclaude.director.Economy;
import com.killclaude.director.LootRolls;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** What a chest costs, what it is filled from and how its model moves (docs/CHESTS.md §2 and §5; the sizes and times are the model's). */
public enum ChestKind implements StringRepresentable {
    SMALL("chest_small", Economy.SMALL_PRICE, LootRolls.Source.SMALL_CHEST, 0, 0xFFF0B8, 1.75f, 11, 9, 9, 6, 4),
    WEAPON("chest_weapon", Economy.WEAPON_PRICE, LootRolls.Source.WEAPON_CHEST, 3, 0xE04848, 1.75f, 16, 7, 10, 7, 6),
    MEDICAL("chest_medical", Economy.MEDICAL_PRICE, LootRolls.Source.MEDICAL_CHEST, 3, 0x58D878, 1.75f, 12, 16, 8, 10, 7),
    LARGE("chest_large", Economy.LARGE_PRICE, LootRolls.Source.LARGE_CHEST, 4, 0x2FC4B0, 1.75f, 16, 13, 13, 8, 8),
    GOLDEN("chest_golden", Economy.GOLDEN_PRICE, LootRolls.Source.GOLDEN_CHEST, 9, 0xFFC21E, 1.4f, 14, 20, 14, 12, 15),
    /** Free. What is in it depends on what you carry, so it has no source. */
    SUPPLY("chest_supply", 0, null, 5, 0xFFF0B8, 1.2f, 13, 10, 13, 8, 4),
    /** Free, opens for the whole party at once, and each of them takes one thing. */
    BIG("chest_big", 0, LootRolls.Source.BIG_CHEST, 7, 0xFFC21E, 1, 44, 34, 30, 20, 38);

    /** Of the block, the model, its texture and its animations. */
    public final String id;
    /** In Tokens, for each player, on layer 1. What it really costs is {@link Economy#chestPrice}. */
    public final int price;
    public final LootRolls.@Nullable Source source;
    final int light;
    /** Of the shaft of light over one that nobody has opened yet. Never orange or purple, those mean danger. */
    public final int glow;
    /** How much larger than its model it is drawn, until the bigger models are there (docs/CHESTS.md §5). */
    public final float scale;
    /** In pixels as it stands there, with the front to the north. Most are bigger than a block: {@link ChestPartBlock} fills in the rest. */
    public final float width, height, depth;
    /** How high in it the things start to rise, in blocks. */
    public final float from;
    /** Ticks from the start of the opening until the first of them comes up. */
    public final int reveal;

    ChestKind(String id, int price, LootRolls.@Nullable Source source, int light, int glow, float scale, int width, int height, int depth, int from, int reveal) {
        this.id = id;
        this.price = price;
        this.source = source;
        this.light = light;
        this.glow = glow;
        this.scale = scale;
        this.width = width * scale;
        this.height = height * scale;
        this.depth = depth * scale;
        this.from = from * scale / 16f;
        this.reveal = reveal;
    }

    @Override
    public String getSerializedName() {
        return id.substring("chest_".length());
    }

    /** Whether a player gets one of the things in it, and the rest goes. */
    public boolean chooseOne() {
        return this == BIG;
    }

    /** Its top when shut, in blocks. */
    public float top() {
        return height / 16f;
    }

    VoxelShape shape(Direction facing) {
        boolean turned = facing.getAxis() == Direction.Axis.X;
        double w = (turned ? depth : width) / 2.0, d = (turned ? width : depth) / 2.0;
        return Block.box(8 - w, 0, 8 - d, 8 + w, height, 8 + d);
    }
}
