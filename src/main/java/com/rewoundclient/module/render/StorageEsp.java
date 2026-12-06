package com.rewoundclient.module.render;

import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import com.rewoundclient.setting.BooleanSetting;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.BlockBed;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.tileentity.TileEntityEnderChest;
import net.minecraft.util.BlockPos;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** Boxes round chests, ender chests and beds. */
public class StorageEsp extends Module {

    private final BooleanSetting chests = add(new BooleanSetting("Chests", true));
    private final BooleanSetting ender = add(new BooleanSetting("Ender chests", true));
    private final BooleanSetting beds = add(new BooleanSetting("Beds", true));

    private final List<BlockPos> found = new ArrayList<BlockPos>();
    private int wait;

    public StorageEsp() {
        super("StorageESP", Category.RENDER);
    }

    /** Beds have no tile entity, so look for them block by block once a second. */
    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || mc.thePlayer == null || --wait > 0) {
            return;
        }
        wait = 20;
        found.clear();
        if (!beds.get()) {
            return;
        }
        BlockPos me = new BlockPos(mc.thePlayer);
        for (BlockPos pos : BlockPos.getAllInBox(me.add(-24, -12, -24), me.add(24, 12, 24))) {
            if (mc.theWorld.getBlockState(pos).getBlock() instanceof BlockBed) {
                found.add(pos);
            }
        }
    }

    @SubscribeEvent
    public void onRender(RenderWorldLastEvent event) {
        Draw.begin(1.5F);
        for (TileEntity tile : mc.theWorld.loadedTileEntityList) {
            if (chests.get() && tile instanceof TileEntityChest) {
                box(tile.getPos(), 0.875, 0xFFB300);
            } else if (ender.get() && tile instanceof TileEntityEnderChest) {
                box(tile.getPos(), 0.875, 0xAB47BC);
            }
        }
        for (BlockPos pos : found) {
            if (mc.theWorld.getBlockState(pos).getBlock() instanceof BlockBed) {
                box(pos, 0.5625, 0xFF3D3D);
            }
        }
        Draw.end();
    }

    private void box(BlockPos pos, double height, int rgb) {
        double x = pos.getX() - mc.getRenderManager().viewerPosX;
        double y = pos.getY() - mc.getRenderManager().viewerPosY;
        double z = pos.getZ() - mc.getRenderManager().viewerPosZ;
        Esp.paint(rgb, 0.2F);
        Esp.faces(x + 0.05, y, z + 0.05, x + 0.95, y + height, z + 0.95);
        Esp.paint(rgb, 0.9F);
        Esp.edges(x + 0.05, y, z + 0.05, x + 0.95, y + height, z + 0.95);
    }
}
