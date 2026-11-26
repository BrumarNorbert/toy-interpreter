package interpreter.model.exp;

import static interpreter.TestUtil.*;
import static org.junit.jupiter.api.Assertions.*;

import interpreter.exceptions.ExpressionException;
import interpreter.exceptions.MyException;
import interpreter.model.adt.*;
import interpreter.model.value.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LogicExpTest {
    private IDictionary<String, IValue> symTable;
    private final IHeap heap = new MyHeap();

    @BeforeEach void setUp() { symTable = new MyDictionary<>(); }

    @Test void andTruthTable() throws MyException {
        assertEquals(new BoolValue(true), new LogicExp(LogicOp.AND, bool(true), bool(true)).eval(symTable, heap));
        assertEquals(new BoolValue(false), new LogicExp(LogicOp.AND, bool(true), bool(false)).eval(symTable, heap));
        assertEquals(new BoolValue(false), new LogicExp(LogicOp.AND, bool(false), bool(true)).eval(symTable, heap));
        assertEquals(new BoolValue(false), new LogicExp(LogicOp.AND, bool(false), bool(false)).eval(symTable, heap));
    }

    @Test void orTruthTable() throws MyException {
        assertEquals(new BoolValue(true), new LogicExp(LogicOp.OR, bool(true), bool(false)).eval(symTable, heap));
        assertEquals(new BoolValue(true), new LogicExp(LogicOp.OR, bool(false), bool(true)).eval(symTable, heap));
        assertEquals(new BoolValue(true), new LogicExp(LogicOp.OR, bool(true), bool(true)).eval(symTable, heap));
        assertEquals(new BoolValue(false), new LogicExp(LogicOp.OR, bool(false), bool(false)).eval(symTable, heap));
    }

    @Test void nonBooleanFirstOperandThrows() {
        IExp e = new LogicExp(LogicOp.AND, num(1), bool(true));
        assertThrows(ExpressionException.class, () -> e.eval(symTable, heap));
    }

    @Test void nonBooleanSecondOperandThrows() {
        IExp e = new LogicExp(LogicOp.OR, bool(true), num(1));
        assertThrows(ExpressionException.class, () -> e.eval(symTable, heap));
    }
}
