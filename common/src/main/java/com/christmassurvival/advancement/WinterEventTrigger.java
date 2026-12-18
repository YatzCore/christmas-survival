package com.christmassurvival.advancement;

import com.christmassurvival.registry.ModCriteriaTriggers;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.advancements.Criterion;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.Optional;

/**
 * Single data-driven CriterionTrigger for all custom Christmas Survival advancement milestones.
 */
public class WinterEventTrigger extends SimpleCriterionTrigger<WinterEventTrigger.TriggerInstance> {

    @Override
    public Codec<TriggerInstance> codec() {
        return TriggerInstance.CODEC;
    }

    public void trigger(ServerPlayer player, String eventId) {
        if (player == null || eventId == null || eventId.isEmpty()) return;
        this.trigger(player, instance -> instance.matches(eventId));
    }

    /** Convenience helper: safely fires {@link ModCriteriaTriggers#WINTER_EVENT} when registered. */
    public static void award(Player player, String eventId) {
        if (player instanceof ServerPlayer sp && ModCriteriaTriggers.WINTER_EVENT != null) {
            WinterEventTrigger trigger = ModCriteriaTriggers.WINTER_EVENT.get();
            if (trigger != null) {
                trigger.trigger(sp, eventId);
            }
        }
    }

    public record TriggerInstance(Optional<ContextAwarePredicate> player, String event)
            implements SimpleCriterionTrigger.SimpleInstance {

        public static final Codec<TriggerInstance> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                EntityPredicate.ADVANCEMENT_CODEC.optionalFieldOf("player").forGetter(TriggerInstance::player),
                Codec.STRING.fieldOf("event").forGetter(TriggerInstance::event)
        ).apply(instance, TriggerInstance::new));

        public static Criterion<TriggerInstance> of(String eventId) {
            return ModCriteriaTriggers.WINTER_EVENT.get().createCriterion(new TriggerInstance(Optional.empty(), eventId));
        }

        public boolean matches(String eventId) {
            return this.event.equals(eventId);
        }
    }
}
