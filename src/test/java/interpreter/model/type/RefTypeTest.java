package interpreter.model.type;

import static org.junit.jupiter.api.Assertions.*;

import interpreter.TestUtil;
import interpreter.exceptions.MyException;
import interpreter.model.PrgState;
import interpreter.model.stmt.VarDeclStmt;
import interpreter.model.value.RefValue;
import org.junit.jupiter.api.Test;

class RefTypeTest {
    @Test void defaultValueIsTheNullReferenceOfTheInnerType() {
        assertEquals(new RefValue(0, new IntType()), new RefType(new IntType()).defaultValue());
        assertEquals(new RefValue(0, new RefType(new IntType())),
                new RefType(new RefType(new IntType())).defaultValue());
    }

    @Test void refVariableGetsTheDefaultValueWhenDeclared() throws MyException {
        PrgState state = TestUtil.freshState();
        new VarDeclStmt("v", new RefType(new IntType())).execute(state);
        assertEquals(new RefValue(0, new IntType()), state.getSymTable().lookup("v"));
    }

    @Test void nestedRefTypesAreComparedRecursively() {
        var refRefInt = new RefType(new RefType(new IntType()));
        assertEquals(new RefType(new RefType(new IntType())), refRefInt);
        assertNotEquals(new RefType(new IntType()), refRefInt);
        assertNotEquals(new RefType(new IntType()), new RefType(new BoolType()));
    }

    @Test void hashCodeMatchesEquals() {
        assertEquals(new RefType(new IntType()).hashCode(), new RefType(new IntType()).hashCode());
    }

    @Test void toStringShowsTheNesting() {
        assertEquals("Ref(int)", new RefType(new IntType()).toString());
        assertEquals("Ref(Ref(int))", new RefType(new RefType(new IntType())).toString());
    }
}
