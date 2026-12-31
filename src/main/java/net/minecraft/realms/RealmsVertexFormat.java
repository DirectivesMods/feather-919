package net.minecraft.realms;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.render.vertex.VertexFormat;
import net.minecraft.client.render.vertex.VertexFormatElement;

public class RealmsVertexFormat {
    private VertexFormat inner;

    public RealmsVertexFormat(VertexFormat vertexFormat) {
        this.inner = vertexFormat;
    }

    public RealmsVertexFormat of(VertexFormat inner) {
        this.inner = inner;
        return this;
    }

    public VertexFormat getVertexFormat() {
        return this.inner;
    }

    public void clear() {
        this.inner.clear();
    }

    public int getUvOffset(int index) {
        return this.inner.getUvOffset(index);
    }

    public int getElementCount() {
        return this.inner.getElementCount();
    }

    public boolean hasColor() {
        return this.inner.hasColor();
    }

    public boolean hasUv(int index) {
        return this.inner.hasUv(index);
    }

    public RealmsVertexFormatElement getElement(int index) {
        return new RealmsVertexFormatElement(this.inner.getElement(index));
    }

    public RealmsVertexFormat addElement(RealmsVertexFormatElement element) {
        return this.of(this.inner.addElement(element.getInner()));
    }

    public int getColorOffset() {
        return this.inner.getColorOffset();
    }

    public List<RealmsVertexFormatElement> copy() {
        List<RealmsVertexFormatElement> list = new ArrayList<>();

        for (VertexFormatElement vertexFormatElement : this.inner.getElements()) {
            list.add(new RealmsVertexFormatElement(vertexFormatElement));
        }

        return list;
    }

    public boolean hasNormal() {
        return this.inner.hasNormal();
    }

    public int getVertexSize() {
        return this.inner.getVertexSize();
    }

    public int getOffset(int index) {
        return this.inner.getOffset(index);
    }

    public int getNormalOffset() {
        return this.inner.getNormalOffset();
    }

    public int getIntSize() {
        return this.inner.getIntSize();
    }

    @Override
    public boolean equals(Object object) {
        return this.inner.equals(object);
    }

    @Override
    public int hashCode() {
        return this.inner.hashCode();
    }

    @Override
    public String toString() {
        return this.inner.toString();
    }
}
