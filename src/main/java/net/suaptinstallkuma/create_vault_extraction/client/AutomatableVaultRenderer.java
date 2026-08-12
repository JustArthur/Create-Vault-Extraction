package net.suaptinstallkuma.create_vault_extraction.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.VaultRenderer;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.suaptinstallkuma.create_vault_extraction.block.AutomatableVaultBlockEntity;

/**
 * Renders the floating/rotating loot-preview item inside the cage. This delegates straight into
 * vanilla's {@link VaultRenderer#renderItemInside} (public static, takes raw parameters rather than
 * a {@code VaultBlockEntity}), so the item pose/rotation/stack-count rendering is byte-for-byte
 * vanilla — nothing here is reimplemented. Only the item-stack-count random seed and the pulled
 * spin values are ours, computed the same way vanilla's {@code VaultRenderer} does.
 */
public class AutomatableVaultRenderer implements BlockEntityRenderer<AutomatableVaultBlockEntity> {

    private final ItemRenderer itemRenderer;
    private final RandomSource random = RandomSource.create();

    public AutomatableVaultRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(AutomatableVaultBlockEntity blockEntity, float partialTick, PoseStack poseStack,
                        MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        ItemStack displayItem = blockEntity.getDisplayItem();
        if (displayItem.isEmpty()) {
            return;
        }
        Level level = blockEntity.getLevel();
        if (level == null) {
            return;
        }

        random.setSeed(ItemEntityRenderer.getSeedForItemStack(displayItem));
        VaultRenderer.renderItemInside(
                partialTick,
                level,
                poseStack,
                bufferSource,
                packedLight,
                displayItem,
                itemRenderer,
                blockEntity.getPreviousSpin(),
                blockEntity.getCurrentSpin(),
                random);
    }
}
