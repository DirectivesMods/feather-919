package net.minecraft.realms;

import java.nio.ByteBuffer;
import net.minecraft.client.render.vertex.BufferBuilder;
import net.minecraft.client.render.vertex.VertexFormat;

public class RealmsBufferBuilder {
    private BufferBuilder delegate;

    public RealmsBufferBuilder(BufferBuilder bufferBuilder) {
        this.delegate = bufferBuilder;
    }

    public RealmsBufferBuilder of(BufferBuilder delegate) {
        this.delegate = delegate;
        return this;
    }

    public void sortQuads(float cameraX, float cameraY, float cameraZ) {
        this.delegate.sortQuads(cameraX, cameraY, cameraZ);
    }

    public void setQuadColor(int rgb) {
        this.delegate.setQuadColor(rgb);
    }

    public ByteBuffer getBuffer() {
        return this.delegate.getBuffer();
    }

    public void postNormal(float x, float y, float z) {
        this.delegate.postNormal(x, y, z);
    }

    public int getDrawMode() {
        return this.delegate.getDrawMode();
    }

    public void offset(double offsetX, double offsetY, double offsetZ) {
        this.delegate.offset(offsetX, offsetY, offsetZ);
    }

    public void setState(BufferBuilder.State state) {
        this.delegate.setState(state);
    }

    public void nextVertex() {
        this.delegate.nextVertex();
    }

    public RealmsBufferBuilder normal(float x, float y, float z) {
        return this.of(this.delegate.normal(x, y, z));
    }

    public void end() {
        this.delegate.end();
    }

    public void begin(int drawMode, VertexFormat format) {
        this.delegate.begin(drawMode, format);
    }

    public RealmsBufferBuilder color(int r, int g, int b, int a) {
        return this.of(this.delegate.color(r, g, b, a));
    }

    public void lightColor(int r, int g, int b, int a) {
        this.delegate.lightColor(r, g, b, a);
    }

    public void postPosition(double x, double y, double z) {
        this.delegate.postPosition(x, y, z);
    }

    public void setColor(float r, float g, float b, int index) {
        this.delegate.setColor(r, g, b, index);
    }

    public RealmsBufferBuilder color(float r, float g, float b, float a) {
        return this.of(this.delegate.color(r, g, b, a));
    }

    public RealmsVertexFormat getFormat() {
        return new RealmsVertexFormat(this.delegate.getFormat());
    }

    public void multiplyColor(float r, float g, float b, int index) {
        this.delegate.multiplyColor(r, g, b, index);
    }

    public RealmsBufferBuilder texture2(int u, int v) {
        return this.of(this.delegate.texture(u, v));
    }

    public void vertices(int[] vertices) {
        this.delegate.vertices(vertices);
    }

    public RealmsBufferBuilder texture(double u, double v) {
        return this.of(this.delegate.texture(u, v));
    }

    public int getVertexCount() {
        return this.delegate.getVertexCount();
    }

    public void clear() {
        this.delegate.clear();
    }

    public RealmsBufferBuilder vertex(double x, double y, double z) {
        return this.of(this.delegate.vertex(x, y, z));
    }

    public void setQuadColor(float r, float g, float b) {
        this.delegate.setQuadColor(r, g, b);
    }

    public void uncolored() {
        this.delegate.uncolored();
    }
}
