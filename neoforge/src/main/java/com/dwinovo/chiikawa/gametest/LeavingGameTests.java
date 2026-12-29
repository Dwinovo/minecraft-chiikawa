package com.dwinovo.chiikawa.gametest;

import static com.dwinovo.chiikawa.gametest.GameTestKit.NOON;
import static com.dwinovo.chiikawa.gametest.GameTestKit.player;
import static com.dwinovo.chiikawa.gametest.GameTestKit.settleWorld;

import com.dwinovo.chiikawa.Constants;
import com.dwinovo.chiikawa.entity.AbstractPet;
import com.dwinovo.chiikawa.init.InitEntity;
import com.dwinovo.chiikawa.spawn.WildSettings;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;

/**
 * Which pets leave the world: a wild one nobody has tamed, once it has lingered and no player is near. A pet is spawned
 * for a reason, as the game spawns one, and then put to the game's own despawn check.
 *
 * <p>Far away is straight up: the pet stays in its own loaded chunk, further from every player in the world, the other
 * cases' among them, than the distance at which the game removes at once whatever may be removed.
 */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class LeavingGameTests {
    private static final int STAND = 2;
    private static final double FAR = 1000.0;
    /** Long after any pet has lingered long enough. */
    private static final int AGES = 1_000_000;

    /** A wild pet stays for as long as the shipped settings say, and then goes, though never from beside a player. */
    @GameTest(template = "floor8", batch = "chiikawa_leaving", timeoutTicks = 100)
    public static void a_wild_pet_leaves_once_it_has_lingered(GameTestHelper helper) {
        settleWorld(helper.getLevel(), Difficulty.NORMAL, NOON);
        ServerPlayer player = player(helper);
        int linger = WildSettings.current().orElseThrow().lingerTicks();

        for (EntitySpawnReason reason : new EntitySpawnReason[] {EntitySpawnReason.NATURAL, EntitySpawnReason.CHUNK_GENERATION}) {
            AbstractPet pet = spawned(helper, reason);
            helper.assertFalse(checkedFar(pet, linger), Component.literal(reason + ": left before it had lingered"));

            pet.tickCount = linger + 1;
            player.snapTo(pet.position());
            pet.checkDespawn();
            helper.assertFalse(pet.isRemoved(), Component.literal(reason + ": left from beside a player"));

            helper.assertTrue(checkedFar(pet, linger + 1), Component.literal(reason + ": stayed after it had lingered, far from everyone"));
        }
        helper.succeed();
    }

    /** A pet somebody tamed stays, however far off and however long, though it came from the wild. */
    @GameTest(template = "floor8", batch = "chiikawa_leaving", timeoutTicks = 100)
    public static void a_tamed_pet_never_leaves(GameTestHelper helper) {
        ServerPlayer owner = player(helper);
        AbstractPet pet = spawned(helper, EntitySpawnReason.NATURAL);
        pet.tame(owner);

        helper.assertFalse(checkedFar(pet, AGES), Component.literal("a tamed pet left"));
        pet.discard();
        helper.succeed();
    }

    /** A pet somebody put there stays, tamed or not. */
    @GameTest(template = "floor8", batch = "chiikawa_leaving", timeoutTicks = 100)
    public static void a_pet_somebody_put_there_never_leaves(GameTestHelper helper) {
        player(helper);
        for (EntitySpawnReason reason : new EntitySpawnReason[] {EntitySpawnReason.SPAWN_ITEM_USE, EntitySpawnReason.COMMAND}) {
            AbstractPet pet = spawned(helper, reason);
            helper.assertFalse(checkedFar(pet, AGES), Component.literal("an untamed pet that came by " + reason + " left"));
            pet.discard();
        }
        helper.succeed();
    }

    /** With no settings, as when the file is missing or wrong, even a wild pet stays. */
    @GameTest(template = "floor8", batch = "chiikawa_leaving_unset", timeoutTicks = 100)
    public static void with_no_settings_no_wild_pet_leaves(GameTestHelper helper) {
        player(helper);
        AbstractPet pet = spawned(helper, EntitySpawnReason.NATURAL);
        Map<ResourceLocation, WildSettings> before = WildSettings.KIND.slot().all();
        try {
            WildSettings.KIND.slot().replace(Map.of());
            helper.assertFalse(checkedFar(pet, AGES), Component.literal("a wild pet left with no settings to say when"));
        } finally {
            WildSettings.KIND.slot().replace(before);
            pet.discard();
        }
        helper.succeed();
    }

    private static AbstractPet spawned(GameTestHelper helper, EntitySpawnReason reason) {
        BlockPos at = helper.absolutePos(new BlockPos(3, STAND, 3));
        AbstractPet pet = InitEntity.USAGI_PET.get().spawn(helper.getLevel(), at, reason);
        helper.assertTrue(pet != null, Component.literal("nothing spawned by " + reason));
        return pet;
    }

    /** @return whether the game removes the pet, this old and far from every player */
    private static boolean checkedFar(AbstractPet pet, int age) {
        pet.tickCount = age;
        pet.setPos(pet.getX(), pet.getY() + FAR, pet.getZ());
        pet.checkDespawn();
        boolean removed = pet.isRemoved();
        if (!removed) {
            pet.setPos(pet.getX(), pet.getY() - FAR, pet.getZ());
        }
        return removed;
    }
}
