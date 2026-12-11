package com.cursedarms.client;

import com.cursedarms.CursedArms;
import com.cursedarms.registry.ModEntities;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = CursedArms.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {
    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        // Шар техники рисуется только частицами с сервера, поэтому модель не нужна
        event.registerEntityRenderer(ModEntities.TECHNIQUE_ORB.get(), NoopRenderer::new);
        event.registerEntityRenderer(ModEntities.CURSED_BOMB.get(), ThrownItemRenderer::new);
    }
}
