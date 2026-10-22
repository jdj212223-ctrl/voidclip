package com.voidclip.registry;

import com.voidclip.VoidClip;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(VoidClip.MODID);
    public static final List<DeferredItem<? extends Item>> TAB_ORDER = new ArrayList<>();

    static {
        ModBlocks.WITH_ITEMS.forEach(b -> TAB_ORDER.add(ITEMS.registerSimpleBlockItem(b)));
        egg("bacteria", ModEntities.BACTERIA::get, 0x0A0A0A, 0x2B2B2B);
        egg("smiler", ModEntities.SMILER::get, 0x000000, 0xF2F2E6);
        egg("crawler", ModEntities.CRAWLER::get, 0x3A2F28, 0x7A6A5A);
        egg("skin_stealer", ModEntities.SKIN_STEALER::get, 0xC69C7A, 0x3B5BA0);
        egg("duller", ModEntities.DULLER::get, 0x6E6E68, 0x4A4A44);
        egg("hound", ModEntities.HOUND::get, 0x1B1714, 0x5A1010);
        egg("deathmoth", ModEntities.DEATHMOTH::get, 0x5B4B36, 0xC8B48C);
        egg("void_phantom", ModEntities.VOID_PHANTOM::get, 0xC8D0D8, 0x6A7A8A);
        egg("faceling", ModEntities.FACELING::get, 0x141414, 0x3A3A3A);
        egg("thing_on_nine", ModEntities.THING_ON_NINE::get, 0x000000, 0x000000);
        egg("pool_creature", ModEntities.POOL_CREATURE::get, 0x7FC4D8, 0x2A4A58);
        egg("clown", ModEntities.CLOWN::get, 0xF0F0F0, 0xC81E1E);
        egg("librarian", ModEntities.LIBRARIAN::get, 0x2A1E14, 0x8A7A5A);
        egg("redacted", ModEntities.REDACTED::get, 0x000000, 0x111111);
        egg("partygoer", ModEntities.PARTYGOER::get, 0xECCE34, 0x111111);
        egg("noob", ModEntities.NOOB::get, 0xF5CD30, 0x0D69AC);
        egg("dither", ModEntities.DITHER::get, 0x000000, 0xFFFFFF);
    }

    private static void egg(String name, Supplier<? extends EntityType<? extends Mob>> type, int bg, int fg) {
        TAB_ORDER.add(ITEMS.register(name + "_spawn_egg", () -> new DeferredSpawnEggItem(type, bg, fg, new Item.Properties())));
    }

    private ModItems() {}
}
