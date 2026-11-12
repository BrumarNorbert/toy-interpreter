package interpreter.model.type;

import static org.junit.jupiter.api.Assertions.*;

import interpreter.TestUtil;
import interpreter.exceptions.MyException;
import interpreter.model.PrgState;
import interpreter.model.stmt.VarDeclStmt;
import interpreter.model.value.StringValue;
import org.junit.jupiter.api.Test;

class StringTypeTest {
    @Test void defaultValueIsTheEmptyString() {
        assertEquals(new StringValue(""), new StringType().defaultValue());
    }

    @Test void stringVariableGetsTheDefaultValueWhenDeclared() throws MyException {
        PrgState state = TestUtil.freshState();
        new VarDeclStmt("s", new StringType()).execute(state);
        assertEquals(new StringValue(""), state.getSymTable().lookup("s"));
    }

    @Test void stringTypeIsDifferentFromIntAndBool() {
        assertEquals(new StringType(), new StringType());
        assertNotEquals(new StringType(), new IntType());
        assertNotEquals(new StringType(), new BoolType());
    }

    @Test void toStringIsString() { assertEquals("string", new StringType().toString()); }
}
