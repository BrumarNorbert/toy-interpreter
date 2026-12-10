package interpreter.view;

import static org.junit.jupiter.api.Assertions.*;

import interpreter.controller.Controller;
import interpreter.model.PrgState;
import interpreter.repository.Repository;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RunExampleCommandTest {
    @TempDir
    Path dir;

    private final PrintStream realOut = System.out;
    private ByteArrayOutputStream captured;

    @BeforeEach void captureConsole() {
        captured = new ByteArrayOutputStream();
        System.setOut(new PrintStream(captured, true));
    }

    @AfterEach void restoreConsole() { System.setOut(realOut); }

    private RunExampleCommand command(interpreter.model.stmt.IStmt program) {
        var repo = new Repository(PrgState.of(program), dir.resolve("log.txt").toString());
        return new RunExampleCommand("1", "example", new Controller(repo, false));
    }

    @Test void commandKnowsItsKeyAndDescription() {
        var c = command(Examples.EX1);
        assertEquals("1", c.getKey());
        assertEquals("example", c.getDescription());
    }

    @Test void anExampleRunsOnlyOnce() {
        var c = command(Examples.EX1);
        c.execute();
        c.execute();
        assertTrue(captured.toString().contains("This example has already been executed."));
    }

    @Test void interpreterErrorsAreCaughtAndPrintedAsMessages() {
        command(Examples.EX_LAB).execute(); // the lab example: type mismatch
        assertTrue(captured.toString().contains(
                "Error: declared type of variable a and type of the assigned expression do not match"));
    }

    @Test void aSuccessfulRunPrintsNoError() {
        command(Examples.EX2).execute();
        assertFalse(captured.toString().contains("Error"));
    }

    @Test void theForkExampleRunsFromTheCommandAndPrintsTheStatesOfBothThreads() {
        var repo = new Repository(PrgState.of(Examples.EX11), dir.resolve("log.txt").toString());
        new RunExampleCommand("11", "fork", new Controller(repo, true)).execute();
        String console = captured.toString();
        assertFalse(console.contains("Error"));
        assertTrue(console.contains("Out: {10, 30, 32, 30}"));
        assertEquals(2, console.lines().filter(l -> l.startsWith("Id: ")).distinct().count()); // main + child
    }

    @Test void anErrorInAChildThreadIsPrintedAsAMessage() {
        var failing = new interpreter.model.stmt.ForkStmt(new interpreter.model.stmt.PrintStmt(
                new interpreter.model.exp.ArithExp(interpreter.model.exp.ArithOp.DIV,
                        new interpreter.model.exp.ValueExp(new interpreter.model.value.IntValue(1)),
                        new interpreter.model.exp.ValueExp(new interpreter.model.value.IntValue(0)))));
        command(failing).execute();
        assertTrue(captured.toString().contains("Error: division by zero"));
    }
}
