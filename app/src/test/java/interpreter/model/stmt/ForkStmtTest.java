package interpreter.model.stmt;

import interpreter.exceptions.MyException;
import interpreter.model.PrgState;
import interpreter.model.exp.ValueExp;
import interpreter.model.type.IntType;
import interpreter.model.value.IntValue;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ForkStmtTest {

    @Test
    void forkCreatesAChildWithACopyOfTheSymTableAndTheSharedStructures()
            throws MyException {
        PrgState parent = PrgState.of(new NopStmt());
        new VarDeclStmt("v", new IntType()).execute(parent);
        var body = new AssignStmt("v", new ValueExp(new IntValue(32)));

        PrgState child = new ForkStmt(body).execute(parent).orElseThrow();

        assertNotEquals(parent.getId(), child.getId());
        assertSame(parent.getHeap(), child.getHeap());
        assertSame(parent.getOut(), child.getOut());
        assertSame(parent.getFileTable(), child.getFileTable());
        assertNotSame(parent.getSymTable(), child.getSymTable());

        child.oneStep();

        assertEquals(new IntValue(32), child.getSymTable().lookup("v"));
        assertEquals(new IntValue(0), parent.getSymTable().lookup("v"));
    }

    @Test
    void theChildStartsWithOnlyTheForkedStatementOnItsStack() throws MyException {
        PrgState parent = PrgState.of(new NopStmt());
        IStmt body = new NopStmt();

        PrgState child = new ForkStmt(body).execute(parent).orElseThrow();

        assertSame(body, child.getExeStack().pop());
        assertTrue(child.getExeStack().isEmpty());
    }

    @Test
    void aChangeInTheParentIsNotSeenInTheChild() throws MyException {
        PrgState parent = PrgState.of(new NopStmt());
        new VarDeclStmt("v", new IntType()).execute(parent);

        PrgState child = new ForkStmt(new NopStmt()).execute(parent).orElseThrow();
        new AssignStmt("v", new ValueExp(new IntValue(10))).execute(parent);

        assertEquals(new IntValue(10), parent.getSymTable().lookup("v"));
        assertEquals(new IntValue(0), child.getSymTable().lookup("v"));
    }

    @Test
    void forkPrintsAsForkOfItsStatement() {
        assertEquals("fork(nop)", new ForkStmt(new NopStmt()).toString());
    }
}