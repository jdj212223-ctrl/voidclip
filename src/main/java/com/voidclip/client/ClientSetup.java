package com.voidclip.client;

import com.voidclip.VoidClip;
import com.voidclip.client.gui.Overlays;
import com.voidclip.client.model.DitherModel;
import com.voidclip.client.model.GauntModel;
import com.voidclip.client.model.HoundModel;
import com.voidclip.client.model.MothModel;
import com.voidclip.client.render.ApparitionRenderer;
import com.voidclip.client.render.DitherRenderer;
import com.voidclip.client.render.GauntRenderer;
import com.voidclip.client.render.HoundRenderer;
import com.voidclip.client.render.MothRenderer;
import com.voidclip.client.render.NoobRenderer;
import com.voidclip.client.render.NothingRenderer;
import com.voidclip.client.render.SkinStealerRenderer;
import com.voidclip.client.render.SmilerRenderer;
import com.voidclip.client.sound.EchoEngine;
import com.voidclip.registry.ModEntities;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.sound.SoundEngineLoadEvent;

@EventBusSubscriber(modid = VoidClip.MODID, value = Dist.CLIENT)
public final class ClientSetup {
    private ClientSetup() {}

    private static ResourceLocation tex(String name) {
        return VoidClip.id("textures/entity/" + name + ".png");
    }

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.RegisterLayerDefinitions e) {
        e.registerLayerDefinition(GauntModel.LAYER, GauntModel::createBodyLayer);
        e.registerLayerDefinition(HoundModel.LAYER, HoundModel::createBodyLayer);
        e.registerLayerDefinition(MothModel.LAYER, MothModel::createBodyLayer);
        e.registerLayerDefinition(DitherModel.LAYER, DitherModel::createBodyLayer);
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(ModEntities.BACTERIA.get(), c -> new GauntRenderer<>(c, tex("bacteria"), 1.05f, false));
        e.registerEntityRenderer(ModEntities.SMILER.get(), SmilerRenderer::new);
        e.registerEntityRenderer(ModEntities.CRAWLER.get(), c -> new HoundRenderer<>(c, tex("crawler"), 1.3f, 0.55f, 1.4f, 5));
        e.registerEntityRenderer(ModEntities.SKIN_STEALER.get(), SkinStealerRenderer::new);
        e.registerEntityRenderer(ModEntities.DULLER.get(), c -> new GauntRenderer<>(c, tex("duller"), 0.82f, false));
        e.registerEntityRenderer(ModEntities.HOUND.get(), c -> new HoundRenderer<>(c, tex("hound"), 1f, 1f, 1f, 0));
        e.registerEntityRenderer(ModEntities.DEATHMOTH.get(), MothRenderer::new);
        e.registerEntityRenderer(ModEntities.VOID_PHANTOM.get(), c -> new GauntRenderer<>(c, tex("void_phantom"), 0.92f, true));
        e.registerEntityRenderer(ModEntities.FACELING.get(), c -> new GauntRenderer<>(c, tex("faceling"), 0.84f, false));
        e.registerEntityRenderer(ModEntities.THING_ON_NINE.get(), NothingRenderer::new);
        e.registerEntityRenderer(ModEntities.POOL_CREATURE.get(), NothingRenderer::new);
        e.registerEntityRenderer(ModEntities.CLOWN.get(), c -> new GauntRenderer<>(c, tex("clown"), 0.88f, false));
        e.registerEntityRenderer(ModEntities.LIBRARIAN.get(), c -> new GauntRenderer<>(c, tex("librarian"), 1.5f, false));
        e.registerEntityRenderer(ModEntities.REDACTED.get(), c -> new GauntRenderer<>(c, tex("redacted"), 0.97f, false));
        e.registerEntityRenderer(ModEntities.PARTYGOER.get(), c -> new GauntRenderer<>(c, tex("partygoer"), 0.95f, false));
        e.registerEntityRenderer(ModEntities.NOOB.get(), NoobRenderer::new);
        e.registerEntityRenderer(ModEntities.DITHER.get(), DitherRenderer::new);
        e.registerEntityRenderer(ModEntities.APPARITION.get(), ApparitionRenderer::new);
    }

    @SubscribeEvent
    public static void dimensionEffects(RegisterDimensionSpecialEffectsEvent e) {
        e.register(VoidClip.id("backrooms"), new BackroomsEffects());
    }

    @SubscribeEvent
    public static void gui(RegisterGuiLayersEvent e) {
        e.registerAboveAll(VoidClip.id("trauma"), Overlays::trauma);
        e.registerAboveAll(VoidClip.id("grab"), Overlays::grab);
        e.registerAboveAll(VoidClip.id("black"), Overlays::black);
    }

    @SubscribeEvent
    public static void soundEngine(SoundEngineLoadEvent e) {
        EchoEngine.reset();
    }
}
