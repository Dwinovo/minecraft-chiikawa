package com.dwinovo.chiikawa.entity;

import com.dwinovo.chiikawa.happening.Happening;
import com.dwinovo.chiikawa.happening.Happenings;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;

/**
 * A pet eating something: whoever gave it the food, or however it came by it, this is what eating it is. It is worth a
 * snack's healing, and what the food leaves behind, a stew its bowl, goes into the pet's bag, or at its feet if there is
 * no room.
 */
public final class PetMeals {
    /** What a snack is worth to a pet: a cookie heals the same whether an owner hands it over or the pet buys its own. */
    public static final float HEAL = 4.0F;

    private PetMeals() {
    }

    /**
     * The pet eats one of these. Server side.
     *
     * <p>A food is eaten the way vanilla has any mob eat it, which plays the sound, gives the food's effects and hands
     * back what an item such as a honey bottle makes of itself. What a food says it turns into, as a stew does, vanilla
     * gives to players alone, so that is done here. Something that is no food is only heard being eaten.
     *
     * @param food what it eats; left as it is, taking it from where it was is for the caller
     */
    public static void eat(AbstractPet pet, ItemStack food) {
        pet.heal(HEAL);
        ItemStack eaten = food.copyWithCount(1);
        FoodProperties properties = food.get(DataComponents.FOOD);
        if (properties == null) {
            pet.playSound(pet.getEatingSound(food), 1.0F, 1.0F);
        } else {
            swallow(pet, food, properties);
        }
        Happenings.report(new Happening.Ate(pet, eaten));
    }

    private static void swallow(AbstractPet pet, ItemStack food, FoodProperties properties) {
        ItemStack left = food.copyWithCount(1).finishUsingItem(pet.level(), pet);
        if (left.isEmpty()) {
            left = properties.usingConvertsTo().map(ItemStack::copy).orElse(ItemStack.EMPTY);
        }
        if (!left.isEmpty()) {
            pet.stowOrDrop(left);
        }
    }
}
