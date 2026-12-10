package interpreter.model.stmt;

import static interpreter.TestUtil.*;
import static org.junit.jupiter.api.Assertions.*;

import interpreter.controller.Controller;
import interpreter.exceptions.MyException;
import interpreter.exceptions.StatementException;
import interpreter.model.PrgState;
import interpreter.model.exp.*;
import interpreter.model.type.IntType;
import interpreter.model.value.IntValue;
import interpreter.repository.Repository;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class WhileStmtTest {
    @TempDir
    Path dir;

    private PrgState state;

    @BeforeEach void setUp() { state = freshState(); }

    // int n; int c; n = N; c = 0; (while (n > 0) (n = n - 1; c = c + 1))
    private IStmt countingLoop(int times) {
        IExp cond = new RelationalExp(RelOp.GT, new VarExp("n"), num(0));
        IStmt body = new CompStmt(
                new AssignStmt("n", new ArithExp(ArithOp.SUB, new VarExp("n"), num(1))),
                new AssignStmt("c", new ArithExp(ArithOp.ADD, new VarExp("c"), num(1))));
        return new CompStmt(new VarDeclStmt("n", new IntType()),
                new CompStmt(new VarDeclStmt("c", new IntType()),
                        new CompStmt(new AssignStmt("n", num(times)),
                                new CompStmt(new AssignStmt("c", num(0)), new WhileStmt(cond, body)))));
    }

    private PrgState run(IStmt program) throws MyException {
        PrgState s = PrgState.of(program);
        try {
            new Controller(new Repository(s, dir.resolve("log.txt").toString()), false).allStep();
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
        return s;
    }

    @Test void falseConditionLeavesTheStackUnchanged() throws MyException {
        new WhileStmt(bool(false), new NopStmt()).execute(state);
        assertTrue(state.getExeStack().isEmpty());
    }

    @Test void trueConditionPushesTheLoopAndThenTheBodyOnTop() throws MyException {
        IStmt body = new PrintStmt(num(1));
        var loop = new WhileStmt(bool(true), body);
        loop.execute(state);
        assertSame(body, state.getExeStack().pop()); // the body runs first
        assertSame(loop, state.getExeStack().pop()); // then the loop is checked again
        assertTrue(state.getExeStack().isEmpty());
    }

    @Test void aLoopThatRunsZeroTimes() throws MyException {
        assertEquals(new IntValue(0), run(countingLoop(0)).getSymTable().lookup("c"));
    }

    @Test void aLoopThatRunsOnce() throws MyException {
        assertEquals(new IntValue(1), run(countingLoop(1)).getSymTable().lookup("c"));
    }

    @Test void aLoopThatRunsSeveralTimes() throws MyException {
        PrgState s = run(countingLoop(5));
        assertEquals(new IntValue(5), s.getSymTable().lookup("c"));
        assertEquals(new IntValue(0), s.getSymTable().lookup("n"));
    }

    @Test void nonBooleanConditionThrows() {
        var loop = new WhileStmt(num(1), new NopStmt());
        assertThrows(StatementException.class, () -> loop.execute(state));
    }

    @Test void toStringIsInfixForm() {
        assertEquals("(while (true) nop)", new WhileStmt(bool(true), new NopStmt()).toString());
    }
}
