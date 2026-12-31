package net.minecraft.client.gui.screen.game;

import com.google.common.collect.Lists;
import java.util.List;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.network.packet.c2s.play.CommandSuggestionsC2SPacket;
import net.minecraft.text.LiteralText;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.HitResult;
import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

public class ChatScreen extends Screen {
    private static final Logger LOGGER = LogManager.getLogger();
    private String lastChatMessage = "";
    private int messageHistorySize = -1;
    private boolean commandSuggestionsValid;
    private boolean commandSuggestionsPending;
    private int currentCommandSuggestion;
    private List<String> commandSuggestions = Lists.newArrayList();
    protected TextFieldWidget chatField;
    private String initialChatText = "";

    public ChatScreen() {
    }

    public ChatScreen(String initialChatText) {
        this.initialChatText = initialChatText;
    }

    @Override
    public void init() {
        Keyboard.enableRepeatEvents(true);
        this.messageHistorySize = this.minecraft.gui.getChat().getRecentMessages().size();
        this.chatField = new TextFieldWidget(0, this.textRenderer, 4, this.height - 12, this.width - 4, 12);
        this.chatField.setMaxLength(100);
        this.chatField.setHasBorder(false);
        this.chatField.setFocused(true);
        this.chatField.setText(this.initialChatText);
        this.chatField.setFocusUnlocked(false);
    }

    @Override
    public void removed() {
        Keyboard.enableRepeatEvents(false);
        this.minecraft.gui.getChat().resetScroll();
    }

    @Override
    public void tick() {
        this.chatField.tick();
    }

    @Override
    protected void keyPressed(char chr, int key) {
        this.commandSuggestionsPending = false;
        if (key == 15) {
            this.useCommandSuggestion();
        } else {
            this.commandSuggestionsValid = false;
        }

        if (key == 1) {
            this.minecraft.openScreen(null);
        } else if (key == 28 || key == 156) {
            String string = this.chatField.getText().trim();
            if (string.length() > 0) {
                this.sendChatMessage(string);
            }

            this.minecraft.openScreen(null);
        } else if (key == 200) {
            this.goThroughHistory(-1);
        } else if (key == 208) {
            this.goThroughHistory(1);
        } else if (key == 201) {
            this.minecraft.gui.getChat().scroll(this.minecraft.gui.getChat().getVisibleLineCount() - 1);
        } else if (key == 209) {
            this.minecraft.gui.getChat().scroll(-this.minecraft.gui.getChat().getVisibleLineCount() + 1);
        } else {
            this.chatField.keyPressed(chr, key);
        }
    }

    @Override
    public void handleMouse() {
        super.handleMouse();
        int i = Mouse.getEventDWheel();
        if (i != 0) {
            if (i > 1) {
                i = 1;
            }

            if (i < -1) {
                i = -1;
            }

            if (!isShiftDown()) {
                i *= 7;
            }

            this.minecraft.gui.getChat().scroll(i);
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        if (button == 0) {
            Text text = this.minecraft.gui.getChat().getMessageAt(Mouse.getX(), Mouse.getY());
            if (this.handleClickEvent(text)) {
                return;
            }
        }

        this.chatField.mouseClicked(mouseX, mouseY, button);
        super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void insertText(String text, boolean replace) {
        if (replace) {
            this.chatField.setText(text);
        } else {
            this.chatField.write(text);
        }
    }

    public void useCommandSuggestion() {
        if (this.commandSuggestionsValid) {
            this.chatField.eraseCharacters(this.chatField.getWordSkipPosition(-1, this.chatField.getCursor(), false) - this.chatField.getCursor());
            if (this.currentCommandSuggestion >= this.commandSuggestions.size()) {
                this.currentCommandSuggestion = 0;
            }
        } else {
            int i = this.chatField.getWordSkipPosition(-1, this.chatField.getCursor(), false);
            this.commandSuggestions.clear();
            this.currentCommandSuggestion = 0;
            String string = this.chatField.getText().substring(i).toLowerCase();
            String string2 = this.chatField.getText().substring(0, this.chatField.getCursor());
            this.requestCommandSuggestions(string2, string);
            if (this.commandSuggestions.isEmpty()) {
                return;
            }

            this.commandSuggestionsValid = true;
            this.chatField.eraseCharacters(i - this.chatField.getCursor());
        }

        if (this.commandSuggestions.size() > 1) {
            StringBuilder stringBuilder = new StringBuilder();

            for (String string3 : this.commandSuggestions) {
                if (stringBuilder.length() > 0) {
                    stringBuilder.append(", ");
                }

                stringBuilder.append(string3);
            }

            this.minecraft.gui.getChat().addMessage(new LiteralText(stringBuilder.toString()), 1);
        }

        this.chatField.write(this.commandSuggestions.get(this.currentCommandSuggestion++));
    }

    private void requestCommandSuggestions(String command, String remainder) {
        if (command.length() >= 1) {
            BlockPos blockPos = null;
            if (this.minecraft.crosshairTarget != null && this.minecraft.crosshairTarget.type == HitResult.Type.BLOCK) {
                blockPos = this.minecraft.crosshairTarget.getPos();
            }

            this.minecraft.player.networkHandler.sendPacket(new CommandSuggestionsC2SPacket(command, blockPos));
            this.commandSuggestionsPending = true;
        }
    }

    public void goThroughHistory(int numberOfNewMessages) {
        int i = this.messageHistorySize + numberOfNewMessages;
        int j = this.minecraft.gui.getChat().getRecentMessages().size();
        i = MathHelper.clamp(i, 0, j);
        if (i != this.messageHistorySize) {
            if (i == j) {
                this.messageHistorySize = j;
                this.chatField.setText(this.lastChatMessage);
            } else {
                if (this.messageHistorySize == j) {
                    this.lastChatMessage = this.chatField.getText();
                }

                this.chatField.setText(this.minecraft.gui.getChat().getRecentMessages().get(i));
                this.messageHistorySize = i;
            }
        }
    }

    @Override
    public void render(int mouseX, int mouseY, float tickDelta) {
        fill(2, this.height - 14, this.width - 2, this.height - 2, Integer.MIN_VALUE);
        this.chatField.render();
        Text text = this.minecraft.gui.getChat().getMessageAt(Mouse.getX(), Mouse.getY());
        if (text != null && text.getStyle().getHoverEvent() != null) {
            this.renderTextHoverEffect(text, mouseX, mouseY);
        }

        super.render(mouseX, mouseY, tickDelta);
    }

    public void acceptCommandSuggestions(String[] suggestions) {
        if (this.commandSuggestionsPending) {
            this.commandSuggestionsValid = false;
            this.commandSuggestions.clear();

            for (String string : suggestions) {
                if (string.length() > 0) {
                    this.commandSuggestions.add(string);
                }
            }

            String string2 = this.chatField.getText().substring(this.chatField.getWordSkipPosition(-1, this.chatField.getCursor(), false));
            String string3 = StringUtils.getCommonPrefix(suggestions);
            if (string3.length() > 0 && !string2.equalsIgnoreCase(string3)) {
                this.chatField.eraseCharacters(this.chatField.getWordSkipPosition(-1, this.chatField.getCursor(), false) - this.chatField.getCursor());
                this.chatField.write(string3);
            } else if (this.commandSuggestions.size() > 0) {
                this.commandSuggestionsValid = true;
                this.useCommandSuggestion();
            }
        }
    }

    @Override
    public boolean shouldPauseGame() {
        return false;
    }
}
