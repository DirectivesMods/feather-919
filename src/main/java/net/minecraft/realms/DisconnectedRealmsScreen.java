package net.minecraft.realms;

import java.util.List;
import net.minecraft.text.Text;

public class DisconnectedRealmsScreen extends RealmsScreen {
    private String title;
    private Text rawMessage;
    private List<String> message;
    private final RealmsScreen parent;
    private int messageHeight;

    public DisconnectedRealmsScreen(RealmsScreen parent, String title, Text message) {
        this.parent = parent;
        this.title = translate(title);
        this.rawMessage = message;
    }

    @Override
    public void init() {
        Realms.setConnectedToRealms(false);
        this.clear();
        this.message = this.wrapLines(this.rawMessage.buildFormattedString(), this.getWidth() - 50);
        this.messageHeight = this.message.size() * this.getFontHeight();
        this.addButton(newButton(0, this.getWidth() / 2 - 100, this.getHeight() / 2 + this.messageHeight / 2 + this.getFontHeight(), translate("gui.back")));
    }

    @Override
    public void keyPressed(char c, int i) {
        if (i == 1) {
            Realms.setScreen(this.parent);
        }
    }

    @Override
    public void buttonClicked(RealmsButton realmsButton) {
        if (realmsButton.getId() == 0) {
            Realms.setScreen(this.parent);
        }
    }

    @Override
    public void render(int i, int j, float f) {
        this.renderBackground();
        this.drawCenteredString(this.title, this.getWidth() / 2, this.getHeight() / 2 - this.messageHeight / 2 - this.getFontHeight() * 2, 11184810);
        int k = this.getHeight() / 2 - this.messageHeight / 2;
        if (this.message != null) {
            for (String string : this.message) {
                this.drawCenteredString(string, this.getWidth() / 2, k, 16777215);
                k += this.getFontHeight();
            }
        }

        super.render(i, j, f);
    }
}
