package net.suaptinstallkuma.create_vault_extraction.ponder;

import com.jcraft.jorbis.Block;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.AllShapes;
import com.simibubi.create.content.kinetics.deployer.DeployerBlockEntity;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmBlockEntity.Phase;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import com.simibubi.create.foundation.ponder.element.BeltItemElement;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;

public class VaultScenes {

    // Sample loot items used across the scene
    private static final ItemStack[] LOOT_ITEMS = {
            new ItemStack(AllItems.EXP_NUGGET.get(), 4),
            new ItemStack(Items.HEAVY_CORE),
            new ItemStack(AllItems.BELT_CONNECTOR.get(), 2),
    };

    public static void unlocking(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("vault_arm", "Automating Trial Chamber Vaults with a Mechanical Arms");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.idle(5);

        BlockPos vaultPos = util.grid().at(4, 2, 2);
        BlockPos armPos = util.grid().at(2, 2, 3);
        BlockPos funnelPos = util.grid().at(3, 2, 2);
        BlockPos depotPos = util.grid().at(1, 1, 3);
        BlockPos beltStartPos = util.grid().at(3, 1, 2);
        BlockPos beltEndPos = util.grid().at(0, 1, 2);
        BlockPos casingPos = util.grid().at(2, 1, 3);
        BlockPos gearboxPos = util.grid().at(3, 1, 3);
        BlockPos cogwheelPos = util.grid().at(3, 2, 3);

        // Outline Shape
        AABB vaultBounds = new AABB(0, 0, 0, 1, 1, 1);
        AABB DepotBounds = AllShapes.CASING_13PX.get(Direction.UP).bounds();

        // Animate Belt, Gearbox, Cogwheel and Arm
        scene.world().setKineticSpeed(util.select().fromTo(beltEndPos, beltStartPos), 32);
        scene.world().setKineticSpeed(util.select().fromTo(gearboxPos, cogwheelPos), 32);
        scene.world().setKineticSpeed(util.select().position(armPos), -32);

        // Vault
        scene.world().showSection(util.select().fromTo(4, 1, 1, 4, 1, 3), Direction.DOWN);
        scene.world().showSection(util.select().position(3, 1,1), Direction.DOWN);
        scene.world().showSection(util.select().fromTo(4, 2, 1, 4, 2, 3), Direction.DOWN);
        scene.idle(20);

        // Outline on Vault
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.OUTPUT, new Object(), vaultBounds.move(vaultPos), 180);

        scene.overlay().showControls(util.vector().blockSurface(vaultPos, Direction.NORTH), Pointing.RIGHT, 70).rightClick()
                .withItem(AllBlocks.MECHANICAL_ARM.asStack());

        // Text on Vault
        scene.overlay().showText(70)
                .attachKeyFrame()
                .colored(PonderPalette.OUTPUT)
                .text("Right-click the Vault while holding the Arm to assign it as a target")
                .pointAt(util.vector().blockSurface(vaultPos, Direction.UP))
                .placeNearTarget();
        scene.idle(80);

        // Show Belt, Gearbox, Cogwheel, Casing, Funnel and Depot
        scene.world().showSection(util.select().fromTo(beltEndPos, beltStartPos), Direction.DOWN);
        scene.world().showSection(util.select().fromTo(gearboxPos, cogwheelPos), Direction.DOWN);
        scene.world().showSection(util.select().fromTo(casingPos, depotPos), Direction.DOWN);
        scene.world().showSection(util.select().position(funnelPos), Direction.DOWN);
        scene.idle(20);

