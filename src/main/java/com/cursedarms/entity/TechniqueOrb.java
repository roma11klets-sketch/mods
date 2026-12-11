package com.cursedarms.entity;

import com.cursedarms.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Одна сущность для трёх техник:
 *  BLUE   - летит, зависает и затягивает всё вокруг в сингулярность
 *  RED    - быстрый снаряд, при попадании взрыв и мощное отталкивание
 *  PURPLE - медленный шар, который стирает блоки и существ на пути
 */
public class TechniqueOrb extends Projectile {

    public enum Kind { BLUE, RED, PURPLE }

    private static final EntityDataAccessor<Integer> DATA_KIND =
            SynchedEntityData.defineId(TechniqueOrb.class, EntityDataSerializers.INT);

    private static final DustParticleOptions BLUE_DUST = new DustParticleOptions(new Vector3f(0.15f, 0.45f, 1.0f), 2.0f);
    private static final DustParticleOptions RED_DUST = new DustParticleOptions(new Vector3f(1.0f, 0.1f, 0.1f), 2.0f);
    private static final DustParticleOptions PURPLE_DUST = new DustParticleOptions(new Vector3f(0.65f, 0.1f, 1.0f), 3.0f);

    private static final double BLUE_RADIUS = 9.0;
    private static final int BLUE_DURATION = 80;
    private static final int PURPLE_LIFETIME = 100;

    private int age = 0;
    private boolean anchored = false;
    private int anchoredTicks = 0;

    public TechniqueOrb(EntityType<? extends TechniqueOrb> type, Level level) {
        super(type, level);
    }

    public TechniqueOrb(Level level, LivingEntity owner, Kind kind) {
        this(ModEntities.TECHNIQUE_ORB.get(), level);
        setOwner(owner);
        this.entityData.set(DATA_KIND, kind.ordinal());
        Vec3 look = owner.getLookAngle();
        Vec3 eye = owner.getEyePosition();
        setPos(eye.x + look.x * 1.5, eye.y - 0.3 + look.y * 1.5, eye.z + look.z * 1.5);
        double speed = switch (kind) {
            case BLUE -> 0.9;
            case RED -> 1.7;
            case PURPLE -> 0.6;
        };
        setDeltaMovement(look.scale(speed));
    }

