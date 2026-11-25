package interpreter.controller;

import static org.junit.jupiter.api.Assertions.*;

import interpreter.exceptions.MyException;
import interpreter.exceptions.StatementException;
import interpreter.model.PrgState;
import interpreter.model.stmt.*;
import interpreter.model.value.*;
import interpreter.repository.Repository;
import interpreter.view.Examples;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ControllerTest {
    @TempDir
    Path dir;

    private PrgState run(IStmt program) throws MyException {
        PrgState state = PrgState.of(program);
        var repo = new Repository(state, dir.resolve("log.txt").toString());
        new Controller(repo, false).allStep(); // display off
        return state;
    }

    @Test void example1PrintsTwo() throws MyException {
        PrgState state = run(Examples.EX1);
        assertTrue(state.getExeStack().isEmpty());
        assertEquals(1, state.getOut().size());
        assertEquals(new IntValue(2), state.getOut().get(0));
    }

    @Test void example2PrintsEighteen() throws MyException {
        PrgState state = run(Examples.EX2);
        assertTrue(state.getExeStack().isEmpty());
        assertEquals(new IntValue(18), state.getOut().get(0));
    }

    @Test void example3PrintsTwo() throws MyException {
        PrgState state = run(Examples.EX3);
        assertTrue(state.getExeStack().isEmpty());
        assertEquals(new IntValue(2), state.getOut().get(0));
    }

    @Test void oneStepOnEmptyStackThrows() throws MyException {
        PrgState state = run(new NopStmt());
        Controller c = new Controller(new Repository(state, dir.resolve("log2.txt").toString()), false);
        var ex = assertThrows(StatementException.class, () -> c.oneStep(state));
        assertEquals("execution stack is empty", ex.getMessage());
    }

    @Test void oneStepExecutesExactlyOneStatement() throws MyException {
        PrgState state = PrgState.of(Examples.EX1);
        Controller c = new Controller(new Repository(state, dir.resolve("log3.txt").toString()), false);
        c.oneStep(state); // S1: CompStmt -> pushes two statements
        assertFalse(state.getExeStack().isEmpty());
        assertEquals(0, state.getOut().size());
    }

    @Test void labExampleThrowsTypeMismatch() {
        var ex = assertThrows(StatementException.class, () -> run(Examples.EX_LAB));
        assertEquals("declared type of variable a and type of the assigned expression do not match",
                ex.getMessage());
    }

    // ---- log file
    @Test void logFileContainsTheFiveSectionsInOrder() throws Exception {
        run(Examples.EX1);
        String log = Files.readString(dir.resolve("log.txt"));
        int a = log.indexOf("ExeStack:"), b = log.indexOf("SymTable:"),
            c = log.indexOf("Out:"), d = log.indexOf("FileTable:"), e = log.indexOf("Heap:");
        assertTrue(0 <= a && a < b && b < c && c < d && d < e);
    }

    @Test void logFileHoldsTheInitialStateAndTheStateAfterEveryStep() throws Exception {
        run(Examples.EX1); // 5 steps -> 6 states
        String log = Files.readString(dir.resolve("log.txt"));
        assertEquals(6, log.split("ExeStack:", -1).length - 1);
    }

    @Test void logFileEndsWithTheFinalOutput() throws Exception {
        run(Examples.EX2);
        String log = Files.readString(dir.resolve("log.txt"));
        assertTrue(log.contains("a --> 17"));
        assertTrue(log.contains("b --> 18"));
        assertTrue(log.stripTrailing().endsWith("Out:\n18\nFileTable:\nHeap:"));
    }

    @Test void theStateBeforeTheFailingStepIsStillLogged() {
        assertThrows(StatementException.class, () -> run(Examples.EX_LAB));
        // the failing statement was popped before it threw: the log has the states up to there
        assertDoesNotThrow(() -> assertTrue(Files.readString(dir.resolve("log.txt")).contains("a --> false")));
    }

    // ---- A3: files and relational expressions
    @Test void fileExampleReadsBothNumbersAndClosesTheFile() throws Exception {
        Path in = dir.resolve("test.in");
        Files.writeString(in, "15\n50\n");
        PrgState s = run(Examples.fileExample(in.toString()));
        assertEquals(2, s.getOut().size());
        assertEquals(new IntValue(15), s.getOut().get(0));
        assertEquals(new IntValue(50), s.getOut().get(1));
        assertTrue(s.getFileTable().toMap().isEmpty());
    }

    @Test void fileExampleWithAnEmptyFilePrintsZeroTwice() throws Exception {
        Path in = dir.resolve("empty.in");
        Files.writeString(in, "");
        PrgState s = run(Examples.fileExample(in.toString()));
        assertEquals(new IntValue(0), s.getOut().get(0));
        assertEquals(new IntValue(0), s.getOut().get(1));
    }

    @Test void fileExampleWithAMissingFileThrowsAStatementException() {
        var ex = assertThrows(StatementException.class,
                () -> run(Examples.fileExample(dir.resolve("missing.in").toString())));
        assertTrue(ex.getMessage().startsWith("openRFile: cannot open"));
    }

    @Test void fileExampleLogShowsTheOpenFileInTheFileTable() throws Exception {
        Path in = dir.resolve("test.in");
        Files.writeString(in, "15\n50\n");
        run(Examples.fileExample(in.toString()));
        String log = Files.readString(dir.resolve("log.txt"));
        assertTrue(log.contains("FileTable:\n" + in));
    }

    @Test void example5PrintsFive() throws MyException {
        PrgState state = run(Examples.EX5);
        assertEquals(1, state.getOut().size());
        assertEquals(new IntValue(5), state.getOut().get(0));
    }

    @Test void example6PrintsTrue() throws MyException {
        PrgState state = run(Examples.EX6);
        assertEquals(1, state.getOut().size());
        assertEquals(new BoolValue(true), state.getOut().get(0));
    }
}
