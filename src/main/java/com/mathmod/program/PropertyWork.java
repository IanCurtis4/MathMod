package com.mathmod.program;

import com.mathmod.drawing.Judgement;
import com.mathmod.tables.Property;
import com.mathmod.tables.PropertyTable;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.player.Player;

import java.util.Optional;

/** Reads and writes a {@link Property} of a creature. Each {@link Property.Way} is done in one place here, for any file that names it. */
public final class PropertyWork {
    private static final int TICKS = 20;
    /** The game hurts nobody again before half of this is over. */
    private static final int JUST_HURT = 10;

    private PropertyWork() {
    }

    /** From 0 to 8, and 0 for a creature that has no such thing. */
    public static int read(String id, LivingEntity creature) {
        return PropertyTable.find(id).filter(property -> !property.ofBlocks()).map(property -> read(property, creature)).orElse(0);
    }

    private static int read(Property property, LivingEntity creature) {
        return switch (property.way()) {
            case EFFECT -> effect(property).filter(creature::hasEffect).isPresent() ? Judgement.YES : 0;
            case WOUND -> share(creature.getMaxHealth() - creature.getHealth(), creature.getMaxHealth());
            case FIRE -> creature.isOnFire() ? Math.max(1, share(creature.getRemainingFireTicks(), property.most() * TICKS)) : 0;
            case AIR -> share(creature.getAirSupply(), creature.getMaxAirSupply());
            // What never grows is as grown up as it gets.
            case GROWTH -> creature instanceof AgeableMob young && young.getAge() < 0 ? share(young.getAge() - AgeableMob.BABY_START_AGE, -AgeableMob.BABY_START_AGE)
                    : creature.isBaby() ? 0 : Judgement.YES;
            case ATTRIBUTE -> attribute(property).filter(creature.getAttributes()::hasAttribute).map(attribute -> share(creature.getAttributeValue(attribute), property.most())).orElse(0);
            case BLOCK_STATE -> 0;
        };
    }

    private static int share(double now, double most) {
        return Judgement.value(Math.round(now * 100.0D), Math.max(1L, Math.round(most * 100.0D)));
    }

    /** True when this would do something to it now. @param level as {@link Property#level} says */
    static boolean changes(Property property, LivingEntity creature, double level, double seconds) {
        if (!creature.isAlive() || property.harms() && creature instanceof Player) {
            return false;
        }
        return switch (property.way()) {
            case EFFECT -> effect(property).filter(effect -> creature.canBeAffected(instance(property, effect, level, seconds))).isPresent();
            case WOUND -> !creature.isInvulnerableTo(harm(creature)) && creature.invulnerableTime <= JUST_HURT;
            case FIRE -> !creature.fireImmune() && !creature.isInWaterRainOrBubble() && creature.getRemainingFireTicks() < ticks(property, seconds);
            case AIR -> creature.getAirSupply() < creature.getMaxAirSupply();
            case GROWTH -> creature instanceof AgeableMob young && young.getAge() < 0;
            case ATTRIBUTE, BLOCK_STATE -> false;
        };
    }

    /** @return whether it did something */
    static boolean write(Property property, LivingEntity creature, double level, double seconds) {
        if (!changes(property, creature, level, seconds)) {
            return false;
        }
        return switch (property.way()) {
            case EFFECT -> creature.addEffect(instance(property, effect(property).orElseThrow(), level, seconds));
            case WOUND -> creature.hurt(harm(creature), (float) Math.min(level, property.most()));
            case FIRE -> {
                creature.setRemainingFireTicks(ticks(property, seconds));
                yield true;
            }
            case AIR -> {
                creature.setAirSupply((int) Math.min(creature.getMaxAirSupply(), creature.getAirSupply() + Math.min(level, property.most()) * TICKS));
                yield true;
            }
            case GROWTH -> {
                AgeableMob young = (AgeableMob) creature;
                // Straight to the age, because the way of the game for food also counts what is eaten.
                young.setAge(Math.min(0, young.getAge() + (int) Math.round(Math.min(level, property.most()) * TICKS)));
                yield true;
            }
            case ATTRIBUTE, BLOCK_STATE -> false;
        };
    }

    /** The effect that a state of this property is, for what is given again before it ends. */
    public static Optional<Holder<MobEffect>> effect(Property property) {
        return property.way() == Property.Way.EFFECT ? Optional.ofNullable(ResourceLocation.tryParse(property.of())).flatMap(BuiltInRegistries.MOB_EFFECT::getHolder).map(effect -> effect)
                : Optional.empty();
    }

    private static Optional<Holder<Attribute>> attribute(Property property) {
        return Optional.ofNullable(ResourceLocation.tryParse(property.of())).flatMap(BuiltInRegistries.ATTRIBUTE::getHolder).map(attribute -> attribute);
    }

    private static MobEffectInstance instance(Property property, Holder<MobEffect> effect, double level, double seconds) {
        return new MobEffectInstance(effect, ticks(property, seconds), Math.clamp(Math.round(level), 1, property.mostLevel()) - 1, false, true, true);
    }

    private static int ticks(Property property, double seconds) {
        return Math.max(1, (int) Math.round(Math.min(seconds, property.most()) * TICKS));
    }

    private static DamageSource harm(LivingEntity creature) {
        return creature.damageSources().magic();
    }
}
