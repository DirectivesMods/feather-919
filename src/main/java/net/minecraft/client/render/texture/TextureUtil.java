package net.minecraft.client.render.texture;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.Buffer;
import java.nio.IntBuffer;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.platform.GlStateManager;
import net.minecraft.client.render.platform.MemoryTracker;
import net.minecraft.client.resource.manager.ResourceManager;
import net.minecraft.resource.Identifier;
import org.apache.commons.io.IOUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL14;

public class TextureUtil {
    private static final Logger LOGGER = LogManager.getLogger();
    private static final IntBuffer BUFFER = MemoryTracker.createIntBuffer(4194304);
    public static final DynamicTexture MISSING_TEXTURE = new DynamicTexture(16, 16);
    public static final int[] MISSING_DATA = MISSING_TEXTURE.getPixels();
    private static final int[] MIPMAP_BUFFER;

    public static int genTextures() {
        return GlStateManager.genTextures();
    }

    public static void deleteTextures(int id) {
        GlStateManager.deleteTextures(id);
    }

    public static int uploadTexture(int id, BufferedImage image) {
        return upload(id, image, false, false);
    }

    public static void uploadTexture(int id, int[] pixels, int width, int height) {
        bind(id);
        upload(0, pixels, width, height, 0, 0, false, false, false);
    }

    public static int[][] generateMipmaps(int mipmaps, int width, int[][] pixels) {
        int[][] is = new int[mipmaps + 1][];
        is[0] = pixels[0];
        if (mipmaps > 0) {
            boolean bl = false;

            for (int i = 0; i < pixels.length; i++) {
                if (pixels[0][i] >> 24 == 0) {
                    bl = true;
                    break;
                }
            }

            for (int j = 1; j <= mipmaps; j++) {
                if (pixels[j] != null) {
                    is[j] = pixels[j];
                } else {
                    int[] js = is[j - 1];
                    int[] ks = new int[js.length >> 2];
                    int k = width >> j;
                    int l = ks.length / k;
                    int m = k << 1;

                    for (int n = 0; n < k; n++) {
                        for (int o = 0; o < l; o++) {
                            int p = 2 * (n + o * m);
                            ks[n + o * k] = blendPixels(js[p + 0], js[p + 1], js[p + 0 + m], js[p + 1 + m], bl);
                        }
                    }

                    is[j] = ks;
                }
            }
        }

        return is;
    }

    private static int blendPixels(int colorTopLeft, int colorTopRight, int colorBottomLeft, int colorBottomRight, boolean transparent) {
        if (!transparent) {
            int i = blendPixelComponents(colorTopLeft, colorTopRight, colorBottomLeft, colorBottomRight, 24);
            int j = blendPixelComponents(colorTopLeft, colorTopRight, colorBottomLeft, colorBottomRight, 16);
            int k = blendPixelComponents(colorTopLeft, colorTopRight, colorBottomLeft, colorBottomRight, 8);
            int l = blendPixelComponents(colorTopLeft, colorTopRight, colorBottomLeft, colorBottomRight, 0);
            return i << 24 | j << 16 | k << 8 | l;
        }

        MIPMAP_BUFFER[0] = colorTopLeft;
        MIPMAP_BUFFER[1] = colorTopRight;
        MIPMAP_BUFFER[2] = colorBottomLeft;
        MIPMAP_BUFFER[3] = colorBottomRight;
        float f = 0.0F;
        float g = 0.0F;
        float h = 0.0F;
        float m = 0.0F;

        for (int n = 0; n < 4; n++) {
            if (MIPMAP_BUFFER[n] >> 24 != 0) {
                f += (float)Math.pow((MIPMAP_BUFFER[n] >> 24 & 0xFF) / 255.0F, 2.2);
                g += (float)Math.pow((MIPMAP_BUFFER[n] >> 16 & 0xFF) / 255.0F, 2.2);
                h += (float)Math.pow((MIPMAP_BUFFER[n] >> 8 & 0xFF) / 255.0F, 2.2);
                m += (float)Math.pow((MIPMAP_BUFFER[n] >> 0 & 0xFF) / 255.0F, 2.2);
            }
        }

        f /= 4.0F;
        g /= 4.0F;
        h /= 4.0F;
        m /= 4.0F;
        int o = (int)(Math.pow(f, 0.45454545454545453) * 255.0);
        int p = (int)(Math.pow(g, 0.45454545454545453) * 255.0);
        int q = (int)(Math.pow(h, 0.45454545454545453) * 255.0);
        int r = (int)(Math.pow(m, 0.45454545454545453) * 255.0);
        if (o < 96) {
            o = 0;
        }

        return o << 24 | p << 16 | q << 8 | r;
    }

