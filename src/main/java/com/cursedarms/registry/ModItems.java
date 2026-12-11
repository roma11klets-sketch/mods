package com.cursedarms.registry;

import com.cursedarms.CursedArms;
import com.cursedarms.entity.TechniqueOrb.Kind;
import com.cursedarms.item.CursedBombItem;
import com.cursedarms.item.RiftBladeItem;
import com.cursedarms.item.StaffItem;
import com.cursedarms.item.ThunderStaffItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, CursedArms.MODID);

    public static final RegistryObject<Item> BLUE_STAFF = ITEMS.register("blue_staff",
            () -> new StaffItem(new Item.Properties().durability(300).rarity(Rarity.RARE), Kind.BLUE, 60));

    public static final RegistryObject<Item> RED_STAFF = ITEMS.register("red_staff",
            () -> new StaffItem(new Item.Properties().durability(300).rarity(Rarity.RARE), Kind.RED, 50));

    public static final RegistryObject<Item> PURPLE_STAFF = ITEMS.register("purple_staff",
            () -> new StaffItem(new Item.Properties().durability(120).rarity(Rarity.EPIC), Kind.PURPLE, 240));

    public static final RegistryObject<Item> THUNDER_STAFF = ITEMS.register("thunder_staff",
            () -> new ThunderStaffItem(new Item.Properties().durability(200).rarity(Rarity.RARE)));

    public static final RegistryObject<Item> RIFT_BLADE = ITEMS.register("rift_blade",
            () -> new RiftBladeItem(new Item.Properties().rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> CURSED_BOMB = ITEMS.register("cursed_bomb",
            () -> new CursedBombItem(new Item.Properties().stacksTo(16)));
}
