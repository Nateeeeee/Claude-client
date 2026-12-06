package com.rewoundclient.module.render;

import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import com.rewoundclient.setting.NumberSetting;
import com.rewoundclient.util.Theme;
import net.minecraft.block.Block;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MovingObjectPosition;
import net.minecraftforge.client.event.DrawBlockHighlightEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** A themed box on the block you're looking at, in place of the thin black one. */
public class BlockOverlay extends Module {

    private final NumberSetting fill = add(new NumberSetting("Fill", 0.25, 0.0, 0.8, 0.05));

    public BlockOverlay() {
        super("BlockOverlay", Category.RENDER);
    }

    @SubscribeEvent
    public void onHighlight(DrawBlockHighlightEvent event) {
        MovingObjectPosition target = event.target;
        if (target == null || target.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) {
            return;
        }
        event.setCanceled(true);
        BlockPos pos = target.getBlockPos();
        Block block = mc.theWorld.getBlockState(pos).getBlock();
        block.setBlockBoundsBasedOnState(mc.theWorld, pos);
        AxisAlignedBB box = block.getSelectedBoundingBox(mc.theWorld, pos).expand(0.003, 0.003, 0.003)
                .offset(-mc.getRenderManager().viewerPosX, -mc.getRenderManager().viewerPosY,
                        -mc.getRenderManager().viewerPosZ);
        Draw.begin(2.0F);
        net.minecraft.client.renderer.GlStateManager.enableDepth();
        Esp.paint(Theme.color(0), (float) fill.get());
        Esp.faces(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
        Esp.paint(Theme.color(0), 1.0F);
        Esp.edges(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
        Draw.end();
    }
}
