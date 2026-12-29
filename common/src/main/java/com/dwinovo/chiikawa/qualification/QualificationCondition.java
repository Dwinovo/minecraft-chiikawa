package com.dwinovo.chiikawa.qualification;

import com.dwinovo.chiikawa.entity.AbstractPet;
import com.mojang.serialization.MapCodec;
import java.util.Set;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.ValidationContext;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/**
 * {@code chiikawa:qualification}: whether the pet a loot table is rolled for holds a grade
 * of a licence or better, as vanilla's own conditions ask what an entity is or holds. A
 * slip's reward is rolled with the pet as {@code this_entity}, so a reward can pay a
 * licensed pet more without the code that pays it knowing why.
 */
public record QualificationCondition(LicenceRequirement requirement) implements LootItemCondition.ContextUser {
    public static final MapCodec<QualificationCondition> CODEC =
        LicenceRequirement.MAP_CODEC.xmap(QualificationCondition::new, QualificationCondition::requirement);

    @Override
    public MapCodec<QualificationCondition> codec() {
        return CODEC;
    }

    @Override
    public Set<ContextKey<?>> requiredContextParams() {
        return Set.of(LootContextParams.THIS_ENTITY);
    }

    /** Nothing this names has to be checked as the table loads. */
    @Override
    public void validate(ValidationContext context) {
    }

    @Override
    public boolean test(LootContext context) {
        Entity entity = context.getOptional(LootContextParams.THIS_ENTITY);
        return entity instanceof AbstractPet pet && requirement.metBy(pet.licences());
    }
}
