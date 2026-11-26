package com.voidclip.registry;

import com.mojang.serialization.Codec;
import com.voidclip.VoidClip;
import com.voidclip.data.TraumaData;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

public final class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, VoidClip.MODID);

    /** Saved to player NBT, survives death. There is no clean escape. */
    public static final Supplier<AttachmentType<TraumaData>> TRAUMA = ATTACHMENTS.register("trauma",
            () -> AttachmentType.builder(TraumaData::new).serialize(TraumaData.CODEC.fieldOf("trauma")).copyOnDeath().build());

    /** The player said no to having their voice borrowed. Kept across death and relogs. */
    public static final Supplier<AttachmentType<Boolean>> VOICE_MIMIC_OPT_OUT = ATTACHMENTS.register("voice_mimic_opt_out",
            () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL.fieldOf("value")).copyOnDeath().build());

    /** Ticks until the player is cake. Not copied across death: by then it has already happened. */
    public static final Supplier<AttachmentType<Integer>> CAKE_CURSE = ATTACHMENTS.register("cake_curse",
            () -> AttachmentType.builder(() -> 0).serialize(Codec.INT.fieldOf("value")).build());

    private ModAttachments() {}
}
