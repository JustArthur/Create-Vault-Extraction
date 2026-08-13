package net.suaptinstallkuma.create_vault_extraction.compat.create;

import com.simibubi.create.api.registry.CreateBuiltInRegistries;
import com.simibubi.create.api.registry.CreateRegistries;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.suaptinstallkuma.create_vault_extraction.Create_vault_extraction;

public final class CreateArmCompat {

    private CreateArmCompat() {
    }

    public static void onRegister(RegisterEvent event) {
        event.register(CreateRegistries.ARM_INTERACTION_POINT_TYPE, helper ->
                helper.register(
                        ResourceLocation.fromNamespaceAndPath(Create_vault_extraction.MODID, "automatable_vault"),
                        new VaultArmInteractionPointType()));
    }
}
