package net.suaptinstallkuma.create_vault_extraction.client;

import com.mojang.logging.LogUtils;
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
import net.suaptinstallkuma.create_vault_extraction.registry.ModBlockEntities;
import net.suaptinstallkuma.create_vault_extraction.registry.ModBlocks;
import org.slf4j.Logger;

@EventBusSubscriber(modid = Create_vault_extraction.MODID, value = Dist.CLIENT)
public class ClientSetup {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String CLOTH_CONFIG_MODID = "cloth_config";

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        // Vanilla registers the vault as cutout (transparent cage faces); without this the
        // block falls back to RenderType.solid() and those faces render as opaque black.
        event.enqueueWork(() -> ItemBlockRenderTypes.setRenderLayer(ModBlocks.AUTOMATABLE_VAULT.get(), RenderType.cutout()));

        // Cloth Config is an optional runtime dependency (compileOnly, not bundled): the mod must load
        // fine without it, just without a mod-list config screen entry (the .toml is still editable by
        // hand). Only reference ClothConfigScreenFactory — which imports Cloth Config classes — once
        // we've confirmed at runtime that the mod is actually present, so the JVM never attempts to
        // classload anything Cloth-related when it isn't installed.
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
