package net.suaptinstallkuma.create_vault_extraction.compat.create;

import com.simibubi.create.api.registry.CreateBuiltInRegistries;
import com.simibubi.create.api.registry.CreateRegistries;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.suaptinstallkuma.create_vault_extraction.Create_vault_extraction;

/**
 * Registers {@link VaultArmInteractionPointType} into Create's
 * {@code CreateBuiltInRegistries.ARM_INTERACTION_POINT_TYPE} registry. That registry is a genuine
 * NeoForge dynamic {@link Registry} (built via {@code RegistryBuilder}), not a {@code DeferredRegister}
 * — Create itself populates it eagerly at class-init time via a raw {@code Registry.register} call, but
 * for a third-party mod the safe, ordering-correct way to add an entry is inside {@link RegisterEvent}
 * for that specific registry key, same as any other dynamic registry.
 */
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
