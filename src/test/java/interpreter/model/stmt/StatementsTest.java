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

class StatementsTest {
    private PrgState state;

    @BeforeEach void setUp() { state = freshState(); }

    // ---- S1 CompStmt
    @Test void compStmtPushesSecondThenFirst() throws MyException {
        IStmt s1 = new NopStmt(), s2 = new PrintStmt(num(1));
        new CompStmt(s1, s2).execute(state);
        assertSame(s1, state.getExeStack().pop());
        assertSame(s2, state.getExeStack().pop());
        assertTrue(state.getExeStack().isEmpty());
    }

    // ---- S2 AssignStmt
    @Test void assignUpdatesTheVariable() throws MyException {
        new VarDeclStmt("v", new IntType()).execute(state);
        new AssignStmt("v", num(2)).execute(state);
        assertEquals(new IntValue(2), state.getSymTable().lookup("v"));
    }

    @Test void assignToUndeclaredVariableThrows() {
        assertThrows(StatementException.class, () -> new AssignStmt("v", num(2)).execute(state));
    }

    @Test void assignWithTypeMismatchThrows() throws MyException {
        new VarDeclStmt("v", new IntType()).execute(state);
        assertThrows(StatementException.class, () -> new AssignStmt("v", bool(true)).execute(state));
    }

    @Test void assignPropagatesExpressionErrors() throws MyException {
        new VarDeclStmt("v", new IntType()).execute(state);
        var e = new ArithExp(ArithOp.DIV, num(1), num(0));
        assertThrows(ExpressionException.class, () -> new AssignStmt("v", e).execute(state));
    }

    // ---- S3 VarDeclStmt
    @Test void declarationAddsDefaultValues() throws MyException {
        new VarDeclStmt("i", new IntType()).execute(state);
        new VarDeclStmt("b", new BoolType()).execute(state);
        assertEquals(new IntValue(0), state.getSymTable().lookup("i"));
        assertEquals(new BoolValue(false), state.getSymTable().lookup("b"));
    }

    @Test void redeclaringAVariableThrows() throws MyException {
        new VarDeclStmt("v", new IntType()).execute(state);
        assertThrows(StatementException.class, () -> new VarDeclStmt("v", new BoolType()).execute(state));
    }

    // ---- S4 PrintStmt
    @Test void printAppendsToOut() throws MyException {
        new PrintStmt(num(7)).execute(state);
        new PrintStmt(bool(true)).execute(state);
        assertEquals(2, state.getOut().size());
        assertEquals(new IntValue(7), state.getOut().get(0));
        assertEquals(new BoolValue(true), state.getOut().get(1));
    }

    @Test void printOfUndefinedVariableThrows() {
        assertThrows(ExpressionException.class, () -> new PrintStmt(new VarExp("x")).execute(state));
    }

    // ---- S5 IfStmt
    @Test void ifTruePushesThenBranch() throws MyException {
        IStmt t = new PrintStmt(num(1)), f = new PrintStmt(num(2));
        new IfStmt(bool(true), t, f).execute(state);
        assertSame(t, state.getExeStack().pop());
        assertTrue(state.getExeStack().isEmpty());
    }

    @Test void ifFalsePushesElseBranch() throws MyException {
        IStmt t = new PrintStmt(num(1)), f = new PrintStmt(num(2));
        new IfStmt(bool(false), t, f).execute(state);
        assertSame(f, state.getExeStack().pop());
    }

    @Test void ifWithNonBooleanConditionThrows() {
        assertThrows(StatementException.class,
                () -> new IfStmt(num(1), new NopStmt(), new NopStmt()).execute(state));
    }

    // ---- S6 NopStmt
    @Test void nopLeavesTheStateUnchanged() throws MyException {
        new NopStmt().execute(state);
        assertTrue(state.getExeStack().isEmpty());
        assertEquals(0, state.getOut().size());
        assertEquals("{}", state.getSymTable().toString());
    }
}
