package interpreter;

import interpreter.model.PrgState;
import interpreter.model.adt.*;
import interpreter.model.exp.*;
import interpreter.model.stmt.*;
import interpreter.model.value.*;

public final class TestUtil {
    private TestUtil() {}

    /** A state with empty ExeStack, SymTable and Out (the nop pushed by the constructor is popped). */
    public static PrgState freshState() {
        PrgState s = new PrgState(new MyStack<>(), new MyDictionary<>(), new MyList<>(), new NopStmt());
        try { s.getExeStack().pop(); } catch (Exception e) { throw new IllegalStateException(e); }
        return s;
    }

    public static IExp num(int n) { return new ValueExp(new IntValue(n)); }
    public static IExp bool(boolean b) { return new ValueExp(new BoolValue(b)); }
}
