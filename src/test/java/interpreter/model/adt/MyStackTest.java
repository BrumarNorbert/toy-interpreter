package interpreter.model.adt;

import static org.junit.jupiter.api.Assertions.*;

import interpreter.exceptions.ADTException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MyStackTest {
    private IStack<Integer> stack;

    @BeforeEach void setUp() { stack = new MyStack<>(); }

    @Test void popReturnsElementsInLifoOrder() throws ADTException {
        stack.push(1); stack.push(2); stack.push(3);
        assertEquals(3, stack.pop());
        assertEquals(2, stack.pop());
        assertEquals(1, stack.pop());
    }

    @Test void popOnEmptyStackThrows() {
        assertThrows(ADTException.class, () -> stack.pop());
    }

    @Test void isEmptyReflectsContent() throws ADTException {
        assertTrue(stack.isEmpty());
        stack.push(1);
        assertFalse(stack.isEmpty());
        stack.pop();
        assertTrue(stack.isEmpty());
    }

    @Test void toStringShowsTopFirst() {
        stack.push(1); stack.push(2);
        assertEquals("{2 | 1}", stack.toString());
    }

    @Test void toListIsTopFirstAndDoesNotChangeTheStack() throws ADTException {
        stack.push(1); stack.push(2); stack.push(3);
        assertEquals(java.util.List.of(3, 2, 1), stack.toList());
        assertEquals(3, stack.pop());
    }

    @Test void toListOfEmptyStackIsEmpty() { assertTrue(stack.toList().isEmpty()); }
}
