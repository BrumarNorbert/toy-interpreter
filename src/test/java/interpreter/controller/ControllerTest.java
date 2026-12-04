package interpreter.controller;

import static org.junit.jupiter.api.Assertions.*;

import interpreter.exceptions.MyException;
import interpreter.exceptions.StatementException;
import interpreter.model.PrgState;
import interpreter.model.exp.*;
import interpreter.model.stmt.*;
import interpreter.model.type.*;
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
        assertEquals("program state stack is empty", ex.getMessage());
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

    @Test void logFileHoldsTheInitialStateAndTwoBlocksPerStep() throws Exception {
        run(Examples.EX1); // 5 steps: initial state + (before GC, after GC) per step = 11 blocks
        String log = Files.readString(dir.resolve("log.txt"));
        assertEquals(11, log.split("ExeStack:", -1).length - 1);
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

    @Test void exampleWithNotEqualPrintsTrue() throws MyException {
        PrgState state = run(Examples.EX_REL);
        assertEquals(1, state.getOut().size());
        assertEquals(new BoolValue(true), state.getOut().get(0));
    }

    // ---- A4: garbage collection inside the controller
    private static IExp num(int n) { return new ValueExp(new IntValue(n)); }

    // Ref int v; new(v, 20); Ref Ref int a; new(a, v); new(v, 30); print(rH(rH(a)))   (Ex9)
    private static IStmt ex9() {
        return new CompStmt(new VarDeclStmt("v", new RefType(new IntType())),
                new CompStmt(new NewStmt("v", num(20)),
                        new CompStmt(new VarDeclStmt("a", new RefType(new RefType(new IntType()))),
                                new CompStmt(new NewStmt("a", new VarExp("v")),
                                        new CompStmt(new NewStmt("v", num(30)),
                                                new PrintStmt(new ReadHeapExp(new ReadHeapExp(new VarExp("a")))))))));
    }

    @Test void ex9PrintsTwentyWithTheSafeCollector() throws MyException {
        PrgState state = run(ex9());
        assertEquals(1, state.getOut().size());
        assertEquals(new IntValue(20), state.getOut().get(0));
    }

    @Test void ex9KeepsAllThreeLocationsBecauseTheyAreAllReachable() throws MyException {
        PrgState state = run(ex9());
        assertEquals(java.util.Set.of(1, 2, 3), state.getHeap().getContent().keySet());
    }

    @Test void anUnreachableLocationIsRemovedAfterTheStep() throws MyException {
        // Ref int v; new(v, 20); new(v, 30): location 1 is garbage as soon as v points to 2
        PrgState state = run(new CompStmt(new VarDeclStmt("v", new RefType(new IntType())),
                new CompStmt(new NewStmt("v", num(20)), new NewStmt("v", num(30)))));
        assertEquals(java.util.Set.of(2), state.getHeap().getContent().keySet());
        assertEquals(new IntValue(30), state.getHeap().get(2));
    }

    @Test void theLogShowsTheHeapBeforeAndAfterTheCollection() throws Exception {
        run(new CompStmt(new VarDeclStmt("v", new RefType(new IntType())),
                new CompStmt(new NewStmt("v", num(20)), new NewStmt("v", num(30)))));
        String log = Files.readString(dir.resolve("log.txt"));
        // before the collection both locations exist, after it only location 2
        assertTrue(log.contains("Heap:\n1 --> 20\n2 --> 30\n"));
        assertTrue(log.stripTrailing().endsWith("Heap:\n2 --> 30"));
    }

    // ---- A4: the examples of the lab sheet
    private static final IntType INT = new IntType();

    @Test void example6HasTheExpectedHeapSymTableAndOut() throws MyException {
        PrgState s = run(Examples.EX6);
        assertEquals(java.util.Map.of(1, new IntValue(20), 2, new RefValue(1, INT)), s.getHeap().getContent());
        assertEquals(java.util.Map.of("v", new RefValue(1, INT), "a", new RefValue(2, new RefType(INT))),
                s.getSymTable().toMap());
        assertEquals(java.util.List.of(new RefValue(1, INT), new RefValue(2, new RefType(INT))),
                s.getOut().toList());
    }

    @Test void example7PrintsTwentyAndTwentyFive() throws MyException {
        PrgState s = run(Examples.EX7);
        assertEquals(java.util.List.of(new IntValue(20), new IntValue(25)), s.getOut().toList());
        assertEquals(java.util.Set.of(1, 2), s.getHeap().getContent().keySet());
    }

    @Test void example8WritesToTheHeap() throws MyException {
        PrgState s = run(Examples.EX8);
        assertEquals(java.util.List.of(new IntValue(20), new IntValue(35)), s.getOut().toList());
        assertEquals(java.util.Map.of(1, new IntValue(30)), s.getHeap().getContent());
        assertEquals(java.util.Map.of("v", new RefValue(1, INT)), s.getSymTable().toMap());
    }

    @Test void example9PrintsTwentyThanksToTheSafeCollector() throws MyException {
        assertEquals(java.util.List.of(new IntValue(20)), run(Examples.EX9).getOut().toList());
    }

    @Test void example10CountsDownFromFourToZero() throws MyException {
        assertEquals(java.util.List.of(new IntValue(4), new IntValue(3), new IntValue(2),
                new IntValue(1), new IntValue(0)), run(Examples.EX10).getOut().toList());
    }

    @Test void theMenuListHasTenNumberedExamplesFirst() {
        assertEquals(Examples.EX1, Examples.ALL.get(0));
        assertEquals(Examples.EX10, Examples.ALL.get(9));
    }
}
