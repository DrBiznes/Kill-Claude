package com.killclaude.items.worn;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.StringRepresentable;
import org.joml.Vector3f;

/**
 * How one item is worn, read from {@code assets/killclaude/worn/<item>.json}. Positions are pixels from the joint the
 * body part turns on (neck, shoulder, hip): x to the wearer's right, y up, -z forward.
 *
 * @param model    a model in {@code models/worn/}, whose centre (8, 8, 8) is the point that is placed
 * @param nameLift how many pixels the player's name moves up to clear it
 */
public record WornSpec(ResourceLocation model, List<Place> places, float nameLift) {
    public static final Codec<WornSpec> CODEC = RecordCodecBuilder.create(i -> i.group(
            ResourceLocation.CODEC.fieldOf("model").forGetter(WornSpec::model),
            ExtraCodecs.nonEmptyList(Place.CODEC.listOf()).fieldOf("places").forGetter(WornSpec::places),
            Codec.FLOAT.optionalFieldOf("name_lift", 0f).forGetter(WornSpec::nameLift)
    ).apply(i, WornSpec::new));

    public enum Bone implements StringRepresentable {
        HEAD("head"), BODY("body"), RIGHT_ARM("right_arm"), LEFT_ARM("left_arm"), RIGHT_LEG("right_leg"), LEFT_LEG("left_leg");

        private final String id;

        Bone(String id) {
            this.id = id;
        }

        @Override
        public String getSerializedName() {
            return id;
        }
    }

    /**
     * One spot the model is drawn at.
     *
     * @param turn   degrees about x, then y, then z
     * @param copies how many copies it takes before this one shows, so a second ring can go on the other hand
     */
    public record Place(Bone bone, Vector3f at, Vector3f turn, Vector3f scale, int copies) {
        static final Codec<Place> CODEC = RecordCodecBuilder.create(i -> i.group(
                StringRepresentable.fromEnum(Bone::values).fieldOf("bone").forGetter(Place::bone),
                ExtraCodecs.VECTOR3F.fieldOf("at").forGetter(Place::at),
                ExtraCodecs.VECTOR3F.optionalFieldOf("turn", new Vector3f()).forGetter(Place::turn),
                ExtraCodecs.VECTOR3F.optionalFieldOf("scale", new Vector3f(1)).forGetter(Place::scale),
                ExtraCodecs.POSITIVE_INT.optionalFieldOf("copies", 1).forGetter(Place::copies)
        ).apply(i, Place::new));
    }
}
