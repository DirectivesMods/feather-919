package net.minecraft.network.packet.s2c.play;

import com.google.common.collect.Lists;
import java.io.IOException;
import java.util.List;
import net.minecraft.client.network.handler.ClientPlayPacketHandler;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.packet.Packet;
import net.minecraft.world.chunk.WorldChunk;
import net.minecraft.world.chunk.WorldChunkSection;

public class WorldChunkS2CPacket implements Packet<ClientPlayPacketHandler> {
    private int chunkX;
    private int chunkZ;
    private WorldChunkS2CPacket.ChunkData data;
    private boolean full;

    public WorldChunkS2CPacket() {
    }

    public WorldChunkS2CPacket(WorldChunk chunk, boolean full, int sections) {
        this.chunkX = chunk.chunkX;
        this.chunkZ = chunk.chunkZ;
        this.full = full;
        this.data = writeChunkData(chunk, full, !chunk.getWorld().dimension.hasNoSky(), sections);
    }

    @Override
    public void read(PacketByteBuf buffer) throws IOException {
        this.chunkX = buffer.readInt();
        this.chunkZ = buffer.readInt();
        this.full = buffer.readBoolean();
        this.data = new WorldChunkS2CPacket.ChunkData();
        this.data.sections = buffer.readShort();
        this.data.bytes = buffer.readByteArray();
    }

    @Override
    public void write(PacketByteBuf buffer) throws IOException {
        buffer.writeInt(this.chunkX);
        buffer.writeInt(this.chunkZ);
        buffer.writeBoolean(this.full);
        buffer.writeShort((short)(this.data.sections & 65535));
        buffer.writeByteArray(this.data.bytes);
    }

    public void handle(ClientPlayPacketHandler handler) {
        handler.handleWorldChunk(this);
    }

    public byte[] getChunkData() {
        return this.data.bytes;
    }

    protected static int findBufferSize(int sections, boolean light, boolean full) {
        int i = sections * 2 * 16 * 16 * 16;
        int j = sections * 16 * 16 * 16 / 2;
        int k = light ? sections * 16 * 16 * 16 / 2 : 0;
        int l = full ? 256 : 0;
        return i + j + k + l;
    }

    public static WorldChunkS2CPacket.ChunkData writeChunkData(WorldChunk chunk, boolean full, boolean light, int sections) {
        WorldChunkSection[] worldChunkSections = chunk.getSections();
        WorldChunkS2CPacket.ChunkData chunkData = new WorldChunkS2CPacket.ChunkData();
        List<WorldChunkSection> list = Lists.newArrayList();

        for (int i = 0; i < worldChunkSections.length; i++) {
            WorldChunkSection worldChunkSection = worldChunkSections[i];
            if (worldChunkSection != null && (!full || !worldChunkSection.isEmpty()) && (sections & 1 << i) != 0) {
                chunkData.sections |= 1 << i;
                list.add(worldChunkSection);
            }
        }

        chunkData.bytes = new byte[findBufferSize(Integer.bitCount(chunkData.sections), light, full)];
        int j = 0;

        for (WorldChunkSection worldChunkSection2 : list) {
            char[] cs = worldChunkSection2.getBlockStates();

            for (char c : cs) {
                chunkData.bytes[j++] = (byte)(c & 0xFF);
                chunkData.bytes[j++] = (byte)(c >> '\b' & 0xFF);
            }
        }

        for (WorldChunkSection worldChunkSection3 : list) {
            j = arrayCopy(worldChunkSection3.getBlockLightStorage().getData(), chunkData.bytes, j);
        }

        if (light) {
            for (WorldChunkSection worldChunkSection4 : list) {
                j = arrayCopy(worldChunkSection4.getSkyLightStorage().getData(), chunkData.bytes, j);
            }
        }

        if (full) {
            arrayCopy(chunk.getBiomes(), chunkData.bytes, j);
        }

        return chunkData;
    }

    private static int arrayCopy(byte[] src, byte[] dst, int dstPos) {
        System.arraycopy(src, 0, dst, dstPos, src.length);
        return dstPos + src.length;
    }

    public int getChunkX() {
        return this.chunkX;
    }

    public int getChunkZ() {
        return this.chunkZ;
    }

    public int getSections() {
        return this.data.sections;
    }

    public boolean isFull() {
        return this.full;
    }

    public static class ChunkData {
        public byte[] bytes;
        public int sections;
    }
}
