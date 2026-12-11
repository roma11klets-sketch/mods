package com.cursedarms.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Клинок Рассечения: ПКМ - режущая волна на 14 блоков. Рубит листву, стекло и траву. */
public class RiftBladeItem extends SwordItem {

    private static final DustParticleOptions SLASH_DUST = new DustParticleOptions(new Vector3f(0.6f, 0.95f, 1.0f), 1.2f);

    public RiftBladeItem(Properties props) {
        super(Tiers.NETHERITE, 5, -2.0f, props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }

        if (level instanceof ServerLevel sl) {
            slash(sl, player);
            stack.hurtAndBreak(3, player, p -> p.broadcastBreakEvent(hand));
        }

        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.5f, 0.6f);
        player.getCooldowns().addCooldown(this, 25);
        player.awardStat(Stats.ITEM_USED.get(this));
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    private void slash(ServerLevel level, Player player) {
        Vec3 start = player.getEyePosition();
        Vec3 dir = player.getLookAngle();
        Set<LivingEntity> hit = new HashSet<>();

        for (int i = 1; i <= 28; i++) {
            Vec3 pos = start.add(dir.scale(i * 0.5));
            BlockPos bp = BlockPos.containing(pos);
            BlockState st = level.getBlockState(bp);

            if (!st.isAir()) {
                float hardness = st.getDestroySpeed(level, bp);
                if (hardness >= 0 && hardness <= 0.4f) {
                    level.destroyBlock(bp, true, player); // листва, трава, стекло, снег
                } else if (!st.getCollisionShape(level, bp).isEmpty()) {
                    break; // твёрдая стена останавливает волну
                }
            }

            List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, new AABB(pos, pos).inflate(1.3),
                    e -> e != player && !hit.contains(e));
            for (LivingEntity le : targets) {
                hit.add(le);
                le.hurt(level.damageSources().playerAttack(player), 12.0f);
            }

            level.sendParticles(SLASH_DUST, pos.x, pos.y, pos.z, 4, 0.25, 0.25, 0.25, 0);
            if (i % 3 == 0) {
                level.sendParticles(ParticleTypes.SWEEP_ATTACK, pos.x, pos.y, pos.z, 1, 0, 0, 0, 0);
            }
            if (i % 2 == 0) {
                level.sendParticles(ParticleTypes.END_ROD, pos.x, pos.y, pos.z, 1, 0.1, 0.1, 0.1, 0.01);
            }
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
    }
}
