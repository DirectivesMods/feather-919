package net.minecraft.realms;

import com.mojang.util.UUIDTypeAdapter;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.living.player.ClientPlayerEntity;
import net.minecraft.client.gui.GuiElement;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.client.resource.skin.DefaultSkinUtils;
import net.minecraft.item.ItemStack;
import net.minecraft.resource.Identifier;

public class RealmsScreen {
    public static final int f_80720757 = 8;
    public static final int f_52500820 = 8;
    public static final int f_66469893 = 8;
    public static final int f_70125551 = 8;
    public static final int f_81669858 = 40;
    public static final int f_14674525 = 8;
    public static final int f_34417974 = 8;
    public static final int f_59588174 = 8;
    public static final int f_00426880 = 64;
    public static final int f_50815646 = 64;
    protected Minecraft f_17113912;
    public int f_73900211;
    public int f_88236273;
    private RealmsScreenProxy proxy = new RealmsScreenProxy(this);

    public RealmsScreenProxy getWrapped() {
        return this.proxy;
    }

    public void init() {
    }

    public void init(Minecraft minecraft, int width, int height) {
    }

    public void drawCenteredString(String text, int x, int y, int color) {
        this.proxy.drawCenteredString(text, x, y, color);
    }

    public void drawString(String text, int x, int y, int color) {
        this.drawString(text, x, y, color, true);
    }

    public void drawString(String string, int i, int j, int k, boolean bl) {
        this.proxy.drawString(string, i, j, k, false);
    }

    public void drawTexture(int x, int y, int u, int v, int width, int height) {
        this.proxy.drawTexture(x, y, u, v, width, height);
    }

    public static void drawtexture(int x, int y, float u, float v, int textureWidth, int textureHeight, int width, int height, float scaleU, float scaleV) {
        GuiElement.drawTexture(x, y, u, v, textureWidth, textureHeight, width, height, scaleU, scaleV);
    }

    public static void drawtexture(int x, int y, float u, float v, int width, int height, float scaleU, float scaleV) {
        GuiElement.drawTexture(x, y, u, v, width, height, scaleU, scaleV);
    }

    public void fillGradient(int x1, int y1, int x2, int y2, int color1, int color2) {
        this.proxy.fillGradient(x1, y1, x2, y2, color1, color2);
    }

    public void renderBackground() {
        this.proxy.renderBackground();
    }

    public boolean shouldPauseGame() {
        return this.proxy.shouldPauseGame();
    }

    public void renderBackground(int offset) {
        this.proxy.renderBackground(offset);
    }

    public void render(int mouseX, int mouseY, float tickDelta) {
        for (int i = 0; i < this.proxy.getButtons().size(); i++) {
            this.proxy.getButtons().get(i).render(mouseX, mouseY);
        }
    }

    public void renderTooltip(ItemStack itemStack, int mouseX, int mouseY) {
        this.proxy.renderTooltip(itemStack, mouseX, mouseY);
    }

    public void renderTooltip(String text, int mouseX, int mouseY) {
        this.proxy.renderTooltip(text, mouseX, mouseY);
    }

    public void renderTooltip(List<String> text, int mouseX, int mouseY) {
        this.proxy.renderTooltip(text, mouseX, mouseY);
    }

    public static void bindPlayerSkin(String uuid, String username) {
        Identifier identifier = ClientPlayerEntity.getSkinTextureLocation(username);
        if (identifier == null) {
            identifier = DefaultSkinUtils.getDefaultSkin(UUIDTypeAdapter.fromString(uuid));
        }

        ClientPlayerEntity.loadSkinTexture(identifier, username);
        Minecraft.getInstance().getTextureManager().bind(identifier);
    }

    public static void bindTexture(String id) {
        Identifier identifier = new Identifier(id);
        Minecraft.getInstance().getTextureManager().bind(identifier);
    }

    public void tick() {
    }

    public int getWidth() {
        return this.proxy.width;
    }

    public int getHeight() {
        return this.proxy.height;
    }

    public int getFontHeight() {
        return this.proxy.getFontHeight();
    }

    public int getStringWidth(String s) {
        return this.proxy.getStringWidth(s);
    }

    public void drawWithShadow(String s, int x, int y, int color) {
        this.proxy.drawWithShadow(s, x, y, color);
    }

    public List<String> wrapLines(String s, int width) {
        return this.proxy.wrapLines(s, width);
    }

    public void buttonClicked(RealmsButton button) {
    }

    public static RealmsButton newButton(int id, int x, int y, String message) {
        return new RealmsButton(id, x, y, message);
    }

    public static RealmsButton newButton(int id, int x, int y, int width, int height, String message) {
        return new RealmsButton(id, x, y, width, height, message);
    }

    public void clear() {
        this.proxy.clear();
    }

    public void addButton(RealmsButton button) {
        this.proxy.addButton(button);
    }

    public List<RealmsButton> getButtons() {
        return this.proxy.getButtons();
    }

    public void removeButton(RealmsButton button) {
        this.proxy.removeButton(button);
    }

    public RealmsEditBox newEditBox(int id, int x, int y, int width, int height) {
        return new RealmsEditBox(id, x, y, width, height);
    }

    public void mouseClicked(int mouseX, int mouseY, int button) {
    }

    public void handleMouse() {
    }

    public void handleKeyboard() {
    }

    public void mouseReleased(int mouseX, int mouseY, int button) {
    }

    public void mouseDragged(int mouseX, int mouseY, int button, long duration) {
    }

    public void keyPressed(char chr, int code) {
    }

    public void confirmResult(boolean result, int id) {
    }

    public static String translate(String key) {
        return I18n.translate(key);
    }

    public static String translate(String key, Object... args) {
        return I18n.translate(key, args);
    }

    public RealmsAnvilLevelStorageSource newLevelStorageSource() {
        return new RealmsAnvilLevelStorageSource(Minecraft.getInstance().getWorldStorageSource());
    }

    public void removed() {
    }
}
