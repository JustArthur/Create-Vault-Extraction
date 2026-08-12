package net.suaptinstallkuma.create_vault_extraction.registry;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.suaptinstallkuma.create_vault_extraction.Create_vault_extraction;
import net.suaptinstallkuma.create_vault_extraction.block.AutomatableVaultBlock;

public class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Create_vault_extraction.MODID);

    public static final DeferredBlock<AutomatableVaultBlock> AUTOMATABLE_VAULT = BLOCKS.register("automatable_vault",
            () -> new AutomatableVaultBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.DEEPSLATE)
                    .strength(50.0F, 1200.0F)
                    .lightLevel(state -> 8)
                    .noOcclusion()));

    public static final DeferredItem<BlockItem> AUTOMATABLE_VAULT_ITEM =
            ModItems.ITEMS.registerSimpleBlockItem("automatable_vault", AUTOMATABLE_VAULT);

    public static void register(net.neoforged.bus.api.IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
    }
}
