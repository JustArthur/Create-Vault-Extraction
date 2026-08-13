package net.suaptinstallkuma.create_vault_extraction.registry;

import com.simibubi.create.content.processing.sequenced.SequencedAssemblyItem;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.suaptinstallkuma.create_vault_extraction.Create_vault_extraction;

public class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Create_vault_extraction.MODID);

    // Trial Key crafting chain
    public static final DeferredItem<Item> KEY_BASE = ITEMS.register("key_base", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> TRIAL_KEY_HEAD = ITEMS.register("trial_key_head", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> INACTIVE_TRIAL_KEY = ITEMS.register("inactive_trial_key", () -> new SequencedAssemblyItem(new Item.Properties()));
    public static final DeferredItem<Item> INACTIVE_OMINOUS_TRIAL_KEY = ITEMS.register("inactive_ominous_trial_key", () -> new SequencedAssemblyItem(new Item.Properties()));

    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
    }
}
