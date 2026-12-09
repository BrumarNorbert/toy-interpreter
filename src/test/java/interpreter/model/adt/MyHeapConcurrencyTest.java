package interpreter.model.adt;

import static org.junit.jupiter.api.Assertions.*;

import interpreter.model.value.IntValue;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class MyHeapConcurrencyTest {
    @Test
    void concurrentAllocationsGetDistinctAddresses() {
        IHeap heap = new MyHeap();
        try (var executor = Executors.newFixedThreadPool(8)) {
            IntStream.range(0, 10_000).forEach(i ->
                    executor.submit(() -> heap.allocate(new IntValue(i))));
        } // waits for all the tasks
        assertEquals(10_000, heap.getContent().size()); // no allocation is lost
    }

    @Test
    void theAddressesAreExactlyOneToN() {
        IHeap heap = new MyHeap();
        try (var executor = Executors.newFixedThreadPool(8)) {
            IntStream.range(0, 5_000).forEach(i -> executor.submit(() -> heap.allocate(new IntValue(i))));
        }
        for (int address = 1; address <= 5_000; address++) assertTrue(heap.isDefined(address));
        assertFalse(heap.isDefined(0));
        assertFalse(heap.isDefined(5_001));
    }
}
