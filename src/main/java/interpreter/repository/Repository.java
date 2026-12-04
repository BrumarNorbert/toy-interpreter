package interpreter.repository;

import interpreter.exceptions.MyException;
import interpreter.exceptions.RepositoryException;
import interpreter.model.PrgState;
import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;

public class Repository implements IRepository {
    private List<PrgState> states = new ArrayList<>(); // one program state per thread
    private final String logFilePath;

    // only the main program is given here: the other states are created by fork
    public Repository(PrgState initial, String logFilePath) {
        states.add(initial);
        this.logFilePath = logFilePath;
    }

    // copies, so the controller and the repository never modify the same list by accident
    @Override public List<PrgState> getPrgList() { return new ArrayList<>(states); }

    @Override public void setPrgList(List<PrgState> prgList) { states = new ArrayList<>(prgList); }

    @Override
    public void logPrgStateExec(PrgState state) throws MyException {
        // append mode (true); try-with-resources closes the file after every write
        try (var logFile = new PrintWriter(new BufferedWriter(new FileWriter(logFilePath, true)))) {
            logFile.println(state.toLogString());
        } catch (IOException e) {
            throw new RepositoryException("cannot write the log file " + logFilePath
                    + ": " + e.getMessage());
        }
    }
}
