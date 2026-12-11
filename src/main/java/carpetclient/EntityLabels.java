package carpetclient;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.PacketBuffer;

import java.io.IOException;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/*
Renders the values of the server /etrack command above the tracked entities.
 */
public class EntityLabels {
    // Entity id to text lines. Never modified once published, swapped as a whole.
    private static volatile Map<Integer, String[]> labels = Collections.emptyMap();

    public static void update(PacketBuffer buffer) {
        NBTTagCompound nbt;
        try {
            nbt = buffer.readCompoundTag();
        } catch (IOException e) {
            e.printStackTrace();
            return;
        }
        if (nbt == null) {
            clear();
            return;
        }

        Map<Integer, String[]> map = new HashMap<>();
        NBTTagList list = nbt.getTagList("labels", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound label = list.getCompoundTagAt(i);
            NBTTagList lines = label.getTagList("lines", 8);
            String[] text = new String[lines.tagCount()];
            for (int j = 0; j < text.length; j++) {
                text[j] = lines.getStringTagAt(j);
            }
            map.put(label.getInteger("id"), text);
        }
        labels = map;
    }

    public static void clear() {
        labels = Collections.emptyMap();
    }

    public static void render(float partialTicks) {
        Map<Integer, String[]> current = labels;
        Minecraft mc = Minecraft.getMinecraft();
        if (current.isEmpty() || mc.world == null) return;

        RenderManager manager = mc.getRenderManager();
        for (Map.Entry<Integer, String[]> label : current.entrySet()) {
            Entity entity = mc.world.getEntityByID(label.getKey());
            if (entity == null) continue;
            float x = (float) (entity.lastTickPosX + (entity.posX - entity.lastTickPosX) * partialTicks - manager.viewerPosX);
            float y = (float) (entity.lastTickPosY + (entity.posY - entity.lastTickPosY) * partialTicks - manager.viewerPosY);
            float z = (float) (entity.lastTickPosZ + (entity.posZ - entity.lastTickPosZ) * partialTicks - manager.viewerPosZ);
            String[] lines = label.getValue();
            for (int i = 0; i < lines.length; i++) {
                // above the vanilla name tag (height + 0.5), first line on top
                float lineY = y + entity.height + 0.75F + (lines.length - 1 - i) * 0.25F;
                EntityRenderer.drawNameplate(mc.fontRenderer, lines[i], x, lineY, z, 0,
                        manager.playerViewY, manager.playerViewX, mc.gameSettings.thirdPersonView == 2, false);
            }
        }
        // drawNameplate leaves lighting on and blend off, world rendering after entities expects lighting off
        GlStateManager.disableLighting();
    }
}
