package net.minecraft.client.render;

import com.ibm.icu.text.ArabicShaping;
import com.ibm.icu.text.ArabicShapingException;
import com.ibm.icu.text.Bidi;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.options.GameOptions;
import net.minecraft.client.render.platform.GlStateManager;
import net.minecraft.client.render.texture.TextureManager;
import net.minecraft.client.render.texture.TextureUtil;
import net.minecraft.client.render.vertex.BufferBuilder;
import net.minecraft.client.render.vertex.DefaultVertexFormat;
import net.minecraft.client.render.vertex.Tesselator;
import net.minecraft.client.resource.manager.ResourceManager;
import net.minecraft.client.resource.manager.ResourceReloadListener;
import net.minecraft.resource.Identifier;
import org.apache.commons.io.IOUtils;
import org.lwjgl.opengl.GL11;

public class TextRenderer implements ResourceReloadListener {
    private static final Identifier[] UNICODE_PAGE_LOCATIONS = new Identifier[256];
    private int[] characterWidths = new int[256];
    public int fontHeight = 9;
    public Random random = new Random();
    private byte[] glyphSizes = new byte[65536];
    private int[] colors = new int[32];
    private final Identifier fontLocation;
    private final TextureManager textureManager;
    private float x;
    private float y;
    private boolean unicode;
    private boolean bidirectional;
    private float r;
    private float g;
    private float b;
    private float a;
    private int color;
    private boolean obfuscated;
    private boolean bold;
    private boolean italic;
    private boolean underlined;
    private boolean strikethrough;

    public TextRenderer(GameOptions options, Identifier fontLocation, TextureManager textureManager, boolean unicode) {
        this.fontLocation = fontLocation;
        this.textureManager = textureManager;
        this.unicode = unicode;
        textureManager.bind(this.fontLocation);

        for (int i = 0; i < 32; i++) {
            int j = (i >> 3 & 1) * 85;
            int k = (i >> 2 & 1) * 170 + j;
            int l = (i >> 1 & 1) * 170 + j;
            int m = (i >> 0 & 1) * 170 + j;
            if (i == 6) {
                k += 85;
            }

            if (options.anaglyph) {
                int n = (k * 30 + l * 59 + m * 11) / 100;
                int o = (k * 30 + l * 70) / 100;
                int p = (k * 30 + m * 70) / 100;
                k = n;
                l = o;
                m = p;
            }

            if (i >= 16) {
                k /= 4;
                l /= 4;
                m /= 4;
            }

            this.colors[i] = (k & 0xFF) << 16 | (l & 0xFF) << 8 | m & 0xFF;
        }

        this.initGlyphSizes();
    }

    @Override
    public void reload(ResourceManager resourceManager) {
        this.init();
    }

    private void init() {
        BufferedImage bufferedImage;
        try {
            bufferedImage = TextureUtil.readImage(Minecraft.getInstance().getResourceManager().getResource(this.fontLocation).asStream());
        } catch (IOException iOException) {
            throw new RuntimeException(iOException);
        }

        int i = bufferedImage.getWidth();
        int j = bufferedImage.getHeight();
        int[] is = new int[i * j];
        bufferedImage.getRGB(0, 0, i, j, is, 0, i);
        int k = j / 16;
        int l = i / 16;
        int m = 1;
        float f = 8.0F / l;

        for (int n = 0; n < 256; n++) {
            int o = n % 16;
            int p = n / 16;
            if (n == 32) {
                this.characterWidths[n] = 3 + m;
            }

            int q;
            for (q = l - 1; q >= 0; q--) {
                int r = o * l + q;
                boolean bl = true;

                for (int s = 0; s < k && bl; s++) {
                    int t = (p * l + s) * i;
                    if ((is[r + t] >> 24 & 0xFF) != 0) {
                        bl = false;
                    }
                }

                if (!bl) {
                    break;
                }
            }

            this.characterWidths[n] = (int)(0.5 + ++q * f) + m;
        }
    }

