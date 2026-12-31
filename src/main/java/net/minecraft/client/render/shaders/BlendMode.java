package net.minecraft.client.render.shaders;

import com.google.gson.JsonObject;
import net.minecraft.client.render.platform.GlStateManager;
import net.minecraft.util.JsonUtils;
import org.lwjgl.opengl.GL14;

public class BlendMode {
    private static BlendMode lastApplied = null;
    private final int srcColorFactor;
    private final int srcAlphaFactor;
    private final int dstColorFactor;
    private final int dstAlphaFactor;
    private final int blendFunc;
    private final boolean separateBlend;
    private final boolean opaque;

    private BlendMode(boolean separateBlend, boolean opaque, int srcColorFactor, int dstColorFactor, int srcAlphaFactor, int dstAlphaFactor, int blendFunc) {
        this.separateBlend = separateBlend;
        this.srcColorFactor = srcColorFactor;
        this.dstColorFactor = dstColorFactor;
        this.srcAlphaFactor = srcAlphaFactor;
        this.dstAlphaFactor = dstAlphaFactor;
        this.opaque = opaque;
        this.blendFunc = blendFunc;
    }

    public BlendMode() {
        this(false, true, 1, 0, 1, 0, 32774);
    }

    public BlendMode(int srcColorFactor, int dstColorFactor, int blendFunc) {
        this(false, false, srcColorFactor, dstColorFactor, srcColorFactor, dstColorFactor, blendFunc);
    }

    public BlendMode(int srcColorFactor, int dstColorFactor, int srcAlphaFactor, int dstAlphaFactor, int blendFunc) {
        this(true, false, srcColorFactor, dstColorFactor, srcAlphaFactor, dstAlphaFactor, blendFunc);
    }

    public void apply() {
        if (!this.equals(lastApplied)) {
            if (lastApplied == null || this.opaque != lastApplied.isOpaque()) {
                lastApplied = this;
                if (this.opaque) {
                    GlStateManager.disableBlend();
                    return;
                }

                GlStateManager.enableBlend();
            }

            GL14.glBlendEquation(this.blendFunc);
            if (this.separateBlend) {
                GlStateManager.blendFuncSeparate(this.srcColorFactor, this.dstColorFactor, this.srcAlphaFactor, this.dstAlphaFactor);
            } else {
                GlStateManager.blendFunc(this.srcColorFactor, this.dstColorFactor);
            }
        }
    }

    @Override
    public boolean equals(Object object) {
        if (this == object) {
            return true;
        } else if (!(object instanceof BlendMode)) {
            return false;
        } else {
            BlendMode blendMode = (BlendMode)object;
            if (this.blendFunc != blendMode.blendFunc) {
                return false;
            } else if (this.dstAlphaFactor != blendMode.dstAlphaFactor) {
                return false;
            } else if (this.dstColorFactor != blendMode.dstColorFactor) {
                return false;
            } else if (this.opaque != blendMode.opaque) {
                return false;
            } else if (this.separateBlend != blendMode.separateBlend) {
                return false;
            } else {
                return this.srcAlphaFactor != blendMode.srcAlphaFactor ? false : this.srcColorFactor == blendMode.srcColorFactor;
            }
        }
    }

    @Override
    public int hashCode() {
        int i = this.srcColorFactor;
        i = 31 * i + this.srcAlphaFactor;
        i = 31 * i + this.dstColorFactor;
        i = 31 * i + this.dstAlphaFactor;
        i = 31 * i + this.blendFunc;
        i = 31 * i + (this.separateBlend ? 1 : 0);
        return 31 * i + (this.opaque ? 1 : 0);
    }

    public boolean isOpaque() {
        return this.opaque;
    }

    public static BlendMode fromJson(JsonObject json) {
        if (json == null) {
            return new BlendMode();
        }

        int i = 32774;
        int j = 1;
        int k = 0;
        int l = 1;
        int m = 0;
        boolean bl = true;
        boolean bl2 = false;
        if (JsonUtils.hasString(json, "func")) {
            i = stringToBlendFunc(json.get("func").getAsString());
            if (i != 32774) {
                bl = false;
            }
        }

        if (JsonUtils.hasString(json, "srcrgb")) {
            j = stringToBlendFactor(json.get("srcrgb").getAsString());
            if (j != 1) {
                bl = false;
            }
        }

        if (JsonUtils.hasString(json, "dstrgb")) {
            k = stringToBlendFactor(json.get("dstrgb").getAsString());
            if (k != 0) {
                bl = false;
            }
        }

        if (JsonUtils.hasString(json, "srcalpha")) {
            l = stringToBlendFactor(json.get("srcalpha").getAsString());
            if (l != 1) {
                bl = false;
            }

            bl2 = true;
        }

        if (JsonUtils.hasString(json, "dstalpha")) {
            m = stringToBlendFactor(json.get("dstalpha").getAsString());
            if (m != 0) {
                bl = false;
            }

            bl2 = true;
        }

        if (bl) {
            return new BlendMode();
        } else {
            return bl2 ? new BlendMode(j, k, l, m, i) : new BlendMode(j, k, i);
        }
    }

    private static int stringToBlendFunc(String s) {
        String string = s.trim().toLowerCase();
        if (string.equals("add")) {
            return 32774;
        } else if (string.equals("subtract")) {
            return 32778;
        } else if (string.equals("reversesubtract")) {
            return 32779;
        } else if (string.equals("reverse_subtract")) {
            return 32779;
        } else if (string.equals("min")) {
            return 32775;
        } else {
            return string.equals("max") ? 32776 : 32774;
        }
    }

    private static int stringToBlendFactor(String s) {
        String string = s.trim().toLowerCase();
        string = string.replaceAll("_", "");
        string = string.replaceAll("one", "1");
        string = string.replaceAll("zero", "0");
        string = string.replaceAll("minus", "-");
        if (string.equals("0")) {
            return 0;
        } else if (string.equals("1")) {
            return 1;
        } else if (string.equals("srccolor")) {
            return 768;
        } else if (string.equals("1-srccolor")) {
            return 769;
        } else if (string.equals("dstcolor")) {
            return 774;
        } else if (string.equals("1-dstcolor")) {
            return 775;
        } else if (string.equals("srcalpha")) {
            return 770;
        } else if (string.equals("1-srcalpha")) {
            return 771;
        } else if (string.equals("dstalpha")) {
            return 772;
        } else {
            return string.equals("1-dstalpha") ? 773 : -1;
        }
    }
}
