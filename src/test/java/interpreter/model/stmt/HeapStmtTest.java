package interpreter.model.stmt;

import static interpreter.TestUtil.*;
import static org.junit.jupiter.api.Assertions.*;

import interpreter.exceptions.ExpressionException;
import interpreter.exceptions.MyException;
import interpreter.exceptions.StatementException;
import interpreter.model.PrgState;
import interpreter.model.exp.*;
import interpreter.model.type.*;
import interpreter.model.value.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class HeapStmtTest {
    private PrgState state;

    @BeforeEach
    void setUp() throws MyException {
        state = PrgState.of(new NopStmt());
        state.getExeStack().pop();
        new VarDeclStmt("v", new RefType(new IntType())).execute(state); // Ref int v
    }

    // ---- S11 new
    @Test void newAllocatesAtAddressOneAndUpdatesTheVariable() throws MyException {
        new NewStmt("v", num(20)).execute(state);
        assertEquals(new RefValue(1, new IntType()), state.getSymTable().lookup("v"));
        assertEquals(new IntValue(20), state.getHeap().get(1));
    }

    @Test void aSecondNewAllocatesAtTheNextAddress() throws MyException {
        new NewStmt("v", num(20)).execute(state);
        new NewStmt("v", num(30)).execute(state);
        assertEquals(new RefValue(2, new IntType()), state.getSymTable().lookup("v"));
        assertEquals(new IntValue(20), state.getHeap().get(1)); // the old location is still there
        assertEquals(new IntValue(30), state.getHeap().get(2));
    }

    @Test void newCanStoreAReference() throws MyException {
        new NewStmt("v", num(20)).execute(state);
        new VarDeclStmt("a", new RefType(new RefType(new IntType()))).execute(state);
        new NewStmt("a", new VarExp("v")).execute(state);
        assertEquals(new RefValue(2, new RefType(new IntType())), state.getSymTable().lookup("a"));
        assertEquals(new RefValue(1, new IntType()), state.getHeap().get(2));
    }

    @Test void newOnAnUndeclaredVariableThrows() {
        assertThrows(StatementException.class, () -> new NewStmt("x", num(1)).execute(state));
    }

    @Test void newOnAVariableThatIsNotAReferenceThrows() throws MyException {
        new VarDeclStmt("i", new IntType()).execute(state);
        assertThrows(StatementException.class, () -> new NewStmt("i", num(1)).execute(state));
    }

    @Test void newWithAValueOfTheWrongTypeThrows() {
        var ex = assertThrows(StatementException.class, () -> new NewStmt("v", bool(true)).execute(state));
        assertTrue(ex.getMessage().contains("expected int"));
    }

    @Test void newWithAWrongTypeDoesNotChangeTheHeap() {
        assertThrows(StatementException.class, () -> new NewStmt("v", bool(true)).execute(state));
        assertTrue(state.getHeap().getContent().isEmpty());
    }

    // ---- S12 wH
    @Test void writeChangesTheHeapLocation() throws MyException {
        new NewStmt("v", num(20)).execute(state);
        new WriteHeapStmt("v", num(30)).execute(state);
        assertEquals(new IntValue(30), state.getHeap().get(1));
    }

    @Test void writeOnAnUndeclaredVariableThrows() {
        assertThrows(StatementException.class, () -> new WriteHeapStmt("x", num(1)).execute(state));
    }

    @Test void writeOnAVariableThatIsNotAReferenceThrows() throws MyException {
        new VarDeclStmt("i", new IntType()).execute(state);
        assertThrows(StatementException.class, () -> new WriteHeapStmt("i", num(1)).execute(state));
    }

    @Test void writeThroughANullReferenceThrows() {
        // v was only declared: it holds (0, int) and address 0 is not in the heap
        var ex = assertThrows(StatementException.class, () -> new WriteHeapStmt("v", num(1)).execute(state));
        assertTrue(ex.getMessage().contains("address 0 is not in the heap"));
    }

    @Test void writeWithAValueOfTheWrongTypeThrows() throws MyException {
        new NewStmt("v", num(20)).execute(state);
        assertThrows(StatementException.class, () -> new WriteHeapStmt("v", bool(true)).execute(state));
        assertEquals(new IntValue(20), state.getHeap().get(1));
    }

    @Test void writePropagatesExpressionErrors() throws MyException {
        new NewStmt("v", num(20)).execute(state);
        assertThrows(ExpressionException.class,
                () -> new WriteHeapStmt("v", new VarExp("undefined")).execute(state));
    }

    @Test void toStringIsInfixForm() {
        assertEquals("new(v, 20)", new NewStmt("v", num(20)).toString());
        assertEquals("wH(v, 30)", new WriteHeapStmt("v", num(30)).toString());
    }
}
