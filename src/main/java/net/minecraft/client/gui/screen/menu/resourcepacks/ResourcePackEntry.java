package net.minecraft.client.gui.screen.menu.resourcepacks;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiElement;
import net.minecraft.client.gui.screen.ConfirmScreen;
import net.minecraft.client.gui.screen.ConfirmationListener;
import net.minecraft.client.gui.widget.EntryListWidget;
import net.minecraft.client.render.platform.GlStateManager;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.resource.Identifier;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableText;

public abstract class ResourcePackEntry implements EntryListWidget.Entry {
    private static final Identifier RESOURCE_PACKS_LOCATION = new Identifier("textures/gui/resource_packs.png");
    private static final Text INCOMPATIBLE_GENERIC = new TranslatableText("resourcePack.incompatible");
    private static final Text INCOMPATIBLE_TOO_OLD = new TranslatableText("resourcePack.incompatible.old");
    private static final Text INCOMPATIBLE_TOO_NEW = new TranslatableText("resourcePack.incompatible.new");
    protected final Minecraft minecraft;
    protected final ResourcePacksScreen parent;

    public ResourcePackEntry(ResourcePacksScreen parent) {
        this.parent = parent;
        this.minecraft = Minecraft.getInstance();
    }

    @Override
    public void render(int index, int x, int y, int width, int height, int mouseX, int mouseY, boolean hovered) {
        int i = this.getFormat();
        if (i != 1) {
            GlStateManager.color4f(1.0F, 1.0F, 1.0F, 1.0F);
            GuiElement.fill(x - 1, y - 1, x + width - 9, y + height + 1, -8978432);
        }

        this.bindIcon();
        GlStateManager.color4f(1.0F, 1.0F, 1.0F, 1.0F);
        GuiElement.drawTexture(x, y, 0.0F, 0.0F, 32, 32, 32.0F, 32.0F);
        String string = this.getName();
        String string2 = this.getDescription();
        if ((this.minecraft.options.touchscreen || hovered) && this.canMove()) {
            this.minecraft.getTextureManager().bind(RESOURCE_PACKS_LOCATION);
            GuiElement.fill(x, y, x + 32, y + 32, -1601138544);
            GlStateManager.color4f(1.0F, 1.0F, 1.0F, 1.0F);
            int j = mouseX - x;
            int k = mouseY - y;
            if (i < 1) {
                string = INCOMPATIBLE_GENERIC.buildFormattedString();
                string2 = INCOMPATIBLE_TOO_OLD.buildFormattedString();
            } else if (i > 1) {
                string = INCOMPATIBLE_GENERIC.buildFormattedString();
                string2 = INCOMPATIBLE_TOO_NEW.buildFormattedString();
            }

            if (this.canMoveRight()) {
                if (j < 32) {
                    GuiElement.drawTexture(x, y, 0.0F, 32.0F, 32, 32, 256.0F, 256.0F);
                } else {
                    GuiElement.drawTexture(x, y, 0.0F, 0.0F, 32, 32, 256.0F, 256.0F);
                }
            } else {
                if (this.canMoveLeft()) {
                    if (j < 16) {
                        GuiElement.drawTexture(x, y, 32.0F, 32.0F, 32, 32, 256.0F, 256.0F);
                    } else {
                        GuiElement.drawTexture(x, y, 32.0F, 0.0F, 32, 32, 256.0F, 256.0F);
                    }
                }

                if (this.canMoveUp()) {
                    if (j < 32 && j > 16 && k < 16) {
                        GuiElement.drawTexture(x, y, 96.0F, 32.0F, 32, 32, 256.0F, 256.0F);
                    } else {
                        GuiElement.drawTexture(x, y, 96.0F, 0.0F, 32, 32, 256.0F, 256.0F);
                    }
                }

                if (this.canMoveDown()) {
                    if (j < 32 && j > 16 && k > 16) {
                        GuiElement.drawTexture(x, y, 64.0F, 32.0F, 32, 32, 256.0F, 256.0F);
                    } else {
                        GuiElement.drawTexture(x, y, 64.0F, 0.0F, 32, 32, 256.0F, 256.0F);
                    }
                }
            }
        }

        int l = this.minecraft.textRenderer.getWidth(string);
        if (l > 157) {
            string = this.minecraft.textRenderer.trim(string, 157 - this.minecraft.textRenderer.getWidth("...")) + "...";
        }

        this.minecraft.textRenderer.drawWithShadow(string, x + 32 + 2, y + 1, 16777215);
        List<String> list = this.minecraft.textRenderer.split(string2, 157);

        for (int m = 0; m < 2 && m < list.size(); m++) {
            this.minecraft.textRenderer.drawWithShadow(list.get(m), x + 32 + 2, y + 12 + 10 * m, 8421504);
        }
    }

