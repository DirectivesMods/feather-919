package net.minecraft.client.render.model.block;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import java.util.List;
import java.util.Map;
import net.minecraft.client.render.texture.TextureAtlas;
import net.minecraft.client.render.texture.TextureAtlasSprite;
import net.minecraft.client.resource.model.BlockElement;
import net.minecraft.client.resource.model.BlockElementFace;
import net.minecraft.client.resource.model.BlockElementTexture;
import net.minecraft.client.resource.model.BlockModel;
import net.minecraft.resource.Identifier;
import net.minecraft.util.math.Direction;
import org.lwjgl.util.vector.Vector3f;

public class ItemModelGenerator {
    public static final List<String> LAYERS = Lists.newArrayList("layer0", "layer1", "layer2", "layer3", "layer4");

    public BlockModel generateModel(TextureAtlas blockAtlas, BlockModel model) {
        Map<String, String> map = Maps.newHashMap();
        List<BlockElement> list = Lists.newArrayList();

        for (int i = 0; i < LAYERS.size(); i++) {
            String string = LAYERS.get(i);
            if (!model.hasTexture(string)) {
                break;
            }

            String string2 = model.getTexture(string);
            map.put(string, string2);
            TextureAtlasSprite textureAtlasSprite = blockAtlas.getSprite(new Identifier(string2).toString());
            list.addAll(this.processFrames(i, string, textureAtlasSprite));
        }

        if (list.isEmpty()) {
            return null;
        }

        map.put("particle", model.hasTexture("particle") ? model.getTexture("particle") : map.get("layer0"));
        return new BlockModel(list, map, false, false, model.getTransformations());
    }

    private List<BlockElement> processFrames(int layer, String key, TextureAtlasSprite blockSprite) {
        Map<Direction, BlockElementFace> map = Maps.newHashMap();
        map.put(Direction.SOUTH, new BlockElementFace(null, layer, key, new BlockElementTexture(new float[]{0.0F, 0.0F, 16.0F, 16.0F}, 0)));
        map.put(Direction.NORTH, new BlockElementFace(null, layer, key, new BlockElementTexture(new float[]{16.0F, 0.0F, 0.0F, 16.0F}, 0)));
        List<BlockElement> list = Lists.newArrayList();
        list.add(new BlockElement(new Vector3f(0.0F, 0.0F, 7.5F), new Vector3f(16.0F, 16.0F, 8.5F), map, null, true));
        list.addAll(this.addSideElements(blockSprite, key, layer));
        return list;
    }

    private List<BlockElement> addSideElements(TextureAtlasSprite blockSprite, String key, int layer) {
        float f = blockSprite.getWidth();
        float g = blockSprite.getHeight();
        List<BlockElement> list = Lists.newArrayList();

        for (ItemModelGenerator.Span span : this.getSpans(blockSprite)) {
            float h = 0.0F;
            float i = 0.0F;
            float j = 0.0F;
            float k = 0.0F;
            float l = 0.0F;
            float m = 0.0F;
            float n = 0.0F;
            float o = 0.0F;
            float p = 0.0F;
            float q = 0.0F;
            float r = span.getMin();
            float s = span.getMax();
            float t = span.getAnchor();
            ItemModelGenerator.Facing facing = span.getFacing();
            switch (facing) {
                case UP:
                    l = r;
                    h = r;
                    j = m = s + 1.0F;
                    n = t;
                    i = t;
                    o = t;
                    k = t;
                    p = 16.0F / f;
                    q = 16.0F / (g - 1.0F);
                    break;
                case DOWN:
                    o = t;
                    n = t;
                    l = r;
                    h = r;
                    j = m = s + 1.0F;
                    i = t + 1.0F;
                    k = t + 1.0F;
                    p = 16.0F / f;
                    q = 16.0F / (g - 1.0F);
                    break;
                case LEFT:
                    l = t;
                    h = t;
                    m = t;
                    j = t;
                    o = r;
                    i = r;
                    k = n = s + 1.0F;
                    p = 16.0F / (f - 1.0F);
                    q = 16.0F / g;
                    break;
                case RIGHT:
                    m = t;
                    l = t;
                    h = t + 1.0F;
                    j = t + 1.0F;
                    o = r;
                    i = r;
                    k = n = s + 1.0F;
                    p = 16.0F / (f - 1.0F);
                    q = 16.0F / g;
            }

            float u = 16.0F / f;
            float v = 16.0F / g;
            h *= u;
            j *= u;
            i *= v;
            k *= v;
            i = 16.0F - i;
            k = 16.0F - k;
            l *= p;
            m *= p;
            n *= q;
            o *= q;
            Map<Direction, BlockElementFace> map = Maps.newHashMap();
            map.put(facing.asDirection(), new BlockElementFace(null, layer, key, new BlockElementTexture(new float[]{l, n, m, o}, 0)));
            switch (facing) {
                case UP:
                    list.add(new BlockElement(new Vector3f(h, i, 7.5F), new Vector3f(j, i, 8.5F), map, null, true));
                    break;
                case DOWN:
                    list.add(new BlockElement(new Vector3f(h, k, 7.5F), new Vector3f(j, k, 8.5F), map, null, true));
                    break;
                case LEFT:
                    list.add(new BlockElement(new Vector3f(h, i, 7.5F), new Vector3f(h, k, 8.5F), map, null, true));
                    break;
                case RIGHT:
                    list.add(new BlockElement(new Vector3f(j, i, 7.5F), new Vector3f(j, k, 8.5F), map, null, true));
            }
        }

        return list;
    }

