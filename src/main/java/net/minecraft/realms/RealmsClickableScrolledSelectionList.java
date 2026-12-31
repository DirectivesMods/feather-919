package net.minecraft.realms;

public class RealmsClickableScrolledSelectionList {
    private final RealmsClickableScrolledSelectionListProxy proxy;

    public RealmsClickableScrolledSelectionList(int width, int height, int minY, int maxY, int entryHeight) {
        this.proxy = new RealmsClickableScrolledSelectionListProxy(this, width, height, minY, maxY, entryHeight);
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

    public void renderEntry(int index, int x, int y, int height, int mosueX, int museY) {
        this.renderEntry(index, x, y, height, Tezzelator.INSTANCE, mosueX, museY);
    }

    public int size() {
        return 0;
    }

    public void entrySelected(int index, boolean doubleClick, int mouseX, int mouseY) {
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

    public void m_89478448(int minY, int maxY, int headerHeight, float scrollAmount, int entryHeight) {
    }

    public void scroll(int amount) {
        this.proxy.scroll(amount);
    }

    public int getScrollAmount() {
        return this.proxy.getScrollAmount();
    }

    protected void m_04740973(int i, int j, int k, int l) {
    }

    public void m_21550757(int i, int j, int k, int l, int m) {
    }

    public void renderSelected(int index, int x, int y, Tezzelator tezzelator) {
    }

    public void setX(int minX) {
        this.proxy.setX(minX);
    }
}
