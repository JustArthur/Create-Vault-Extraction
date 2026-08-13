package net.suaptinstallkuma.create_vault_extraction.client;

import com.mojang.logging.LogUtils;
import net.createmod.ponder.foundation.PonderIndex;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.suaptinstallkuma.create_vault_extraction.Create_vault_extraction;
import net.suaptinstallkuma.create_vault_extraction.block.AutomatableVaultBlockEntity;
import net.suaptinstallkuma.create_vault_extraction.client.config.ClothConfigScreenFactory;
import net.suaptinstallkuma.create_vault_extraction.ponder.VaultExtractionPonderPlugin;
import net.suaptinstallkuma.create_vault_extraction.registry.ModBlockEntities;
import net.suaptinstallkuma.create_vault_extraction.registry.ModBlocks;
import org.slf4j.Logger;

@EventBusSubscriber(modid = Create_vault_extraction.MODID, value = Dist.CLIENT)
public class ClientSetup {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String CLOTH_CONFIG_MODID = "cloth_config";

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        // Deprecated since 1.19, but no NeoForge event-based alternative exists in 21.1.248 for blocks
        // reusing vanilla models without a custom "render_type" in their model JSON. Safe to keep.
        event.enqueueWork(() -> ItemBlockRenderTypes.setRenderLayer(ModBlocks.AUTOMATABLE_VAULT.get(), RenderType.cutout()));

        event.enqueueWork(() -> PonderIndex.addPlugin(new VaultExtractionPonderPlugin()));

        if (ModList.get().isLoaded(CLOTH_CONFIG_MODID)) {
            event.enqueueWork(() -> ModList.get().getModContainerById(Create_vault_extraction.MODID)
                    .ifPresent(container -> container.registerExtensionPoint(
                            IConfigScreenFactory.class, new ClothConfigScreenFactory())));
        } else {
            LOGGER.info("[{}] Cloth Config not installed - skipping in-game config screen registration; edit the .toml directly instead.",
                    Create_vault_extraction.MODID);
        }
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.AUTOMATABLE_VAULT.get(), AutomatableVaultRenderer::new);
    }
}
