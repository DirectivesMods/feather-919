package net.minecraft.entity.ai.pathing;

public class BinaryHeap {
    private PathNode[] heap = new PathNode[1024];
    private int size;

    public PathNode insert(PathNode node) {
        if (node.heapIndex >= 0) {
            throw new IllegalStateException("OW KNOWS!");
        }

        if (this.size == this.heap.length) {
            PathNode[] pathNodes = new PathNode[this.size << 1];
            System.arraycopy(this.heap, 0, pathNodes, 0, this.size);
            this.heap = pathNodes;
        }

        this.heap[this.size] = node;
        node.heapIndex = this.size;
        this.upHeap(this.size++);
        return node;
    }

    public void clear() {
        this.size = 0;
    }

    public PathNode pop() {
        PathNode pathNode = this.heap[0];
        this.heap[0] = this.heap[--this.size];
        this.heap[this.size] = null;
        if (this.size > 0) {
            this.shiftDown(0);
        }

        pathNode.heapIndex = -1;
        return pathNode;
    }

    public void setWeight(PathNode node, float weight) {
        float f = node.weight;
        node.weight = weight;
        if (weight < f) {
            this.upHeap(node.heapIndex);
        } else {
            this.shiftDown(node.heapIndex);
        }
    }

    private void upHeap(int index) {
        PathNode pathNode = this.heap[index];
        float f = pathNode.weight;

        while (index > 0) {
            int i = index - 1 >> 1;
            PathNode pathNode2 = this.heap[i];
            if (!(f < pathNode2.weight)) {
                break;
            }

            this.heap[index] = pathNode2;
            pathNode2.heapIndex = index;
            index = i;
        }

        this.heap[index] = pathNode;
        pathNode.heapIndex = index;
    }

    private void shiftDown(int index) {
        PathNode pathNode = this.heap[index];
        float f = pathNode.weight;

        while (true) {
            int i = 1 + (index << 1);
            int j = i + 1;
            if (i >= this.size) {
                break;
            }

            PathNode pathNode2 = this.heap[i];
            float g = pathNode2.weight;
            PathNode pathNode3;
            float h;
            if (j >= this.size) {
                pathNode3 = null;
                h = Float.POSITIVE_INFINITY;
            } else {
                pathNode3 = this.heap[j];
                h = pathNode3.weight;
            }

            if (g < h) {
                if (!(g < f)) {
                    break;
                }

                this.heap[index] = pathNode2;
                pathNode2.heapIndex = index;
                index = i;
            } else {
                if (!(h < f)) {
                    break;
                }

                this.heap[index] = pathNode3;
                pathNode3.heapIndex = index;
                index = j;
            }
        }

        this.heap[index] = pathNode;
        pathNode.heapIndex = index;
    }

    public boolean isEmpty() {
        return this.size == 0;
    }
}
