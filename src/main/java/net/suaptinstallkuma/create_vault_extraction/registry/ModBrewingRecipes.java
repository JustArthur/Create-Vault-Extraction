package net.suaptinstallkuma.create_vault_extraction.registry;

import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potions;
import net.neoforged.neoforge.event.brewing.RegisterBrewingRecipesEvent;

/**
 * Registers vanilla-style potion brewing mixes for potions that have no obtainment path otherwise.
 * <p>
 * These mixes are picked up automatically by both a real Brewing Stand and Create's Automated
 * Brewing (Mixer/Basin mimics every registered {@code PotionBrewing} mix, see
 * {@code PotionMixingRecipes} in Create) — no separate {@code create:mixing} recipe is needed.
 */
public class ModBrewingRecipes {
    public static void onRegisterBrewingRecipes(RegisterBrewingRecipesEvent event) {
        // Luck has no vanilla obtainment path. Emerald (fortune/wealth) is unused by any vanilla
        // Awkward Potion mix — Rabbit's Foot was tried first but collides with vanilla Leaping,
        // since addStartMix(Rabbit's Foot, Leaping) internally also registers an Awkward+Rabbit's
        // Foot mix, not just the Water+Rabbit's Foot one.
        event.getBuilder().addMix(Potions.AWKWARD, Items.EMERALD, Potions.LUCK);
    }
}
