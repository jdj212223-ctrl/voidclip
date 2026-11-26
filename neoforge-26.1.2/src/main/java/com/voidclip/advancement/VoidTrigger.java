package com.voidclip.advancement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.voidclip.registry.ModCriteria;
import net.minecraft.advancements.criterion.ContextAwarePredicate;
import net.minecraft.advancements.criterion.EntityPredicate;
import net.minecraft.advancements.criterion.SimpleCriterionTrigger;
import net.minecraft.server.level.ServerPlayer;

import java.util.Optional;

/** One trigger, many events. "you saw it", "it saw you back", ... */
public class VoidTrigger extends SimpleCriterionTrigger<VoidTrigger.Instance> {
    public static final String ENTERED = "entered";
    public static final String YOU_SAW_IT = "you_saw_it";
    public static final String IT_SAW_YOU_BACK = "it_saw_you_back";
    public static final String GOT_AWAY = "you_got_away";
    public static final String HUM_FOLLOWS = "the_hum_follows_you_home";
    public static final String CORNERS = "stop_looking_at_the_corners";
    public static final String STILL_HEAR = "you_can_still_hear_it";
    public static final String NOTHING = "there_is_nothing_here";

    @Override
    public Codec<Instance> codec() {
        return Instance.CODEC;
    }

    public void trigger(ServerPlayer player, String event) {
        trigger(player, inst -> inst.event().equals(event));
    }

    public static void fire(ServerPlayer player, String event) {
        ModCriteria.EVENT.get().trigger(player, event);
    }

    public record Instance(Optional<ContextAwarePredicate> player, String event) implements SimpleCriterionTrigger.SimpleInstance {
        public static final Codec<Instance> CODEC = RecordCodecBuilder.create(i -> i.group(
                EntityPredicate.ADVANCEMENT_CODEC.optionalFieldOf("player").forGetter(Instance::player),
                Codec.STRING.fieldOf("event").forGetter(Instance::event)
        ).apply(i, Instance::new));
    }
}
