package interpreter.model.value;

import static org.junit.jupiter.api.Assertions.*;

import interpreter.model.type.StringType;
import org.junit.jupiter.api.Test;

class StringValueTest {
    @Test void equalStringValuesAreEqualAndHaveTheSameHashCode() {
        var a = new StringValue("test.in");
        var b = new StringValue("test.in");
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }

    @Test void differentStringValuesAreNotEqual() {
        assertNotEquals(new StringValue("a"), new StringValue("b"));
    }

    @Test void stringValueKnowsItsType() {
        assertEquals(new StringType(), new StringValue("x").getType());
    }

    @Test void toStringPutsTheTextInQuotes() {
        assertEquals("\"abc\"", new StringValue("abc").toString());
    }
}
