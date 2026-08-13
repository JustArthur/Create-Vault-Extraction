package net.suaptinstallkuma.create_vault_extraction.ponder;

import com.simibubi.create.infrastructure.ponder.AllCreatePonderTags;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.registration.PonderTagRegistrationHelper;
import net.minecraft.resources.ResourceLocation;
import net.suaptinstallkuma.create_vault_extraction.Create_vault_extraction;
import net.suaptinstallkuma.create_vault_extraction.registry.ModBlocks;
import net.suaptinstallkuma.create_vault_extraction.registry.ModItems;

public class VaultExtractionPonderPlugin implements PonderPlugin {

    @Override
    public String getModId() {
        return Create_vault_extraction.MODID;
    }

    @Override
    public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {

        // Add Ponder to Vault
        helper.forComponents(ModBlocks.AUTOMATABLE_VAULT.getId())
                .addStoryBoard("vault_arm", VaultScenes::unlocking)
                .addStoryBoard("vault_deployer", VaultScenes::deployer);

        // Add Ponder to Key Base
        helper.forComponents(ModItems.KEY_BASE.getId())
                .addStoryBoard("vault_arm", VaultScenes::unlocking)
                .addStoryBoard("vault_deployer", VaultScenes::deployer);

        // Add Ponder to Trial Key Head
        helper.forComponents(ModItems.TRIAL_KEY_HEAD.getId())
                .addStoryBoard("vault_arm", VaultScenes::unlocking)
                .addStoryBoard("vault_deployer", VaultScenes::deployer);
    }

    @Override
    public void registerTags(PonderTagRegistrationHelper<ResourceLocation> helper) {
        helper.addToTag(AllCreatePonderTags.ARM_TARGETS)
                .add(ModBlocks.AUTOMATABLE_VAULT.getId());
    }
}