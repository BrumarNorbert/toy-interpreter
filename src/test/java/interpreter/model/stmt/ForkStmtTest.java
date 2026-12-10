package interpreter.model.stmt;

import static interpreter.TestUtil.*;
import static org.junit.jupiter.api.Assertions.*;

import interpreter.exceptions.MyException;
import interpreter.model.PrgState;
import interpreter.model.exp.*;
import interpreter.model.type.*;
import interpreter.model.value.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ForkStmtTest {
    private PrgState parent;

    @BeforeEach
    void setUp() throws MyException {
        parent = PrgState.of(new NopStmt());
        parent.getExeStack().pop();
        new VarDeclStmt("v", new IntType()).execute(parent);
    }

    @Test
    void forkCreatesAChildWithACopyOfTheSymTableAndTheSharedStructures() throws MyException {
        var body = new AssignStmt("v", new ValueExp(new IntValue(32)));
        PrgState child = new ForkStmt(body).execute(parent).orElseThrow();

        assertNotEquals(parent.getId(), child.getId());
        assertSame(parent.getHeap(), child.getHeap());                // shared
        assertSame(parent.getOut(), child.getOut());                  // shared
        assertSame(parent.getFileTable(), child.getFileTable());      // shared
        assertNotSame(parent.getSymTable(), child.getSymTable());     // a copy
        assertNotSame(parent.getExeStack(), child.getExeStack());     // its own stack

        child.oneStep(); // v = 32 in the child
        assertEquals(new IntValue(32), child.getSymTable().lookup("v"));
        assertEquals(new IntValue(0), parent.getSymTable().lookup("v"));
    }

    @Test void theChildStartsWithTheForkedStatementOnItsStack() throws MyException {
        IStmt body = new PrintStmt(num(1));
        PrgState child = new ForkStmt(body).execute(parent).orElseThrow();
        assertSame(body, child.getExeStack().pop());
        assertTrue(child.getExeStack().isEmpty());
    }

    @Test void theChildStartsWithTheVariablesOfTheParent() throws MyException {
        new AssignStmt("v", num(10)).execute(parent);
        PrgState child = new ForkStmt(new NopStmt()).execute(parent).orElseThrow();
        assertEquals(new IntValue(10), child.getSymTable().lookup("v"));
    }

    @Test void aChangeInTheParentAfterTheForkIsNotSeenByTheChild() throws MyException {
        PrgState child = new ForkStmt(new NopStmt()).execute(parent).orElseThrow();
        new AssignStmt("v", num(7)).execute(parent);
        assertEquals(new IntValue(0), child.getSymTable().lookup("v"));
    }

    @Test void theHeapIsSharedSoANewInTheChildIsSeenByTheParent() throws MyException {
        new VarDeclStmt("r", new RefType(new IntType())).execute(parent);
        PrgState child = new ForkStmt(new NewStmt("r", num(5))).execute(parent).orElseThrow();
        child.oneStep();
        assertEquals(new IntValue(5), parent.getHeap().get(1));
    }

    @Test void outIsSharedSoAPrintInTheChildIsSeenByTheParent() throws MyException {
        PrgState child = new ForkStmt(new PrintStmt(num(3))).execute(parent).orElseThrow();
        child.oneStep();
        assertEquals(new IntValue(3), parent.getOut().get(0));
    }

    @Test void forkDoesNotChangeTheParentStack() throws MyException {
        new ForkStmt(new NopStmt()).execute(parent);
        assertTrue(parent.getExeStack().isEmpty());
    }

    @Test void forkInsideForkCreatesAGrandchild() throws MyException {
        PrgState child = new ForkStmt(new ForkStmt(new NopStmt())).execute(parent).orElseThrow();
        PrgState grandchild = child.oneStep().orElseThrow();
        assertNotEquals(child.getId(), grandchild.getId());
        assertSame(parent.getHeap(), grandchild.getHeap());
    }

    @Test void toStringIsInfixForm() {
        assertEquals("fork(print(1))", new ForkStmt(new PrintStmt(num(1))).toString());
    }
}
