package com.killclaude.rooms.chest;

import com.killclaude.director.Economy;
import com.killclaude.director.LootRolls;
import com.killclaude.items.Tier;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** What a chest costs, what it is filled from and how its model moves (docs/CHESTS.md §2 and §5; the sizes and times are the model's). */
public enum ChestKind implements StringRepresentable {
    SMALL("chest_small", Economy.SMALL_PRICE, LootRolls.Source.SMALL_CHEST, 0, 0xFFF0B8, 20, 17, 17, 10, 4),
    /** The weapon chest comes in three rarities (docs/CHESTS.md §2). Each has the light of its tier's colour; they share a model. */
    WEAPON("chest_weapon", Economy.WEAPON_PRICE, LootRolls.Source.WEAPON_CHEST, 3, Tier.UNCOMMON.color, 40, 31, 20, 10, 6),
    WEAPON_RARE("chest_weapon_rare", Economy.WEAPON_PRICE, LootRolls.Source.WEAPON_CHEST_RARE, 6, Tier.RARE.color, 40, 31, 20, 10, 6),
    WEAPON_RED("chest_weapon_red", Economy.WEAPON_PRICE, LootRolls.Source.WEAPON_CHEST_RED, 9, Tier.LEGENDARY.color, 40, 31, 20, 10, 6),
    MEDICAL("chest_medical", Economy.MEDICAL_PRICE, LootRolls.Source.MEDICAL_CHEST, 3, 0x58D878, 21, 32, 14, 18, 7),
    LARGE("chest_large", Economy.LARGE_PRICE, LootRolls.Source.LARGE_CHEST, 4, 0x2FC4B0, 28, 24, 24, 14, 8),
    GOLDEN("chest_golden", Economy.GOLDEN_PRICE, LootRolls.Source.GOLDEN_CHEST, 9, 0xFFC21E, 24, 28, 24, 18, 15),
    /** Free. What is in it depends on what you carry, so it has no source. */
    SUPPLY("chest_supply", 0, null, 5, 0xFFF0B8, 16, 12, 16, 7, 4),
    /** Free, opens for the whole party at once, and each of them takes one thing. */
    BIG("chest_big", 0, LootRolls.Source.BIG_CHEST, 7, 0xFFC21E, 44, 34, 30, 20, 38);

    /** Of the block, the model, its texture and its animations. */
    public final String id;
    /** In Tokens, for each player, on layer 1. What it really costs is {@link Economy#chestPrice}. */
    public final int price;
    public final LootRolls.@Nullable Source source;
    final int light;
    /** Of the shaft of light over one that nobody has opened yet. Never orange or purple, those mean danger. */
    public final int glow;
    /** In pixels as it stands there, with the front to the north. Most are bigger than a block: {@link ChestPartBlock} fills in the rest. */
    public final float width, height, depth;
    /** How high in it the things start to rise, in blocks. */
    public final float from;
    /** Ticks from the start of the opening until the first of them comes up. */
    public final int reveal;

    ChestKind(String id, int price, LootRolls.@Nullable Source source, int light, int glow, int width, int height, int depth, int from, int reveal) {
        this.id = id;
        this.price = price;
        this.source = source;
        this.light = light;
        this.glow = glow;
        this.width = width;
        this.height = height;
        this.depth = depth;
        this.from = from / 16f;
        this.reveal = reveal;
    }

    @Override
    public String getSerializedName() {
        return id.substring("chest_".length());
    }

    public boolean weapon() {
        return this == WEAPON || this == WEAPON_RARE || this == WEAPON_RED;
    }

    /** Of the files of its model, texture, animations and sounds: the three weapon chests share one until each has its own. */
    public String model() {
        return weapon() ? WEAPON.id : id;
    }

    /** Whether a player gets one of the things in it, and the rest goes. */
    public boolean chooseOne() {
        return this == BIG;
    }

    /**
     * Where one of the things from it floats once it has landed on the ground in front (docs/CHESTS.md §3), from the middle of its floor.
     * They stand in a row. Of four or more the last, which is the best, has a place of its own: before the middle of the row, and higher.
     */
    public Vec3 rests(Direction facing, int slot, int all) {
        boolean star = all >= 4 && slot == all - 1;
        int row = all >= 4 ? all - 1 : all;
        double along = star ? 0 : (slot - (row - 1) / 2.0) * (chooseOne() ? 1 : 0.8), out = depth / 32 + (star ? 1.2 : 0.85);
        return Vec3.atLowerCornerOf(facing.getNormal()).scale(out).add(Vec3.atLowerCornerOf(facing.getClockWise().getNormal()).scale(along)).add(0, star ? 1.45 : 0.72, 0);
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
