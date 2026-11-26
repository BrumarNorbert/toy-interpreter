package interpreter.controller;

import static org.junit.jupiter.api.Assertions.*;

import interpreter.model.type.IntType;
import interpreter.model.type.RefType;
import interpreter.model.value.IValue;
import interpreter.model.value.IntValue;
import interpreter.model.value.RefValue;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class GarbageCollectorTest {
    // the state of Ex9 after new(v, 30): v -> (3, int), a -> (2, Ref(int))
    private final List<IValue> symTable = List.of(
            new RefValue(3, new IntType()), new RefValue(2, new RefType(new IntType())));
    private final Map<Integer, IValue> heap = Map.of(
            1, new IntValue(20), 2, new RefValue(1, new IntType()),
            3, new IntValue(30), 4, new IntValue(7));

    @Test void keepsTheLocationsReachableThroughTheHeap() {
        Set<Integer> roots = GarbageCollector.getAddrFromSymTable(symTable);
        Map<Integer, IValue> kept = GarbageCollector.safeGarbageCollector(roots, heap);
        assertEquals(Set.of(1, 2, 3), kept.keySet()); // 4 is garbage, 1 is not
    }

    @Test void theUnsafeCollectorLosesTheLocationReachableOnlyThroughTheHeap() {
        Set<Integer> roots = GarbageCollector.getAddrFromSymTable(symTable);
        Map<Integer, IValue> kept = GarbageCollector.unsafeGarbageCollector(roots, heap);
        assertEquals(Set.of(2, 3), kept.keySet()); // 1 is gone although 2 points to it
    }

    @Test void getAddrFromSymTableIgnoresNonReferences() {
        List<IValue> values = List.of(new IntValue(5), new RefValue(7, new IntType()));
        assertEquals(Set.of(7), GarbageCollector.getAddrFromSymTable(values));
    }

    @Test void unreachableLocationsAreRemoved() {
        var kept = GarbageCollector.safeGarbageCollector(Set.of(1), Map.of(
                1, new IntValue(1), 2, new IntValue(2), 3, new IntValue(3)));
        assertEquals(Set.of(1), kept.keySet());
    }

    @Test void anEmptySymTableKeepsNothing() {
        assertTrue(GarbageCollector.safeGarbageCollector(Set.of(), heap).isEmpty());
    }

    @Test void followsAChainOfReferences() {
        // 1 -> (2, Ref(int)), 2 -> (3, int), 3 -> 42, 4 -> 0 (garbage)
        Map<Integer, IValue> chain = Map.of(
                1, new RefValue(2, new IntType()), 2, new RefValue(3, new IntType()),
                3, new IntValue(42), 4, new IntValue(0));
        assertEquals(Set.of(1, 2, 3), GarbageCollector.reachableAddresses(Set.of(1), chain));
    }

    @Test void reachableAddressesStopsEvenIfTwoLocationsPointAtEachOther() {
        // cannot happen in the toy language (types), but the visited set makes it safe anyway
        Map<Integer, IValue> cycle = Map.of(
                1, new RefValue(2, new IntType()), 2, new RefValue(1, new IntType()));
        assertEquals(Set.of(1, 2), GarbageCollector.reachableAddresses(Set.of(1), cycle));
    }

    @Test void theNullAddressIsHarmless() {
        var kept = GarbageCollector.safeGarbageCollector(Set.of(0), heap);
        assertTrue(kept.isEmpty());
    }

    // lab exercise 2: a --> (3, Ref(int)), c --> (0, int);
    // heap 1 --> 7, 2 --> 8, 3 --> (2, int), 4 --> (1, int), 5 --> (4, Ref(int))
    @Test void exerciseTwoFromTheLab() {
        List<IValue> sym = List.of(new RefValue(3, new RefType(new IntType())), new RefValue(0, new IntType()));
        Map<Integer, IValue> h = Map.of(
                1, new IntValue(7), 2, new IntValue(8),
                3, new RefValue(2, new IntType()),
                4, new RefValue(1, new IntType()),
                5, new RefValue(4, new RefType(new IntType())));
        Set<Integer> roots = GarbageCollector.getAddrFromSymTable(sym);
        assertEquals(Set.of(2, 3), GarbageCollector.safeGarbageCollector(roots, h).keySet());
        assertEquals(Set.of(3), GarbageCollector.unsafeGarbageCollector(roots, h).keySet());
    }
}
