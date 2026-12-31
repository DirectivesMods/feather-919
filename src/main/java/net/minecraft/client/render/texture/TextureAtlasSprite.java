package net.minecraft.client.render.texture;

import com.google.common.collect.Lists;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.Callable;
import net.minecraft.client.resource.metadata.AnimationFrame;
import net.minecraft.client.resource.metadata.AnimationMetadata;
import net.minecraft.resource.Identifier;
import net.minecraft.util.crash.CrashException;
import net.minecraft.util.crash.CrashReport;
import net.minecraft.util.crash.CrashReportCategory;

public class TextureAtlasSprite {
    private final String name;
    protected List<int[][]> frames = Lists.newArrayList();
    protected int[][] textureImage;
    private AnimationMetadata animation;
    protected boolean rotated;
    protected int x;
    protected int y;
    protected int width;
    protected int height;
    private float uMin;
    private float uMax;
    private float vMin;
    private float vMax;
    protected int activeFrame;
    protected int frameTicks;
    private static String clockPath = "builtin/clock";
    private static String compassPath = "builtin/compass";

    protected TextureAtlasSprite(String name) {
        this.name = name;
    }

    protected static TextureAtlasSprite builtIn(Identifier id) {
        String string = id.toString();
        if (clockPath.equals(string)) {
            return new ClockSprite(string);
        } else {
            return compassPath.equals(string) ? new CompassSprite(string) : new TextureAtlasSprite(string);
        }
    }

    public static void setClockPath(String path) {
        clockPath = path;
    }

    public static void setCompassPath(String path) {
        compassPath = path;
    }

    public void init(int u, int v, int x, int y, boolean rotated) {
        this.x = x;
        this.y = y;
        this.rotated = rotated;
        float f = (float)(0.01F / u);
        float g = (float)(0.01F / v);
        this.uMin = x / (float)u + f;
        this.uMax = (x + this.width) / (float)u - f;
        this.vMin = (float)y / v + g;
        this.vMax = (float)(y + this.height) / v - g;
    }

    public void set(TextureAtlasSprite other) {
        this.x = other.x;
        this.y = other.y;
        this.width = other.width;
        this.height = other.height;
        this.rotated = other.rotated;
        this.uMin = other.uMin;
        this.uMax = other.uMax;
        this.vMin = other.vMin;
        this.vMax = other.vMax;
    }

    public int getX() {
        return this.x;
    }

    public int getY() {
        return this.y;
    }

    public int getWidth() {
        return this.width;
    }

    public int getHeight() {
        return this.height;
    }

    public float getUMin() {
        return this.uMin;
    }

    public float getUMax() {
        return this.uMax;
    }

    public float getU(double delta) {
        float f = this.uMax - this.uMin;
        return this.uMin + f * (float)delta / 16.0F;
    }

    public float getVMin() {
        return this.vMin;
    }

    public float getVMax() {
        return this.vMax;
    }

    public float getV(double delta) {
        float f = this.vMax - this.vMin;
        return this.vMin + f * ((float)delta / 16.0F);
    }

    public String getName() {
        return this.name;
    }

    public void tick() {
        this.frameTicks++;
        if (this.frameTicks >= this.animation.getFrameTime(this.activeFrame)) {
            int i = this.animation.getFrameIndex(this.activeFrame);
            int j = this.animation.getFrameCount() == 0 ? this.frames.size() : this.animation.getFrameCount();
            this.activeFrame = (this.activeFrame + 1) % j;
            this.frameTicks = 0;
            int k = this.animation.getFrameIndex(this.activeFrame);
            if (i != k && k >= 0 && k < this.frames.size()) {
                TextureUtil.upload(this.frames.get(k), this.width, this.height, this.x, this.y, false, false);
            }
        } else if (this.animation.isInterpolated()) {
            this.animatePrismarine();
        }
    }

    private void animatePrismarine() {
        double d = 1.0 - (double)this.frameTicks / this.animation.getFrameTime(this.activeFrame);
        int i = this.animation.getFrameIndex(this.activeFrame);
        int j = this.animation.getFrameCount() == 0 ? this.frames.size() : this.animation.getFrameCount();
        int k = this.animation.getFrameIndex((this.activeFrame + 1) % j);
        if (i != k && k >= 0 && k < this.frames.size()) {
            int[][] is = this.frames.get(i);
            int[][] js = this.frames.get(k);
            if (this.textureImage == null || this.textureImage.length != is.length) {
                this.textureImage = new int[is.length][];
            }

            for (int l = 0; l < is.length; l++) {
                if (this.textureImage[l] == null) {
                    this.textureImage[l] = new int[is[l].length];
                }

                if (l < js.length && js[l].length == is[l].length) {
                    for (int m = 0; m < is[l].length; m++) {
                        int n = is[l][m];
                        int o = js[l][m];
                        int p = (int)(((n & 0xFF0000) >> 16) * d + ((o & 0xFF0000) >> 16) * (1.0 - d));
                        int q = (int)(((n & 0xFF00) >> 8) * d + ((o & 0xFF00) >> 8) * (1.0 - d));
                        int r = (int)((n & 0xFF) * d + (o & 0xFF) * (1.0 - d));
                        this.textureImage[l][m] = n & 0xFF000000 | p << 16 | q << 8 | r;
                    }
                }
            }

            TextureUtil.upload(this.textureImage, this.width, this.height, this.x, this.y, false, false);
        }
    }