        // Outline on Depot
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.INPUT, new Object(), DepotBounds.move(depotPos), 80);

        // Text on Depot
        scene.overlay().showText(70)
                .attachKeyFrame()
                .colored(PonderPalette.INPUT)
                .text("Repeat the same step for the Depot")
                .pointAt(util.vector().blockSurface(depotPos, Direction.UP))
                .placeNearTarget();
        scene.idle(80);

        // Show Mechanical Arm
        scene.world().showSection(util.select().position(armPos), Direction.DOWN);
        scene.idle(20);

        // Text on Mechanical Arm
        scene.overlay().showText(70)
                .attachKeyFrame()
                .colored(PonderPalette.WHITE)
                .text("With both targets set, place the Arm to complete the connection")
                .pointAt(util.vector().blockSurface(armPos, Direction.UP))
                .placeNearTarget();
        scene.idle(80);

        // Move Key Item from Depot to Vault
        ItemStack trialKey = new ItemStack(Items.TRIAL_KEY);
        scene.world().instructArm(armPos, Phase.MOVE_TO_INPUT, ItemStack.EMPTY, 0);
        scene.idle(24);
        scene.world().removeItemsFromBelt(depotPos);
        scene.world().instructArm(armPos, Phase.SEARCH_OUTPUTS, trialKey, -1);
        scene.idle(20);
        scene.world().instructArm(armPos, Phase.MOVE_TO_OUTPUT, trialKey, 0);
        scene.idle(24);
        scene.world().instructArm(armPos, Phase.SEARCH_INPUTS, ItemStack.EMPTY, -1);
        scene.idle(10);

        //Create Items on Belt
        for (ItemStack item : LOOT_ITEMS) {
            scene.world().createItemOnBelt(beltStartPos, Direction.DOWN, item);
            scene.idle(20);
        }
    }

    public static void deployer(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("vault_deployer", "Automating Trial Chamber Vaults with a Deployer");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.idle(5);

        BlockPos vaultPos = util.grid().at(2, 3, 2);
        BlockPos chutePos = util.grid().at(2, 2, 2);
        BlockPos deployerPos = util.grid().at(2, 3, 4);
        BlockPos shaftStartPos = util.grid().at(3, 3, 4);
        BlockPos shaftEndPos = util.grid().at(4, 3, 4);

        Selection deployerSel = util.select().position(deployerPos);

        // Vault
        scene.world().showSection(util.select().position(vaultPos), Direction.DOWN);
        scene.idle(10);

        // Shaft and Deployer
        scene.world().showSection(util.select().fromTo(shaftStartPos, shaftEndPos), Direction.DOWN);
        scene.world().showSection(deployerSel, Direction.DOWN);

        // Anim Shaft and Deployer
        scene.world().setKineticSpeed(util.select().fromTo(shaftStartPos, shaftEndPos), 32);
        scene.world().setKineticSpeed(deployerSel, 32);

        scene.idle(10);

        // Deployer
        ItemStack trialKey = new ItemStack(Items.TRIAL_KEY);
        scene.world().modifyBlockEntityNBT(deployerSel, DeployerBlockEntity.class,
                nbt -> nbt.put("HeldItem", trialKey.saveOptional(scene.world().getHolderLookupProvider())));
        scene.idle(5);

        scene.overlay().showText(70)
                .attachKeyFrame()
                .colored(PonderPalette.WHITE)
                .text("Given a Trial Key to hold, it reaches forward to unlock the Vault")
                .pointAt(util.vector().blockSurface(deployerPos, Direction.NORTH))
                .placeNearTarget();
        scene.idle(80);

        // Chute
        scene.world().showSection(util.select().position(chutePos), Direction.UP);
        scene.idle(10);

        scene.overlay().showText(70)
                .attachKeyFrame()
                .colored(PonderPalette.WHITE)
                .text("A Chute placed beneath then extracts the loot downward")
                .pointAt(util.vector().blockSurface(chutePos, Direction.SOUTH))
                .placeNearTarget();
        scene.idle(80);

        // Move Deployer
        scene.world().moveDeployer(deployerPos, 1, 25);
        scene.idle(26);
        scene.world().modifyBlockEntityNBT(deployerSel, DeployerBlockEntity.class,
                nbt -> nbt.put("HeldItem", ItemStack.EMPTY.saveOptional(scene.world().getHolderLookupProvider())));
        scene.world().moveDeployer(deployerPos, -1, 25);
        scene.idle(10);

        // Create Item from Chute
        for (ItemStack item : LOOT_ITEMS) {
            scene.world().createItemEntity(
                    util.vector().centerOf(util.grid().at(2, 1, 2)),
                    util.vector().of(0, -0.1, 0), item);
            scene.idle(15);
        }

    }
}
