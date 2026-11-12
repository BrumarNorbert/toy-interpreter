package interpreter.repository;

import static org.junit.jupiter.api.Assertions.*;

import interpreter.exceptions.MyException;
import interpreter.exceptions.RepositoryException;
import interpreter.model.PrgState;
import interpreter.model.stmt.NopStmt;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RepositoryTest {
    @TempDir
    Path dir;

    @Test void getCrtPrgReturnsTheInitialState() {
        PrgState state = PrgState.of(new NopStmt());
        assertSame(state, new Repository(state, dir.resolve("log.txt").toString()).getCrtPrg());
    }

    @Test void loggingTwiceAppendsToTheFile() throws Exception {
        var repo = new Repository(PrgState.of(new NopStmt()), dir.resolve("log.txt").toString());
        repo.logPrgStateExec();
        repo.logPrgStateExec();
        String log = Files.readString(dir.resolve("log.txt"));
        assertEquals(2, log.split("ExeStack:", -1).length - 1);
    }

    @Test void logIsWrittenInTheFormatOfToLogString() throws Exception {
        PrgState state = PrgState.of(new NopStmt());
        new Repository(state, dir.resolve("log.txt").toString()).logPrgStateExec();
        assertEquals(state.toLogString() + System.lineSeparator(),
                Files.readString(dir.resolve("log.txt")));
    }

    @Test void unwritableLogPathThrowsRepositoryException() {
        String bad = dir.resolve("no-such-folder").resolve("log.txt").toString();
        var repo = new Repository(PrgState.of(new NopStmt()), bad);
        assertThrows(RepositoryException.class, repo::logPrgStateExec);
    }

    @Test void repositoryExceptionIsAnInterpreterException() {
        assertInstanceOf(MyException.class, new RepositoryException("x"));
    }
}
