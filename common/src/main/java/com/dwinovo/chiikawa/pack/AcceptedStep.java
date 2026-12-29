package com.dwinovo.chiikawa.pack;

import net.minecraft.resources.Identifier;

/** What is done with a file that decoded, before it is taken. */
@FunctionalInterface
interface AcceptedStep<T> {
    Reading<T> apply(Identifier id, Reading.Accepted<T> accepted, ReadContext context);
}
