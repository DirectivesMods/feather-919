package net.minecraft.client.resource.pack;

import com.google.common.collect.ImmutableSet;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.render.texture.TextureUtil;
import net.minecraft.client.resource.metadata.ResourceMetadataSection;
import net.minecraft.client.resource.metadata.ResourceMetadataSerializers;
import net.minecraft.resource.Identifier;

public class BuiltInResourcePack implements ResourcePack {
    public static final Set<String> NAMESPACES = ImmutableSet.of("minecraft", "realms");
    private final Map<String, File> assets;

    public BuiltInResourcePack(Map<String, File> assets) {
        this.assets = assets;
    }

    @Override
    public InputStream getResource(Identifier location) throws IOException {
        InputStream inputStream = this.openResource(location);
        if (inputStream != null) {
            return inputStream;
        } else {
            InputStream inputStream2 = this.getAsset(location);
            if (inputStream2 != null) {
                return inputStream2;
            } else {
                throw new FileNotFoundException(location.getPath());
            }
        }
    }

    public InputStream getAsset(Identifier location) throws FileNotFoundException {
        File file = this.assets.get(location.toString());
        return file != null && file.isFile() ? new FileInputStream(file) : null;
    }

    private InputStream openResource(Identifier location) {
        return BuiltInResourcePack.class.getResourceAsStream("/assets/" + location.getNamespace() + "/" + location.getPath());
    }

    @Override
    public boolean hasResource(Identifier location) {
        return this.openResource(location) != null || this.assets.containsKey(location.toString());
    }

    @Override
    public Set<String> getNamespaces() {
        return NAMESPACES;
    }

    @Override
    public <T extends ResourceMetadataSection> T getMetadataSection(ResourceMetadataSerializers metadataSerializers, String name) throws IOException {
        try {
            InputStream inputStream = new FileInputStream(this.assets.get("pack.mcmeta"));
            return CustomResourcePack.getMetadataSection(metadataSerializers, inputStream, name);
        } catch (RuntimeException runtimeException) {
            return null;
        } catch (FileNotFoundException fileNotFoundException) {
            return null;
        }
    }

    @Override
    public BufferedImage getIcon() throws IOException {
        return TextureUtil.readImage(BuiltInResourcePack.class.getResourceAsStream("/" + new Identifier("pack.png").getPath()));
    }

    @Override
    public String getName() {
        return "Default";
    }
}
