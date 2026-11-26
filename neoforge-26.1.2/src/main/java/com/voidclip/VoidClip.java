package com.voidclip;

import com.mojang.logging.LogUtils;
import com.voidclip.registry.ModAttachments;
import com.voidclip.registry.ModBlocks;
import com.voidclip.registry.ModCreativeTabs;
import com.voidclip.registry.ModCriteria;
import com.voidclip.registry.ModEntities;
import com.voidclip.registry.ModItems;
import com.voidclip.registry.ModSounds;
import com.voidclip.registry.ModWorldgen;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import org.slf4j.Logger;

@Mod(VoidClip.MODID)
public class VoidClip {
    public static final String MODID = "voidclip";
    public static final Logger LOGGER = LogUtils.getLogger();

    public VoidClip(IEventBus modBus, ModContainer container) {
        ModBlocks.BLOCKS.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModSounds.SOUNDS.register(modBus);
        ModEntities.ENTITIES.register(modBus);
        ModAttachments.ATTACHMENTS.register(modBus);
        ModWorldgen.CHUNK_GENERATORS.register(modBus);
        ModWorldgen.BIOME_SOURCES.register(modBus);
        ModCriteria.TRIGGERS.register(modBus);
        com.voidclip.test.BackroomsGameTests.FUNCTIONS.register(modBus);
        modBus.addListener(com.voidclip.test.BackroomsGameTests::register);
        ModCreativeTabs.TABS.register(modBus);

        container.registerConfig(ModConfig.Type.COMMON, VoidConfig.COMMON_SPEC);
        container.registerConfig(ModConfig.Type.CLIENT, VoidConfig.CLIENT_SPEC);
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }
}
