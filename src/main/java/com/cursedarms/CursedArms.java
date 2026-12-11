package com.cursedarms;

import com.cursedarms.registry.ModCreativeTabs;
import com.cursedarms.registry.ModEntities;
import com.cursedarms.registry.ModItems;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(CursedArms.MODID)
public class CursedArms {
    public static final String MODID = "cursedarms";

    public CursedArms() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ModItems.ITEMS.register(bus);
        ModEntities.ENTITIES.register(bus);
        ModCreativeTabs.TABS.register(bus);
    }
}
