package interpreter.model.exp;

import static interpreter.TestUtil.*;
import static org.junit.jupiter.api.Assertions.*;

import interpreter.exceptions.ExpressionException;
import interpreter.exceptions.MyException;
import interpreter.model.adt.*;
import interpreter.model.value.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RelationalExpTest {
    private IDictionary<String, IValue> symTable;
    private final IHeap heap = new MyHeap();

    @BeforeEach void setUp() { symTable = new MyDictionary<>(); }

    private BoolValue eval(RelOp op, int a, int b) throws MyException {
        return (BoolValue) new RelationalExp(op, num(a), num(b)).eval(symTable, heap);
    }

    @Test void lessThan() throws MyException {
        assertEquals(new BoolValue(true), eval(RelOp.LT, 5, 7));
        assertEquals(new BoolValue(false), eval(RelOp.LT, 7, 5));
        assertEquals(new BoolValue(false), eval(RelOp.LT, 5, 5));
    }

    @Test void lessOrEqual() throws MyException {
        assertEquals(new BoolValue(true), eval(RelOp.LE, 5, 5));
        assertEquals(new BoolValue(false), eval(RelOp.LE, 6, 5));
    }

    @Test void equal() throws MyException {
        assertEquals(new BoolValue(true), eval(RelOp.EQ, 3, 3));
        assertEquals(new BoolValue(false), eval(RelOp.EQ, 3, 4));
    }

    @Test void notEqual() throws MyException {
        assertEquals(new BoolValue(true), eval(RelOp.NE, 3, 4));
        assertEquals(new BoolValue(false), eval(RelOp.NE, 3, 3));
    }

    @Test void greaterThan() throws MyException {
        assertEquals(new BoolValue(true), eval(RelOp.GT, 7, 5));
        assertEquals(new BoolValue(false), eval(RelOp.GT, 5, 5));
    }

    @Test void greaterOrEqual() throws MyException {
        assertEquals(new BoolValue(true), eval(RelOp.GE, 5, 5));
        assertEquals(new BoolValue(false), eval(RelOp.GE, 4, 5));
    }

    @Test void usesVariablesFromTheSymTable() throws MyException {
        symTable.put("a", new IntValue(5));
        symTable.put("b", new IntValue(7));
        var e = new RelationalExp(RelOp.LT, new VarExp("a"), new VarExp("b"));
        assertEquals(new BoolValue(true), e.eval(symTable, heap));
    }

    @Test void nonIntegerFirstOperandThrows() {
        var e = new RelationalExp(RelOp.LT, bool(true), num(1));
        var ex = assertThrows(ExpressionException.class, () -> e.eval(symTable, heap));
        assertEquals("first operand is not an integer", ex.getMessage());
    }

    @Test void nonIntegerSecondOperandThrows() {
        var e = new RelationalExp(RelOp.GT, num(1), bool(false));
        var ex = assertThrows(ExpressionException.class, () -> e.eval(symTable, heap));
        assertEquals("second operand is not an integer", ex.getMessage());
    }

    @Test void toStringIsInfix() {
        assertEquals("(1 <= 2)", new RelationalExp(RelOp.LE, num(1), num(2)).toString());
    }
}
