package interpreter.controller;

import interpreter.exceptions.MyException;
import interpreter.model.PrgState;
import interpreter.repository.IRepository;

public class Controller {
    private final IRepository repo;
    private final boolean displayFlag;

    public Controller(IRepository repo, boolean displayFlag) {
        this.repo = repo;
        this.displayFlag = displayFlag;
    }

    public PrgState oneStep(PrgState state) throws MyException {
        state.oneStep(); // the step itself now lives in PrgState; no thread is created yet
        return state;
    }

    // one program state only, until the scheduler is written
    public void allStep() throws MyException {
        PrgState prg = repo.getPrgList().get(0);
        repo.logPrgStateExec(prg);
        display(prg);
        while (!prg.getExeStack().isEmpty()) {
            oneStep(prg);
            repo.logPrgStateExec(prg);   // the state before the collection
            prg.getHeap().setContent(GarbageCollector.safeGarbageCollector(
                    GarbageCollector.getAddrFromSymTable(prg.getSymTable().toMap().values()),
                    prg.getHeap().getContent()));
            repo.logPrgStateExec(prg);   // the state after the collection
            display(prg);
        }
    }

    private void display(PrgState prg) {
        if (displayFlag) System.out.println(prg);
    }
}
