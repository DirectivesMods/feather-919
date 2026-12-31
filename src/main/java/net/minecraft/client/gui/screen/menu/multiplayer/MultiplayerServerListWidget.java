package net.minecraft.client.gui.screen.menu.multiplayer;

import com.google.common.collect.Lists;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.widget.EntryListWidget;
import net.minecraft.client.gui.widget.ServerListEntryWidget;
import net.minecraft.client.network.LanServerQueryManager;
import net.minecraft.client.options.ServerList;

public class MultiplayerServerListWidget extends EntryListWidget {
    private final MultiplayerScreen parent;
    private final List<ServerListEntryWidget> servers = Lists.newArrayList();
    private final List<net.minecraft.client.gui.widget.LanServerEntry> lanServers = Lists.newArrayList();
    private final EntryListWidget.Entry scanningWidget = new LanServerEntry();
    private int currentServerIndex = -1;

    public MultiplayerServerListWidget(MultiplayerScreen parent, Minecraft minecraft, int x, int y, int yStart, int yEnd, int entryHeight) {
        super(minecraft, x, y, yStart, yEnd, entryHeight);
        this.parent = parent;
    }

    @Override
    public EntryListWidget.Entry getEntry(int index) {
        if (index < this.servers.size()) {
            return this.servers.get(index);
        }

        index -= this.servers.size();
        return index == 0 ? this.scanningWidget : this.lanServers.get(--index);
    }

    @Override
    protected int size() {
        return this.servers.size() + 1 + this.lanServers.size();
    }

    public void setCurrentServerIndex(int index) {
        this.currentServerIndex = index;
    }

    @Override
    protected boolean isEntrySelected(int index) {
        return index == this.currentServerIndex;
    }

    public int getCurrentServerIndex() {
        return this.currentServerIndex;
    }

    public void setServers(ServerList servers) {
        this.servers.clear();

        for (int i = 0; i < servers.size(); i++) {
            this.servers.add(new ServerListEntryWidget(this.parent, servers.get(i)));
        }
    }

    public void setLanServers(List<LanServerQueryManager.LanServer> lanServers) {
        this.lanServers.clear();

        for (LanServerQueryManager.LanServer lanServer : lanServers) {
            this.lanServers.add(new net.minecraft.client.gui.widget.LanServerEntry(this.parent, lanServer));
        }
    }

    @Override
    protected int getScrollbarPosition() {
        return super.getScrollbarPosition() + 30;
    }

    @Override
    public int getRowWidth() {
        return super.getRowWidth() + 85;
    }
}
