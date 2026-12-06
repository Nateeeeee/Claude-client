package com.rewoundclient.module.render;

import com.rewoundclient.module.Category;
import com.rewoundclient.module.Module;
import com.rewoundclient.setting.BooleanSetting;
import com.rewoundclient.setting.NumberSetting;
import com.rewoundclient.util.Theme;
import net.minecraft.block.Block;
import net.minecraft.block.BlockBed;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.gui.Gui;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Shows beds through walls, with a plate over each listing the blocks defending it. The numbers
 * count blocks of that kind within a few blocks of the bed. It does not know which bed is yours.
 */
public class BedEsp extends Module {

    /** How far from either half of the bed a block still counts as defence. */
    private static final int SHELL = 3;
    private static final int CHUNKS_PER_TICK = 8;

    private final BooleanSetting box = add(new BooleanSetting("Box", true));
    private final BooleanSetting plates = add(new BooleanSetting("Bed plates", true));
    private final NumberSetting range = add(new NumberSetting("Range", 96, 32, 160, 16));

    /** A bed, kept by its foot half. */
    private static final class Bed {
        private final BlockPos foot;
        private final BlockPos head;
        private List<ItemStack> defence = new ArrayList<ItemStack>();

        private Bed(BlockPos foot, BlockPos head) {
            this.foot = foot;
            this.head = head;
        }
    }

    private final Map<BlockPos, Bed> beds = new LinkedHashMap<BlockPos, Bed>();
    private final List<int[]> queue = new ArrayList<int[]>();
    private int ticks;

    public BedEsp() {
        super("BedESP", Category.RENDER);
    }

