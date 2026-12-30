package com.dwinovo.chiikawa.entity;

import java.util.Optional;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.Container;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DeathProtection;

/**
 * What a pet has in its backpack that saves it from death, once each: vanilla's totem of undying, for pets. Which
 * things guard a pet, and what each is afterwards, is what {@link GuardSettings} holds.
 */
public final class PetGuards {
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
        Optional<GuardSettings> settings = GuardSettings.current();
        if (settings.isEmpty() || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }
        Container items = pet.carriedItems();
        for (int slot = 0; slot < items.getContainerSize(); slot++) {
            Optional<GuardSettings.Guard> guard = settings.get().of(items.getItem(slot));
            if (guard.isPresent()) {
                ItemStack used = items.removeItem(slot, 1);
                putAway(pet, guard.get().spent(), slot - PetInventory.FIRST_POCKET);
                pet.setHealth(1.0F);
                // The totem's own effects, though what guards a pet is no totem: in a player's paw it does nothing.
                DeathProtection.TOTEM_OF_UNDYING.applyEffects(used, pet);
                pet.level().broadcastEntityEvent(pet, (byte) 35);
                return true;
            }
        }
        return false;
    }

    /** With the ones it already has, or else where the guard was; at its feet if there is room in neither. */
    private static void putAway(AbstractPet pet, Optional<ItemStack> spent, int vacated) {
        spent.map(left -> pet.pockets().stow(left, vacated))
            .filter(left -> !left.isEmpty())
            .ifPresent(left -> pet.spawnAtLocation((ServerLevel) pet.level(), left));
    }
}
