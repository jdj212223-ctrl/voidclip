package com.voidclip.event;

import com.voidclip.VoidClip;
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
import com.voidclip.registry.ModEntities;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;

@EventBusSubscriber(modid = VoidClip.MODID)
public final class ModEvents {
    private ModEvents() {}

    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent e) {
        e.put(ModEntities.BACTERIA.get(), Bacteria.createAttributes().build());
        e.put(ModEntities.SMILER.get(), Smiler.createAttributes().build());
        e.put(ModEntities.CRAWLER.get(), Crawler.createAttributes().build());
        e.put(ModEntities.SKIN_STEALER.get(), SkinStealer.createAttributes().build());
        e.put(ModEntities.DULLER.get(), Duller.createAttributes().build());
        e.put(ModEntities.HOUND.get(), Hound.createAttributes().build());
        e.put(ModEntities.DEATHMOTH.get(), Deathmoth.createAttributes().build());
        e.put(ModEntities.VOID_PHANTOM.get(), VoidPhantom.createAttributes().build());
        e.put(ModEntities.FACELING.get(), Faceling.createAttributes().build());
        e.put(ModEntities.THING_ON_NINE.get(), ThingOnNine.createAttributes().build());
        e.put(ModEntities.POOL_CREATURE.get(), PoolCreature.createAttributes().build());
        e.put(ModEntities.CLOWN.get(), Clown.createAttributes().build());
        e.put(ModEntities.LIBRARIAN.get(), Librarian.createAttributes().build());
        e.put(ModEntities.REDACTED.get(), Redacted.createAttributes().build());
        e.put(ModEntities.PARTYGOER.get(), Partygoer.createAttributes().build());
        e.put(ModEntities.NOOB.get(), Noob.createAttributes().build());
        e.put(ModEntities.DITHER.get(), Dither.createAttributes().build());
    }
}