    protected abstract int getFormat();

    protected abstract String getDescription();

    protected abstract String getName();

    protected abstract void bindIcon();

    protected boolean canMove() {
        return true;
    }

    protected boolean canMoveRight() {
        return !this.parent.isSelected(this);
    }

    protected boolean canMoveLeft() {
        return this.parent.isSelected(this);
    }

    protected boolean canMoveUp() {
        List<ResourcePackEntry> list = this.parent.getSiblingPacks(this);
        int i = list.indexOf(this);
        return i > 0 && list.get(i - 1).canMove();
    }

    protected boolean canMoveDown() {
        List<ResourcePackEntry> list = this.parent.getSiblingPacks(this);
        int i = list.indexOf(this);
        return i >= 0 && i < list.size() - 1 && list.get(i + 1).canMove();
    }

    @Override
    public boolean mouseClicked(int index, int mouseX, int mouseY, int button, int entryMouseX, int entryMouseY) {
        if (this.canMove() && entryMouseX <= 32) {
            if (this.canMoveRight()) {
                this.parent.setChanged();
                int i = this.getFormat();
                if (i != 1) {
                    String string = I18n.translate("resourcePack.incompatible.confirm.title");
                    String string2 = I18n.translate("resourcePack.incompatible.confirm." + (i > 1 ? "new" : "old"));
                    this.minecraft.openScreen(new ConfirmScreen(new ConfirmationListener() {
                        @Override
                        public void confirmResult(boolean result, int id) {
                            List<ResourcePackEntry> list = ResourcePackEntry.this.parent.getSiblingPacks(ResourcePackEntry.this);
                            ResourcePackEntry.this.minecraft.openScreen(ResourcePackEntry.this.parent);
                            if (result) {
                                list.remove(ResourcePackEntry.this);
                                ResourcePackEntry.this.parent.getSelectedPacks().add(0, ResourcePackEntry.this);
                            }
                        }
                    }, string, string2, 0));
                } else {
                    this.parent.getSiblingPacks(this).remove(this);
                    this.parent.getSelectedPacks().add(0, this);
                }

                return true;
            }

            if (entryMouseX < 16 && this.canMoveLeft()) {
                this.parent.getSiblingPacks(this).remove(this);
                this.parent.getAvailablePacks().add(0, this);
                this.parent.setChanged();
                return true;
            }

            if (entryMouseX > 16 && entryMouseY < 16 && this.canMoveUp()) {
                List<ResourcePackEntry> list = this.parent.getSiblingPacks(this);
                int j = list.indexOf(this);
                list.remove(this);
                list.add(j - 1, this);
                this.parent.setChanged();
                return true;
            }

            if (entryMouseX > 16 && entryMouseY > 16 && this.canMoveDown()) {
                List<ResourcePackEntry> list2 = this.parent.getSiblingPacks(this);
                int k = list2.indexOf(this);
                list2.remove(this);
                list2.add(k + 1, this);
                this.parent.setChanged();
                return true;
            }
        }

        return false;
    }

    @Override
    public void renderOutOfBounds(int index, int x, int y) {
    }

    @Override
    public void mouseReleased(int index, int mouseX, int mouseY, int button, int entryMouseX, int entryMouseY) {
    }
}
