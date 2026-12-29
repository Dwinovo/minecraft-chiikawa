package com.dwinovo.chiikawa.mixin;

import com.dwinovo.chiikawa.entity.AbstractPet;
import com.dwinovo.chiikawa.entity.PetGuards;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lets a pet be saved from death by what it has in its backpack, at the one place vanilla asks whether a totem saves the
 * dying, see {@link PetGuards}. A totem in its paw, which vanilla looks for itself, comes first.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityTotemMixin {
    @Inject(method = "checkTotemDeathProtection", at = @At("RETURN"), cancellable = true)
    private void chiikawa$guardAPet(DamageSource source, CallbackInfoReturnable<Boolean> callback) {
        if (!callback.getReturnValueZ() && (Object) this instanceof AbstractPet pet) {
            callback.setReturnValue(PetGuards.protect(pet, source));
        }
    }
}
