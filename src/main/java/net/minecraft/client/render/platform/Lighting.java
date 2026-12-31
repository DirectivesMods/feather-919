package net.minecraft.client.render.platform;

import java.nio.Buffer;
import java.nio.FloatBuffer;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.opengl.GL11;

public class Lighting {
    private static FloatBuffer BUFFER = MemoryTracker.createFloatBuffer(16);
    private static final Vec3d LIGHT_0 = new Vec3d(0.2F, 1.0, -0.7F).normalize();
    private static final Vec3d LIGHT_1 = new Vec3d(-0.2F, 1.0, 0.7F).normalize();

    public static void turnOff() {
        GlStateManager.disableLighting();
        GlStateManager.disableLight(0);
        GlStateManager.disableLight(1);
        GlStateManager.disableColorMaterial();
    }

    public static void turnOn() {
        GlStateManager.enableLighting();
        GlStateManager.enableLight(0);
        GlStateManager.enableLight(1);
        GlStateManager.enableColorMaterial();
        GlStateManager.colorMaterial(GL11.GL_FRONT_AND_BACK, GL11.GL_AMBIENT_AND_DIFFUSE);
        float f = 0.4F;
        float g = 0.6F;
        float h = 0.0F;
        GL11.glLight(GL11.GL_LIGHT0, GL11.GL_POSITION, getBuffer(LIGHT_0.x, LIGHT_0.y, LIGHT_0.z, 0.0));
        GL11.glLight(GL11.GL_LIGHT0, GL11.GL_DIFFUSE, getBuffer(g, g, g, 1.0F));
        GL11.glLight(GL11.GL_LIGHT0, GL11.GL_AMBIENT, getBuffer(0.0F, 0.0F, 0.0F, 1.0F));
        GL11.glLight(GL11.GL_LIGHT0, GL11.GL_SPECULAR, getBuffer(h, h, h, 1.0F));
        GL11.glLight(GL11.GL_LIGHT1, GL11.GL_POSITION, getBuffer(LIGHT_1.x, LIGHT_1.y, LIGHT_1.z, 0.0));
        GL11.glLight(GL11.GL_LIGHT1, GL11.GL_DIFFUSE, getBuffer(g, g, g, 1.0F));
        GL11.glLight(GL11.GL_LIGHT1, GL11.GL_AMBIENT, getBuffer(0.0F, 0.0F, 0.0F, 1.0F));
        GL11.glLight(GL11.GL_LIGHT1, GL11.GL_SPECULAR, getBuffer(h, h, h, 1.0F));
        GlStateManager.shadeModel(GL11.GL_FLAT);
        GL11.glLightModel(GL11.GL_LIGHT_MODEL_AMBIENT, getBuffer(f, f, f, 1.0F));
    }

    private static FloatBuffer getBuffer(double r, double g, double b, double a) {
        return getBuffer((float)r, (float)g, (float)b, (float)a);
    }

    private static FloatBuffer getBuffer(float r, float g, float b, float a) {
        ((Buffer)BUFFER).clear();
        BUFFER.put(r).put(g).put(b).put(a);
        ((Buffer)BUFFER).flip();
        return BUFFER;
    }

    public static void turnOnGui() {
        GlStateManager.pushMatrix();
        GlStateManager.rotatef(-30.0F, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotatef(165.0F, 1.0F, 0.0F, 0.0F);
        turnOn();
        GlStateManager.popMatrix();
    }
}
