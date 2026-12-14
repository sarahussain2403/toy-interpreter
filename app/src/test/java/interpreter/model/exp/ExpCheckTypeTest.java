package interpreter.model.exp;

import interpreter.exceptions.MyException;
import interpreter.exceptions.TypeCheckException;
import interpreter.model.adt.IDictionary;
import interpreter.model.adt.MyDictionary;
import interpreter.model.type.BoolType;
import interpreter.model.type.IType;
import interpreter.model.type.IntType;
import interpreter.model.type.RefType;
import interpreter.model.type.StringType;
import interpreter.model.value.BoolValue;
import interpreter.model.value.IntValue;
import interpreter.model.value.RefValue;
import interpreter.model.value.StringValue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ExpTypeCheckTest {

    private IDictionary<String, IType> env;

    @BeforeEach
    void setUp() {
        env = new MyDictionary<>();
        env.put("n", new IntType());
        env.put("b", new BoolType());
        env.put("s", new StringType());
        env.put("r", new RefType(new IntType()));
        env.put("rr", new RefType(new RefType(new IntType())));
    }

    private IExp num(int n) {
        return new ValueExp(new IntValue(n));
    }

    private IExp flag(boolean b) {
        return new ValueExp(new BoolValue(b));
    }

    @Test
    void aValueHasTheTypeOfItsValue() throws MyException {
        assertEquals(new IntType(), num(5).typecheck(env));
        assertEquals(new BoolType(), flag(true).typecheck(env));
        assertEquals(new StringType(), new ValueExp(new StringValue("f")).typecheck(env));
        assertEquals(new RefType(new IntType()),
                new ValueExp(new RefValue(1, new IntType())).typecheck(env));
    }

    @Test
    void aDeclaredVariableHasItsDeclaredType() throws MyException {
        assertEquals(new IntType(), new VarExp("n").typecheck(env));
        assertEquals(new BoolType(), new VarExp("b").typecheck(env));
        assertEquals(new RefType(new RefType(new IntType())), new VarExp("rr").typecheck(env));
    }

    @Test
    void anUndeclaredVariableIsRejected() {
        var ex = assertThrows(TypeCheckException.class,
                () -> new VarExp("zzz").typecheck(env));
        assertTrue(ex.getMessage().contains("zzz"));
    }

    @Test
    void everyArithmeticOperatorOnIntegersGivesAnInteger() throws MyException {
        for (ArithOp op : ArithOp.values()) {
            assertEquals(new IntType(), new ArithExp(op, num(1), num(2)).typecheck(env));
        }
    }

    @Test
    void aBooleanFirstOperandOfAnArithmeticExpressionIsRejected() {
        var exp = new ArithExp(ArithOp.ADD, flag(true), num(1));
        var ex = assertThrows(TypeCheckException.class, () -> exp.typecheck(env));
        assertTrue(ex.getMessage().contains("first operand"));
    }

    @Test
    void aBooleanSecondOperandOfAnArithmeticExpressionIsRejected() {
        var exp = new ArithExp(ArithOp.SUB, num(1), flag(true));
        var ex = assertThrows(TypeCheckException.class, () -> exp.typecheck(env));
        assertTrue(ex.getMessage().contains("second operand"));
    }

    @Test
    void aStringOperandOfAnArithmeticExpressionIsRejected() {
        var exp = new ArithExp(ArithOp.MUL, new VarExp("s"), num(2));
        assertThrows(TypeCheckException.class, () -> exp.typecheck(env));
    }

    @Test
    void anUndeclaredVariableInsideAnArithmeticExpressionIsRejected() {
        var exp = new ArithExp(ArithOp.ADD, num(1), new VarExp("zzz"));
        assertThrows(TypeCheckException.class, () -> exp.typecheck(env));
    }

    @Test
    void nestedArithmeticExpressionsAreChecked() throws MyException {
        IExp exp = new ArithExp(ArithOp.MUL,
                new ArithExp(ArithOp.ADD, new VarExp("n"), num(1)), num(2));
        assertEquals(new IntType(), exp.typecheck(env));
    }

    @Test
    void aTypeErrorDeepInsideAnExpressionIsFound() {
        IExp exp = new ArithExp(ArithOp.MUL,
                new ArithExp(ArithOp.ADD, flag(true), num(1)), num(2));
        assertThrows(TypeCheckException.class, () -> exp.typecheck(env));
    }

    @Test
    void everyLogicOperatorOnBooleansGivesABoolean() throws MyException {
        for (LogicOp op : LogicOp.values()) {
            assertEquals(new BoolType(), new LogicExp(op, flag(true), flag(false)).typecheck(env));
        }
    }

    @Test
    void anIntegerFirstOperandOfALogicExpressionIsRejected() {
        var exp = new LogicExp(LogicOp.AND, num(1), flag(true));
        var ex = assertThrows(TypeCheckException.class, () -> exp.typecheck(env));
        assertTrue(ex.getMessage().contains("first operand"));
    }

    @Test
    void anIntegerSecondOperandOfALogicExpressionIsRejected() {
        var exp = new LogicExp(LogicOp.OR, flag(true), num(1));
        var ex = assertThrows(TypeCheckException.class, () -> exp.typecheck(env));
        assertTrue(ex.getMessage().contains("second operand"));
    }

    @Test
    void everyRelationalOperatorOnIntegersGivesABoolean() throws MyException {
        for (RelOp op : RelOp.values()) {
            assertEquals(new BoolType(), new RelationalExp(op, num(1), num(2)).typecheck(env));
        }
    }

    @Test
    void aBooleanFirstOperandOfARelationalExpressionIsRejected() {
        var exp = new RelationalExp(RelOp.LT, flag(true), num(1));
        var ex = assertThrows(TypeCheckException.class, () -> exp.typecheck(env));
        assertTrue(ex.getMessage().contains("first operand"));
    }

    @Test
    void aBooleanSecondOperandOfARelationalExpressionIsRejected() {
        var exp = new RelationalExp(RelOp.GE, num(1), flag(true));
        var ex = assertThrows(TypeCheckException.class, () -> exp.typecheck(env));
        assertTrue(ex.getMessage().contains("second operand"));
    }

    @Test
    void aRelationalExpressionCanBeAnOperandOfALogicExpression() throws MyException {
        IExp exp = new LogicExp(LogicOp.AND,
                new RelationalExp(RelOp.LT, new VarExp("n"), num(5)),
                new VarExp("b"));
        assertEquals(new BoolType(), exp.typecheck(env));
    }

    @Test
    void anArithmeticExpressionCannotBeALogicOperand() {
        IExp exp = new LogicExp(LogicOp.AND,
                new ArithExp(ArithOp.ADD, num(1), num(2)), flag(true));
        assertThrows(TypeCheckException.class, () -> exp.typecheck(env));
    }

    @Test
    void readHeapOfAReferenceGivesTheInnerType() throws MyException {
        assertEquals(new IntType(), new ReadHeapExp(new VarExp("r")).typecheck(env));
    }

    @Test
    void readHeapOfAReferenceToAReferenceGivesAReference() throws MyException {
        assertEquals(new RefType(new IntType()),
                new ReadHeapExp(new VarExp("rr")).typecheck(env));
    }

    @Test
    void readHeapCanBeNested() throws MyException {
        IExp exp = new ReadHeapExp(new ReadHeapExp(new VarExp("rr")));
        assertEquals(new IntType(), exp.typecheck(env));
    }

    @Test
    void readHeapResultCanBeUsedInArithmetic() throws MyException {
        IExp exp = new ArithExp(ArithOp.ADD, new ReadHeapExp(new VarExp("r")), num(5));
        assertEquals(new IntType(), exp.typecheck(env));
    }

    @Test
    void readHeapOfAnIntegerVariableIsRejected() {
        var exp = new ReadHeapExp(new VarExp("n"));
        var ex = assertThrows(TypeCheckException.class, () -> exp.typecheck(env));
        assertTrue(ex.getMessage().contains("not a reference"));
    }

    @Test
    void readHeapOfAValueThatIsNotAReferenceIsRejected() {
        var exp = new ReadHeapExp(num(3));
        assertThrows(TypeCheckException.class, () -> exp.typecheck(env));
    }

    @Test
    void readHeapOfAnUndeclaredVariableIsRejected() {
        var exp = new ReadHeapExp(new VarExp("zzz"));
        assertThrows(TypeCheckException.class, () -> exp.typecheck(env));
    }

    @Test
    void readHeapOneLevelTooDeepIsRejected() {
        IExp exp = new ReadHeapExp(new ReadHeapExp(new VarExp("r")));
        assertThrows(TypeCheckException.class, () -> exp.typecheck(env));
    }

    @Test
    void checkingAnExpressionDoesNotChangeTheEnvironment() throws MyException {
        new ArithExp(ArithOp.ADD, new VarExp("n"), num(1)).typecheck(env);
        new ReadHeapExp(new VarExp("r")).typecheck(env);

        assertEquals(5, env.toMap().size());
    }
}