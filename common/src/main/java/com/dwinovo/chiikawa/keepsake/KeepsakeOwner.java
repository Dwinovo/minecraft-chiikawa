package com.dwinovo.chiikawa.keepsake;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;

/**
 * Whose a keepsake is, written on the keepsake as a written book has its author on it. A thing with no owner written on
 * it is nobody's.
 *
 * @param pet what the pet's keepsakes know it by, see {@link PetKeepsakes}
 * @param name the pet's name as it was when it got the thing
 */
public record KeepsakeOwner(UUID pet, Component name) {
    public static final Codec<KeepsakeOwner> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        UUIDUtil.CODEC.fieldOf("pet").forGetter(KeepsakeOwner::pet),
        ComponentSerialization.CODEC.fieldOf("name").forGetter(KeepsakeOwner::name)
    ).apply(instance, KeepsakeOwner::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, KeepsakeOwner> STREAM_CODEC = StreamCodec.composite(
        UUIDUtil.STREAM_CODEC, KeepsakeOwner::pet,
        ComponentSerialization.STREAM_CODEC, KeepsakeOwner::name,
        KeepsakeOwner::new);
}
