package com.dwinovo.chiikawa.pack;

import net.minecraft.resources.ResourceLocation;

/** What is done with a file that decoded, before it is taken. */
@FunctionalInterface
interface AcceptedStep<T> {
    Reading<T> apply(ResourceLocation id, Reading.Accepted<T> accepted, ReadContext context);
}
