package net.minecraft.realms;

public class RealmsSimpleScrolledSelectionList {
    private final RealmsSimpleScrolledSelectionListProxy proxy;

    public RealmsSimpleScrolledSelectionList(int width, int height, int minY, int maxY, int entryHeight) {
        this.proxy = new RealmsSimpleScrolledSelectionListProxy(this, width, height, minY, maxY, entryHeight);
    }

    public void render(int mouseX, int mouseY, float tickDelta) {
        this.proxy.render(mouseX, mouseY, tickDelta);
    }

    public int getWidth() {
        return this.proxy.getWidth();
    }

    public int getMouseY() {
        return this.proxy.getMouseY();
    }

    public int getMouseX() {
        return this.proxy.getMouseX();
    }

    protected void renderEntry(int index, int x, int y, int height, Tezzelator tezzelator, int mouseX, int mouseY) {
    }

    public void renderEntry(int index, int x, int y, int height, int mouseX, int mouseY) {
        this.renderEntry(index, x, y, height, Tezzelator.INSTANCE, mouseX, mouseY);
    }

    public int size() {
        return 0;
    }

    public void entryClicked(int index, boolean doubleClicked, int mouseX, int mouseY) {
    }

    public boolean isEntrySelected(int index) {
        return false;
    }

    public void renderBackground() {
    }

    public int getHeight() {
        return 0;
    }

    public int getScrollbarPosition() {
        return this.proxy.getWidth() / 2 + 124;
    }

    public void handleMouse() {
        this.proxy.handleMouse();
    }

    public void scroll(int amount) {
        this.proxy.scroll(amount);
    }

    public int getScrollAmount() {
        return this.proxy.getScrollAmount();
    }

    protected void m_09523564(int i, int j, int k, int l) {
    }
}
