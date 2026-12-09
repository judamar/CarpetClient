package carpetclient;

import carpetclient.coders.EDDxample.RenderUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.BlockPos;

import java.awt.Color;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/*
Draws a box on every spring the server /log liquidPocket reports, red for lava and cyan for water.
 */
public class LiquidPockets {
    private static final int MAX = 2000;
    private static final double RANGE = 128;

    private static class Pocket {
        final int dimension;
        final BlockPos pos;
        final boolean lava;

        Pocket(int dimension, BlockPos pos, boolean lava) {
            this.dimension = dimension;
            this.pos = pos;
            this.lava = lava;
        }
    }

    // update runs on the network thread and render on the game thread, so both lock the list.
    private static final List<Pocket> pockets = new ArrayList<>();

    public static void update(PacketBuffer buffer) {
        NBTTagCompound nbt;
        try {
            nbt = buffer.readCompoundTag();
        } catch (IOException e) {
            e.printStackTrace();
            return;
        }
        synchronized (pockets) {
            if (nbt == null || nbt.getBoolean("clear")) {
                pockets.clear();
                return;
            }
            if (pockets.size() >= MAX) pockets.remove(0);
            pockets.add(new Pocket(nbt.getInteger("dimension"), new BlockPos(nbt.getInteger("x"), nbt.getInteger("y"), nbt.getInteger("z")), nbt.getBoolean("lava")));
        }
    }

    public static void clear() {
        synchronized (pockets) {
            pockets.clear();
        }
    }

    public static void render(float partialTicks) {
        EntityPlayerSP player = Minecraft.getMinecraft().player;
        if (player == null) return;
        List<Pocket> copy;
        synchronized (pockets) {
            if (pockets.isEmpty()) return;
            copy = new ArrayList<>(pockets);
        }

        final double d0 = player.lastTickPosX + (player.posX - player.lastTickPosX) * partialTicks;
        final double d1 = player.lastTickPosY + (player.posY - player.lastTickPosY) * partialTicks;
        final double d2 = player.lastTickPosZ + (player.posZ - player.lastTickPosZ) * partialTicks;

        RenderUtils.prepareOpenGL(true);
        GlStateManager.glLineWidth(2.0F);
        for (Pocket p : copy) {
            if (p.dimension != player.dimension || p.pos.distanceSq(d0, d1, d2) > RANGE * RANGE) continue;
            Color color = p.lava ? Color.RED : Color.CYAN;
            RenderUtils.drawBox(d0, d1, d2, p.pos, color);
            RenderUtils.drawGhostBox(d0, d1, d2, p.pos, color);
        }
        RenderUtils.prepareOpenGL(false);
        GlStateManager.disableBlend();
    }
}
