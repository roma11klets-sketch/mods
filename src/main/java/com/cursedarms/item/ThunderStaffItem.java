package com.cursedarms.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

/** Бьёт молнией туда, куда смотришь, и цепляет ближайших существ. */
public class ThunderStaffItem extends Item {

    public ThunderStaffItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }

        if (level instanceof ServerLevel sl) {
            double range = 48;
            Vec3 eye = player.getEyePosition();
            Vec3 look = player.getLookAngle();
            Vec3 end = eye.add(look.scale(range));

            BlockHitResult blockHit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            Vec3 target = blockHit.getLocation();

            AABB search = player.getBoundingBox().expandTowards(look.scale(range)).inflate(1.0);
            EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(level, player, eye, end, search,
                    e -> !e.isSpectator() && e.isPickable() && e != player);
            if (entityHit != null && eye.distanceToSqr(entityHit.getLocation()) < eye.distanceToSqr(target)) {
                target = entityHit.getLocation();
            }

            strike(sl, player, target);

            // Цепная молния по ближайшим (до 4 целей)
            int chained = 0;
            Vec3 center = target;
            List<LivingEntity> near = sl.getEntitiesOfClass(LivingEntity.class, new AABB(BlockPos.containing(center)).inflate(7),
                    e -> e != player && e.isAlive());
            for (LivingEntity le : near) {
                if (chained >= 4) {
                    break;
                }
                strike(sl, player, le.position());
                chained++;
            }

            stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
        }

        player.getCooldowns().addCooldown(this, 80);
        player.awardStat(Stats.ITEM_USED.get(this));
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    private static void strike(ServerLevel level, Player player, Vec3 pos) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null) {
            bolt.moveTo(pos.x, pos.y, pos.z);
            bolt.setCause(player instanceof ServerPlayer sp ? sp : null);
            level.addFreshEntity(bolt);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
    }
}
