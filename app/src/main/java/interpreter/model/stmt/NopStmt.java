package interpreter.model.stmt;

import java.util.Optional;

import interpreter.exceptions.MyException;
import interpreter.model.PrgState;
import interpreter.model.adt.IDictionary;
import interpreter.model.type.IType;

public record NopStmt() implements IStmt {
    @Override
    public Optional<PrgState> execute(PrgState state) {
        return Optional.empty();
    }

    @Override
    public String toString() {
        return "nop";
    }
    @Override
    public IDictionary<String, IType> typecheck(IDictionary<String, IType> typeEnv)
            throws MyException {
        return typeEnv;
    }
}