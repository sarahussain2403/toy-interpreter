package interpreter.repository;

import interpreter.exceptions.RepositoryException;
import interpreter.model.PrgState;
import interpreter.model.stmt.NopStmt;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RepositoryLogTest {

    @TempDir
    Path dir;

    @Test
    void logWritesTheStateToTheFile() throws Exception {
        Path logFile = dir.resolve("log.txt");
        PrgState state = PrgState.of(new NopStmt());
        var repo = new Repository(state, logFile.toString());

        repo.logPrgStateExec(state);

        String log = Files.readString(logFile);
        assertTrue(log.contains("Id: " + state.getId() + "\nExeStack:\nnop\n"));
    }

    @Test
    void loggingTwiceAppendsInsteadOfOverwriting() throws Exception {
        Path logFile = dir.resolve("log.txt");
        PrgState state = PrgState.of(new NopStmt());
        var repo = new Repository(state, logFile.toString());

        repo.logPrgStateExec(state);
        repo.logPrgStateExec(state);

        String log = Files.readString(logFile);
        assertEquals(2, log.split("ExeStack:", -1).length - 1);
    }

    @Test
    void anUnwritableLogPathThrowsARepositoryException() {
        Path badPath = dir.resolve("no-such-folder").resolve("log.txt");
        PrgState state = PrgState.of(new NopStmt());
        var repo = new Repository(state, badPath.toString());

        assertThrows(RepositoryException.class, () -> repo.logPrgStateExec(state));
    }

    @Test
    void theRepositoryStartsWithOnlyTheMainProgram() {
        PrgState main = PrgState.of(new NopStmt());
        var repo = new Repository(main, dir.resolve("log.txt").toString());

        assertEquals(List.of(main), repo.getPrgList());
    }

    @Test
    void getPrgListReturnsACopy() {
        PrgState main = PrgState.of(new NopStmt());
        var repo = new Repository(main, dir.resolve("log.txt").toString());

        repo.getPrgList().add(PrgState.of(new NopStmt()));

        assertEquals(1, repo.getPrgList().size());
    }

    @Test
    void setPrgListReplacesTheListWithACopy() {
        PrgState first = PrgState.of(new NopStmt());
        PrgState second = PrgState.of(new NopStmt());
        var repo = new Repository(first, dir.resolve("log.txt").toString());
        List<PrgState> newList = new ArrayList<>(List.of(first, second));

        repo.setPrgList(newList);
        newList.clear();

        assertEquals(List.of(first, second), repo.getPrgList());
    }
}