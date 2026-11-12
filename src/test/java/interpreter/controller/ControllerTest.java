package interpreter.controller;

import static org.junit.jupiter.api.Assertions.*;

import interpreter.exceptions.MyException;
import interpreter.exceptions.StatementException;
import interpreter.model.PrgState;
import interpreter.model.stmt.*;
import interpreter.model.value.*;
import interpreter.repository.Repository;
import interpreter.view.Examples;
import org.junit.jupiter.api.Test;

class ControllerTest {
    private static PrgState newState(IStmt program) {
        return PrgState.of(program);
    }

    private static PrgState run(IStmt program) throws MyException {
        PrgState state = newState(program);
        new Controller(new Repository(state), false).allStep(); // display off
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
        Controller c = new Controller(new Repository(state), false);
        var ex = assertThrows(StatementException.class, () -> c.oneStep(state));
        assertEquals("execution stack is empty", ex.getMessage());
    }

    @Test void oneStepExecutesExactlyOneStatement() throws MyException {
        PrgState state = newState(Examples.EX1);
        Controller c = new Controller(new Repository(state), false);
        c.oneStep(state); // S1: CompStmt -> pushes two statements
        assertFalse(state.getExeStack().isEmpty());
        assertEquals(0, state.getOut().size());
    }

    @Test void labExampleThrowsTypeMismatch() {
        var ex = assertThrows(StatementException.class, () -> run(Examples.EX4));
        assertEquals("declared type of variable a and type of the assigned expression do not match",
                ex.getMessage());
    }
}