    public int[][] getFrame(int frame) {
        return this.frames.get(frame);
    }

    public int getFrameCount() {
        return this.frames.size();
    }

    public void setWidth(int width) {
        this.width = width;
    }

    public void setHeight(int height) {
        this.height = height;
    }

    public void load(BufferedImage[] image, AnimationMetadata animation) throws IOException {
        this.clear();
        int i = image[0].getWidth();
        int j = image[0].getHeight();
        this.width = i;
        this.height = j;
        int[][] is = new int[image.length][];

        for (int k = 0; k < image.length; k++) {
            BufferedImage bufferedImage = image[k];
            if (bufferedImage != null) {
                if (k > 0 && (bufferedImage.getWidth() != i >> k || bufferedImage.getHeight() != j >> k)) {
                    throw new RuntimeException(
                        String.format(
                            "Unable to load miplevel: %d, image is size: %dx%d, expected %dx%d",
                            k,
                            bufferedImage.getWidth(),
                            bufferedImage.getHeight(),
                            i >> k,
                            j >> k
                        )
                    );
                }

                is[k] = new int[bufferedImage.getWidth() * bufferedImage.getHeight()];
                bufferedImage.getRGB(0, 0, bufferedImage.getWidth(), bufferedImage.getHeight(), is[k], 0, bufferedImage.getWidth());
            }
        }

        if (animation == null) {
            if (j != i) {
                throw new RuntimeException("broken aspect ratio and not an animation");
            }

            this.frames.add(is);
        } else {
            int l = j / i;
            int m = i;
            int n = i;
            this.height = this.width;
            if (animation.getFrameCount() > 0) {
                for (int o : animation.getUniqueFrameIndices()) {
                    if (o >= l) {
                        throw new RuntimeException("invalid frameindex " + o);
                    }

                    this.expandFrames(o);
                    this.frames.set(o, resize(is, m, n, o));
                }

                this.animation = animation;
            } else {
                List<AnimationFrame> list = Lists.newArrayList();

                for (int p = 0; p < l; p++) {
                    this.frames.add(resize(is, m, n, p));
                    list.add(new AnimationFrame(p, -1));
                }

                this.animation = new AnimationMetadata(list, this.width, this.height, animation.getDefaultFrameTime(), animation.isInterpolated());
            }
        }
    }

    public void applyMipmaps(int mipLevel) {
        List<int[][]> list = Lists.newArrayList();

        for (int i = 0; i < this.frames.size(); i++) {
            final int[][] is = this.frames.get(i);
            if (is != null) {
                try {
                    list.add(TextureUtil.generateMipmaps(mipLevel, this.width, is));
                } catch (Throwable throwable) {
                    CrashReport crashReport = CrashReport.of(throwable, "Generating mipmaps for frame");
                    CrashReportCategory crashReportCategory = crashReport.addCategory("Frame being iterated");
                    crashReportCategory.add("Frame index", i);
                    crashReportCategory.add("Frame sizes", new Callable<String>() {
                        public String call() throws Exception {
                            StringBuilder stringBuilder = new StringBuilder();

                            for (int[] js : is) {
                                if (stringBuilder.length() > 0) {
                                    stringBuilder.append(", ");
                                }

                                stringBuilder.append(js == null ? "null" : js.length);
                            }

                            return stringBuilder.toString();
                        }
                    });
                    throw new CrashException(crashReport);
                }
            }
        }

        this.setFrames(list);
    }

    private void expandFrames(int size) {
        if (this.frames.size() <= size) {
            for (int i = this.frames.size(); i <= size; i++) {
                this.frames.add(null);
            }
        }
    }

    private static int[][] resize(int[][] image, int width, int height, int size) {
        int[][] is = new int[image.length][];

        for (int i = 0; i < image.length; i++) {
            int[] js = image[i];
            if (js != null) {
                is[i] = new int[(width >> i) * (height >> i)];
                System.arraycopy(js, size * is[i].length, is[i], 0, is[i].length);
            }
        }

        return is;
    }

    public void clearFrames() {
        this.frames.clear();
    }

    public boolean isAnimated() {
        return this.animation != null;
    }

    public void setFrames(List<int[][]> frames) {
        this.frames = frames;
    }

    private void clear() {
        this.animation = null;
        this.setFrames(Lists.newArrayList());
        this.activeFrame = 0;
        this.frameTicks = 0;
    }

    @Override
    public String toString() {
        return "TextureAtlasSprite{name='"
            + this.name
            + '\''
            + ", frameCount="
            + this.frames.size()
            + ", rotated="
            + this.rotated
            + ", x="
            + this.x
            + ", y="
            + this.y
            + ", height="
            + this.height
            + ", width="
            + this.width
            + ", u0="
            + this.uMin
            + ", u1="
            + this.uMax
            + ", v0="
            + this.vMin
            + ", v1="
            + this.vMax
            + '}';
    }
}
