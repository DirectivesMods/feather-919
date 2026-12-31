package net.minecraft.client.resource.pack;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.Lists;
import com.google.common.hash.Hashing;
import com.google.common.io.Files;
import com.google.common.util.concurrent.FutureCallback;
import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.common.util.concurrent.SettableFuture;
import java.awt.image.BufferedImage;
import java.io.Closeable;
import java.io.File;
import java.io.FileFilter;
import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.locks.ReentrantLock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.ProgressScreen;
import net.minecraft.client.options.GameOptions;
import net.minecraft.client.render.texture.DynamicTexture;
import net.minecraft.client.render.texture.TextureManager;
import net.minecraft.client.resource.metadata.ResourceMetadataSerializers;
import net.minecraft.client.resource.metadata.ResourcePackMetadata;
import net.minecraft.resource.Identifier;
import net.minecraft.text.Formatting;
import net.minecraft.util.HttpUtil;
import org.apache.commons.io.FileUtils;
import org.apache.commons.io.IOUtils;
import org.apache.commons.io.comparator.LastModifiedFileComparator;
import org.apache.commons.io.filefilter.TrueFileFilter;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class ResourcePacks {
    private static final Logger LOGGER = LogManager.getLogger();
    private static final FileFilter FILE_FILTER = new FileFilter() {
        @Override
        public boolean accept(File file) {
            boolean bl = file.isFile() && file.getName().endsWith(".zip");
            boolean bl2 = file.isDirectory() && new File(file, "pack.mcmeta").isFile();
            return bl || bl2;
        }
    };
    private final File directory;
    public final ResourcePack defaultPack;
    private final File serverPackDirectory;
    public final ResourceMetadataSerializers metadataSerializers;
    private ResourcePack serverPack;
    private final ReentrantLock lock = new ReentrantLock();
    private ListenableFuture<Object> serverPackFuture;
    private List<ResourcePacks.UnopenedPack> availablePacks = Lists.newArrayList();
    private List<ResourcePacks.UnopenedPack> selectedPacks = Lists.newArrayList();

    public ResourcePacks(File dir, File serverPackDir, ResourcePack defaultPack, ResourceMetadataSerializers metadataSerializers, GameOptions options) {
        this.directory = dir;
        this.serverPackDirectory = serverPackDir;
        this.defaultPack = defaultPack;
        this.metadataSerializers = metadataSerializers;
        this.mkdirs();
        this.reload();
        Iterator<String> iterator = options.resourcePacks.iterator();

        while (iterator.hasNext()) {
            String string = iterator.next();

            for (ResourcePacks.UnopenedPack unopenedPack : this.availablePacks) {
                if (unopenedPack.getName().equals(string)) {
                    if (unopenedPack.getFormat() == 1 || options.incompatibleResourcePacks.contains(unopenedPack.getName())) {
                        this.selectedPacks.add(unopenedPack);
                        break;
                    }

                    iterator.remove();
                    LOGGER.warn("Removed selected resource pack {} because it's no longer compatible", new Object[]{unopenedPack.getName()});
                }
            }
        }
    }

    private void mkdirs() {
        if (this.directory.exists()) {
            if (!this.directory.isDirectory() && (!this.directory.delete() || !this.directory.mkdirs())) {
                LOGGER.warn("Unable to recreate resourcepack folder, it exists but is not a directory: " + this.directory);
            }
        } else if (!this.directory.mkdirs()) {
            LOGGER.warn("Unable to create resourcepack folder: " + this.directory);
        }
    }

    private List<File> discoverAvailablePacks() {
        return this.directory.isDirectory() ? Arrays.asList(this.directory.listFiles(FILE_FILTER)) : Collections.emptyList();
    }

    public void reload() {
        List<ResourcePacks.UnopenedPack> list = Lists.newArrayList();

        for (File file : this.discoverAvailablePacks()) {
            ResourcePacks.UnopenedPack unopenedPack = new ResourcePacks.UnopenedPack(file);
            if (!this.availablePacks.contains(unopenedPack)) {
                try {
                    unopenedPack.load();
                    list.add(unopenedPack);
                } catch (Exception exception) {
                    list.remove(unopenedPack);
                }
            } else {
                int i = this.availablePacks.indexOf(unopenedPack);
                if (i > -1 && i < this.availablePacks.size()) {
                    list.add(this.availablePacks.get(i));
                }
            }
        }

        this.availablePacks.removeAll(list);

        for (ResourcePacks.UnopenedPack unopenedPack2 : this.availablePacks) {
            unopenedPack2.close();
        }

        this.availablePacks = list;
    }

    public List<ResourcePacks.UnopenedPack> getAvailablePacks() {
        return ImmutableList.copyOf(this.availablePacks);
    }

    public List<ResourcePacks.UnopenedPack> getSelectedPacks() {
        return ImmutableList.copyOf(this.selectedPacks);
    }

    public void setSelectedPacks(List<ResourcePacks.UnopenedPack> packs) {
        this.selectedPacks.clear();
        this.selectedPacks.addAll(packs);
    }

    public File getDirectory() {
        return this.directory;
    }

    public ListenableFuture<Object> downloadServerPack(String url, String hash) {
        String string;
        if (hash.matches("^[a-f0-9]{40}$")) {
            string = hash;
        } else {
            string = "legacy";
        }

        final File file = new File(this.serverPackDirectory, string);
        this.lock.lock();

        try {
            this.removeServerPack();
            if (file.exists() && hash.length() == 40) {
                try {
                    String string3 = Hashing.sha1().hashBytes(Files.toByteArray(file)).toString();
                    if (string3.equals(hash)) {
                        return this.applyServerPack(file);
                    }

                    LOGGER.warn("File " + file + " had wrong hash (expected " + hash + ", found " + string3 + "). Deleting it.");
                    FileUtils.deleteQuietly(file);
                } catch (IOException iOException) {
                    LOGGER.warn("File " + file + " couldn't be hashed. Deleting it.", iOException);
                    FileUtils.deleteQuietly(file);
                }
            }

            this.clearOldDownloads();
            final ProgressScreen progressScreen = new ProgressScreen();
            Map<String, String> map = Minecraft.getHttpRequestProperties();
            final Minecraft minecraft = Minecraft.getInstance();
            Futures.getUnchecked(minecraft.executeTask(new Runnable() {
                @Override
                public void run() {
                    minecraft.openScreen(progressScreen);
                }
            }));
            final SettableFuture<Object> settableFuture = SettableFuture.create();
            this.serverPackFuture = HttpUtil.downloadServerResourcePack(file, url, map, 52428800, progressScreen, minecraft.getNetworkProxy());
            Futures.addCallback(this.serverPackFuture, new FutureCallback<Object>() {
                @Override
                public void onSuccess(Object object) {
                    ResourcePacks.this.applyServerPack(file);
                    settableFuture.set(null);
                }

                @Override
                public void onFailure(Throwable throwable) {
                    settableFuture.setException(throwable);
                }
            });
            return this.serverPackFuture;
        } finally {
            this.lock.unlock();
        }
    }

    private void clearOldDownloads() {
        List<File> list = Lists.newArrayList(FileUtils.listFiles(this.serverPackDirectory, TrueFileFilter.TRUE, null));
        Collections.sort(list, LastModifiedFileComparator.LASTMODIFIED_REVERSE);
        int i = 0;

        for (File file : list) {
            if (i++ >= 10) {
                LOGGER.info("Deleting old server resource pack " + file.getName());
                FileUtils.deleteQuietly(file);
            }
        }
    }

    public ListenableFuture<Object> applyServerPack(File file) {
        this.serverPack = new ZippedResourcePack(file);
        return Minecraft.getInstance().submitResourceReload();
    }

    public ResourcePack getServerResourcePack() {
        return this.serverPack;
    }

    public void removeServerPack() {
        this.lock.lock();

        try {
            if (this.serverPackFuture != null) {
                this.serverPackFuture.cancel(true);
            }

            this.serverPackFuture = null;
            if (this.serverPack != null) {
                this.serverPack = null;
                Minecraft.getInstance().submitResourceReload();
            }
        } finally {
            this.lock.unlock();
        }
    }

    public class UnopenedPack {
        private final File file;
        private ResourcePack pack;
        private ResourcePackMetadata metadata;
        private BufferedImage icon;
        private Identifier iconLocation;

        private UnopenedPack(File file) {
            this.file = file;
        }

        public void load() throws IOException {
            this.pack = this.file.isDirectory() ? new DirectoryResourcePack(this.file) : new ZippedResourcePack(this.file);
            this.metadata = this.pack.getMetadataSection(ResourcePacks.this.metadataSerializers, "pack");

            try {
                this.icon = this.pack.getIcon();
            } catch (IOException var2) {
            }

            if (this.icon == null) {
                this.icon = ResourcePacks.this.defaultPack.getIcon();
            }

            this.close();
        }

        public void bindIcon(TextureManager manager) {
            if (this.iconLocation == null) {
                this.iconLocation = manager.register("texturepackicon", new DynamicTexture(this.icon));
            }

            manager.bind(this.iconLocation);
        }

        public void close() {
            if (this.pack instanceof Closeable) {
                IOUtils.closeQuietly((Closeable)this.pack);
            }
        }

        public ResourcePack open() {
            return this.pack;
        }

        public String getName() {
            return this.pack.getName();
        }

        public String getDescription() {
            return this.metadata == null
                ? Formatting.RED + "Invalid pack.mcmeta (or missing 'pack' section)"
                : this.metadata.getDescription().buildFormattedString();
        }

        public int getFormat() {
            return this.metadata.getFormat();
        }

        @Override
        public boolean equals(Object object) {
            if (this == object) {
                return true;
            } else {
                return object instanceof ResourcePacks.UnopenedPack ? this.toString().equals(object.toString()) : false;
            }
        }

        @Override
        public int hashCode() {
            return this.toString().hashCode();
        }

        @Override
        public String toString() {
            return String.format("%s:%s:%d", this.file.getName(), this.file.isDirectory() ? "folder" : "zip", this.file.lastModified());
        }
    }
}
