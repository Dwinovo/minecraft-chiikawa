package com.dwinovo.chiikawa.entity;

import com.dwinovo.chiikawa.Constants;
import com.dwinovo.chiikawa.data.GuardSettingsData;
import com.dwinovo.chiikawa.pack.DataKind;
import com.dwinovo.chiikawa.pack.FileFormat;
import com.dwinovo.chiikawa.utils.ModCodecs;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * What saves a pet that has it in its backpack, loaded from {@code data/<namespace>/pet_guard/guards.json}: one file for
 * the whole mod, so a pack can replace it outright. Read by {@link PetGuards}.
 *
 * <p>Server-side only. With no file loaded nothing saves a pet. An item there is none of, such as one of a mod that is
 * not installed, is warned of: as a guard it saves nobody, and as what a guard turns into it leaves nothing.
 *
 * @param guards what saves a pet
 */
public record GuardSettings(List<Guard> guards) {
    /**
     * @param item what saves the pet
     * @param spentInto what one of them is once it has; without this it is used up
     */
    public record Guard(ResourceLocation item, Optional<ResourceLocation> spentInto) {
        public static final Codec<Guard> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("item").forGetter(Guard::item),
            ModCodecs.strictOptionalField(ResourceLocation.CODEC, "spent_into").forGetter(Guard::spentInto)
        ).apply(instance, Guard::new));

        /** @return what is left of one that has saved a pet, if anything is */
        public Optional<ItemStack> spent() {
            return spentInto.flatMap(BuiltInRegistries.ITEM::getOptional).map(ItemStack::new);
        }
    }

    public static final Codec<GuardSettings> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Guard.CODEC.listOf().fieldOf("guards").forGetter(GuardSettings::guards)
    ).apply(instance, GuardSettings::new));

    /** The one file the guards are in. */
    public static final ResourceLocation FILE = new ResourceLocation(Constants.MOD_ID, "guards");
    /** Where these are in a pack, how they are read and which are in force. */
    public static final DataKind<GuardSettings> KIND = DataKind
        .serverData("guard", "pet_guard", FileFormat.of(GuardSettings.CODEC).noting((id, settings, context) ->
            settings.guards().stream()
                .flatMap(guard -> Stream.concat(Stream.of(guard.item()), guard.spentInto().stream()))
                .filter(item -> !BuiltInRegistries.ITEM.containsKey(item))
                .map(item -> "names unknown item " + item)))
        .oneFile(FILE, "nothing saves a pet")
        .defaults(GuardSettingsData::all)
        .build();

    /** @return what saves a pet, or nothing when no data pack says */
    public static Optional<GuardSettings> current() {
        return KIND.slot().one();
    }

    /** @return how this stack guards a pet, if it does */
    public Optional<Guard> of(ItemStack stack) {
        if (stack.isEmpty()) {
            return Optional.empty();
        }
        ResourceLocation item = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return guards.stream().filter(guard -> guard.item().equals(item)).findFirst();
    }
}
