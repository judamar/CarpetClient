package carpetclient;

import carpetclient.coders.EDDxample.RenderUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.PacketBuffer;

import java.awt.Color;
import java.io.IOException;

/*
Renders the result of the server /center command.
 */
public class CenterMarker {
    private static final double RANGE = 128;
    private static final int SEGMENTS = 256;

    // Immutable once published, swapped as a whole so the renderer never sees a half written marker.
    private static volatile Data data;

    private static class Data {
        int dimension;
        double x, z;
        double[][] points;
    }

    public static void update(PacketBuffer buffer) {
        NBTTagCompound nbt;
        try {
            nbt = buffer.readCompoundTag();
        } catch (IOException e) {
            e.printStackTrace();
            return;
        }
        if (nbt == null || nbt.getBoolean("clear")) {
            clear();
            return;
        }

        Data d = new Data();
        d.dimension = nbt.getInteger("dimension");
        d.x = nbt.getDouble("centerX");
        d.z = nbt.getDouble("centerZ");
        NBTTagList list = nbt.getTagList("points", 10);
        d.points = new double[list.tagCount()][];
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound point = list.getCompoundTagAt(i);
            d.points[i] = new double[]{point.getDouble("x"), point.getDouble("z")};
        }
        data = d;
    }

    public static void clear() {
        data = null;
    }

    public static void render(float partialTicks) {
        Data d = data;
        EntityPlayerSP player = Minecraft.getMinecraft().player;
        if (d == null || player == null || player.dimension != d.dimension) return;

        final double d0 = player.lastTickPosX + (player.posX - player.lastTickPosX) * partialTicks;
        final double d1 = player.lastTickPosY + (player.posY - player.lastTickPosY) * partialTicks;
        final double d2 = player.lastTickPosZ + (player.posZ - player.lastTickPosZ) * partialTicks;
        final double y = d1 + 0.05;

        RenderUtils.prepareOpenGL(true);
        GlStateManager.glLineWidth(2.0F);

        RenderUtils.drawline(d0, d1, d2, d.x, 0, d.z, d.x, 256, d.z, Color.YELLOW);
        for (double[] p : d.points) {
            // small tolerance so points exactly on the 128 circle are not flagged by rounding
            boolean far = Math.hypot(p[0] - d.x, p[1] - d.z) > RANGE + 1e-6;
            RenderUtils.drawline(d0, d1, d2, p[0], 0, p[1], p[0], 256, p[1], far ? Color.RED : Color.CYAN);
            RenderUtils.drawline(d0, d1, d2, d.x, y, d.z, p[0], y, p[1], far ? Color.RED : Color.GREEN);
        }
        double prevX = d.x + RANGE, prevZ = d.z;
        for (int i = 1; i <= SEGMENTS; i++) {
            double angle = 2 * Math.PI * i / SEGMENTS;
            double x = d.x + RANGE * Math.cos(angle), z = d.z + RANGE * Math.sin(angle);
            RenderUtils.drawline(d0, d1, d2, prevX, y, prevZ, x, y, z, Color.WHITE);
            prevX = x;
            prevZ = z;
        }

        RenderUtils.prepareOpenGL(false);
        GlStateManager.disableBlend();
    }
}
