package interpreter.model.adt;

import static org.junit.jupiter.api.Assertions.*;

import interpreter.exceptions.ADTException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MyListTest {
    private IList<Integer> list;

    @BeforeEach void setUp() { list = new MyList<>(); }

    @Test void addIncreasesSizeAndKeepsOrder() throws ADTException {
        list.add(10); list.add(20);
        assertEquals(2, list.size());
        assertEquals(10, list.get(0));
        assertEquals(20, list.get(1));
    }

    @Test void getOutOfBoundsThrows() {
        list.add(1);
        assertThrows(ADTException.class, () -> list.get(1));
        assertThrows(ADTException.class, () -> list.get(-1));
    }

    @Test void toListKeepsInsertionOrder() {
        list.add(10); list.add(20); list.add(30);
        assertEquals(java.util.List.of(10, 20, 30), list.toList());
    }

    @Test void toListIsReadOnly() {
        list.add(1);
        assertThrows(UnsupportedOperationException.class, () -> list.toList().add(2));
    }
}
