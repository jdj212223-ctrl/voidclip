package com.voidclip.registry;

import com.voidclip.VoidClip;
import com.voidclip.entity.Apparition;
import com.voidclip.entity.Bacteria;
import com.voidclip.entity.Clown;
import com.voidclip.entity.Crawler;
import com.voidclip.entity.Deathmoth;
import com.voidclip.entity.Dither;
import com.voidclip.entity.Duller;
import com.voidclip.entity.Faceling;
import com.voidclip.entity.Hound;
import com.voidclip.entity.Librarian;
import com.voidclip.entity.Noob;
import com.voidclip.entity.Partygoer;
import com.voidclip.entity.PoolCreature;
import com.voidclip.entity.Redacted;
import com.voidclip.entity.SkinStealer;
import com.voidclip.entity.Smiler;
import com.voidclip.entity.ThingOnNine;
import com.voidclip.entity.VoidPhantom;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, VoidClip.MODID);

    private static <T extends Entity> DeferredHolder<EntityType<?>, EntityType<T>> reg(String name, EntityType.Builder<T> builder) {
        return ENTITIES.register(name, () -> builder.build(net.minecraft.resources.ResourceKey.create(Registries.ENTITY_TYPE, VoidClip.id(name))));
    }

    private static <T extends Entity> EntityType.Builder<T> monster(EntityType.EntityFactory<T> f, float w, float h) {
        return EntityType.Builder.of(f, MobCategory.MONSTER).sized(w, h).clientTrackingRange(10);
    }

    public static final DeferredHolder<EntityType<?>, EntityType<Bacteria>> BACTERIA = reg("bacteria", monster(Bacteria::new, 0.6f, 2.5f));
    public static final DeferredHolder<EntityType<?>, EntityType<Smiler>> SMILER = reg("smiler", monster(Smiler::new, 0.6f, 1.9f));
    public static final DeferredHolder<EntityType<?>, EntityType<Crawler>> CRAWLER = reg("crawler", monster(Crawler::new, 0.9f, 0.6f));
    public static final DeferredHolder<EntityType<?>, EntityType<SkinStealer>> SKIN_STEALER = reg("skin_stealer", monster(SkinStealer::new, 0.6f, 1.8f));
    public static final DeferredHolder<EntityType<?>, EntityType<Duller>> DULLER = reg("duller", monster(Duller::new, 0.6f, 1.95f));
    public static final DeferredHolder<EntityType<?>, EntityType<Hound>> HOUND = reg("hound", monster(Hound::new, 0.8f, 1.0f));
    public static final DeferredHolder<EntityType<?>, EntityType<Deathmoth>> DEATHMOTH = reg("deathmoth", monster(Deathmoth::new, 0.5f, 0.4f));
    public static final DeferredHolder<EntityType<?>, EntityType<VoidPhantom>> VOID_PHANTOM = reg("void_phantom", monster(VoidPhantom::new, 0.6f, 2.2f).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<Faceling>> FACELING = reg("faceling", monster(Faceling::new, 0.6f, 2.0f));
    public static final DeferredHolder<EntityType<?>, EntityType<ThingOnNine>> THING_ON_NINE = reg("thing_on_nine", monster(ThingOnNine::new, 0.6f, 2.0f).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<PoolCreature>> POOL_CREATURE = reg("pool_creature", monster(PoolCreature::new, 1.0f, 0.8f));
    public static final DeferredHolder<EntityType<?>, EntityType<Clown>> CLOWN = reg("clown", monster(Clown::new, 0.6f, 2.1f));
    public static final DeferredHolder<EntityType<?>, EntityType<Librarian>> LIBRARIAN = reg("librarian", monster(Librarian::new, 0.8f, 3.6f));
    public static final DeferredHolder<EntityType<?>, EntityType<Redacted>> REDACTED = reg("redacted", monster(Redacted::new, 0.6f, 2.3f).fireImmune());

    public static final DeferredHolder<EntityType<?>, EntityType<Partygoer>> PARTYGOER = reg("partygoer", monster(Partygoer::new, 0.6f, 2.2f));

    public static final DeferredHolder<EntityType<?>, EntityType<Noob>> NOOB = reg("noob", monster(Noob::new, 0.6f, 1.95f));
    public static final DeferredHolder<EntityType<?>, EntityType<Dither>> DITHER = reg("dither", monster(Dither::new, 0.9f, 3.1f).fireImmune());

    /** Client-only. Never spawned by the server. Lives in dark corners for a second at a time. */
    public static final DeferredHolder<EntityType<?>, EntityType<Apparition>> APPARITION = reg("apparition",
            EntityType.Builder.<Apparition>of(Apparition::new, MobCategory.MISC).sized(0.6f, 2.4f).noSave().noSummon().clientTrackingRange(0));

    private ModEntities() {}
}