    private void initGlyphSizes() {
        InputStream inputStream = null;

        try {
            inputStream = Minecraft.getInstance().getResourceManager().getResource(new Identifier("font/glyph_sizes.bin")).asStream();
            inputStream.read(this.glyphSizes);
        } catch (IOException iOException) {
            throw new RuntimeException(iOException);
        } finally {
            IOUtils.closeQuietly(inputStream);
        }
    }

    private float drawGlyph(char chr, boolean italic) {
        if (chr == ' ') {
            return 4.0F;
        }

        int i = "ÀÁÂÈÊËÍÓÔÕÚßãõğİıŒœŞşŴŵžȇ\u0000\u0000\u0000\u0000\u0000\u0000\u0000 !\"#$%&'()*+,-./0123456789:;<=>?@ABCDEFGHIJKLMNOPQRSTUVWXYZ[\\]^_`abcdefghijklmnopqrstuvwxyz{|}~\u0000ÇüéâäàåçêëèïîìÄÅÉæÆôöòûùÿÖÜø£Ø×ƒáíóúñÑªº¿®¬½¼¡«»░▒▓│┤╡╢╖╕╣║╗╝╜╛┐└┴┬├─┼╞╟╚╔╩╦╠═╬╧╨╤╥╙╘╒╓╫╪┘┌█▄▌▐▀αβΓπΣσμτΦΘΩδ∞∅∈∩≡±≥≤⌠⌡÷≈°∙·√ⁿ²■\u0000"
            .indexOf(chr);
        return i != -1 && !this.unicode ? this.drawBasicGlyph(i, italic) : this.drawUnicodeGlyph(chr, italic);
    }

    private float drawBasicGlyph(int index, boolean italic) {
        int i = index % 16 * 8;
        int j = index / 16 * 8;
        int k = italic ? 1 : 0;
        this.textureManager.bind(this.fontLocation);
        int l = this.characterWidths[index];
        float f = l - 0.01F;
        GL11.glBegin(5);
        GL11.glTexCoord2f(i / 128.0F, j / 128.0F);
        GL11.glVertex3f(this.x + k, this.y, 0.0F);
        GL11.glTexCoord2f(i / 128.0F, (j + 7.99F) / 128.0F);
        GL11.glVertex3f(this.x - k, this.y + 7.99F, 0.0F);
        GL11.glTexCoord2f((i + f - 1.0F) / 128.0F, j / 128.0F);
        GL11.glVertex3f(this.x + f - 1.0F + k, this.y, 0.0F);
        GL11.glTexCoord2f((i + f - 1.0F) / 128.0F, (j + 7.99F) / 128.0F);
        GL11.glVertex3f(this.x + f - 1.0F - k, this.y + 7.99F, 0.0F);
        GL11.glEnd();
        return l;
    }

    private Identifier getFontPage(int page) {
        if (UNICODE_PAGE_LOCATIONS[page] == null) {
            UNICODE_PAGE_LOCATIONS[page] = new Identifier(String.format("textures/font/unicode_page_%02x.png", page));
        }

        return UNICODE_PAGE_LOCATIONS[page];
    }

    private void bindFontPageTexture(int page) {
        this.textureManager.bind(this.getFontPage(page));
    }

    private float drawUnicodeGlyph(char chr, boolean italic) {
        if (this.glyphSizes[chr] == 0) {
            return 0.0F;
        }

        int i = chr / 256;
        this.bindFontPageTexture(i);
        int j = this.glyphSizes[chr] >>> 4;
        int k = this.glyphSizes[chr] & 15;
        float f = j;
        float g = k + 1;
        float h = chr % 16 * 16 + f;
        float l = (chr & 255) / 16 * 16;
        float m = g - f - 0.02F;
        float n = italic ? 1.0F : 0.0F;
        GL11.glBegin(5);
        GL11.glTexCoord2f(h / 256.0F, l / 256.0F);
        GL11.glVertex3f(this.x + n, this.y, 0.0F);
        GL11.glTexCoord2f(h / 256.0F, (l + 15.98F) / 256.0F);
        GL11.glVertex3f(this.x - n, this.y + 7.99F, 0.0F);
        GL11.glTexCoord2f((h + m) / 256.0F, l / 256.0F);
        GL11.glVertex3f(this.x + m / 2.0F + n, this.y, 0.0F);
        GL11.glTexCoord2f((h + m) / 256.0F, (l + 15.98F) / 256.0F);
        GL11.glVertex3f(this.x + m / 2.0F - n, this.y + 7.99F, 0.0F);
        GL11.glEnd();
        return (g - f) / 2.0F + 1.0F;
    }

