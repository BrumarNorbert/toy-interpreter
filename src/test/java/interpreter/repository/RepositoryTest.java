package interpreter.repository;

import static org.junit.jupiter.api.Assertions.*;

import interpreter.exceptions.MyException;
import interpreter.exceptions.RepositoryException;
import interpreter.model.PrgState;
import interpreter.model.stmt.NopStmt;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RepositoryTest {
    @TempDir
    Path dir;

    private String log() { return dir.resolve("log.txt").toString(); }

    @Test void theListHoldsOnlyTheMainProgramAtFirst() {
        PrgState main = PrgState.of(new NopStmt());
        List<PrgState> list = new Repository(main, log()).getPrgList();
        assertEquals(1, list.size());
        assertSame(main, list.get(0));
    }

    @Test void getPrgListReturnsACopy() {
        var repo = new Repository(PrgState.of(new NopStmt()), log());
        repo.getPrgList().add(PrgState.of(new NopStmt())); // changes only the copy
        assertEquals(1, repo.getPrgList().size());
    }

    @Test void setPrgListStoresACopy() {
        var repo = new Repository(PrgState.of(new NopStmt()), log());
        List<PrgState> list = new ArrayList<>(List.of(PrgState.of(new NopStmt()), PrgState.of(new NopStmt())));
        repo.setPrgList(list);
        list.clear(); // the repository is not affected
        assertEquals(2, repo.getPrgList().size());
    }

    @Test void loggingTwiceAppendsToTheFile() throws Exception {
        PrgState state = PrgState.of(new NopStmt());
        var repo = new Repository(state, log());
        repo.logPrgStateExec(state);
        repo.logPrgStateExec(state);
        String text = Files.readString(dir.resolve("log.txt"));
        assertEquals(2, text.split("ExeStack:", -1).length - 1);
    }

    @Test void logIsWrittenInTheFormatOfToLogString() throws Exception {
        PrgState state = PrgState.of(new NopStmt());
        new Repository(state, log()).logPrgStateExec(state);
        assertEquals(state.toLogString() + System.lineSeparator(), Files.readString(dir.resolve("log.txt")));
    }

    @Test void theStateToLogIsTheOneGivenNotAlwaysTheFirst() throws Exception {
        PrgState first = PrgState.of(new NopStmt());
        PrgState second = PrgState.of(new NopStmt());
        new Repository(first, log()).logPrgStateExec(second);
        assertTrue(Files.readString(dir.resolve("log.txt")).startsWith("Id: " + second.getId() + "\n"));
    }

    @Test void unwritableLogPathThrowsRepositoryException() {
        PrgState state = PrgState.of(new NopStmt());
        String bad = dir.resolve("no-such-folder").resolve("log.txt").toString();
        var repo = new Repository(state, bad);
        assertThrows(RepositoryException.class, () -> repo.logPrgStateExec(state));
    }

    @Test void repositoryExceptionIsAnInterpreterException() {
        assertInstanceOf(MyException.class, new RepositoryException("x"));
    }
}