    private static int blendPixelComponents(int colorTopLeft, int colorTopRight, int colorBottomLeft, int colorBottomRight, int componentShift) {
        float f = (float)Math.pow((colorTopLeft >> componentShift & 0xFF) / 255.0F, 2.2);
        float g = (float)Math.pow((colorTopRight >> componentShift & 0xFF) / 255.0F, 2.2);
        float h = (float)Math.pow((colorBottomLeft >> componentShift & 0xFF) / 255.0F, 2.2);
        float i = (float)Math.pow((colorBottomRight >> componentShift & 0xFF) / 255.0F, 2.2);
        float j = (float)Math.pow((f + g + h + i) * 0.25, 0.45454545454545453);
        return (int)(j * 255.0);
    }

    public static void upload(int[][] texture, int xOffset, int yOffset, int width, int height, boolean blur, boolean clamped) {
        for (int i = 0; i < texture.length; i++) {
            int[] is = texture[i];
            upload(i, is, xOffset >> i, yOffset >> i, width >> i, height >> i, blur, clamped, texture.length > 1);
        }
    }

    private static void upload(int level, int[] texture, int xOffset, int yOffset, int width, int height, boolean blur, boolean clamped, boolean mipmap) {
        int i = 4194304 / xOffset;
        setTextureFilter(blur, mipmap);
        setTextureClamp(clamped);
        int j = 0;

        while (j < xOffset * yOffset) {
            int k = j / xOffset;
            int l = Math.min(i, yOffset - k);
            int m = xOffset * l;
            putInBufferAt(texture, j, m);
            GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, level, width, height + k, xOffset, l, GL12.GL_BGRA, GL12.GL_UNSIGNED_INT_8_8_8_8_REV, BUFFER);
            j += xOffset * l;
        }
    }

    public static int upload(int texture, BufferedImage image, boolean blur, boolean mipmap) {
        prepare(texture, image.getWidth(), image.getHeight());
        return upload(texture, image, 0, 0, blur, mipmap);
    }

    public static void prepare(int id, int width, int height) {
        prepare(id, 0, width, height);
    }

    public static void prepare(int id, int mipmapLevel, int width, int height) {
        deleteTextures(id);
        bind(id);
        if (mipmapLevel >= 0) {
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL12.GL_TEXTURE_MAX_LEVEL, mipmapLevel);
            GL11.glTexParameterf(GL11.GL_TEXTURE_2D, GL12.GL_TEXTURE_MIN_LOD, 0.0F);
            GL11.glTexParameterf(GL11.GL_TEXTURE_2D, GL12.GL_TEXTURE_MAX_LOD, mipmapLevel);
            GL11.glTexParameterf(GL11.GL_TEXTURE_2D, GL14.GL_TEXTURE_LOD_BIAS, 0.0F);
        }

        for (int i = 0; i <= mipmapLevel; i++) {
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, i, GL11.GL_RGBA, width >> i, height >> i, 0, GL12.GL_BGRA, GL12.GL_UNSIGNED_INT_8_8_8_8_REV, (IntBuffer)null);
        }
    }

    public static int upload(int id, BufferedImage texture, int xOffset, int yOffset, boolean blur, boolean mipmap) {
        bind(id);
        upload(texture, xOffset, yOffset, blur, mipmap);
        return id;
    }

    private static void upload(BufferedImage texture, int xOffset, int yOffset, boolean blur, boolean mipmap) {
        int i = texture.getWidth();
        int j = texture.getHeight();
        int k = 4194304 / i;
        int[] is = new int[k * i];
        setFilterWithBlur(blur);
        setTextureClamp(mipmap);

        for (int l = 0; l < i * j; l += i * k) {
            int m = l / i;
            int n = Math.min(k, j - m);
            int o = i * n;
            texture.getRGB(0, m, i, n, is, 0, i);
            putInBuffer(is, o);
            GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, xOffset, yOffset + m, i, n, GL12.GL_BGRA, GL12.GL_UNSIGNED_INT_8_8_8_8_REV, BUFFER);
        }
    }

    private static void setTextureClamp(boolean clamp) {
        if (clamp) {
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_CLAMP);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_CLAMP);
        } else {
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_REPEAT);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_REPEAT);
        }
    }

    private static void setFilterWithBlur(boolean blur) {
        setTextureFilter(blur, false);
    }

    private static void setTextureFilter(boolean blur, boolean mipmap) {
        if (blur) {
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, mipmap ? GL11.GL_LINEAR_MIPMAP_LINEAR : GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        } else {
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, mipmap ? GL11.GL_NEAREST_MIPMAP_LINEAR : GL11.GL_NEAREST);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        }
    }

    private static void putInBuffer(int[] texture, int size) {
        putInBufferAt(texture, 0, size);
    }

    private static void putInBufferAt(int[] texture, int offset, int size) {
        int[] is = texture;
        if (Minecraft.getInstance().options.anaglyph) {
            is = getAnaglyphColors(texture);
        }

        ((Buffer)BUFFER).clear();
        BUFFER.put(is, offset, size);
        ((Buffer)BUFFER).position(0).limit(size);
    }

    static void bind(int id) {
        GlStateManager.bindTexture(id);
    }

    public static int[] getPixels(ResourceManager resourceManager, Identifier location) throws IOException {
        BufferedImage bufferedImage = readImage(resourceManager.getResource(location).asStream());
        int i = bufferedImage.getWidth();
        int j = bufferedImage.getHeight();
        int[] is = new int[i * j];
        bufferedImage.getRGB(0, 0, i, j, is, 0, i);
        return is;
    }

    public static BufferedImage readImage(InputStream is) throws IOException {
        try {
            return ImageIO.read(is);
        } finally {
            IOUtils.closeQuietly(is);
        }
    }

    public static int[] getAnaglyphColors(int[] colors) {
        int[] is = new int[colors.length];

        for (int i = 0; i < colors.length; i++) {
            is[i] = getAnaglyphColor(colors[i]);
        }

        return is;
    }

    public static int getAnaglyphColor(int color) {
        int i = color >> 24 & 0xFF;
        int j = color >> 16 & 0xFF;
        int k = color >> 8 & 0xFF;
        int l = color & 0xFF;
        int m = (j * 30 + k * 59 + l * 11) / 100;
        int n = (j * 30 + k * 70) / 100;
        int o = (j * 30 + l * 70) / 100;
        return i << 24 | m << 16 | n << 8 | o;
    }

    public static void flipImageVertically(int[] image, int width, int height) {
        int[] is = new int[width];
        int i = height / 2;

        for (int j = 0; j < i; j++) {
            System.arraycopy(image, j * width, is, 0, width);
            System.arraycopy(image, (height - 1 - j) * width, image, j * width, width);
            System.arraycopy(is, 0, image, (height - 1 - j) * width, width);
        }
    }

    static {
        int i = -16777216;
        int j = -524040;
        int[] is = new int[]{-524040, -524040, -524040, -524040, -524040, -524040, -524040, -524040};
        int[] js = new int[]{-16777216, -16777216, -16777216, -16777216, -16777216, -16777216, -16777216, -16777216};
        int k = is.length;

        for (int l = 0; l < 16; l++) {
            System.arraycopy(l < k ? is : js, 0, MISSING_DATA, 16 * l, k);
            System.arraycopy(l < k ? js : is, 0, MISSING_DATA, 16 * l + k, k);
        }

        MISSING_TEXTURE.upload();
        MIPMAP_BUFFER = new int[4];
    }
}
