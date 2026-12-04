package org.flywaydb.database.gaussdb;

import org.flywaydb.core.api.FlywayException;
import org.flywaydb.core.api.configuration.ClassicConfiguration;
import org.flywaydb.core.internal.database.DatabaseTypeRegister;
import org.flywaydb.core.internal.database.postgresql.PostgreSQLDatabase;
import org.flywaydb.core.internal.database.postgresql.PostgreSQLDatabaseType;
import org.flywaydb.core.internal.jdbc.JdbcConnectionFactory;
import org.junit.Test;

import javax.sql.DataSource;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.*;

public class GaussDBDatabaseTest {
    @Test
    public void selectsGaussDBEvenWhenProductNameIsPostgresql() {
        Fixture fixture = new Fixture("jdbc:opengauss://localhost/iap", "PostgreSQL");
        assertTrue(DatabaseTypeRegister.getDatabaseTypeForConnection(fixture.connection) instanceof GaussDBDatabaseType);
        assertTrue(DatabaseTypeRegister.getDatabaseTypeForUrl(fixture.url) instanceof GaussDBDatabaseType);
    }

    @Test
    public void selectsGaussDBRegardlessOfProductName() {
        for (String product : new String[]{"GaussDB", "HGDB", "GaussDB Database"}) {
            Fixture fixture = new Fixture("jdbc:opengauss://localhost/iap", product);
            assertTrue(DatabaseTypeRegister.getDatabaseTypeForConnection(fixture.connection) instanceof GaussDBDatabaseType);
        }
    }

    @Test
    public void keepsGenuinePostgresqlOnOriginalImplementation() {
        Fixture fixture = new Fixture("jdbc:postgresql://localhost/iap", "PostgreSQL");
        assertEquals(PostgreSQLDatabaseType.class,
                DatabaseTypeRegister.getDatabaseTypeForConnection(fixture.connection).getClass());
        assertFalse(new GaussDBDatabaseType().handlesJDBCUrl(fixture.url));
        assertEquals("com.huawei.opengauss.jdbc.Driver", new GaussDBDatabaseType().getDriverClass("jdbc:opengauss://localhost/iap", null));
    }

    @Test
    public void gaussdbRestorationDoesNotIssueSetRole() {
        Fixture fixture = new Fixture("jdbc:opengauss://localhost/iap", "PostgreSQL");
        ClassicConfiguration config = new ClassicConfiguration();
        JdbcConnectionFactory factory = new JdbcConnectionFactory(fixture.dataSource(), config, null);
        GaussDBDatabase database = (GaussDBDatabase) factory.getDatabaseType().createDatabase(config, factory, null);
        assertTrue(database.getMainConnection() instanceof GaussDBConnection);
        database.getMainConnection().restoreOriginalState();
        database.getMainConnection().restoreOriginalState();
        assertFalse(fixture.sql.stream().anyMatch(s -> s.startsWith("SET ROLE")));
        // Close still restores the schema and auto-commit through the inherited lifecycle.
        database.getMainConnection().close();
        assertTrue(fixture.closed);
    }

    @Test
    public void postgresqlStillRestoresRole() {
        Fixture fixture = new Fixture("jdbc:postgresql://localhost/iap", "PostgreSQL");
        ClassicConfiguration config = new ClassicConfiguration();
        JdbcConnectionFactory factory = new JdbcConnectionFactory(fixture.dataSource(), config, null);
        PostgreSQLDatabase database = (PostgreSQLDatabase) factory.getDatabaseType().createDatabase(config, factory, null);
        try {
            database.getMainConnection().restoreOriginalState();
            fail("PostgreSQL should still execute SET ROLE");
        } catch (FlywayException expected) {
            assertTrue(expected.getMessage().contains("Unable to restore connection"));
        }
        assertTrue(fixture.sql.contains("SET ROLE 'iap'"));
    }

    private static class Fixture {
        final String url;
        final List<String> sql = new ArrayList<>();
        final Connection connection;
        boolean closed;

        Fixture(String url, String product) {
            this.url = url;
            DatabaseMetaData metadata = proxy(DatabaseMetaData.class, (p, method, args) -> {
                switch (method.getName()) {
                    case "getURL": return url;
                    case "getDatabaseProductName": return product;
                    case "getDatabaseProductVersion": return "12.7";
                    case "getDriverName": return "test-driver";
                    case "getDriverVersion": return "1";
                    default: return defaultValue(method.getReturnType());
                }
            });
            connection = proxy(Connection.class, (p, method, args) -> {
                switch (method.getName()) {
                    case "getMetaData": return metadata;
                    case "getAutoCommit": return true;
                    case "isClosed": return closed;
                    case "close": closed = true; return null;
                    case "prepareStatement": return statement((String) args[0]);
                    default: return defaultValue(method.getReturnType());
                }
            });
        }

        DataSource dataSource() {
            return proxy(DataSource.class, (p, method, args) -> method.getName().equals("getConnection")
                    ? connection : defaultValue(method.getReturnType()));
        }

        PreparedStatement statement(String query) {
            sql.add(query);
            return proxy(PreparedStatement.class, (p, method, args) -> {
                if (query.startsWith("SET ROLE") && method.getName().startsWith("execute")) {
                    throw new SQLException("permission denied", "XX000");
                }
                if (method.getName().equals("executeQuery")) {
                    final boolean[] first = {true};
                    return proxy(ResultSet.class, (r, rm, ra) -> {
                        if (rm.getName().equals("next")) { boolean value = first[0]; first[0] = false; return value; }
                        if (rm.getName().equals("getString")) return query.contains("CURRENT_USER") ? "iap" : "public";
                        return defaultValue(rm.getReturnType());
                    });
                }
                return defaultValue(method.getReturnType());
            });
        }
    }

    @SuppressWarnings("unchecked")
    private static <T> T proxy(Class<T> type, InvocationHandler handler) {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, handler);
    }

    private static Object defaultValue(Class<?> type) {
        if (type == boolean.class) return false;
        if (type == int.class) return 0;
        if (type == long.class) return 0L;
        return null;
    }
}
