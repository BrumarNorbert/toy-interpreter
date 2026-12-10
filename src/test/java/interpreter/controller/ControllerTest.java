package interpreter.controller;

import static org.junit.jupiter.api.Assertions.*;

import interpreter.exceptions.MyException;
import interpreter.exceptions.ExpressionException;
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
        try {
            new Controller(repo, false).allStep(); // display off
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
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

    @Test void logFileHoldsABeforeAndAnAfterBlockForEveryRound() throws Exception {
        run(Examples.EX1); // 5 rounds (one step each) -> 5 * 2 = 10 blocks
        String log = Files.readString(dir.resolve("log.txt"));
        assertEquals(10, log.split("ExeStack:", -1).length - 1);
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
                new CompStmt(new NewStmt("v", num(20)),
                        new CompStmt(new NewStmt("v", num(30)), new NopStmt()))));
        assertEquals(java.util.Set.of(2), state.getHeap().getContent().keySet());
        assertEquals(new IntValue(30), state.getHeap().get(2));
    }

    @Test void theLogShowsTheHeapBeforeAndAfterTheCollection() throws Exception {
        run(new CompStmt(new VarDeclStmt("v", new RefType(new IntType())),
                new CompStmt(new NewStmt("v", num(20)),
                        new CompStmt(new NewStmt("v", num(30)), new NopStmt()))));
        String log = Files.readString(dir.resolve("log.txt"));
        // after new(v, 30) both locations exist; the collector runs before the next round, then only 2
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

    // ---- A5: the scheduler
    // int v; Ref int a; v = 10; new(a, 22);
    // fork(wH(a, 30); v = 32; print(v); print(rH(a))); print(v); print(rH(a))      (Ex11)
    private static IStmt ex11() {
        IStmt child = new CompStmt(new WriteHeapStmt("a", num(30)),
                new CompStmt(new AssignStmt("v", num(32)),
                        new CompStmt(new PrintStmt(new VarExp("v")),
                                new PrintStmt(new ReadHeapExp(new VarExp("a"))))));
        return new CompStmt(new VarDeclStmt("v", new IntType()),
                new CompStmt(new VarDeclStmt("a", new RefType(new IntType())),
                        new CompStmt(new AssignStmt("v", num(10)),
                                new CompStmt(new NewStmt("a", num(22)),
                                        new CompStmt(new ForkStmt(child),
                                                new CompStmt(new PrintStmt(new VarExp("v")),
                                                        new PrintStmt(new ReadHeapExp(new VarExp("a")))))))));
    }

    @Test void removeCompletedPrgKeepsOnlyTheRunningStates() throws MyException {
        PrgState running = PrgState.of(new NopStmt());
        PrgState finished = PrgState.of(new NopStmt());
        finished.oneStep();
        var controller = new Controller(new Repository(running, dir.resolve("l.txt").toString()), false);
        var kept = controller.removeCompletedPrg(new java.util.ArrayList<>(java.util.List.of(running, finished)));
        assertEquals(java.util.List.of(running), kept);
        kept.add(finished); // the result is a mutable list: the new threads are added to it
    }

    @Test void ex11GivesTheResultOfTheLabSheet() throws MyException {
        PrgState main = run(ex11());
        // the prints of the two threads happen in different rounds, so the order is fixed here
        assertEquals(java.util.List.of(new IntValue(10), new IntValue(30), new IntValue(32), new IntValue(30)),
                main.getOut().toList());
        assertEquals(java.util.Map.of(1, new IntValue(30)), main.getHeap().getContent());
        assertEquals(java.util.Map.of("v", new IntValue(10), "a", new RefValue(1, INT)),
                main.getSymTable().toMap());
    }

    @Test void theRepositoryKeepsTheStatesOfTheLastRound() throws Exception {
        PrgState main = PrgState.of(ex11());
        var repo = new Repository(main, dir.resolve("log.txt").toString());
        new Controller(repo, false).allStep();
        // the main thread finishes first (round 13); the child runs on alone until round 17
        var states = repo.getPrgList();
        assertEquals(1, states.size());
        PrgState child = states.get(0);
        assertNotEquals(main.getId(), child.getId());
        assertEquals(new IntValue(32), child.getSymTable().lookup("v"));
        assertEquals(new IntValue(10), main.getSymTable().lookup("v")); // the copy kept the threads apart
        assertFalse(child.isNotCompleted());
        assertFalse(main.isNotCompleted());
    }

    @Test void theLogShowsTheStatesOfBothThreadsWithTheirIds() throws Exception {
        PrgState state = PrgState.of(ex11());
        var repo = new Repository(state, dir.resolve("log.txt").toString());
        new Controller(repo, false).allStep();
        String log = Files.readString(dir.resolve("log.txt"));
        for (PrgState p : repo.getPrgList()) assertTrue(log.contains("Id: " + p.getId() + "\n"));
    }

    @Test void aLocationReachableOnlyFromAChildThreadIsNotCollected() throws MyException {
        // Ref int v; new(v, 20); fork(nop; nop; nop; print(rH(v))); new(v, 30)
        // after new(v, 30) the main thread no longer refers to location 1, the child still does
        IStmt child = new CompStmt(new NopStmt(), new CompStmt(new NopStmt(), new CompStmt(new NopStmt(),
                new PrintStmt(new ReadHeapExp(new VarExp("v"))))));
        PrgState main = run(new CompStmt(new VarDeclStmt("v", new RefType(new IntType())),
                new CompStmt(new NewStmt("v", num(20)),
                        new CompStmt(new ForkStmt(child), new NewStmt("v", num(30))))));
        assertEquals(java.util.List.of(new IntValue(20)), main.getOut().toList());
    }

    @Test void anErrorInAChildThreadReachesTheCallerAsAnInterpreterException() {
        // fork(print(1 / 0))
        IStmt child = new PrintStmt(new ArithExp(ArithOp.DIV, num(1), num(0)));
        var ex = assertThrows(ExpressionException.class, () -> run(new ForkStmt(child)));
        assertEquals("division by zero", ex.getMessage());
    }

    @Test void theSchedulerCanBeRunAgainAfterAnError() {
        assertThrows(ExpressionException.class,
                () -> run(new ForkStmt(new PrintStmt(new ArithExp(ArithOp.DIV, num(1), num(0))))));
        assertDoesNotThrow(() -> run(Examples.EX1)); // the executor of the first run was shut down
    }

    @Test void aForkInsideAWhileCreatesOneThreadPerIteration() throws Exception {
        // int n; n = 3; while (n > 0) (fork(print(n)); n = n - 1)
        // each child prints the value of n it was created with (it got a copy of the SymTable)
        IStmt program = new CompStmt(new VarDeclStmt("n", new IntType()),
                new CompStmt(new AssignStmt("n", num(3)),
                        new WhileStmt(new RelationalExp(RelOp.GT, new VarExp("n"), num(0)),
                                new CompStmt(new ForkStmt(new PrintStmt(new VarExp("n"))),
                                        new AssignStmt("n", new ArithExp(ArithOp.SUB, new VarExp("n"), num(1)))))));
        PrgState main = run(program);
        // the children may print in the same round: the order of Out is not fixed, the values are
        var printed = main.getOut().toList().stream().map(Object::toString).sorted().toList();
        assertEquals(java.util.List.of("1", "2", "3"), printed);
        assertEquals(new IntValue(0), main.getSymTable().lookup("n"));
    }
}