    public Kind getKind() {
        return Kind.values()[Mth.clamp(this.entityData.get(DATA_KIND), 0, Kind.values().length - 1)];
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_KIND, 0);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            return; // всё считает сервер, клиент получает позицию и частицы
        }
        ServerLevel sl = (ServerLevel) level();
        age++;
        switch (getKind()) {
            case BLUE -> tickBlue(sl);
            case RED -> tickRed(sl);
            case PURPLE -> tickPurple(sl);
        }
    }

    // ---------------------------------------------------------------- движение

    private void advance() {
        HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
        if (hit.getType() != HitResult.Type.MISS) {
            onHit(hit);
            if (isRemoved() || anchored) {
                return;
            }
        }
        Vec3 m = getDeltaMovement();
        setPos(getX() + m.x, getY() + m.y, getZ() + m.z);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        impact(result.getLocation());
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        impact(result.getLocation());
    }

    private void impact(Vec3 loc) {
        if (!(level() instanceof ServerLevel sl)) {
            return;
        }
        switch (getKind()) {
            case RED -> {
                setPos(loc);
                explodeRed(sl);
                discard();
            }
            case BLUE -> {
                setPos(loc);
                anchor(sl);
            }
            default -> { }
        }
    }

    // ---------------------------------------------------------------- СИНИЙ

    private void anchor(ServerLevel sl) {
        anchored = true;
        setDeltaMovement(Vec3.ZERO);
        sl.playSound(null, getX(), getY(), getZ(), SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.PLAYERS, 1.5f, 0.6f);
    }

    private void tickBlue(ServerLevel sl) {
        if (!anchored) {
            sl.sendParticles(BLUE_DUST, getX(), getY(), getZ(), 6, 0.15, 0.15, 0.15, 0);
            sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX(), getY(), getZ(), 3, 0.1, 0.1, 0.1, 0.02);
            if (age > 30) {
                anchor(sl);
                return;
            }
            advance();
            return;
        }

        anchoredTicks++;
        Vec3 c = position().add(0, getBbHeight() / 2, 0);

        // Затягивание
        Entity owner = getOwner();
        for (Entity e : sl.getEntities(this, getBoundingBox().inflate(BLUE_RADIUS),
                ent -> ent != owner && !(ent instanceof TechniqueOrb) && !ent.isSpectator()
                        && !(ent instanceof Player p && p.isCreative()))) {
            Vec3 to = c.subtract(e.position().add(0, e.getBbHeight() / 2, 0));
            double d = to.length();
            if (d > BLUE_RADIUS || d < 0.01) {
                continue;
            }
            double strength = 0.08 + 0.22 * (1 - d / BLUE_RADIUS);
            e.setDeltaMovement(e.getDeltaMovement().scale(0.85).add(to.normalize().scale(strength)));
            e.hurtMarked = true;
            e.fallDistance = 0;
            if (d < 2.5 && anchoredTicks % 5 == 0 && e instanceof LivingEntity le) {
                le.hurt(sl.damageSources().indirectMagic(this, owner), 4.0f);
            }
        }

        // Визуал: ядро, кольцо и потоки внутрь
        sl.sendParticles(BLUE_DUST, c.x, c.y, c.z, 8, 0.25, 0.25, 0.25, 0);
        for (int i = 0; i < 12; i++) {
            double a = anchoredTicks * 0.4 + i * Math.PI / 6;
            sl.sendParticles(BLUE_DUST, c.x + Math.cos(a) * 1.6, c.y + Math.sin(a * 2) * 0.3, c.z + Math.sin(a) * 1.6, 1, 0, 0, 0, 0);
        }
        for (int i = 0; i < 10; i++) {
            double a = random.nextDouble() * Math.PI * 2;
            double b = (random.nextDouble() - 0.5) * Math.PI;
            double r = BLUE_RADIUS * (0.4 + 0.6 * random.nextDouble());
            Vec3 dir = new Vec3(Math.cos(a) * Math.cos(b), Math.sin(b), Math.sin(a) * Math.cos(b));
            Vec3 p = c.add(dir.scale(r));
            Vec3 v = dir.scale(-0.35);
            sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, p.x, p.y, p.z, 0, v.x, v.y, v.z, 1.0);
        }
        if (anchoredTicks % 20 == 0) {
            sl.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_AMBIENT, SoundSource.PLAYERS, 2.0f, 0.5f);
        }

        if (anchoredTicks >= BLUE_DURATION) {
            for (LivingEntity le : sl.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(4), e -> e != owner)) {
                le.hurt(sl.damageSources().indirectMagic(this, owner), 8.0f);
            }
            sl.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y, c.z, 6, 1, 1, 1, 0);
            sl.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.0f, 1.4f);
            discard();
        }
    }

    // ---------------------------------------------------------------- КРАСНЫЙ

    private void tickRed(ServerLevel sl) {
        sl.sendParticles(RED_DUST, getX(), getY(), getZ(), 6, 0.15, 0.15, 0.15, 0);
        sl.sendParticles(ParticleTypes.FLAME, getX(), getY(), getZ(), 3, 0.1, 0.1, 0.1, 0.02);
        if (age > 40) {
            explodeRed(sl);
            discard();
            return;
        }
        advance();
    }

    private void explodeRed(ServerLevel sl) {
        Vec3 p = position();
        Entity owner = getOwner();
        double radius = 8.0;
        for (LivingEntity le : sl.getEntitiesOfClass(LivingEntity.class, new AABB(p, p).inflate(radius), e -> e != owner)) {
            Vec3 away = le.position().add(0, le.getBbHeight() / 2, 0).subtract(p);
            double d = Math.max(away.length(), 0.5);
            double f = Math.max(0, 1 - d / radius);
            le.hurt(sl.damageSources().explosion(this, owner), (float) (14 * f + 2));
            le.setDeltaMovement(le.getDeltaMovement().add(away.normalize().scale(3.0 * f).add(0, 0.6 * f, 0)));
            le.hurtMarked = true;
        }
        // Ломает блоки только если включён mobGriefing
        sl.explode(this, p.x, p.y, p.z, 2.8f, Level.ExplosionInteraction.MOB);
        sl.sendParticles(RED_DUST, p.x, p.y, p.z, 120, 2.5, 2.5, 2.5, 0);
        sl.sendParticles(ParticleTypes.FLAME, p.x, p.y, p.z, 80, 0.5, 0.5, 0.5, 0.4);
        sl.sendParticles(ParticleTypes.LAVA, p.x, p.y, p.z, 30, 1.5, 1.5, 1.5, 0);
        sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, p.x, p.y, p.z, 1, 0, 0, 0, 0);
    }

    // ---------------------------------------------------------------- ПУРПУР

    private void tickPurple(ServerLevel sl) {
        Vec3 m = getDeltaMovement();
        setPos(getX() + m.x, getY() + m.y, getZ() + m.z);

        Entity owner = getOwner();
        boolean grief = sl.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
        if (grief) {
            int r = 3;
            BlockPos c = blockPosition();
            for (int dx = -r; dx <= r; dx++) {
                for (int dy = -r; dy <= r; dy++) {
                    for (int dz = -r; dz <= r; dz++) {
                        if (dx * dx + dy * dy + dz * dz > r * r + 1) {
                            continue;
                        }
                        BlockPos pos = c.offset(dx, dy, dz);
                        BlockState st = sl.getBlockState(pos);
                        if (!st.isAir() && st.getDestroySpeed(sl, pos) >= 0) {
                            sl.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                        }
                    }
                }
            }
        }

        if (age % 3 == 0) {
            for (LivingEntity le : sl.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(4.5), e -> e != owner)) {
                le.invulnerableTime = 0;
                le.hurt(sl.damageSources().indirectMagic(this, owner), 16.0f);
            }
        }

        sl.sendParticles(PURPLE_DUST, getX(), getY(), getZ(), 30, 1.2, 1.2, 1.2, 0);
        sl.sendParticles(ParticleTypes.PORTAL, getX(), getY(), getZ(), 25, 1.5, 1.5, 1.5, 0.6);
        sl.sendParticles(ParticleTypes.DRAGON_BREATH, getX(), getY(), getZ(), 6, 0.8, 0.8, 0.8, 0.02);
        if (age % 10 == 0) {
            sl.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_AMBIENT, SoundSource.PLAYERS, 3.0f, 0.4f);
        }
        if (age > PURPLE_LIFETIME) {
            sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY(), getZ(), 1, 0, 0, 0, 0);
            discard();
        }
    }
}