    public int drawWithShadow(String text, float x, float y, int color) {
        return this.draw(text, x, y, color, true);
    }

    public int draw(String text, int x, int y, int color) {
        return this.draw(text, x, y, color, false);
    }

    public int draw(String text, float x, float y, int color, boolean shadow) {
        GlStateManager.enableAlphaTest();
        this.reset();
        int j;
        if (shadow) {
            j = this.drawLayer(text, x + 1.0F, y + 1.0F, color, true);
            j = Math.max(j, this.drawLayer(text, x, y, color, false));
        } else {
            j = this.drawLayer(text, x, y, color, false);
        }

        return j;
    }

    private String bidirectionalShaping(String text) {
        try {
            Bidi bidi = new Bidi(new ArabicShaping(8).shape(text), 127);
            bidi.setReorderingMode(0);
            return bidi.writeReordered(2);
        } catch (ArabicShapingException var3) {
            return text;
        }
    }

    private void reset() {
        this.obfuscated = false;
        this.bold = false;
        this.italic = false;
        this.underlined = false;
        this.strikethrough = false;
    }

    private void drawLayer(String text, boolean shadow) {
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == 167 && i + 1 < text.length()) {
                int j = "0123456789abcdefklmnor".indexOf(text.toLowerCase(Locale.ENGLISH).charAt(i + 1));
                if (j < 16) {
                    this.obfuscated = false;
                    this.bold = false;
                    this.strikethrough = false;
                    this.underlined = false;
                    this.italic = false;
                    if (j < 0 || j > 15) {
                        j = 15;
                    }

                    if (shadow) {
                        j += 16;
                    }

                    int k = this.colors[j];
                    this.color = k;
                    GlStateManager.color4f((k >> 16) / 255.0F, (k >> 8 & 0xFF) / 255.0F, (k & 0xFF) / 255.0F, this.a);
                } else if (j == 16) {
                    this.obfuscated = true;
                } else if (j == 17) {
                    this.bold = true;
                } else if (j == 18) {
                    this.strikethrough = true;
                } else if (j == 19) {
                    this.underlined = true;
                } else if (j == 20) {
                    this.italic = true;
                } else if (j == 21) {
                    this.obfuscated = false;
                    this.bold = false;
                    this.strikethrough = false;
                    this.underlined = false;
                    this.italic = false;
                    GlStateManager.color4f(this.r, this.g, this.b, this.a);
                }

                i++;
            } else {
                int l = "ÀÁÂÈÊËÍÓÔÕÚßãõğİıŒœŞşŴŵžȇ\u0000\u0000\u0000\u0000\u0000\u0000\u0000 !\"#$%&'()*+,-./0123456789:;<=>?@ABCDEFGHIJKLMNOPQRSTUVWXYZ[\\]^_`abcdefghijklmnopqrstuvwxyz{|}~\u0000ÇüéâäàåçêëèïîìÄÅÉæÆôöòûùÿÖÜø£Ø×ƒáíóúñÑªº¿®¬½¼¡«»░▒▓│┤╡╢╖╕╣║╗╝╜╛┐└┴┬├─┼╞╟╚╔╩╦╠═╬╧╨╤╥╙╘╒╓╫╪┘┌█▄▌▐▀αβΓπΣσμτΦΘΩδ∞∅∈∩≡±≥≤⌠⌡÷≈°∙·√ⁿ²■\u0000"
                    .indexOf(c);
                if (this.obfuscated && l != -1) {
                    int m = this.getWidth(c);

                    char d;
                    do {
                        l = this.random
                            .nextInt(
                                "ÀÁÂÈÊËÍÓÔÕÚßãõğİıŒœŞşŴŵžȇ\u0000\u0000\u0000\u0000\u0000\u0000\u0000 !\"#$%&'()*+,-./0123456789:;<=>?@ABCDEFGHIJKLMNOPQRSTUVWXYZ[\\]^_`abcdefghijklmnopqrstuvwxyz{|}~\u0000ÇüéâäàåçêëèïîìÄÅÉæÆôöòûùÿÖÜø£Ø×ƒáíóúñÑªº¿®¬½¼¡«»░▒▓│┤╡╢╖╕╣║╗╝╜╛┐└┴┬├─┼╞╟╚╔╩╦╠═╬╧╨╤╥╙╘╒╓╫╪┘┌█▄▌▐▀αβΓπΣσμτΦΘΩδ∞∅∈∩≡±≥≤⌠⌡÷≈°∙·√ⁿ²■\u0000"
                                    .length()
                            );
                        d = "ÀÁÂÈÊËÍÓÔÕÚßãõğİıŒœŞşŴŵžȇ\u0000\u0000\u0000\u0000\u0000\u0000\u0000 !\"#$%&'()*+,-./0123456789:;<=>?@ABCDEFGHIJKLMNOPQRSTUVWXYZ[\\]^_`abcdefghijklmnopqrstuvwxyz{|}~\u0000ÇüéâäàåçêëèïîìÄÅÉæÆôöòûùÿÖÜø£Ø×ƒáíóúñÑªº¿®¬½¼¡«»░▒▓│┤╡╢╖╕╣║╗╝╜╛┐└┴┬├─┼╞╟╚╔╩╦╠═╬╧╨╤╥╙╘╒╓╫╪┘┌█▄▌▐▀αβΓπΣσμτΦΘΩδ∞∅∈∩≡±≥≤⌠⌡÷≈°∙·√ⁿ²■\u0000"
                            .charAt(l);
                    } while (m != this.getWidth(d));

                    c = d;
                }

                float f = this.unicode ? 0.5F : 1.0F;
                boolean bl = (c == 0 || l == -1 || this.unicode) && shadow;
                if (bl) {
                    this.x -= f;
                    this.y -= f;
                }

                float g = this.drawGlyph(c, this.italic);
                if (bl) {
                    this.x += f;
                    this.y += f;
                }

                if (this.bold) {
                    this.x += f;
                    if (bl) {
                        this.x -= f;
                        this.y -= f;
                    }

                    this.drawGlyph(c, this.italic);
                    this.x -= f;
                    if (bl) {
                        this.x += f;
                        this.y += f;
                    }

                    g++;
                }

                if (this.strikethrough) {
                    Tesselator tesselator = Tesselator.getInstance();
                    BufferBuilder bufferBuilder = tesselator.getBuffer();
                    GlStateManager.disableTexture();
                    bufferBuilder.begin(7, DefaultVertexFormat.POSITION);
                    bufferBuilder.vertex(this.x, this.y + this.fontHeight / 2, 0.0).nextVertex();
                    bufferBuilder.vertex(this.x + g, this.y + this.fontHeight / 2, 0.0).nextVertex();
                    bufferBuilder.vertex(this.x + g, this.y + this.fontHeight / 2 - 1.0F, 0.0).nextVertex();
                    bufferBuilder.vertex(this.x, this.y + this.fontHeight / 2 - 1.0F, 0.0).nextVertex();
                    tesselator.end();
                    GlStateManager.enableTexture();
                }

                if (this.underlined) {
                    Tesselator tesselator2 = Tesselator.getInstance();
                    BufferBuilder bufferBuilder2 = tesselator2.getBuffer();
                    GlStateManager.disableTexture();
                    bufferBuilder2.begin(7, DefaultVertexFormat.POSITION);
                    int n = this.underlined ? -1 : 0;
                    bufferBuilder2.vertex(this.x + n, this.y + this.fontHeight, 0.0).nextVertex();
                    bufferBuilder2.vertex(this.x + g, this.y + this.fontHeight, 0.0).nextVertex();
                    bufferBuilder2.vertex(this.x + g, this.y + this.fontHeight - 1.0F, 0.0).nextVertex();
                    bufferBuilder2.vertex(this.x + n, this.y + this.fontHeight - 1.0F, 0.0).nextVertex();
                    tesselator2.end();
                    GlStateManager.enableTexture();
                }

                this.x += (int)g;
            }
        }
    }

    private int drawLayerAligned(String text, int x, int y, int width, int color, boolean shadow) {
        if (this.bidirectional) {
            int i = this.getWidth(this.bidirectionalShaping(text));
            x = x + width - i;
        }

        return this.drawLayer(text, x, y, color, shadow);
    }

    private int drawLayer(String text, float x, float y, int color, boolean shadow) {
        if (text == null) {
            return 0;
        }

        if (this.bidirectional) {
            text = this.bidirectionalShaping(text);
        }

        if ((color & -67108864) == 0) {
            color |= -16777216;
        }

        if (shadow) {
            color = (color & 16579836) >> 2 | color & 0xFF000000;
        }

        this.r = (color >> 16 & 0xFF) / 255.0F;
        this.g = (color >> 8 & 0xFF) / 255.0F;
        this.b = (color & 0xFF) / 255.0F;
        this.a = (color >> 24 & 0xFF) / 255.0F;
        GlStateManager.color4f(this.r, this.g, this.b, this.a);
        this.x = x;
        this.y = y;
        this.drawLayer(text, shadow);
        return (int)this.x;
    }

    public int getWidth(String text) {
        if (text == null) {
            return 0;
        }

        int i = 0;
        boolean bl = false;

        for (int j = 0; j < text.length(); j++) {
            char c = text.charAt(j);
            int k = this.getWidth(c);
            if (k < 0 && j < text.length() - 1) {
                c = text.charAt(++j);
                if (c == 'l' || c == 'L') {
                    bl = true;
                } else if (c == 'r' || c == 'R') {
                    bl = false;
                }

                k = 0;
            }

            i += k;
            if (bl && k > 0) {
                i++;
            }
        }

        return i;
    }

    public int getWidth(char chr) {
        if (chr == 167) {
            return -1;
        }

        if (chr == ' ') {
            return 4;
        }

        int i = "ÀÁÂÈÊËÍÓÔÕÚßãõğİıŒœŞşŴŵžȇ\u0000\u0000\u0000\u0000\u0000\u0000\u0000 !\"#$%&'()*+,-./0123456789:;<=>?@ABCDEFGHIJKLMNOPQRSTUVWXYZ[\\]^_`abcdefghijklmnopqrstuvwxyz{|}~\u0000ÇüéâäàåçêëèïîìÄÅÉæÆôöòûùÿÖÜø£Ø×ƒáíóúñÑªº¿®¬½¼¡«»░▒▓│┤╡╢╖╕╣║╗╝╜╛┐└┴┬├─┼╞╟╚╔╩╦╠═╬╧╨╤╥╙╘╒╓╫╪┘┌█▄▌▐▀αβΓπΣσμτΦΘΩδ∞∅∈∩≡±≥≤⌠⌡÷≈°∙·√ⁿ²■\u0000"
            .indexOf(chr);
        if (chr > 0 && i != -1 && !this.unicode) {
            return this.characterWidths[i];
        }

        if (this.glyphSizes[chr] != 0) {
            int j = this.glyphSizes[chr] >>> 4;
            int k = this.glyphSizes[chr] & 15;
            if (k > 7) {
                k = 15;
                j = 0;
            }

            k++;
            return (k - j) / 2 + 1;
        } else {
            return 0;
        }
    }

    public String trim(String text, int width) {
        return this.trim(text, width, false);
    }

    public String trim(String text, int width, boolean inverse) {
        StringBuilder stringBuilder = new StringBuilder();
        int i = 0;
        int j = inverse ? text.length() - 1 : 0;
        int k = inverse ? -1 : 1;
        boolean bl = false;
        boolean bl2 = false;

        for (int l = j; l >= 0 && l < text.length() && i < width; l += k) {
            char c = text.charAt(l);
            int m = this.getWidth(c);
            if (bl) {
                bl = false;
                if (c == 'l' || c == 'L') {
                    bl2 = true;
                } else if (c == 'r' || c == 'R') {
                    bl2 = false;
                }
            } else if (m < 0) {
                bl = true;
            } else {
                i += m;
                if (bl2) {
                    i++;
                }
            }

            if (i > width) {
                break;
            }

            if (inverse) {
                stringBuilder.insert(0, c);
            } else {
                stringBuilder.append(c);
            }
        }

        return stringBuilder.toString();
    }

    private String removeTrailingLineBreaks(String text) {
        while (text != null && text.endsWith("\n")) {
            text = text.substring(0, text.length() - 1);
        }

        return text;
    }

    public void splitAndDraw(String text, int x, int y, int width, int color) {
        this.reset();
        this.color = color;
        text = this.removeTrailingLineBreaks(text);
        this.splitAndDrawLayers(text, x, y, width, false);
    }

    private void splitAndDrawLayers(String text, int x, int y, int width, boolean colored) {
        for (String string : this.split(text, width)) {
            this.drawLayerAligned(string, x, y, width, this.color, colored);
            y += this.fontHeight;
        }
    }

    public int splitAndGetHeight(String text, int width) {
        return this.fontHeight * this.split(text, width).size();
    }

    public void setUnicode(boolean unicode) {
        this.unicode = unicode;
    }

    public boolean getUnicode() {
        return this.unicode;
    }

    public void setBidirectional(boolean bidirectional) {
        this.bidirectional = bidirectional;
    }

    public List<String> split(String text, int width) {
        return Arrays.asList(this.insertLineBreaks(text, width).split("\n"));
    }

    String insertLineBreaks(String text, int width) {
        int i = this.indexAtWidth(text, width);
        if (text.length() <= i) {
            return text;
        }

        String string = text.substring(0, i);
        char c = text.charAt(i);
        boolean bl = c == ' ' || c == '\n';
        String string2 = isolateFormatting(string) + text.substring(i + (bl ? 1 : 0));
        return string + "\n" + this.insertLineBreaks(string2, width);
    }

    private int indexAtWidth(String text, int width) {
        int i = text.length();
        int j = 0;
        int k = 0;
        int l = -1;
        boolean bl = false;

        while (k < i) {
            char c = text.charAt(k);
            switch (c) {
                case '\n':
                    k--;
                    break;
                case ' ':
                    l = k;
                default:
                    j += this.getWidth(c);
                    if (bl) {
                        j++;
                    }
                    break;
                case '§':
                    if (k < i - 1) {
                        char d = text.charAt(++k);
                        if (d == 'l' || d == 'L') {
                            bl = true;
                        } else if (d == 'r' || d == 'R' || isColor(d)) {
                            bl = false;
                        }
                    }
            }

            if (c == '\n') {
                l = ++k;
                break;
            }

            if (j > width) {
                break;
            }

            k++;
        }

        return k != i && l != -1 && l < k ? l : k;
    }

    private static boolean isColor(char chr) {
        return chr >= '0' && chr <= '9' || chr >= 'a' && chr <= 'f' || chr >= 'A' && chr <= 'F';
    }

    private static boolean isFormatting(char chr) {
        return chr >= 'k' && chr <= 'o' || chr >= 'K' && chr <= 'O' || chr == 'r' || chr == 'R';
    }

    public static String isolateFormatting(String text) {
        String string = "";
        int i = -1;
        int j = text.length();

        while ((i = text.indexOf(167, i + 1)) != -1) {
            if (i < j - 1) {
                char c = text.charAt(i + 1);
                if (isColor(c)) {
                    string = "§" + c;
                } else if (isFormatting(c)) {
                    string = string + "§" + c;
                }
            }
        }

        return string;
    }

    public boolean isBidirectional() {
        return this.bidirectional;
    }

    public int getColor(char formatting) {
        return this.colors["0123456789abcdef".indexOf(formatting)];
    }
}
