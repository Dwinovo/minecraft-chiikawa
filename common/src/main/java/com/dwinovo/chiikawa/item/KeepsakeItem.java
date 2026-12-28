package com.dwinovo.chiikawa.item;

import com.dwinovo.chiikawa.init.InitDataComponents;
import com.dwinovo.chiikawa.keepsake.KeepsakeOwner;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * A thing a pet keeps, which says whose it is under its name, once it is somebody's:
 * {@code tooltip.<namespace>.<path>}, with the pet's name in it. That it is never given away or put by is its tag's
 * doing, {@code chiikawa:keepsake}, not the item's.
 */
public class KeepsakeItem extends Item {
    public KeepsakeItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        KeepsakeOwner owner = stack.get(InitDataComponents.KEEPSAKE_OWNER.get());
        if (owner != null) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(this);
            tooltip.add(Component.translatable("tooltip." + id.getNamespace() + "." + id.getPath(), owner.name())
                .withStyle(ChatFormatting.GRAY));
        }
    }
}
