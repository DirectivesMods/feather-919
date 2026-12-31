package net.minecraft.network;

import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.MessageToByteEncoder;
import java.util.zip.Deflater;

public class CompressionEncoder extends MessageToByteEncoder<ByteBuf> {
    private final byte[] buffer = new byte[8192];
    private final Deflater deflator;
    private int threshold;

    public CompressionEncoder(int threshold) {
        this.threshold = threshold;
        this.deflator = new Deflater();
    }

    protected void encode(ChannelHandlerContext ctx, ByteBuf msg, ByteBuf out) throws Exception {
        int i = msg.readableBytes();
        PacketByteBuf packetByteBuf = new PacketByteBuf(out);
        if (i < this.threshold) {
            packetByteBuf.writeVarInt(0);
            packetByteBuf.writeBytes(msg);
        } else {
            byte[] bs = new byte[i];
            msg.readBytes(bs);
            packetByteBuf.writeVarInt(bs.length);
            this.deflator.setInput(bs, 0, i);
            this.deflator.finish();

            while (!this.deflator.finished()) {
                int j = this.deflator.deflate(this.buffer);
                packetByteBuf.writeBytes(this.buffer, 0, j);
            }

            this.deflator.reset();
        }
    }

    public void setThreshold(int threshold) {
        this.threshold = threshold;
    }
}
