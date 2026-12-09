package lab3;

public interface Queue<T> {
    void enqueue(T item);

    // An empty queue returns null. Queues accept only non-null items.
    T dequeue();

    int size();

    default boolean isEmpty() {
        return size() == 0;
    }

    default boolean isFull() {
        return false;
    }
}
