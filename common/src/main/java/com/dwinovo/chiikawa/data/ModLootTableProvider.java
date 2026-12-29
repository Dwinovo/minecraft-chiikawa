package com.dwinovo.chiikawa.data;

import com.dwinovo.chiikawa.Constants;
import com.dwinovo.chiikawa.block.DeskPart;
import com.dwinovo.chiikawa.block.ExamDeskBlock;
import com.dwinovo.chiikawa.init.InitBlocks;
import com.dwinovo.chiikawa.init.InitDataComponents;
import com.dwinovo.chiikawa.init.InitItems;
import com.dwinovo.chiikawa.init.InitTag;
import com.dwinovo.chiikawa.qualification.LicenceRequirement;
import com.dwinovo.chiikawa.qualification.Qualification;
import com.dwinovo.chiikawa.qualification.QualificationCondition;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.data.loot.LootTableSubProvider;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.entries.TagEntry;
import net.minecraft.world.level.storage.loot.functions.CopyComponentsFunction;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.advancements.critereon.StatePropertiesPredicate;
import net.minecraft.world.level.storage.loot.predicates.ExplosionCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemBlockStatePropertyCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;

/**
 * Block drops and slip rewards. Built without the loaders' block loot helpers, which
 * each cover all blocks in their own way, so both loaders share this one provider.
 */
public final class ModLootTableProvider extends LootTableProvider {
    /** What a newcomer is handed: the handbook, by the advancement that marks their arrival. */
    public static final ResourceKey<LootTable> HANDBOOK_GIFT = ResourceKey.create(Registries.LOOT_TABLE,
        ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "gifts/handbook"));

    public ModLootTableProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, Set.of(), List.of(
            new SubProviderEntry(lookup -> new BlockDrops(), LootContextParamSets.BLOCK),
            new SubProviderEntry(lookup -> new SlipRewards(), LootContextParamSets.GIFT),
            new SubProviderEntry(lookup -> new Gifts(), LootContextParamSets.ADVANCEMENT_REWARD),
            new SubProviderEntry(lookup -> new FriendDrops(), LootContextParamSets.ENTITY)
        ), registries);
    }

    /** What advancements hand out. */
    private static final class Gifts implements LootTableSubProvider {
        @Override
        public void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output) {
            output.accept(HANDBOOK_GIFT, LootTable.lootTable().withPool(LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1))
                .add(LootItem.lootTableItem(InitItems.HANDBOOK.get()))));
        }
    }

    /** What each fleeting friend leaves as it goes: one of its own, see {@link PetSplitData}. */
    private static final class FriendDrops implements LootTableSubProvider {
        @Override
        public void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output) {
            PetSplitData.drops().forEach((table, item) -> output.accept(table, LootTable.lootTable().withPool(
                LootPool.lootPool()
                    .setRolls(ConstantValue.exactly(1))
                    .add(LootItem.lootTableItem(BuiltInRegistries.ITEM.getValue(item))))));
        }
    }

    private static final class BlockDrops implements LootTableSubProvider {
        @Override
        public void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output) {
            // Takes its level with it, as a beehive takes its bees: the owner paid for it.
            output.accept(InitBlocks.LABOR_BOARD.get().getLootTable().orElseThrow(), LootTable.lootTable().withPool(
                selfPool(InitBlocks.LABOR_BOARD.get()).apply(CopyComponentsFunction
                    .copyComponentsFromBlockEntity(LootContextParams.BLOCK_ENTITY)
                    .include(InitDataComponents.BOARD_LEVEL.get()))));
            dropSelf(output, InitBlocks.SHOP.get());
            // Only the desk half drops it, as only the head of a bed drops the bed.
            dropSelf(output, InitBlocks.EXAM_DESK.get(), LootItemBlockStatePropertyCondition
                .hasBlockStateProperties(InitBlocks.EXAM_DESK.get())
                .setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(ExamDeskBlock.PART, DeskPart.DESK)));
        }

        private static void dropSelf(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output, Block block) {
            output.accept(block.getLootTable().orElseThrow(), LootTable.lootTable().withPool(selfPool(block)));
        }

        /** Drops itself only when {@code when} holds of the block broken. */
        private static void dropSelf(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output, Block block,
                                     LootItemCondition.Builder when) {
            output.accept(block.getLootTable().orElseThrow(), LootTable.lootTable().withPool(selfPool(block).when(when)));
        }

        private static LootPool.Builder selfPool(Block block) {
            return LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1))
                .add(LootItem.lootTableItem(block))
                .when(ExplosionCondition.survivesExplosion());
        }
    }

    /**
     * Mostly money, now and then a little something (gameplay doc, section 3). The money is
     * whatever is in the currency tag, so a pack that changes what money is changes what
     * slips pay without touching these.
     */
    private static final class SlipRewards implements LootTableSubProvider {
        private static final float EXTRA_CHANCE = 0.3F;

        @Override
        public void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output) {
            reward(output, PetTaskTypeData.WEEDING, 1, 2, Items.BREAD, 1, 1, QualificationData.WEEDING);
            reward(output, PetTaskTypeData.ADVANCED_WEEDING, 3, 5, Items.BREAD, 2, 3, QualificationData.WEEDING);
            reward(output, PetTaskTypeData.STREET_PERFORMANCE, 2, 4, Items.COOKIE, 2, 4);
            // Hunting pays most: it is the only work a pet can fail by falling.
            reward(output, PetTaskTypeData.MELEE_HUNTING, 4, 7, Items.COOKED_BEEF, 1, 2);
            reward(output, PetTaskTypeData.RANGED_HUNTING, 4, 7, Items.ARROW, 4, 8);
        }

        private static void reward(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output, ResourceLocation type,
                int minPay, int maxPay, Item extra, int minExtra, int maxExtra) {
            output.accept(PetTaskTypeData.reward(type), slipReward(minPay, maxPay, extra, minExtra, maxExtra));
        }

        /**
         * A slip whose pay goes up with a licence: one more coin for each grade the pet
         * holds, each coin a pool of its own asked for with {@code chiikawa:qualification},
         * so a pack sees plainly what each grade is worth and can change it.
         */
        private static void reward(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output, ResourceLocation type,
                int minPay, int maxPay, Item extra, int minExtra, int maxExtra, ResourceLocation licence) {
            LootTable.Builder table = slipReward(minPay, maxPay, extra, minExtra, maxExtra);
            Qualification qualification = QualificationData.all().get(licence);
            for (int held = 1; held <= qualification.grades(); held++) {
                LicenceRequirement grade = new LicenceRequirement(licence, qualification.rank(held));
                table.withPool(LootPool.lootPool()
                    .setRolls(ConstantValue.exactly(1))
                    .when(() -> new QualificationCondition(grade))
                    .add(TagEntry.expandTag(InitTag.CURRENCY)));
            }
            output.accept(PetTaskTypeData.reward(type), table);
        }

        private static LootTable.Builder slipReward(int minPay, int maxPay, Item extra, int minExtra, int maxExtra) {
            return LootTable.lootTable()
                .withPool(LootPool.lootPool()
                    .setRolls(ConstantValue.exactly(1))
                    .add(TagEntry.expandTag(InitTag.CURRENCY)
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(minPay, maxPay)))))
                .withPool(LootPool.lootPool()
                    .setRolls(ConstantValue.exactly(1))
                    .when(LootItemRandomChanceCondition.randomChance(EXTRA_CHANCE))
                    .add(LootItem.lootTableItem(extra)
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(minExtra, maxExtra)))));
        }
    }
}
