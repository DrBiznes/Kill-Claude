package com.killclaude.meta;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.regex.Pattern;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import org.jetbrains.annotations.Nullable;

/** The parts of a profile as bytes, and the limits both sides hold each other to. */
final class ProfileData {
    private ProfileData() {}

    /** Of one part. What a client may send in one message is 32 KiB. */
    static final int MAX_BYTES = 24 * 1024;
    static final int MAX_PARTS = 64;
    static final int MAX_ID = 64;
    /** Tags take more room in memory than as bytes, and no part has a reason to nest deeply. */
    private static final long MAX_MEMORY = 1 << 20;
    private static final int MAX_DEPTH = 32;
    private static final Pattern ID = Pattern.compile("[a-z0-9_]{1," + MAX_ID + "}");

    static boolean isId(String id) {
        return ID.matcher(id).matches();
    }

    static byte[] bytes(CompoundTag part) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            NbtIo.write(part, new DataOutputStream(out));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return out.toByteArray();
    }

    /** @return null for anything that isn't a part, or is more than one may be */
    static @Nullable CompoundTag part(byte[] bytes) {
        if (bytes.length > MAX_BYTES) return null;
        try {
            return NbtIo.read(new DataInputStream(new ByteArrayInputStream(bytes)), new NbtAccounter(MAX_MEMORY, MAX_DEPTH));
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }
}
