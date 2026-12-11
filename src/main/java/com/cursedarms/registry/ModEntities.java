package com.cursedarms.registry;

import com.cursedarms.CursedArms;
import com.cursedarms.entity.CursedBomb;
import com.cursedarms.entity.TechniqueOrb;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, CursedArms.MODID);

    public static final RegistryObject<EntityType<TechniqueOrb>> TECHNIQUE_ORB = ENTITIES.register("technique_orb",
            () -> EntityType.Builder.<TechniqueOrb>of(TechniqueOrb::new, MobCategory.MISC)
                    .sized(0.6f, 0.6f)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .fireImmune()
                    .noSave()
                    .build("technique_orb"));

    public static final RegistryObject<EntityType<CursedBomb>> CURSED_BOMB = ENTITIES.register("cursed_bomb",
            () -> EntityType.Builder.<CursedBomb>of(CursedBomb::new, MobCategory.MISC)
                    .sized(0.25f, 0.25f)
                    .clientTrackingRange(4)
                    .updateInterval(10)
                    .build("cursed_bomb"));
}
