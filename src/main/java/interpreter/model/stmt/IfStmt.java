package interpreter.model.stmt;

import interpreter.exceptions.MyException;
import interpreter.exceptions.StatementException;
import interpreter.model.PrgState;
import java.util.Optional;
import interpreter.model.exp.IExp;
import interpreter.model.value.BoolValue;

public record IfStmt(IExp cond, IStmt thenS, IStmt elseS) implements IStmt { // S5
    @Override public Optional<PrgState> execute(PrgState state) throws MyException {
        if (!(cond.eval(state.getSymTable(), state.getHeap()) instanceof BoolValue(boolean c)))
            throw new StatementException("condition " + cond + " is not a boolean");
        state.getExeStack().push(c ? thenS : elseS);
        return Optional.empty();
    }
    @Override public String toString() {
        return "(if " + cond + " then " + thenS + " else " + elseS + ")";
    }
}
