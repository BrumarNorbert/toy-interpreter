package interpreter.model;

import static org.junit.jupiter.api.Assertions.*;

import interpreter.exceptions.MyException;
import interpreter.model.stmt.*;
import interpreter.model.type.IntType;
import interpreter.model.value.*;
import java.io.BufferedReader;
import java.io.StringReader;
import org.junit.jupiter.api.Test;

class PrgStateTest {
    @Test void ofCreatesEmptyStructuresWithTheProgramOnTheStack() throws MyException {
        IStmt program = new NopStmt();
        PrgState state = PrgState.of(program);
        assertSame(program, state.getOriginalProgram());
        assertSame(program, state.getExeStack().pop());
        assertTrue(state.getExeStack().isEmpty());
        assertTrue(state.getSymTable().toMap().isEmpty());
        assertEquals(0, state.getOut().size());
        assertTrue(state.getFileTable().toMap().isEmpty());
        assertTrue(state.getHeap().getContent().isEmpty());
    }

    @Test void logStringHasTheFiveSectionsInOrder() {
        String log = PrgState.of(new NopStmt()).toLogString();
        int a = log.indexOf("ExeStack:"), b = log.indexOf("SymTable:"),
            c = log.indexOf("Out:"), d = log.indexOf("FileTable:"), e = log.indexOf("Heap:");
        assertTrue(0 <= a && a < b && b < c && c < d && d < e);
    }

    @Test void logStringListsEachElementOnItsOwnLine() throws MyException {
        PrgState state = PrgState.of(new VarDeclStmt("v", new IntType()));
        state.getSymTable().put("v", new IntValue(2));
        state.getOut().add(new IntValue(7));
        state.getFileTable().put(new StringValue("test.in"), new BufferedReader(new StringReader("")));
        state.getHeap().allocate(new IntValue(20));
        assertEquals("ExeStack:\nint v\nSymTable:\nv --> 2\nOut:\n7\nFileTable:\ntest.in\nHeap:\n1 --> 20\n",
                state.toLogString());
    }
}
