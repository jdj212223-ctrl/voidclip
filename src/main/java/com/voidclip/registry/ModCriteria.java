package com.voidclip.registry;

import com.voidclip.VoidClip;
import com.voidclip.advancement.VoidTrigger;
import net.minecraft.advancements.CriterionTrigger;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCriteria {
    public static final DeferredRegister<CriterionTrigger<?>> TRIGGERS = DeferredRegister.create(Registries.TRIGGER_TYPE, VoidClip.MODID);
    public static final DeferredHolder<CriterionTrigger<?>, VoidTrigger> EVENT = TRIGGERS.register("event", VoidTrigger::new);

    private ModCriteria() {}
}
