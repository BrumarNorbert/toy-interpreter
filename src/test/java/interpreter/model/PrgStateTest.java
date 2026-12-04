package interpreter.model;

import static org.junit.jupiter.api.Assertions.*;

import interpreter.exceptions.MyException;
import interpreter.model.exp.ValueExp;
import interpreter.model.stmt.*;
import interpreter.model.type.IntType;
import interpreter.model.value.*;
import java.io.BufferedReader;
import java.io.StringReader;
import interpreter.exceptions.StatementException;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;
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
        assertEquals("Id: " + state.getId() + "\nExeStack:\nint v\nSymTable:\nv --> 2\nOut:\n7\nFileTable:\ntest.in\nHeap:\n1 --> 20\n",
                state.toLogString());
    }

    // ---- A5: id, isNotCompleted, oneStep
    @Test void everyStateGetsADistinctId() {
        assertNotEquals(PrgState.of(new NopStmt()).getId(), PrgState.of(new NopStmt()).getId());
    }

    @Test void idsStayDistinctWhenStatesAreCreatedConcurrently() {
        var states = new java.util.concurrent.ConcurrentLinkedQueue<PrgState>();
        try (var executor = Executors.newFixedThreadPool(8)) {
            IntStream.range(0, 2_000).forEach(i -> executor.submit(() -> states.add(PrgState.of(new NopStmt()))));
        }
        Set<Integer> ids = new HashSet<>();
        states.forEach(s -> ids.add(s.getId()));
        assertEquals(2_000, ids.size());
    }

    @Test void aStateWithAStatementOnTheStackIsNotCompleted() throws MyException {
        PrgState state = PrgState.of(new NopStmt());
        assertTrue(state.isNotCompleted());
        state.oneStep();
        assertFalse(state.isNotCompleted());
    }

    @Test void oneStepOnAnEmptyStackThrows() throws MyException {
        PrgState state = PrgState.of(new NopStmt());
        state.oneStep();
        var ex = assertThrows(StatementException.class, state::oneStep);
        assertEquals("program state stack is empty", ex.getMessage());
    }

    @Test void oneStepExecutesExactlyOneStatementAndReturnsNoThread() throws MyException {
        PrgState state = PrgState.of(new CompStmt(new PrintStmt(new ValueExp(new IntValue(1))), new NopStmt()));
        assertTrue(state.oneStep().isEmpty()); // the CompStmt only splits
        assertEquals(0, state.getOut().size());
        assertTrue(state.isNotCompleted());
    }

    @Test void theIdIsPrintedFirstOnTheScreenAndInTheLog() {
        PrgState state = PrgState.of(new NopStmt());
        assertTrue(state.toString().startsWith("Id: " + state.getId() + "\n"));
        assertTrue(state.toLogString().startsWith("Id: " + state.getId() + "\nExeStack:\n"));
    }
}
