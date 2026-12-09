package lab3;

public final class QueueDemo {
    public static void main(String[] args) {
        Queue<Integer> circular = new CircularQueue<>(2);
        circular.enqueue(10);
        circular.enqueue(20);
        require(circular.isFull() && circular.size() == 2, "Circular queue must be full");
        try {
            circular.enqueue(30);
            throw new AssertionError("Circular queue must reject overflow");
        } catch (QueueFullException expected) {
            require(circular.size() == 2, "Overflow must preserve the existing items");
        }
        require(circular.dequeue() == 10, "First circular item");
        circular.enqueue(30);
        require(circular.dequeue() == 20 && circular.dequeue() == 30, "Circular FIFO after wrap");
        require(circular.isEmpty() && circular.dequeue() == null, "Empty circular queue");

        Queue<String> linked = new LinkedQueue<>();
        linked.enqueue("A");
        linked.enqueue("B");
        require("A".equals(linked.dequeue()) && "B".equals(linked.dequeue()), "Linked FIFO");
        require(!linked.isFull() && linked.isEmpty() && linked.dequeue() == null, "Empty linked queue");
        linked.enqueue("C");
        require("C".equals(linked.dequeue()), "Linked queue can be reused after draining");

        Queue<Integer> growing = new ArrayQueue<>(2);
        growing.enqueue(1);
        growing.enqueue(2);
        require(growing.dequeue() == 1, "First growing array item");
        growing.enqueue(3);
        growing.enqueue(4);
        require(!growing.isFull() && growing.size() == 3, "Growing array resizes a wrapped ring");
        require(growing.dequeue() == 2 && growing.dequeue() == 3 && growing.dequeue() == 4,
                "Growing array preserves FIFO");
        require(growing.isEmpty() && growing.dequeue() == null, "Empty growing array");
        System.out.println("Queue demo passed (circular wrap and overflow, linked FIFO, array growth).");
    }

    private static void require(boolean passed, String message) {
        if (!passed) {
            throw new AssertionError(message);
        }
    }
}
