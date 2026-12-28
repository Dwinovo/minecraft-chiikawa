package com.dwinovo.chiikawa.entity;

import com.dwinovo.chiikawa.init.InitItems;
import com.dwinovo.chiikawa.init.InitTag;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * What a pet has in its backpack that saves it from death, once each: vanilla's totem of undying, for pets. A thing
 * guards a pet if it is in {@code #chiikawa:guards_pets}; what it has turned into afterwards is said here.
 */
public final class PetGuards {
    /** What a guard is once it has saved a pet. One that is not named here is used up. */
    private static final Map<Supplier<Item>, Supplier<Item>> SPENT =
        Map.of(InitItems.BLUE_RIBBON, InitItems.SPENT_BLUE_RIBBON);

    private PetGuards() {
    }

    /**
     * Saves a dying pet with the first guard in its backpack, as vanilla's
     * {@code LivingEntity.checkTotemDeathProtection} does with a totem: what gets past invulnerability is not stopped, and
     * the pet is left with the health, the effects and the burst a totem leaves. Server side.
     *
     * @return whether it did
     */
    public static boolean protect(AbstractPet pet, DamageSource source) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }
        SimpleContainer backpack = pet.getBackpack();
        for (int slot = 0; slot < backpack.getContainerSize(); slot++) {
            ItemStack guard = backpack.getItem(slot);
            if (guard.is(InitTag.GUARDS_PETS)) {
                Optional<ItemStack> spent = spent(guard);
                backpack.removeItem(slot, 1);
                putAway(pet, spent, slot);
                pet.setHealth(1.0F);
                pet.removeAllEffects();
                pet.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 900, 1));
                pet.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 100, 1));
                pet.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 800, 0));
                pet.level().broadcastEntityEvent(pet, (byte) 35);
                return true;
            }
        }
        return false;
    }

    private static Optional<ItemStack> spent(ItemStack guard) {
        return SPENT.entrySet().stream()
            .filter(entry -> guard.is(entry.getKey().get()))
            .findFirst()
            .map(entry -> new ItemStack(entry.getValue().get()));
    }

    /** With the ones it already has, or else where the guard was; at its feet if there is room in neither. */
    private static void putAway(AbstractPet pet, Optional<ItemStack> spent, int vacated) {
        spent.map(left -> pet.pockets().stow(left, vacated))
            .filter(left -> !left.isEmpty())
            .ifPresent(pet::spawnAtLocation);
    }
}
