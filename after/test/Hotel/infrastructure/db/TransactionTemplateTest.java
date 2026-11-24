package Hotel.infrastructure.db;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;

class TransactionTemplateTest {
    @Test
    void closesTheConnectionWhenBeginningATransactionFails() {
        SQLException original= new SQLException("begin failed");
        List<String> operations = new ArrayList<>();
        Connection connection= connection(operations, "setAutoCommit", original, null);

        assertSame(original, assertThrows(SQLException.class,
                () -> new TransactionTemplate(() -> connection).execute(c -> fail("Work must not run"))));
        assertEquals(List.of("setAutoCommit", "close"), operations);
    }

    @ParameterizedTest
    @ValueSource(strings={"sql", "runtime", "error", "commit"})
    void rollsBackAndPreservesWorkOrCommitFailuresAndSuppressedCleanupFailures(String stage) {
        Throwable original= switch (stage) {
            case "runtime" -> new IllegalStateException("work rejected");
            case "error" -> new AssertionError("work failed");
            default -> new SQLException("operation rejected");
        };
        SQLException cleanupFailure= new SQLException("cleanup rejected");
        List<String> operations=new ArrayList<>();
        Connection connection= connection(operations, stage.equals("commit") ? "commit" : "work",
                original, cleanupFailure);

        Throwable actual = assertThrows(original.getClass(), () ->
                new TransactionTemplate(() -> connection).execute(c -> {
                    assertSame(connection, c);
                    if (stage.equals("sql")) throw (SQLException) original;
                    if (stage.equals("runtime")) throw (RuntimeException) original;
                    if (stage.equals("error")) throw (Error) original;
                    return "result";
                }));

        assertSame(original, actual);
        assertEquals(2, actual.getSuppressed().length);
        assertEquals(List.of("rollback", "close"), operations.subList(operations.size() - 2, operations.size()));
    }

    @Test
    void returnsTheCallbackResultOnlyAfterCommitAndClosesTheOwnedConnection() throws SQLException {
        List<String> operations= new ArrayList<>();
        Connection connection = connection(operations, "none", null, null);

        assertEquals("result", new TransactionTemplate(() -> connection).execute(c -> {
            assertSame(connection, c);
            operations.add("work");
            return "result";
        }));
        assertEquals(List.of("setAutoCommit", "work", "commit", "close"), operations);
    }

    private Connection connection(List<String> operations, String failingOperation, Throwable failure,
                                  SQLException cleanupFailure) {
        return (Connection) Proxy.newProxyInstance(Connection.class.getClassLoader(),
                new Class<?>[]{Connection.class}, (proxy, method, args) -> {
                    String operation= method.getName();
                    operations.add(operation);
                    if (operation.equals(failingOperation)) throw failure;
                    if (cleanupFailure!=null && (operation.equals("rollback") || operation.equals("close"))) {
                        throw new SQLException(operation+" rejected", cleanupFailure);
                    }
                    if (operation.equals("setAutoCommit")) assertEquals(false, args[0]);
                    return null;
                });
    }
}
