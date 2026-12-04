package interpreter.model.stmt;

import static interpreter.TestUtil.*;
import static org.junit.jupiter.api.Assertions.*;

import interpreter.exceptions.MyException;
import interpreter.model.PrgState;
import interpreter.model.exp.*;
import interpreter.model.type.*;
import interpreter.model.value.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The statements of A2-A4 change the state they receive but never create a thread. */
class ExecuteReturnsEmptyTest {
    @TempDir
    Path dir;

    private PrgState state;

    @BeforeEach
    void setUp() throws MyException {
        state = freshState();
        new VarDeclStmt("x", new IntType()).execute(state);
        new VarDeclStmt("r", new RefType(new IntType())).execute(state);
    }

    @AfterEach
    void closeReaders() throws Exception {
        for (var reader : state.getFileTable().toMap().values()) reader.close();
    }

    private static final Optional<PrgState> EMPTY = Optional.empty();

    @Test void compStmt() throws MyException { assertEquals(EMPTY, new CompStmt(new NopStmt(), new NopStmt()).execute(state)); }
    @Test void varDeclStmt() throws MyException { assertEquals(EMPTY, new VarDeclStmt("y", new BoolType()).execute(state)); }
    @Test void assignStmt() throws MyException { assertEquals(EMPTY, new AssignStmt("x", num(1)).execute(state)); }
    @Test void printStmt() throws MyException { assertEquals(EMPTY, new PrintStmt(num(1)).execute(state)); }
    @Test void ifStmt() throws MyException { assertEquals(EMPTY, new IfStmt(bool(true), new NopStmt(), new NopStmt()).execute(state)); }
    @Test void nopStmt() throws MyException { assertEquals(EMPTY, new NopStmt().execute(state)); }
    @Test void whileStmt() throws MyException { assertEquals(EMPTY, new WhileStmt(bool(true), new NopStmt()).execute(state)); }
    @Test void newStmt() throws MyException { assertEquals(EMPTY, new NewStmt("r", num(5)).execute(state)); }

    @Test void writeHeapStmt() throws MyException {
        new NewStmt("r", num(5)).execute(state);
        assertEquals(EMPTY, new WriteHeapStmt("r", num(6)).execute(state));
    }

    @Test void fileStatements() throws Exception {
        Path f = Files.writeString(dir.resolve("n.in"), "3\n");
        var file = new ValueExp(new StringValue(f.toString()));
        assertEquals(EMPTY, new OpenRFileStmt(file).execute(state));
        assertEquals(EMPTY, new ReadFileStmt(file, "x").execute(state));
        assertEquals(EMPTY, new CloseRFileStmt(file).execute(state));
    }
}
