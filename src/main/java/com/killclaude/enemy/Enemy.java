package com.killclaude.enemy;

import com.killclaude.KcIds;
import com.killclaude.enemy.boss.BossEntity;
import java.util.Collection;
import java.util.EnumSet;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.jetbrains.annotations.Nullable;

/**
 * One entry of {@link EnemyEntities}: everything about an enemy or a boss that isn't in its own class. Its type, health and
 * renderer are registered from it, and fights buy by its tags and cost.
 */
public final class Enemy<T extends Mob> implements Supplier<EntityType<T>> {
    private final ResourceLocation id;
    private final EntityType.EntityFactory<T> factory;
    private final Set<Tag> tags = EnumSet.noneOf(Tag.class);
    private float width = 0.6f, height = 0.6f, eye = 0.4f, shadow = 0.3f;
    private double health = 20, speed, knockbackResistance, sight = 48;
    private boolean everyTick, boss, first, parked;
    private @Nullable String own;
    private int cost, perWave = Integer.MAX_VALUE;
    private Set<Integer> layers = Set.of();
    private String model, says;
    private @Nullable Supplier<EntityType<T>> type;

    private Enemy(String id, EntityType.EntityFactory<T> factory) {
        this.id = KcIds.id(id);
        this.factory = factory;
        this.model = id;
    }

    static <T extends Mob> Enemy<T> of(String id, EntityType.EntityFactory<T> factory) {
        return new Enemy<>(id, factory);
    }

    /** Beaten in rounds and never bought by a fight. Sent every tick: it is dragged about fast, and players hang on it. */
    static <T extends BossEntity> Enemy<T> boss(String id, EntityType.EntityFactory<T> factory, double healthPerRound) {
        Enemy<T> out = new Enemy<>(id, factory);
        out.boss = true;
        out.everyTick = true;
        out.sight = 64;
        return out.health(healthPerRound * BossEntity.ROUNDS).immovable();
    }

    Enemy<T> size(float width, float height, float eye) {
        this.width = width;
        this.height = height;
        this.eye = eye;
        return this;
    }

    Enemy<T> shadow(float radius) {
        this.shadow = radius;
        return this;
    }

    Enemy<T> health(double health) {
        this.health = health;
        return this;
    }

    Enemy<T> speed(double speed) {
        this.speed = speed;
        return this;
    }

    /** How far it notices players, in blocks. */
    Enemy<T> sight(double blocks) {
        this.sight = blocks;
        return this;
    }

    Enemy<T> immovable() {
        this.knockbackResistance = 1;
        return this;
    }

    /** One of place, one of weight, and any that fit from the rest. */
    Enemy<T> tags(Tag... tags) {
        this.tags.addAll(Set.of(tags));
        return this;
    }

    /** What a fight pays for one. Without a cost, no fight buys it. */
    Enemy<T> cost(int cost) {
        this.cost = cost;
        return this;
    }

    /** The layers it is at home on. Most are on several and none has to be on all (docs/ENEMIES.md §3). */
    Enemy<T> layers(Integer... layers) {
        this.layers = new TreeSet<>(Set.of(layers));
        return this;
    }

    /** Belongs to one world, by its id, and nowhere else: a fight there always knows it. */
    Enemy<T> own(String world) {
        this.own = world;
        return this;
    }

    Enemy<T> perWave(int most) {
        this.perWave = most;
        return this;
    }

    /** One of the enemies every player meets at the start: no fight has to introduce it. */
    Enemy<T> first() {
        this.first = true;
        return this;
    }

    /** Kept for a world that doesn't exist yet: registered so that the playground can show it, and in no run, museum or list of what the game has. */
    Enemy<T> parked() {
        this.parked = true;
        return this;
    }

    /** Shown with the model of another enemy until it has its own. */
    Enemy<T> standIn(String id) {
        this.model = id;
        return this;
    }

    /** One sentence for the live director. */
    Enemy<T> says(String sentence) {
        this.says = sentence;
        return this;
    }

    Enemy<T> add() {
        this.type = EnemyEntities.ENTITY_TYPES.register(id.getPath(), () -> {
            // MISC, not MONSTER: never naturally spawned, never counted in mob caps, never removed on peaceful.
            var builder = EntityType.Builder.of(factory, MobCategory.MISC).sized(width, height).eyeHeight(eye).fireImmune().clientTrackingRange(10);
            if (everyTick) builder.updateInterval(1);
            return builder.build(id.toString());
        });
        EnemyEntities.add(this);
        return this;
    }

    AttributeSupplier attributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, health)
                .add(Attributes.MOVEMENT_SPEED, speed)
                .add(Attributes.KNOCKBACK_RESISTANCE, knockbackResistance)
                .add(Attributes.FOLLOW_RANGE, sight)
                .build();
    }

    @Override
    public EntityType<T> get() {
        return type.get();
    }

    public ResourceLocation id() {
        return id;
    }

    /** Whose model, animations and texture it is shown with. */
    public ResourceLocation model() {
        return KcIds.id(model);
    }

    public float shadow() {
        return shadow;
    }

    public boolean isBoss() {
        return boss;
    }

    /** Whether no run meets it ({@link #parked()}). */
    public boolean isParked() {
        return parked;
    }

    /** The only world it lives in, or null for most. */
    public @Nullable String ownWorld() {
        return own;
    }

    public boolean isFirst() {
        return first;
    }

    public boolean has(Tag tag) {
        return tags.contains(tag);
    }

    public boolean hasAll(Collection<Tag> all) {
        return tags.containsAll(all);
    }

    public int cost() {
        return cost;
    }

    public boolean isOn(int layer) {
        return layers.contains(layer);
    }

    /** Whether no layer before this one has it. */
    public boolean isNewOn(int layer) {
        return layers.stream().noneMatch(l -> l < layer);
    }

    public int perWave() {
        return perWave;
    }

    public @Nullable String says() {
        return says;
    }
}
