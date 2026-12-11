package com.cursedarms.item;

import com.cursedarms.entity.TechniqueOrb;
import com.cursedarms.entity.TechniqueOrb.Kind;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Посох Синего / Красного / Пурпура.
 * Если держать Синий и Красный в разных руках и нажать ПКМ - вылетит Пурпур.
 */
public class StaffItem extends Item {
    private final Kind kind;
    private final int cooldown;

    public StaffItem(Properties props, Kind kind, int cooldown) {
        super(props);
        this.kind = kind;
        this.cooldown = cooldown;
    }

    public Kind getKind() {
        return kind;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }

        final InteractionHand otherHand = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        ItemStack otherStack = player.getItemInHand(otherHand);
        StaffItem otherStaff = null;
        if (otherStack.getItem() instanceof StaffItem s
                && ((kind == Kind.BLUE && s.kind == Kind.RED) || (kind == Kind.RED && s.kind == Kind.BLUE))
                && !player.getCooldowns().isOnCooldown(s)) {
            otherStaff = s;
        }
        boolean combo = otherStaff != null;
        Kind fired = combo ? Kind.PURPLE : kind;

        if (!level.isClientSide) {
            level.addFreshEntity(new TechniqueOrb(level, player, fired));
            level.playSound(null, player.getX(), player.getY(), player.getZ(), soundFor(fired), SoundSource.PLAYERS, 1.5f, 0.8f);
            stack.hurtAndBreak(combo ? 2 : 1, player, p -> p.broadcastBreakEvent(hand));
            if (combo) {
                otherStack.hurtAndBreak(2, player, p -> p.broadcastBreakEvent(otherHand));
            }
        }

        int cd = combo ? 240 : cooldown;
        player.getCooldowns().addCooldown(this, cd);
        if (combo) {
            player.getCooldowns().addCooldown(otherStaff, cd);
        }
        player.awardStat(Stats.ITEM_USED.get(this));
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    private static SoundEvent soundFor(Kind k) {
        return switch (k) {
            case BLUE -> SoundEvents.ENDERMAN_TELEPORT;
            case RED -> SoundEvents.BLAZE_SHOOT;
            case PURPLE -> SoundEvents.WITHER_SHOOT;
        };
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return kind == Kind.PURPLE || super.isFoil(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
        if (kind != Kind.PURPLE) {
            tooltip.add(Component.translatable("tooltip.cursedarms.combo").withStyle(ChatFormatting.DARK_PURPLE));
        }
    }
}
