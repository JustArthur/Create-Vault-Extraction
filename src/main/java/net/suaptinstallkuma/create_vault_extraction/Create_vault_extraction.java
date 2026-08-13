package net.suaptinstallkuma.create_vault_extraction;

import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.suaptinstallkuma.create_vault_extraction.compat.create.CreateArmCompat;
import net.suaptinstallkuma.create_vault_extraction.registry.ModAttachments;
import net.suaptinstallkuma.create_vault_extraction.registry.ModBlockEntities;
import net.suaptinstallkuma.create_vault_extraction.registry.ModBlocks;
import net.suaptinstallkuma.create_vault_extraction.registry.ModBrewingRecipes;
import net.suaptinstallkuma.create_vault_extraction.registry.ModItems;
import org.slf4j.Logger;

@Mod(Create_vault_extraction.MODID)
public class Create_vault_extraction {
    public static final String MODID = "create_vault_extraction";
    private static final Logger LOGGER = LogUtils.getLogger();

    public Create_vault_extraction(IEventBus modEventBus, ModContainer modContainer) {
        ModBlocks.register(modEventBus);
        ModItems.register(modEventBus);
        ModBlockEntities.register(modEventBus);
        ModAttachments.register(modEventBus);

        modEventBus.addListener(this::registerCapabilities);
        modEventBus.addListener(this::addCreativeTabContents);
        modEventBus.addListener(CreateArmCompat::onRegister);

        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);

        NeoForge.EVENT_BUS.addListener(ModBrewingRecipes::onRegisterBrewingRecipes);
    }

    private void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                ModBlockEntities.AUTOMATABLE_VAULT.get(),
                (blockEntity, side) -> blockEntity.getInventory());
    }

    private void addCreativeTabContents(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(ModItems.KEY_BASE);
            event.accept(ModItems.TRIAL_KEY_HEAD);
        }
    }
}