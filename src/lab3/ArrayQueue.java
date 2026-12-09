package lab3;

import java.util.Objects;

public final class ArrayQueue<T> implements Queue<T> {
    private CircularQueue<T> ring;

    public ArrayQueue(int initialCapacity) {
        ring = new CircularQueue<>(initialCapacity);
    }

    @Override
    public void enqueue(T item) {
        Objects.requireNonNull(item);
        if (ring.isFull()) {
            CircularQueue<T> bigger = new CircularQueue<>(Math.multiplyExact(ring.size(), 2));
            while (!ring.isEmpty()) {
                bigger.enqueue(ring.dequeue());
            }
            ring = bigger;
        }
        ring.enqueue(item);
    }

    @Override
    public T dequeue() {
        return ring.dequeue();
    }

    @Override
    public int size() {
        return ring.size();
    }
}
