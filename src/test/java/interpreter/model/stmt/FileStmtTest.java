package interpreter.model.stmt;

import static org.junit.jupiter.api.Assertions.*;

import interpreter.exceptions.ExpressionException;
import interpreter.exceptions.MyException;
import interpreter.exceptions.StatementException;
import interpreter.model.PrgState;
import interpreter.model.exp.*;
import interpreter.model.type.*;
import interpreter.model.value.*;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FileStmtTest {
    @TempDir
    Path dir; // a new empty folder for every test

    private PrgState state;
    private ValueExp file;      // the expression "<dir>/numbers.in", which contains 7
    private StringValue fileKey;

    @BeforeEach
    void setUp() throws Exception {
        Path f = dir.resolve("numbers.in");
        Files.writeString(f, "7\n");
        fileKey = new StringValue(f.toString());
        file = new ValueExp(fileKey);
        state = PrgState.of(new NopStmt());
        new VarDeclStmt("x", new IntType()).execute(state);
    }

    @AfterEach
    void closeOpenReaders() throws IOException { // Windows cannot delete a temp dir with open files
        for (var reader : state.getFileTable().toMap().values()) reader.close();
    }

    private Path write(String name, String content) throws IOException {
        return Files.writeString(dir.resolve(name), content);
    }

    // ---- S8 openRFile
    @Test void openAddsTheFileToTheFileTable() throws MyException {
        new OpenRFileStmt(file).execute(state);
        assertTrue(state.getFileTable().isDefined(fileKey));
    }

    @Test void openWithNonStringExpressionThrows() {
        assertThrows(StatementException.class,
                () -> new OpenRFileStmt(new ValueExp(new IntValue(1))).execute(state));
    }

    @Test void openingTheSameFileTwiceThrows() throws MyException {
        new OpenRFileStmt(file).execute(state);
        assertThrows(StatementException.class, () -> new OpenRFileStmt(file).execute(state));
    }

    @Test void openingAMissingFileThrows() {
        var missing = new ValueExp(new StringValue(dir.resolve("nope.in").toString()));
        assertThrows(StatementException.class, () -> new OpenRFileStmt(missing).execute(state));
        assertTrue(state.getFileTable().toMap().isEmpty());
    }

    @Test void openPropagatesExpressionErrors() {
        assertThrows(ExpressionException.class,
                () -> new OpenRFileStmt(new VarExp("undefined")).execute(state));
    }

    // ---- S9 readFile
    @Test void readGivesTheNextNumberThenZeroAtTheEnd() throws MyException {
        new OpenRFileStmt(file).execute(state);
        new ReadFileStmt(file, "x").execute(state);
        assertEquals(new IntValue(7), state.getSymTable().lookup("x"));
        new ReadFileStmt(file, "x").execute(state);
        assertEquals(new IntValue(0), state.getSymTable().lookup("x"));
    }

    @Test void readGoesThroughTheNumbersInOrder() throws Exception {
        var two = new ValueExp(new StringValue(write("two.in", "15\n50\n").toString()));
        new OpenRFileStmt(two).execute(state);
        new ReadFileStmt(two, "x").execute(state);
        assertEquals(new IntValue(15), state.getSymTable().lookup("x"));
        new ReadFileStmt(two, "x").execute(state);
        assertEquals(new IntValue(50), state.getSymTable().lookup("x"));
    }

    @Test void readOfAnEmptyFileGivesZero() throws Exception {
        var empty = new ValueExp(new StringValue(write("empty.in", "").toString()));
        new OpenRFileStmt(empty).execute(state);
        new ReadFileStmt(empty, "x").execute(state);
        assertEquals(new IntValue(0), state.getSymTable().lookup("x"));
    }

    @Test void readIntoUndeclaredVariableThrows() throws MyException {
        new OpenRFileStmt(file).execute(state);
        assertThrows(StatementException.class, () -> new ReadFileStmt(file, "y").execute(state));
    }

    @Test void readIntoNonIntVariableThrows() throws MyException {
        new VarDeclStmt("b", new BoolType()).execute(state);
        new OpenRFileStmt(file).execute(state);
        assertThrows(StatementException.class, () -> new ReadFileStmt(file, "b").execute(state));
    }

    @Test void readWithNonStringExpressionThrows() {
        assertThrows(StatementException.class,
                () -> new ReadFileStmt(new ValueExp(new IntValue(1)), "x").execute(state));
    }

    @Test void readFromAFileThatIsNotOpenThrows() {
        assertThrows(StatementException.class, () -> new ReadFileStmt(file, "x").execute(state));
    }

    @Test void readOfANonIntegerLineThrows() throws Exception {
        var bad = new ValueExp(new StringValue(write("bad.in", "abc\n").toString()));
        new OpenRFileStmt(bad).execute(state);
        var ex = assertThrows(StatementException.class, () -> new ReadFileStmt(bad, "x").execute(state));
        assertTrue(ex.getMessage().contains("is not an integer"));
    }

    // ---- S10 closeRFile
    @Test void closeRemovesTheFileFromTheFileTable() throws MyException {
        new OpenRFileStmt(file).execute(state);
        new CloseRFileStmt(file).execute(state);
        assertFalse(state.getFileTable().isDefined(fileKey));
    }

    @Test void closingAFileThatIsNotOpenThrows() {
        assertThrows(StatementException.class, () -> new CloseRFileStmt(file).execute(state));
    }

    @Test void closeWithNonStringExpressionThrows() {
        assertThrows(StatementException.class,
                () -> new CloseRFileStmt(new ValueExp(new IntValue(1))).execute(state));
    }

    @Test void aClosedFileCanBeOpenedAgain() throws MyException {
        new OpenRFileStmt(file).execute(state);
        new CloseRFileStmt(file).execute(state);
        new OpenRFileStmt(file).execute(state);
        assertTrue(state.getFileTable().isDefined(fileKey));
    }

    @Test void toStringIsInfixForm() {
        assertEquals("openRFile(f)", new OpenRFileStmt(new VarExp("f")).toString());
        assertEquals("readFile(f, x)", new ReadFileStmt(new VarExp("f"), "x").toString());
        assertEquals("closeRFile(f)", new CloseRFileStmt(new VarExp("f")).toString());
    }
}
