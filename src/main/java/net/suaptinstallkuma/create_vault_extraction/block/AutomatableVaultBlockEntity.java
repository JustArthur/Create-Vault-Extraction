package net.suaptinstallkuma.create_vault_extraction.block;

import com.mojang.logging.LogUtils;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.vault.VaultState;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.suaptinstallkuma.create_vault_extraction.Config;
import net.suaptinstallkuma.create_vault_extraction.registry.ModBlockEntities;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.List;

public class AutomatableVaultBlockEntity extends BlockEntity {
    private static final Logger LOGGER = LogUtils.getLogger();
    public static final int SLOTS = 12;
    private static final long UNLOCK_ANIMATION_TICKS = 40L;

    /**
     * A key stack (Trial Key / Ominous Trial Key) inserted into slot 0 — whether by hand or by a
     * capability-based inserter like Create's Mechanical Arm — is intercepted and routed through the
     * same unlock logic as {@link #tryInsertKey}, rather than being stored as generic inventory
     * contents. Only slot 0 runs the check: {@link ItemHandlerHelper#insertItemStacked} (used by both
     * the Arm and our own loot-insertion below) always probes slot 0 first, and the outcome for a key
     * stack is all-or-nothing (never split across slots), so later slots must not re-run it — that
     * would replay the accept/reject sound and unlock logic once per slot.
     */
    private final ItemStackHandler inventory = new ItemStackHandler(SLOTS) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (isKeyItem(stack)) {
                return slot == 0 ? tryUnlockFromCapability(stack, simulate) : stack;
            }
            return super.insertItem(slot, stack, simulate);
        }
    };

    private long cooldownEndTick = 0L;
    private long animationEndTick = 0L;

    // Mirrors vanilla VaultClientData / VaultBlockEntity.Client exactly (see class javadoc).
    private static final float ROTATION_SPEED = 10.0F;
    private static final float IDLE_PARTICLE_CHANCE = 0.5F;
    private static final float AMBIENT_SOUND_CHANCE = 0.02F;
    private static final int ACTIVATION_PARTICLE_COUNT = 20;
    private static final int DEACTIVATION_PARTICLE_COUNT = 20;

    // Mirrors vanilla VaultConfig defaults (activationRange/deactivationRange) and
    // VaultBlockEntity.Server's 20-tick proximity/display-item re-check cadence.
    private static final double ACTIVATION_RANGE = 4.0;
    private static final double DEACTIVATION_RANGE = 4.5;
    private static final long STATE_CHECK_INTERVAL_TICKS = 20L;

    private float previousSpin;
    private float currentSpin;
    private VaultState previousClientState;

    private ItemStack displayItem = ItemStack.EMPTY;
    private long nextProximityCheckTick = 0L;

    public AutomatableVaultBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.AUTOMATABLE_VAULT.get(), pos, state);
    }

    public ItemStackHandler getInventory() {
        return inventory;
    }

    private static boolean isKeyItem(ItemStack stack) {
        return stack.is(Items.TRIAL_KEY) || stack.is(Items.OMINOUS_TRIAL_KEY);
    }

    /**
     * Click-to-unlock entry point (Deployer, player hand). Mutates the actual held stack in place,
     * matching the original behavior, and delegates the shared logic to {@link #tryUnlock}.
     */
    public ItemInteractionResult tryInsertKey(ItemStack stack, Player player, long gameTime) {
        if (level == null || level.isClientSide) {
            return ItemInteractionResult.SUCCESS;
        }
        if (!(level instanceof ServerLevel)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!isKeyItem(stack)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        int countBefore = stack.getCount();
        ItemStack result = tryUnlock(stack, player, gameTime, false);
        if (result.getCount() == countBefore) {
            return ItemInteractionResult.FAIL;
        }
        stack.setCount(result.getCount());
        return ItemInteractionResult.SUCCESS;
    }

    /**
     * Capability-insert entry point (Create's Mechanical Arm, hoppers, or any other {@code IItemHandler}
     * inserter) — same unlock logic as the click path, just without a {@link Player} for the loot
     * table's luck/THIS_ENTITY context. Returns the IItemHandler-contract remainder: the whole stack
     * back if rejected, or the stack minus one key if the vault unlocked.
     */
    private ItemStack tryUnlockFromCapability(ItemStack stack, boolean simulate) {
        if (level == null || level.isClientSide || !(level instanceof ServerLevel)) {
            return stack;
        }
        return tryUnlock(stack, null, level.getGameTime(), simulate);
    }

    /**
     * Shared unlock logic for both entry points above. Never mutates the passed-in {@code stack};
     * returns a new stack representing what remains unconsumed (IItemHandler-style), which callers
     * translate into their own semantics (click path copies the count back onto the live held stack).
     */
    private ItemStack tryUnlock(ItemStack stack, @Nullable Player player, long gameTime, boolean simulate) {
        ServerLevel serverLevel = (ServerLevel) level;

        boolean isOminous = stack.is(Items.OMINOUS_TRIAL_KEY);
        boolean ominousVault = getBlockState().getValue(AutomatableVaultBlock.OMINOUS);
        if (ominousVault != isOminous) {
            if (!simulate) {
                serverLevel.playSound(null, worldPosition, SoundEvents.VAULT_INSERT_ITEM_FAIL, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            return stack;
        }

        if (gameTime < cooldownEndTick) {
            if (!simulate) {
                serverLevel.playSound(null, worldPosition, SoundEvents.VAULT_REJECT_REWARDED_PLAYER, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            return stack;
        }

        if (simulate) {
            ItemStack preview = stack.copy();
            preview.shrink(1);
            return preview;
        }

        List<ItemStack> loot = rollLoot(serverLevel, worldPosition, ominousVault, player);
        if (loot.isEmpty()) {
            serverLevel.playSound(null, worldPosition, SoundEvents.VAULT_INSERT_ITEM_FAIL, SoundSource.BLOCKS, 1.0F, 1.0F);
            return stack;
        }

        ItemStack remainder = stack.copy();
        remainder.shrink(1);
        int cooldownTicks = Config.cooldownTicks(ominousVault);
        cooldownEndTick = gameTime + cooldownTicks;
        animationEndTick = gameTime + UNLOCK_ANIMATION_TICKS;
        LOGGER.info("[VaultReplacement] Unlocked vault at {} (ominous={}): cooldownTicks={}, cooldownEndTick={} (gameTime={})",
                worldPosition, ominousVault, cooldownTicks, cooldownEndTick, gameTime);
        serverLevel.setBlock(worldPosition, getBlockState().setValue(AutomatableVaultBlock.STATE, VaultState.UNLOCKING), 3);

        for (ItemStack rewardStack : loot) {
            ItemStack overflow = ItemHandlerHelper.insertItemStacked(inventory, rewardStack, false);
            if (!overflow.isEmpty()) {
                ItemEntity itemEntity = new ItemEntity(serverLevel, worldPosition.getX() + 0.5, worldPosition.getY() + 1.0, worldPosition.getZ() + 0.5, overflow);
                serverLevel.addFreshEntity(itemEntity);
            }
        }
        setChanged();

        serverLevel.playSound(null, worldPosition, SoundEvents.VAULT_INSERT_ITEM, SoundSource.BLOCKS, 1.0F, 1.0F);
        return remainder;
    }

    private static List<ItemStack> rollLoot(ServerLevel level, BlockPos pos, boolean ominous, @Nullable Player player) {
        net.minecraft.resources.ResourceKey<LootTable> lootTableKey =
                ominous ? BuiltInLootTables.TRIAL_CHAMBERS_REWARD_OMINOUS : BuiltInLootTables.TRIAL_CHAMBERS_REWARD;
        LootTable lootTable = level.getServer().reloadableRegistries().getLootTable(lootTableKey);
        LootParams.Builder lootParams = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos));
        if (player != null) {
            lootParams.withLuck(player.getLuck()).withParameter(LootContextParams.THIS_ENTITY, player);
        }
        return lootTable.getRandomItems(lootParams.create(LootContextParamSets.VAULT));
    }

    /**
     * Mirrors {@code VaultBlockEntity.Server.tick}: while mid unlock-animation, only wait it out
     * (then resolve into ACTIVE/INACTIVE depending on who's still nearby); otherwise re-check player
     * proximity every {@link #STATE_CHECK_INTERVAL_TICKS} ticks (activation range while inactive,
     * the wider deactivation range once active, exactly like vanilla's {@code VaultConfig}) and cycle
     * the display item from the loot table while active. Reimplemented rather than inherited — see
     * {@link AutomatableVaultBlock} javadoc for why {@code VaultBlockEntity} can't be subclassed here.
     * <p>
     * While on cooldown, proximity detection is fully short-circuited: the block is pinned to
     * INACTIVE (no jaw animation, no activation sound, no display item) regardless of how close a
     * player gets, since it isn't ready to be reused. Normal proximity behavior resumes the instant
     * the cooldown ends.
     */
    public static void serverTick(Level level, BlockPos pos, BlockState state, AutomatableVaultBlockEntity blockEntity) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }

        VaultState currentState = state.getValue(AutomatableVaultBlock.STATE);
        boolean onCooldown = level.getGameTime() < blockEntity.cooldownEndTick;

        if (currentState == VaultState.UNLOCKING) {
            if (level.getGameTime() >= blockEntity.animationEndTick) {
                VaultState resolved = (!onCooldown && blockEntity.hasNearbyPlayers(serverLevel, pos, DEACTIVATION_RANGE))
                        ? VaultState.ACTIVE : VaultState.INACTIVE;
                blockEntity.transitionTo(serverLevel, pos, state, resolved);
            }
            return;
        }

        if (onCooldown) {
            if (currentState != VaultState.INACTIVE) {
                blockEntity.transitionTo(serverLevel, pos, state, VaultState.INACTIVE);
            } else {
                blockEntity.setDisplayItem(ItemStack.EMPTY);
            }
            return;
        }

        if (level.getGameTime() < blockEntity.nextProximityCheckTick) {
            return;
        }
        blockEntity.nextProximityCheckTick = level.getGameTime() + STATE_CHECK_INTERVAL_TICKS;

        double range = currentState == VaultState.ACTIVE ? DEACTIVATION_RANGE : ACTIVATION_RANGE;
        VaultState newState = blockEntity.hasNearbyPlayers(serverLevel, pos, range) ? VaultState.ACTIVE : VaultState.INACTIVE;
        if (newState != currentState) {
            blockEntity.transitionTo(serverLevel, pos, state, newState);
        }

        if (newState == VaultState.ACTIVE) {
            blockEntity.cycleDisplayItem(serverLevel, pos, state.getValue(AutomatableVaultBlock.OMINOUS));
        } else {
            blockEntity.setDisplayItem(ItemStack.EMPTY);
        }
    }

    /**
     * Applies a STATE change and plays vanilla's dedicated activation/deactivation chime
     * ({@code SoundEvents.VAULT_ACTIVATE} / {@code VAULT_DEACTIVATE}) — real vanilla SoundEvents
     * registered for exactly this purpose, though vanilla's own {@code VaultState} enum never calls
     * them (its INACTIVE<->ACTIVE transition is silent there, only a jaw-animation levelEvent).
     * Default volume/pitch (1.0F/1.0F) since no vanilla call site exists to copy exact values from.
     */
    private void transitionTo(ServerLevel level, BlockPos pos, BlockState state, VaultState newState) {
        level.setBlock(pos, state.setValue(AutomatableVaultBlock.STATE, newState), 3);
        if (newState == VaultState.ACTIVE) {
            level.playSound(null, pos, SoundEvents.VAULT_ACTIVATE, SoundSource.BLOCKS, 1.0F, 1.0F);
        } else if (newState == VaultState.INACTIVE) {
            level.playSound(null, pos, SoundEvents.VAULT_DEACTIVATE, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        // Every transition away from ACTIVE must drop the floating item immediately, in the same tick
        // as the state change — relying on a later tick's proximity/cooldown branch to clear it left a
        // gap (e.g. UNLOCKING resolving straight to INACTIVE never hit the "else" clear at all), which
        // is why the item used to keep floating after using the vault or walking away.
        if (newState != VaultState.ACTIVE) {
            setDisplayItem(ItemStack.EMPTY);
        }
    }

    private boolean hasNearbyPlayers(ServerLevel level, BlockPos pos, double range) {
        Vec3 center = Vec3.atCenterOf(pos);
        AABB searchBox = new AABB(pos).inflate(range);
        return level.getEntitiesOfClass(Player.class, searchBox)
                .stream()
                .anyMatch(player -> player.distanceToSqr(center) <= range * range);
    }

    private void cycleDisplayItem(ServerLevel level, BlockPos pos, boolean ominous) {
        net.minecraft.resources.ResourceKey<LootTable> lootTableKey =
                ominous ? BuiltInLootTables.TRIAL_CHAMBERS_REWARD_OMINOUS : BuiltInLootTables.TRIAL_CHAMBERS_REWARD;
        LootTable lootTable = level.getServer().reloadableRegistries().getLootTable(lootTableKey);
        LootParams lootParams = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
                .create(LootContextParamSets.VAULT);
        List<ItemStack> rolled = lootTable.getRandomItems(lootParams, level.getRandom());
        setDisplayItem(rolled.isEmpty() ? ItemStack.EMPTY : Util.getRandom(rolled, level.getRandom()));
    }

    private void setDisplayItem(ItemStack stack) {
        if (ItemStack.matches(displayItem, stack)) {
            return;
        }
        displayItem = stack.copy();
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /**
     * The item shown floating/rotating inside the cage. Unlike the loot actually stored in the
     * inventory, this is a continuously re-rolled preview from the loot table while ACTIVE, exactly
     * matching vanilla's {@code cycleDisplayItemFromLootTable} — a "possible reward" showcase, not a
     * reflection of current inventory contents.
     */
    public ItemStack getDisplayItem() {
        return displayItem;
    }

    public float getPreviousSpin() {
        return previousSpin;
    }

    public float getCurrentSpin() {
        return currentSpin;
    }

    /**
     * Mirrors {@code VaultBlockEntity.Client.tick} (rotation update, idle particles, ambient sound)
     * and the activation/deactivation particle bursts vanilla fires on state transitions, using the
     * exact same constants, particle types/positions and sound parameters as vanilla. Reimplemented
     * rather than reused because that logic lives in package-private/private static methods on
     * vanilla's vault classes with no extension point (see the connected discussion on why
     * {@code VaultBlockEntity} itself cannot be subclassed here). The connected-player "beam"
     * particles are intentionally omitted: this block has no per-player reward tracking to drive them.
     */
    public static void clientTick(Level level, BlockPos pos, BlockState state, AutomatableVaultBlockEntity blockEntity) {
        blockEntity.previousSpin = blockEntity.currentSpin;
        blockEntity.currentSpin = Mth.wrapDegrees(blockEntity.currentSpin + ROTATION_SPEED);

        VaultState vaultState = state.getValue(AutomatableVaultBlock.STATE);
        if (blockEntity.previousClientState != null && blockEntity.previousClientState != vaultState) {
            if (vaultState == VaultState.UNLOCKING) {
                emitActivationParticles(level, pos, state);
            } else if (vaultState == VaultState.INACTIVE && blockEntity.previousClientState == VaultState.UNLOCKING) {
                emitDeactivationParticles(level, pos, state);
            }
        }
        blockEntity.previousClientState = vaultState;

        // Ambient black/grey smoke runs at all times, exactly like vanilla's idle vault — it is not
        // an "active" indicator, so it is NOT gated on vaultState.
        RandomSource random = level.getRandom();
        if (random.nextFloat() <= IDLE_PARTICLE_CHANCE) {
            Vec3 particlePos = randomPosInsideCage(pos, random);
            level.addParticle(ParticleTypes.SMOKE, particlePos.x(), particlePos.y(), particlePos.z(), 0.0, 0.0, 0.0);
        }

        // Everything else that signals "active" (colored flame, ambient sound, floating item) only
        // ever runs while ACTIVE. Server-side, ACTIVE requires BOTH a nearby player AND being off
        // cooldown (see serverTick) — cooldown forces INACTIVE regardless of proximity — so gating
        // here on the synced vault_state, rather than on hasDisplayItem alone or trying to track
        // cooldown client-side (cooldownEndTick isn't synced to the client), keeps the flame/item/sound
        // off for the entire cooldown, not just while no display item happens to be set.
        if (vaultState != VaultState.ACTIVE) {
            return;
        }

        boolean hasDisplayItem = !blockEntity.getDisplayItem().isEmpty();
        if (hasDisplayItem && random.nextFloat() <= IDLE_PARTICLE_CHANCE) {
            Vec3 particlePos = randomPosInsideCage(pos, random);
            level.addParticle(flameParticle(state), particlePos.x(), particlePos.y(), particlePos.z(), 0.0, 0.0, 0.0);
        }

        if (hasDisplayItem && random.nextFloat() <= AMBIENT_SOUND_CHANCE) {
            level.playLocalSound(pos, SoundEvents.VAULT_AMBIENT, SoundSource.BLOCKS,
                    random.nextFloat() * 0.25F + 0.75F, random.nextFloat() + 0.5F, false);
        }
    }

    private static void emitActivationParticles(Level level, BlockPos pos, BlockState state) {
        ParticleOptions particle = flameParticle(state);
        RandomSource random = level.random;
        for (int i = 0; i < ACTIVATION_PARTICLE_COUNT; i++) {
            Vec3 particlePos = randomPosInsideCage(pos, random);
            level.addParticle(ParticleTypes.SMOKE, particlePos.x(), particlePos.y(), particlePos.z(), 0.0, 0.0, 0.0);
            level.addParticle(particle, particlePos.x(), particlePos.y(), particlePos.z(), 0.0, 0.0, 0.0);
        }
    }

    private static void emitDeactivationParticles(Level level, BlockPos pos, BlockState state) {
        ParticleOptions particle = flameParticle(state);
        RandomSource random = level.random;
        for (int i = 0; i < DEACTIVATION_PARTICLE_COUNT; i++) {
            Vec3 particlePos = randomPosCenterOfCage(pos, random);
            Vec3 velocity = new Vec3(random.nextGaussian() * 0.02, random.nextGaussian() * 0.02, random.nextGaussian() * 0.02);
            level.addParticle(particle, particlePos.x(), particlePos.y(), particlePos.z(), velocity.x(), velocity.y(), velocity.z());
        }
    }

    private static ParticleOptions flameParticle(BlockState state) {
        return state.getValue(AutomatableVaultBlock.OMINOUS) ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.SMALL_FLAME;
    }

    private static Vec3 randomPosInsideCage(BlockPos pos, RandomSource random) {
        return Vec3.atLowerCornerOf(pos)
                .add(Mth.nextDouble(random, 0.1, 0.9), Mth.nextDouble(random, 0.25, 0.75), Mth.nextDouble(random, 0.1, 0.9));
    }

    private static Vec3 randomPosCenterOfCage(BlockPos pos, RandomSource random) {
        return Vec3.atLowerCornerOf(pos)
                .add(Mth.nextDouble(random, 0.4, 0.6), Mth.nextDouble(random, 0.4, 0.6), Mth.nextDouble(random, 0.4, 0.6));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Inventory", inventory.serializeNBT(registries));
        tag.putLong("CooldownEndTick", cooldownEndTick);
        tag.putLong("AnimationEndTick", animationEndTick);
        if (!displayItem.isEmpty()) {
            tag.put("DisplayItem", displayItem.save(registries, new CompoundTag()));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        inventory.deserializeNBT(registries, tag.getCompound("Inventory"));
        cooldownEndTick = tag.getLong("CooldownEndTick");
        animationEndTick = tag.getLong("AnimationEndTick");
        displayItem = tag.contains("DisplayItem")
                ? ItemStack.parse(registries, tag.getCompound("DisplayItem")).orElse(ItemStack.EMPTY)
                : ItemStack.EMPTY;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        // Always write an explicit marker, even when displayItem is empty, so the client never has to
        // infer "empty" from a missing key — that ambiguity is indistinguishable from "this update tag
        // just doesn't carry display-item info" and made the clear-to-empty case fragile to sync with.
        tag.putBoolean("HasDisplayItem", !displayItem.isEmpty());
        if (!displayItem.isEmpty()) {
            tag.put("DisplayItem", displayItem.save(registries, new CompoundTag()));
        }
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        super.handleUpdateTag(tag, registries);
        displayItem = tag.contains("DisplayItem")
                ? ItemStack.parse(registries, tag.getCompound("DisplayItem")).orElse(ItemStack.EMPTY)
                : ItemStack.EMPTY;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
