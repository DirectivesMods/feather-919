package net.minecraft.realms;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.widget.TextFieldWidget;

public class RealmsEditBox {
    private final TextFieldWidget proxy;

    public RealmsEditBox(int id, int x, int y, int width, int height) {
        this.proxy = new TextFieldWidget(id, Minecraft.getInstance().textRenderer, x, y, width, height);
    }

    public String getText() {
        return this.proxy.getText();
    }

    public void tick() {
        this.proxy.tick();
    }

    public void setFocused(boolean focused) {
        this.proxy.setFocused(focused);
    }

    public void setText(String text) {
        this.proxy.setText(text);
    }

    public void keyPressed(char chr, int code) {
        this.proxy.keyPressed(chr, code);
    }

    public boolean isFocused() {
        return this.proxy.isFocused();
    }

    public void mouseClicked(int mouseX, int mouseY, int button) {
        this.proxy.mouseClicked(mouseX, mouseY, button);
    }

    public void render() {
        this.proxy.render();
    }

    public void setMaxLength(int maximumLength) {
        this.proxy.setMaxLength(maximumLength);
    }

    public void setEditable(boolean editable) {
        this.proxy.setEditable(editable);
    }
}
