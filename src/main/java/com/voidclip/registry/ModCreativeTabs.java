package com.voidclip.registry;

import com.voidclip.VoidClip;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, VoidClip.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.voidclip"))
            .icon(() -> new ItemStack(ModBlocks.YELLOW_WALLPAPER.get()))
            .displayItems((params, out) -> ModItems.TAB_ORDER.forEach(i -> out.accept(i.get())))
            .build());

    private ModCreativeTabs() {}
}
