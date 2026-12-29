package com.dwinovo.chiikawa.item;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * A food that leaves something behind once eaten, as vanilla's honey bottle leaves its bottle: it takes the place of
 * the last one of the stack, and goes to a player's inventory, or at their feet, while some are left.
 */
public class LeftoverFoodItem extends Item {
    private final Item leftover;

    public LeftoverFoodItem(Properties properties, Item leftover) {
        super(properties);
        this.leftover = leftover;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity eater) {
        super.finishUsingItem(stack, level, eater);
        if (stack.isEmpty()) {
            return new ItemStack(leftover);
        }
        if (eater instanceof Player player && !player.getAbilities().instabuild) {
            ItemStack left = new ItemStack(leftover);
            if (!player.getInventory().add(left)) {
                player.drop(left, false);
            }
        }
        return stack;
    }
}
