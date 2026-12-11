package com.cursedarms.entity;

import com.cursedarms.registry.ModEntities;
import com.cursedarms.registry.ModItems;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import org.joml.Vector3f;

public class CursedBomb extends ThrowableItemProjectile {

    private static final DustParticleOptions CURSE_DUST = new DustParticleOptions(new Vector3f(0.5f, 0.0f, 0.7f), 2.0f);

    public CursedBomb(EntityType<? extends CursedBomb> type, Level level) {
        super(type, level);
    }

    public CursedBomb(Level level, LivingEntity owner) {
        super(ModEntities.CURSED_BOMB.get(), owner, level);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.CURSED_BOMB.get();
    }

    @Override
    public void tick() {
        super.tick();
        level().addParticle(ParticleTypes.SMOKE, getX(), getY() + 0.2, getZ(), 0, 0.02, 0);
        level().addParticle(ParticleTypes.FLAME, getX(), getY() + 0.2, getZ(), 0, 0, 0);
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (level() instanceof ServerLevel sl) {
            double x = getX(), y = getY(), z = getZ();
            sl.explode(this, x, y, z, 3.2f, true, Level.ExplosionInteraction.MOB);
            // Проклятие: иссушение всем рядом
            for (LivingEntity le : sl.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(5), e -> e != getOwner())) {
                le.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 1), getOwner());
                le.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1), getOwner());
            }
            sl.sendParticles(CURSE_DUST, x, y, z, 80, 2, 1.5, 2, 0);
            sl.sendParticles(ParticleTypes.SOUL, x, y, z, 30, 1.5, 1, 1.5, 0.05);
            discard();
        }
    }
}
