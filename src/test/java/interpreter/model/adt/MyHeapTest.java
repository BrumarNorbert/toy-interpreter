package interpreter.model.adt;

import static org.junit.jupiter.api.Assertions.*;

import interpreter.exceptions.ADTException;
import interpreter.model.value.IValue;
import interpreter.model.value.IntValue;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MyHeapTest {
    private IHeap heap;

    @BeforeEach void setUp() { heap = new MyHeap(); }

    @Test void allocateReturnsAddressesOneTwoThree() {
        assertEquals(1, heap.allocate(new IntValue(10)));
        assertEquals(2, heap.allocate(new IntValue(20)));
        assertEquals(3, heap.allocate(new IntValue(30)));
    }

    @Test void getReturnsTheStoredValue() throws ADTException {
        int a = heap.allocate(new IntValue(10));
        assertEquals(new IntValue(10), heap.get(a));
    }

    @Test void getOfAMissingAddressThrows() {
        assertThrows(ADTException.class, () -> heap.get(1));
        assertThrows(ADTException.class, () -> heap.get(0));
    }

    @Test void updateChangesTheStoredValue() throws ADTException {
        int a = heap.allocate(new IntValue(10));
        heap.update(a, new IntValue(99));
        assertEquals(new IntValue(99), heap.get(a));
    }

    @Test void updateOfAMissingAddressThrows() {
        assertThrows(ADTException.class, () -> heap.update(5, new IntValue(1)));
    }

    @Test void isDefinedTellsWhichAddressesExist() {
        int a = heap.allocate(new IntValue(10));
        assertTrue(heap.isDefined(a));
        assertFalse(heap.isDefined(0));
        assertFalse(heap.isDefined(a + 1));
    }

    @Test void getContentIsAReadOnlyCopy() {
        heap.allocate(new IntValue(10));
        Map<Integer, IValue> copy = heap.getContent();
        assertThrows(UnsupportedOperationException.class, () -> copy.put(9, new IntValue(1)));
        heap.allocate(new IntValue(20));
        assertEquals(1, copy.size());
    }

    @Test void setContentReplacesTheContentButAddressesAreNotReused() {
        heap.allocate(new IntValue(10));
        heap.allocate(new IntValue(20));
        heap.setContent(Map.of(2, new IntValue(20)));
        assertFalse(heap.isDefined(1));
        assertTrue(heap.isDefined(2));
        assertEquals(3, heap.allocate(new IntValue(30)));
    }

    @Test void toStringIsSortedByAddress() {
        heap.allocate(new IntValue(10));
        heap.allocate(new IntValue(20));
        assertEquals("{1 -> 10, 2 -> 20}", heap.toString());
    }
}
