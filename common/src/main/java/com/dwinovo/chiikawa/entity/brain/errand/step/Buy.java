package com.dwinovo.chiikawa.entity.brain.errand.step;

import com.dwinovo.chiikawa.entity.anim.PetReaction;
import com.dwinovo.chiikawa.block.ShopBlockEntity;
import com.dwinovo.chiikawa.entity.AbstractPet;
import com.dwinovo.chiikawa.entity.brain.errand.run.Handle;
import com.dwinovo.chiikawa.entity.brain.errand.run.Step;
import com.dwinovo.chiikawa.entity.brain.errand.run.StepStatus;
import com.dwinovo.chiikawa.entity.brain.personality.PetPersonalities;
import com.dwinovo.chiikawa.entity.interact.PetInteractHandler;
import com.dwinovo.chiikawa.init.InitBlockEntities;
import com.dwinovo.chiikawa.shop.ShopBasket;
import com.dwinovo.chiikawa.shop.ShopCatalog;
import com.dwinovo.chiikawa.shop.Wallet;
import com.dwinovo.chiikawa.voice.VoiceMoment;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Buys one thing at the counter the pet stands by, paying out of its own backpack. What it buys is for its
 * {@link Choice} to say, and is settled here rather than when the pet set off: a pet that was paid on the way, or
 * spent on the way, buys what it can afford when it gets there. Gives up if the shop is gone, if there is nothing
 * there to buy, if it cannot pay, or if its bag has no room for it. Done in the tick it buys, so it is never cut half
 * way: the money is paid and the goods are kept, or neither happened. It does not look how near the pet is; the walk
 * before it is what brings the pet to the counter.
 */
public final class Buy implements Step {
    private static final int HAPPY_PARTICLES = 8;

    /** What a pet is at the counter for. */
    public interface Choice {
        /** @return the line of the price list it buys from, or nothing when there is nothing for it here */
        Optional<ShopCatalog.Entry> choose(AbstractPet pet, ShopCatalog catalog);

        /** Puts away what it has bought and paid for. */
        void keep(AbstractPet pet, ItemStack goods);

        /**
         * Something for itself that its character likes and can afford, which goes into its backpack; food it eats
         * there and then if it is the worse for wear, since a pet that buys a cake and carries it about while limping
         * has misunderstood what money is for. What it gives its owner it picks from the backpack, later and elsewhere.
         */
        Choice LIKED = new Choice() {
            @Override
            public Optional<ShopCatalog.Entry> choose(AbstractPet pet, ShopCatalog catalog) {
                return ShopBasket.wants(PetPersonalities.of(pet.getType()), catalog, Wallet.count(pet.getBackpack()),
                    ShopBasket.carriedIn(pet.getBackpack()), pet.getRandom());
            }

            @Override
            public void keep(AbstractPet pet, ItemStack goods) {
                if (pet.getHealth() < pet.getMaxHealth() && goods.has(DataComponents.FOOD)) {
                    pet.heal(PetInteractHandler.FEED_HEAL);
                    return;
                }
                pet.stowOrDrop(goods);
            }
        };

        /** @return the one thing it was sent for, which it carries away, whatever it would rather do with it */
        static Choice of(Item item) {
            return new Choice() {
                @Override
                public Optional<ShopCatalog.Entry> choose(AbstractPet pet, ShopCatalog catalog) {
                    return catalog.sale(item);
                }

                @Override
                public void keep(AbstractPet pet, ItemStack goods) {
                    pet.stowOrDrop(goods);
                }
            };
        }
    }

    private final BlockPos counter;
    private final Choice choice;

    /**
     * @param counter the shop's block
     * @param choice what the pet buys there
     */
    public Buy(BlockPos counter, Choice choice) {
        this.counter = counter;
        this.choice = choice;
    }

    @Override
    public void begin(Handle handle) {
    }

    @Override
    public StepStatus tick(Handle handle) {
        AbstractPet pet = LiveHandle.of(handle).pet();
        if (!(pet.level() instanceof ServerLevel level)) {
            return StepStatus.gaveUp("gone");
        }
        Optional<ShopBlockEntity> shop = level.isLoaded(counter)
            ? level.getBlockEntity(counter, InitBlockEntities.SHOP.get()) : Optional.empty();
        if (shop.isEmpty()) {
            return StepStatus.gaveUp("gone");
        }
        Optional<ShopCatalog.Entry> wanted = choice.choose(pet, shop.get().catalog());
        if (wanted.isEmpty()) {
            return StepStatus.gaveUp("nothing_to_buy");
        }
        ShopCatalog.Entry entry = wanted.get();
        ItemStack goods = new ItemStack(entry.item(), entry.count());
        // Paid for only once there is somewhere to put it: a pet with a full bag goes home
        // with its money rather than handing it over for nothing.
        if (pet.pockets().roomFor(goods) < goods.getCount()) {
            return StepStatus.gaveUp("no_room");
        }
        if (!Wallet.pay(pet.getBackpack(), entry.buy())) {
            return StepStatus.gaveUp("cannot_pay");
        }
        choice.keep(pet, goods);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pet.getX(), pet.getY() + pet.getBbHeight() * 0.8, pet.getZ(),
            HAPPY_PARTICLES, 0.35, 0.3, 0.35, 0.0);
        handle.reaction(PetReaction.HAPPY);
        handle.say(VoiceMoment.SHOP);
        return StepStatus.DONE;
    }
}
