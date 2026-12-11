package com.cursedarms.registry;

import com.cursedarms.CursedArms;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, CursedArms.MODID);

    public static final RegistryObject<CreativeModeTab> MAIN = TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.cursedarms"))
                    .icon(() -> new ItemStack(ModItems.PURPLE_STAFF.get()))
                    .displayItems((params, output) -> {
                        output.accept(ModItems.BLUE_STAFF.get());
                        output.accept(ModItems.RED_STAFF.get());
                        output.accept(ModItems.PURPLE_STAFF.get());
                        output.accept(ModItems.THUNDER_STAFF.get());
                        output.accept(ModItems.RIFT_BLADE.get());
                        output.accept(ModItems.CURSED_BOMB.get());
                    })
                    .build());
}