    private List<ItemModelGenerator.Span> getSpans(TextureAtlasSprite blockSprite) {
        int i = blockSprite.getWidth();
        int j = blockSprite.getHeight();
        List<ItemModelGenerator.Span> list = Lists.newArrayList();

        for (int k = 0; k < blockSprite.getFrameCount(); k++) {
            int[] is = blockSprite.getFrame(k)[0];

            for (int l = 0; l < j; l++) {
                for (int m = 0; m < i; m++) {
                    boolean bl = !this.isTransparent(is, m, l, i, j);
                    this.checkTransition(ItemModelGenerator.Facing.UP, list, is, m, l, i, j, bl);
                    this.checkTransition(ItemModelGenerator.Facing.DOWN, list, is, m, l, i, j, bl);
                    this.checkTransition(ItemModelGenerator.Facing.LEFT, list, is, m, l, i, j, bl);
                    this.checkTransition(ItemModelGenerator.Facing.RIGHT, list, is, m, l, i, j, bl);
                }
            }
        }

        return list;
    }

    private void checkTransition(
        ItemModelGenerator.Facing facing, List<ItemModelGenerator.Span> spans, int[] frame, int x, int y, int width, int height, boolean expandWhenTransparent
    ) {
        boolean bl = this.isTransparent(frame, x + facing.getOffsetX(), y + facing.getOffsetY(), width, height) && expandWhenTransparent;
        if (bl) {
            this.expandSpan(spans, facing, x, y);
        }
    }

    private void expandSpan(List<ItemModelGenerator.Span> spans, ItemModelGenerator.Facing facing, int x, int y) {
        ItemModelGenerator.Span span = null;

        for (ItemModelGenerator.Span span2 : spans) {
            if (span2.getFacing() == facing) {
                int i = facing.isVertical() ? y : x;
                if (span2.getAnchor() == i) {
                    span = span2;
                    break;
                }
            }
        }

        int j = facing.isVertical() ? y : x;
        int k = facing.isVertical() ? x : y;
        if (span == null) {
            spans.add(new ItemModelGenerator.Span(facing, k, j));
        } else {
            span.expand(k);
        }
    }

    private boolean isTransparent(int[] frame, int x, int y, int width, int height) {
        return x >= 0 && y >= 0 && x < width && y < height ? (frame[y * width + x] >> 24 & 0xFF) == 0 : true;
    }

    enum Facing {
        UP(Direction.UP, 0, -1),
        DOWN(Direction.DOWN, 0, 1),
        LEFT(Direction.EAST, -1, 0),
        RIGHT(Direction.WEST, 1, 0);

        private final Direction dir;
        private final int offsetX;
        private final int offsetY;

        Facing(Direction dir, int offsetX, int offsetY) {
            this.dir = dir;
            this.offsetX = offsetX;
            this.offsetY = offsetY;
        }

        public Direction asDirection() {
            return this.dir;
        }

        public int getOffsetX() {
            return this.offsetX;
        }

        public int getOffsetY() {
            return this.offsetY;
        }

        private boolean isVertical() {
            return this == DOWN || this == UP;
        }
    }

    static class Span {
        private final ItemModelGenerator.Facing facing;
        private int min;
        private int max;
        private final int anchor;

        public Span(ItemModelGenerator.Facing facing, int value, int anchor) {
            this.facing = facing;
            this.min = value;
            this.max = value;
            this.anchor = anchor;
        }

        public void expand(int amount) {
            if (amount < this.min) {
                this.min = amount;
            } else if (amount > this.max) {
                this.max = amount;
            }
        }

        public ItemModelGenerator.Facing getFacing() {
            return this.facing;
        }

        public int getMin() {
            return this.min;
        }

        public int getMax() {
            return this.max;
        }

        public int getAnchor() {
            return this.anchor;
        }
    }
}
