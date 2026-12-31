package net.minecraft.client.gui.screen.menu.world;

import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.ConfirmScreen;
import net.minecraft.client.gui.screen.ConfirmationListener;
import net.minecraft.client.gui.screen.FatalErrorScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ListWidget;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.text.Formatting;
import net.minecraft.world.WorldData;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.storage.WorldSaveInfo;
import net.minecraft.world.storage.WorldStorage;
import net.minecraft.world.storage.WorldStorageSource;
import net.minecraft.world.storage.exception.WorldStorageException;
import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class SelectWorldScreen extends Screen implements ConfirmationListener {
    private static final Logger LOGGER = LogManager.getLogger();
    private final DateFormat dateFormat = new SimpleDateFormat();
    protected Screen parent;
    protected String title = "Select world";
    private boolean selected;
    private int selectedWorldId;
    private List<WorldSaveInfo> saves;
    private SelectWorldScreen.WorldListWidget worldList;
    private String worldText;
    private String conversionText;
    private String[] gameModeTexts = new String[4];
    private boolean isInChildScreen;
    private ButtonWidget deleteWorldButton;
    private ButtonWidget playSelectedWorldButton;
    private ButtonWidget renameWorldButton;
    private ButtonWidget recreateWorldButton;

    public SelectWorldScreen(Screen parent) {
        this.parent = parent;
    }

    @Override
    public void init() {
        this.title = I18n.translate("selectWorld.title");

        try {
            this.getSaves();
        } catch (WorldStorageException worldStorageException) {
            LOGGER.error("Couldn't load level list", worldStorageException);
            this.minecraft.openScreen(new FatalErrorScreen("Unable to load worlds", worldStorageException.getMessage()));
            return;
        }

        this.worldText = I18n.translate("selectWorld.world");
        this.conversionText = I18n.translate("selectWorld.conversion");
        this.gameModeTexts[WorldSettings.GameMode.SURVIVAL.getId()] = I18n.translate("gameMode.survival");
        this.gameModeTexts[WorldSettings.GameMode.CREATIVE.getId()] = I18n.translate("gameMode.creative");
        this.gameModeTexts[WorldSettings.GameMode.ADVENTURE.getId()] = I18n.translate("gameMode.adventure");
        this.gameModeTexts[WorldSettings.GameMode.SPECTATOR.getId()] = I18n.translate("gameMode.spectator");
        this.worldList = new SelectWorldScreen.WorldListWidget(this.minecraft);
        this.worldList.setScrollButtonIds(4, 5);
        this.addButtons();
    }

    @Override
    public void handleMouse() {
        super.handleMouse();
        this.worldList.handleMouse();
    }

    private void getSaves() throws WorldStorageException {
        WorldStorageSource worldStorageSource = this.minecraft.getWorldStorageSource();
        this.saves = worldStorageSource.getAll();
        Collections.sort(this.saves);
        this.selectedWorldId = -1;
    }

    protected String getSaveFileName(int index) {
        return this.saves.get(index).getSaveName();
    }

    protected String getWorldName(int index) {
        String string = this.saves.get(index).getName();
        if (StringUtils.isEmpty(string)) {
            string = I18n.translate("selectWorld.world") + " " + (index + 1);
        }

        return string;
    }

    public void addButtons() {
        this.buttons
            .add(this.playSelectedWorldButton = new ButtonWidget(1, this.width / 2 - 154, this.height - 52, 150, 20, I18n.translate("selectWorld.select")));
        this.buttons.add(new ButtonWidget(3, this.width / 2 + 4, this.height - 52, 150, 20, I18n.translate("selectWorld.create")));
        this.buttons.add(this.renameWorldButton = new ButtonWidget(6, this.width / 2 - 154, this.height - 28, 72, 20, I18n.translate("selectWorld.rename")));
        this.buttons.add(this.deleteWorldButton = new ButtonWidget(2, this.width / 2 - 76, this.height - 28, 72, 20, I18n.translate("selectWorld.delete")));
        this.buttons.add(this.recreateWorldButton = new ButtonWidget(7, this.width / 2 + 4, this.height - 28, 72, 20, I18n.translate("selectWorld.recreate")));
        this.buttons.add(new ButtonWidget(0, this.width / 2 + 82, this.height - 28, 72, 20, I18n.translate("gui.cancel")));
        this.playSelectedWorldButton.active = false;
        this.deleteWorldButton.active = false;
        this.renameWorldButton.active = false;
        this.recreateWorldButton.active = false;
    }

    @Override
    protected void buttonClicked(ButtonWidget button) {
        if (button.active) {
            if (button.id == 2) {
                String string = this.getWorldName(this.selectedWorldId);
                if (string != null) {
                    this.isInChildScreen = true;
                    ConfirmScreen confirmScreen = getDeleteWarningPrompt(this, string, this.selectedWorldId);
                    this.minecraft.openScreen(confirmScreen);
                }
            } else if (button.id == 1) {
                this.selectWorld(this.selectedWorldId);
            } else if (button.id == 3) {
                this.minecraft.openScreen(new CreateWorldScreen(this));
            } else if (button.id == 6) {
                this.minecraft.openScreen(new EditWorldScreen(this, this.getSaveFileName(this.selectedWorldId)));
            } else if (button.id == 0) {
                this.minecraft.openScreen(this.parent);
            } else if (button.id == 7) {
                CreateWorldScreen createWorldScreen = new CreateWorldScreen(this);
                WorldStorage worldStorage = this.minecraft.getWorldStorageSource().get(this.getSaveFileName(this.selectedWorldId), false);
                WorldData worldData = worldStorage.loadData();
                worldStorage.forceSave();
                createWorldScreen.copyWorld(worldData);
                this.minecraft.openScreen(createWorldScreen);
            } else {
                this.worldList.buttonClicked(button);
            }
        }
    }

    public void selectWorld(int id) {
        this.minecraft.openScreen(null);
        if (!this.selected) {
            this.selected = true;
            String string = this.getSaveFileName(id);
            if (string == null) {
                string = "World" + id;
            }

            String string2 = this.getWorldName(id);
            if (string2 == null) {
                string2 = "World" + id;
            }

            if (this.minecraft.getWorldStorageSource().exists(string)) {
                this.minecraft.startGame(string, string2, null);
            }
        }
    }

    @Override
    public void confirmResult(boolean result, int id) {
        if (this.isInChildScreen) {
            this.isInChildScreen = false;
            if (result) {
                WorldStorageSource worldStorageSource = this.minecraft.getWorldStorageSource();
                worldStorageSource.flush();
                worldStorageSource.delete(this.getSaveFileName(id));

                try {
                    this.getSaves();
                } catch (WorldStorageException worldStorageException) {
                    LOGGER.error("Couldn't load level list", worldStorageException);
                }
            }

            this.minecraft.openScreen(this);
        }
    }

    @Override
    public void render(int mouseX, int mouseY, float tickDelta) {
        this.worldList.render(mouseX, mouseY, tickDelta);
        this.drawCenteredString(this.textRenderer, this.title, this.width / 2, 20, 16777215);
        super.render(mouseX, mouseY, tickDelta);
    }

    public static ConfirmScreen getDeleteWarningPrompt(ConfirmationListener screen, String worldName, int id) {
        String string = I18n.translate("selectWorld.deleteQuestion");
        String string2 = "'" + worldName + "' " + I18n.translate("selectWorld.deleteWarning");
        String string3 = I18n.translate("selectWorld.deleteButton");
        String string4 = I18n.translate("gui.cancel");
        return new ConfirmScreen(screen, string, string2, string3, string4, id);
    }

    class WorldListWidget extends ListWidget {
        public WorldListWidget(Minecraft minecraft) {
            super(minecraft, SelectWorldScreen.this.width, SelectWorldScreen.this.height, 32, SelectWorldScreen.this.height - 64, 36);
        }

        @Override
        protected int size() {
            return SelectWorldScreen.this.saves.size();
        }

        @Override
        protected void entryClicked(int index, boolean doubleClick, int mouseX, int mouseY) {
            SelectWorldScreen.this.selectedWorldId = index;
            boolean bl = SelectWorldScreen.this.selectedWorldId >= 0 && SelectWorldScreen.this.selectedWorldId < this.size();
            SelectWorldScreen.this.playSelectedWorldButton.active = bl;
            SelectWorldScreen.this.deleteWorldButton.active = bl;
            SelectWorldScreen.this.renameWorldButton.active = bl;
            SelectWorldScreen.this.recreateWorldButton.active = bl;
            if (doubleClick && bl) {
                SelectWorldScreen.this.selectWorld(index);
            }
        }

        @Override
        protected boolean isEntrySelected(int index) {
            return index == SelectWorldScreen.this.selectedWorldId;
        }

        @Override
        protected int getHeight() {
            return SelectWorldScreen.this.saves.size() * 36;
        }

        @Override
        protected void renderBackground() {
            SelectWorldScreen.this.renderBackground();
        }

        @Override
        protected void renderEntry(int index, int x, int y, int rowHeight, int mouseX, int mouseY) {
            WorldSaveInfo worldSaveInfo = SelectWorldScreen.this.saves.get(index);
            String string = worldSaveInfo.getName();
            if (StringUtils.isEmpty(string)) {
                string = SelectWorldScreen.this.worldText + " " + (index + 1);
            }

            String string2 = worldSaveInfo.getSaveName();
            string2 = string2 + " (" + SelectWorldScreen.this.dateFormat.format(new Date(worldSaveInfo.getLastPlayed()));
            string2 = string2 + ")";
            String string3 = "";
            if (worldSaveInfo.isSameVersion()) {
                string3 = SelectWorldScreen.this.conversionText + " " + string3;
            } else {
                string3 = SelectWorldScreen.this.gameModeTexts[worldSaveInfo.getGameMode().getId()];
                if (worldSaveInfo.isHardcore()) {
                    string3 = Formatting.DARK_RED + I18n.translate("gameMode.hardcore") + Formatting.RESET;
                }

                if (worldSaveInfo.areCheatsEnabled()) {
                    string3 = string3 + ", " + I18n.translate("selectWorld.cheats");
                }
            }

            SelectWorldScreen.this.drawString(SelectWorldScreen.this.textRenderer, string, x + 2, y + 1, 16777215);
            SelectWorldScreen.this.drawString(SelectWorldScreen.this.textRenderer, string2, x + 2, y + 12, 8421504);
            SelectWorldScreen.this.drawString(SelectWorldScreen.this.textRenderer, string3, x + 2, y + 12 + 10, 8421504);
        }
    }
}
