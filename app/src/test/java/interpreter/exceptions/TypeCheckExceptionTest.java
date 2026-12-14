package interpreter.exceptions;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TypeCheckExceptionTest {

    @Test
    void aTypeCheckExceptionIsAnInterpreterException() {
        assertInstanceOf(MyException.class, new TypeCheckException("message"));
    }

    @Test
    void theMessageIsKept() {
        assertEquals("variable x is not declared",
                new TypeCheckException("variable x is not declared").getMessage());
    }
}