    /** Looks through a few chunks each tick, so a wide range doesn't stutter. */
    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || mc.thePlayer == null || mc.theWorld == null) {
            return;
        }
        if (queue.isEmpty()) {
            int radius = (int) range.get() >> 4;
            int x = (int) Math.floor(mc.thePlayer.posX) >> 4;
            int z = (int) Math.floor(mc.thePlayer.posZ) >> 4;
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    queue.add(new int[]{x + dx, z + dz});
                }
            }
        }
        for (int i = 0; i < CHUNKS_PER_TICK && !queue.isEmpty(); i++) {
            int[] chunk = queue.remove(queue.size() - 1);
            scan(chunk[0], chunk[1]);
        }
        if (ticks++ % 20 == 0) {
            Iterator<Bed> each = beds.values().iterator();
            while (each.hasNext()) {
                Bed bed = each.next();
                if (!(mc.theWorld.getBlockState(bed.foot).getBlock() instanceof BlockBed)
                        || mc.thePlayer.getDistanceSq(bed.foot) > range.get() * range.get() * 2) {
                    each.remove();
                } else {
                    bed.defence = defence(bed);
                }
            }
        }
    }

    private void scan(int chunkX, int chunkZ) {
        for (ExtendedBlockStorage section : mc.theWorld.getChunkFromChunkCoords(chunkX, chunkZ).getBlockStorageArray()) {
            if (section == null || section.isEmpty()) {
                continue;
            }
            for (int i = 0; i < 4096; i++) {
                int x = i & 15;
                int z = i >> 4 & 15;
                int y = i >> 8;
                if (section.getBlockByExtId(x, y, z) != Blocks.bed) {
                    continue;
                }
                IBlockState state = section.get(x, y, z);
                if (state.getValue(BlockBed.PART) != BlockBed.EnumPartType.FOOT) {
                    continue;
                }
                BlockPos foot = new BlockPos((chunkX << 4) + x, section.getYLocation() + y, (chunkZ << 4) + z);
                if (!beds.containsKey(foot)) {
                    Bed bed = new Bed(foot, foot.offset(state.getValue(BlockBed.FACING)));
                    bed.defence = defence(bed);
                    beds.put(foot, bed);
                }
            }
        }
    }

    /** The kinds of defence block round a bed, each stacked to how many there are. */
    private List<ItemStack> defence(Bed bed) {
        Set<BlockPos> around = new LinkedHashSet<BlockPos>();
        for (BlockPos half : new BlockPos[]{bed.foot, bed.head}) {
            for (int x = -SHELL; x <= SHELL; x++) {
                for (int y = 0; y <= SHELL; y++) {
                    for (int z = -SHELL; z <= SHELL; z++) {
                        if (Math.abs(x) + y + Math.abs(z) <= SHELL) {
                            around.add(half.add(x, y, z));
                        }
                    }
                }
            }
        }
        Map<String, ItemStack> kinds = new LinkedHashMap<String, ItemStack>();
        for (BlockPos pos : around) {
            IBlockState state = mc.theWorld.getBlockState(pos);
            ItemStack stack = icon(state);
            if (stack == null) {
                continue;
            }
            // One plate entry per kind of block, whatever its colour.
            String key = state.getBlock().getUnlocalizedName();
            ItemStack counted = kinds.get(key);
            if (counted == null) {
                kinds.put(key, stack);
            } else {
                counted.stackSize++;
            }
        }
        return new ArrayList<ItemStack>(kinds.values());
    }

    /** What to show for a block, or null if it isn't something beds are defended with. */
    private static ItemStack icon(IBlockState state) {
        Block block = state.getBlock();
        if (block == Blocks.water || block == Blocks.flowing_water) {
            return new ItemStack(Items.water_bucket);
        }
        if (block != Blocks.wool && block != Blocks.planks && block != Blocks.log && block != Blocks.log2
                && block != Blocks.end_stone && block != Blocks.obsidian && block != Blocks.hardened_clay
                && block != Blocks.stained_hardened_clay && block != Blocks.glass
                && block != Blocks.stained_glass && block != Blocks.ladder) {
            return null;
        }
        return new ItemStack(Item.getItemFromBlock(block), 1, block.damageDropped(state));
    }

    @SubscribeEvent
    public void onRenderWorld(RenderWorldLastEvent event) {
        Draw.capture();
        if (!box.get()) {
            return;
        }
        Draw.begin(1.5F);
        int rgb = Theme.color(0);
        for (Bed bed : beds.values()) {
            double x = Math.min(bed.foot.getX(), bed.head.getX()) - mc.getRenderManager().viewerPosX;
            double y = bed.foot.getY() - mc.getRenderManager().viewerPosY;
            double z = Math.min(bed.foot.getZ(), bed.head.getZ()) - mc.getRenderManager().viewerPosZ;
            double wide = Math.abs(bed.foot.getX() - bed.head.getX()) + 1;
            double deep = Math.abs(bed.foot.getZ() - bed.head.getZ()) + 1;
            Esp.paint(rgb, 0.25F);
            Esp.faces(x, y, z, x + wide, y + 0.5625, z + deep);
            Esp.paint(rgb, 0.95F);
            Esp.edges(x, y, z, x + wide, y + 0.5625, z + deep);
        }
        Draw.end();
    }

    @SubscribeEvent
    public void onRenderText(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.TEXT || !plates.get() || mc.thePlayer == null) {
            return;
        }
        for (Bed bed : beds.values()) {
            double x = (bed.foot.getX() + bed.head.getX()) / 2.0 + 0.5;
            double y = bed.foot.getY() + 2.0;
            double z = (bed.foot.getZ() + bed.head.getZ()) / 2.0 + 0.5;
            float[] at = Draw.screen(x, y, z);
            if (at == null) {
                continue;
            }
            String title = "Bed " + (int) Math.sqrt(mc.thePlayer.getDistanceSq(bed.foot)) + "m";
            int icons = bed.defence.size() * 18;
            String bare = icons == 0 ? "  open" : "";
            int text = mc.fontRendererObj.getStringWidth(title + bare);
            int width = Math.max(text, icons) + 6;
            int left = (int) at[0] - width / 2;
            int top = (int) at[1] - (icons == 0 ? 12 : 30);
            Gui.drawRect(left, top, left + width, top + (icons == 0 ? 12 : 30), 0x90000000);
            Gui.drawRect(left, top, left + width, top + 1, 0xFF000000 | Theme.color(0));
            mc.fontRendererObj.drawStringWithShadow(title + bare, (int) at[0] - text / 2, top + 3, 0xFFFFFFFF);
            int next = (int) at[0] - icons / 2 + 1;
            for (ItemStack stack : bed.defence) {
                Draw.item(stack, next, top + 12);
                next += 18;
            }
        }
    }

    private void clear() {
        beds.clear();
        queue.clear();
        ticks = 0;
    }

    @SubscribeEvent
    public void onWorldLoad(WorldEvent.Load event) {
        clear();
    }

    @Override
    protected void onEnable() {
        clear();
    }
}
