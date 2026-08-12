package net.suaptinstallkuma.create_vault_extraction.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.suaptinstallkuma.create_vault_extraction.Create_vault_extraction;
import net.suaptinstallkuma.create_vault_extraction.block.AutomatableVaultBlockEntity;

public class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Create_vault_extraction.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AutomatableVaultBlockEntity>> AUTOMATABLE_VAULT =
            BLOCK_ENTITIES.register("automatable_vault", () -> BlockEntityType.Builder.of(
                    AutomatableVaultBlockEntity::new, ModBlocks.AUTOMATABLE_VAULT.get()).build(null));

    public static void register(IEventBus modEventBus) {
        BLOCK_ENTITIES.register(modEventBus);
    }
}
