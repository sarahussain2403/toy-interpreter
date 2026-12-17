package interpreter.model.stmt;

import interpreter.exceptions.MyException;
import interpreter.exceptions.TypeCheckException;
import interpreter.model.adt.IDictionary;
import interpreter.model.adt.MyDictionary;
import interpreter.model.exp.ArithExp;
import interpreter.model.exp.ArithOp;
import interpreter.model.exp.IExp;
import interpreter.model.exp.ReadHeapExp;
import interpreter.model.exp.ValueExp;
import interpreter.model.exp.VarExp;
import interpreter.model.type.BoolType;
import interpreter.model.type.IType;
import interpreter.model.type.IntType;
import interpreter.model.type.RefType;
import interpreter.model.type.StringType;
import interpreter.model.value.BoolValue;
import interpreter.model.value.IntValue;
import interpreter.model.value.StringValue;
import interpreter.view.Examples;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StmtTypeCheckTest {

    private IDictionary<String, IType> env;

    @BeforeEach
    void setUp() {
        env = new MyDictionary<>();
    }

    private IExp num(int n) {
        return new ValueExp(new IntValue(n));
    }

    private IExp flag(boolean b) {
        return new ValueExp(new BoolValue(b));
    }

    @Test
    void aDeclarationAddsTheVariableToTheEnvironment() throws MyException {
        var after = new VarDeclStmt("v", new IntType()).typecheck(env);

        assertEquals(new IntType(), after.lookup("v"));
    }

    @Test
    void aDeclarationOfAReferenceTypeKeepsTheWholeType() throws MyException {
        IType type = new RefType(new RefType(new IntType()));

        var after = new VarDeclStmt("a", type).typecheck(env);

        assertEquals(type, after.lookup("a"));
    }

    @Test
    void aSecondDeclarationOfTheSameVariableIsRejected() throws MyException {
        new VarDeclStmt("v", new IntType()).typecheck(env);

        var ex = assertThrows(TypeCheckException.class,
                () -> new VarDeclStmt("v", new BoolType()).typecheck(env));

        assertTrue(ex.getMessage().contains("already declared"));
    }

    @Test
    void anAssignmentOfTheRightTypeIsAccepted() throws MyException {
        env.put("v", new IntType());

        var after = new AssignStmt("v", num(5)).typecheck(env);

        assertEquals(1, after.toMap().size());
    }

    @Test
    void anAssignmentOfTheWrongTypeIsRejected() {
        env.put("v", new IntType());
        var stmt = new AssignStmt("v", flag(true));

        var ex = assertThrows(TypeCheckException.class, () -> stmt.typecheck(env));

        assertTrue(ex.getMessage().contains("int"));
        assertTrue(ex.getMessage().contains("bool"));
    }

    @Test
    void aStringCannotBeAssignedToAnIntegerVariable() {
        env.put("v", new IntType());
        var stmt = new AssignStmt("v", new ValueExp(new StringValue("x")));

        assertThrows(TypeCheckException.class, () -> stmt.typecheck(env));
    }

    @Test
    void anAssignmentToAnUndeclaredVariableIsRejected() {
        var stmt = new AssignStmt("zzz", num(1));

        var ex = assertThrows(TypeCheckException.class, () -> stmt.typecheck(env));

        assertTrue(ex.getMessage().contains("zzz"));
    }

    @Test
    void anIllTypedExpressionInAnAssignmentIsRejected() {
        env.put("v", new IntType());
        var stmt = new AssignStmt("v", new ArithExp(ArithOp.ADD, flag(true), num(1)));

        assertThrows(TypeCheckException.class, () -> stmt.typecheck(env));
    }

    @Test
    void aReferenceCanBeAssignedToAReferenceOfTheSameType() throws MyException {
        env.put("a", new RefType(new IntType()));
        env.put("b", new RefType(new IntType()));

        var after = new AssignStmt("a", new VarExp("b")).typecheck(env);

        assertEquals(2, after.toMap().size());
    }

    @Test
    void referencesOfDifferentDepthCannotBeAssigned() {
        env.put("a", new RefType(new IntType()));
        env.put("rr", new RefType(new RefType(new IntType())));
        var stmt = new AssignStmt("a", new VarExp("rr"));

        assertThrows(TypeCheckException.class, () -> stmt.typecheck(env));
    }

    @Test
    void anAssignmentDoesNotChangeTheEnvironment() throws MyException {
        env.put("v", new IntType());

        new AssignStmt("v", num(5)).typecheck(env);

        assertEquals(1, env.toMap().size());
        assertEquals(new IntType(), env.lookup("v"));
    }

    @Test
    void printAcceptsAnyWellTypedExpression() throws MyException {
        env.put("s", new StringType());

        new PrintStmt(num(1)).typecheck(env);
        new PrintStmt(flag(true)).typecheck(env);
        new PrintStmt(new VarExp("s")).typecheck(env);

        assertEquals(1, env.toMap().size());
    }

    @Test
    void printOfAnUndeclaredVariableIsRejected() {
        var stmt = new PrintStmt(new VarExp("zzz"));

        assertThrows(TypeCheckException.class, () -> stmt.typecheck(env));
    }

    @Test
    void printOfAnIllTypedExpressionIsRejected() {
        var stmt = new PrintStmt(new ArithExp(ArithOp.ADD, flag(true), num(1)));

        assertThrows(TypeCheckException.class, () -> stmt.typecheck(env));
    }

    @Test
    void nopLeavesTheEnvironmentUnchanged() throws MyException {
        env.put("v", new IntType());

        var after = new NopStmt().typecheck(env);

        assertEquals(1, after.toMap().size());
        assertEquals(new IntType(), after.lookup("v"));
    }

    @Test
    void aDeclarationIsVisibleToTheNextStatementInACompoundStatement() throws MyException {
        IStmt program = new CompStmt(new VarDeclStmt("v", new IntType()),
                new AssignStmt("v", num(1)));

        var after = program.typecheck(env);

        assertEquals(new IntType(), after.lookup("v"));
    }

    @Test
    void usingAVariableBeforeItsDeclarationIsRejected() {
        IStmt program = new CompStmt(new AssignStmt("v", num(1)),
                new VarDeclStmt("v", new IntType()));

        assertThrows(TypeCheckException.class, () -> program.typecheck(env));
    }

    @Test
    void aLongSequenceOfStatementsIsChecked() throws MyException {
        IStmt program = new CompStmt(new VarDeclStmt("v", new IntType()),
                new CompStmt(new VarDeclStmt("w", new BoolType()),
                        new CompStmt(new AssignStmt("v", num(2)),
                                new CompStmt(new AssignStmt("w", flag(false)),
                                        new PrintStmt(new VarExp("v"))))));

        var after = program.typecheck(env);

        assertEquals(2, after.toMap().size());
    }

    @Test
    void aDuplicateDeclarationInACompoundStatementIsRejected() {
        IStmt program = new CompStmt(new VarDeclStmt("v", new IntType()),
                new VarDeclStmt("v", new IntType()));

        assertThrows(TypeCheckException.class, () -> program.typecheck(env));
    }

    @Test
    void aTypeErrorLateInTheProgramIsFound() {
        IStmt program = new CompStmt(new VarDeclStmt("v", new IntType()),
                new CompStmt(new PrintStmt(num(1)),
                        new CompStmt(new PrintStmt(num(2)),
                                new AssignStmt("v", flag(true)))));

        assertThrows(TypeCheckException.class, () -> program.typecheck(env));
    }

    @Test
    void theExampleFromTheAssignmentIsRejected() {
        IStmt program = new CompStmt(new VarDeclStmt("v", new IntType()),
                new AssignStmt("v", flag(true)));

        assertThrows(TypeCheckException.class, () -> program.typecheck(env));
    }

    @Test
    void aDivisionByZeroIsNotATypeError() throws MyException {
        IStmt program = new CompStmt(new VarDeclStmt("v", new IntType()),
                new AssignStmt("v", new ArithExp(ArithOp.DIV, num(5), num(0))));

        var after = program.typecheck(env);

        assertEquals(new IntType(), after.lookup("v"));
    }

    @Test
    void aNullDereferenceIsNotATypeError() throws MyException {
        IStmt program = new CompStmt(new VarDeclStmt("r", new RefType(new IntType())),
                new PrintStmt(new ReadHeapExp(new VarExp("r"))));

        var after = program.typecheck(env);

        assertEquals(new RefType(new IntType()), after.lookup("r"));
    }

    @Test
    void theFirstTwoExamplesAreWellTyped() throws MyException {
        Examples.EX1.typecheck(new MyDictionary<>());
        Examples.EX2.typecheck(new MyDictionary<>());
    }
}