package net.minecraft.client.render.world;

import java.util.BitSet;
import java.util.Set;
import net.minecraft.util.math.Direction;

public class OcclusionData {
    private static final int FACINGS = Direction.values().length;
    private final BitSet data = new BitSet(FACINGS * FACINGS);

    public void add(Set<Direction> faces) {
        for (Direction direction : faces) {
            for (Direction direction2 : faces) {
                this.set(direction, direction2, true);
            }
        }
    }

    public void set(Direction from, Direction to, boolean visible) {
        this.data.set(from.ordinal() + to.ordinal() * FACINGS, visible);
        this.data.set(to.ordinal() + from.ordinal() * FACINGS, visible);
    }

    public void fill(boolean visible) {
        this.data.set(0, this.data.size(), visible);
    }

    public boolean isVisible(Direction from, Direction to) {
        return this.data.get(from.ordinal() + to.ordinal() * FACINGS);
    }

    @Override
    public String toString() {
        StringBuilder stringBuilder = new StringBuilder();
        stringBuilder.append(' ');

        for (Direction direction : Direction.values()) {
            stringBuilder.append(' ').append(direction.toString().toUpperCase().charAt(0));
        }

        stringBuilder.append('\n');

        for (Direction direction2 : Direction.values()) {
            stringBuilder.append(direction2.toString().toUpperCase().charAt(0));

            for (Direction direction3 : Direction.values()) {
                if (direction2 == direction3) {
                    stringBuilder.append("  ");
                } else {
                    boolean bl = this.isVisible(direction2, direction3);
                    stringBuilder.append(' ').append((char)(bl ? 'Y' : 'n'));
                }
            }

            stringBuilder.append('\n');
        }

        return stringBuilder.toString();
    }
}
