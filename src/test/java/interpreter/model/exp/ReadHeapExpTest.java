package interpreter.model.exp;

import static interpreter.TestUtil.*;
import static org.junit.jupiter.api.Assertions.*;

import interpreter.exceptions.ExpressionException;
import interpreter.exceptions.MyException;
import interpreter.model.adt.*;
import interpreter.model.type.*;
import interpreter.model.value.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ReadHeapExpTest {
    private IDictionary<String, IValue> symTable;
    private IHeap heap;

    @BeforeEach
    void setUp() {
        symTable = new MyDictionary<>();
        heap = new MyHeap();
        int a1 = heap.allocate(new IntValue(20));                                // 1 -> 20
        int a2 = heap.allocate(new RefValue(a1, new IntType()));                 // 2 -> (1, int)
        symTable.put("v", new RefValue(a1, new IntType()));                      // v -> (1, int)
        symTable.put("a", new RefValue(a2, new RefType(new IntType())));         // a -> (2, Ref(int))
        symTable.put("n", new RefValue(0, new IntType()));                       // null reference
    }

    @Test void readsTheValueAtTheAddress() throws MyException {
        assertEquals(new IntValue(20), new ReadHeapExp(new VarExp("v")).eval(symTable, heap));
    }

    @Test void canBeNested() throws MyException {
        var e = new ReadHeapExp(new ReadHeapExp(new VarExp("a")));
        assertEquals(new IntValue(20), e.eval(symTable, heap));
    }

    @Test void canBeUsedInsideArithmetic() throws MyException {
        var e = new ArithExp(ArithOp.ADD, new ReadHeapExp(new VarExp("v")), num(5));
        assertEquals(new IntValue(25), e.eval(symTable, heap));
    }

    @Test void anExpressionThatIsNotAReferenceThrows() {
        var ex = assertThrows(ExpressionException.class, () -> new ReadHeapExp(num(1)).eval(symTable, heap));
        assertTrue(ex.getMessage().contains("is not a reference"));
    }

    @Test void anAddressThatIsNotInTheHeapThrows() {
        var ex = assertThrows(ExpressionException.class,
                () -> new ReadHeapExp(new VarExp("n")).eval(symTable, heap));
        assertEquals("rH: address 0 is not in the heap", ex.getMessage());
    }

    @Test void toStringIsInfixForm() { assertEquals("rH(v)", new ReadHeapExp(new VarExp("v")).toString()); }
}
