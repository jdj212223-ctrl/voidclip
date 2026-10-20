package com.voidclip.registry;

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
            () -> AttachmentType.builder(TraumaData::new).serialize(TraumaData.CODEC).copyOnDeath().build());

    private ModAttachments() {}
}
