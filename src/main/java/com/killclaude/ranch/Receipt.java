package com.killclaude.ranch;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;

/**
 * What a player's last run has paid into one part of their profile. It lies in that part, so the pay and the note of it are one change.
 * A run's own save can't do this alone: nothing is saved inside a branch, so somebody could take a wool, quit, and take it again.
 *
 * @param run  the run it is about; another run starts a new one
 * @param paid what it has paid for, like {@code wool.terraces.bees}
 */
public record Receipt(Optional<UUID> run, List<String> paid) {
    private static final int MOST = 64, LONGEST = 80;

    public static final Receipt NONE = new Receipt(Optional.empty(), List.of());

    public static final Codec<Receipt> CODEC = RecordCodecBuilder.create(i -> i.group(
            UUIDUtil.CODEC.optionalFieldOf("run").forGetter(Receipt::run),
            Codec.STRING.listOf().optionalFieldOf("paid", List.of()).forGetter(Receipt::paid)).apply(i, Receipt::new));

    public Receipt {
        // The newest stay, if there were ever too many.
        List<String> fine = paid.stream().filter(what -> what.length() <= LONGEST).distinct().toList();
        paid = List.copyOf(fine.subList(Math.max(0, fine.size() - MOST), fine.size()));
    }

    public boolean has(UUID of, String what) {
        return run.equals(Optional.of(of)) && paid.contains(what);
    }

    public Receipt with(UUID of, String what) {
        List<String> next = new ArrayList<>(run.equals(Optional.of(of)) ? paid : List.of());
        next.add(what);
        return new Receipt(Optional.of(of), next);
    }
}
