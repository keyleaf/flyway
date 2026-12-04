/*
 * Copyright (C) Red Gate Software Ltd 2010-2022
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *         http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.flywaydb.database.gaussdb;

import org.flywaydb.core.api.FlywayException;
import org.flywaydb.core.api.configuration.Configuration;
import org.flywaydb.core.internal.database.base.Database;
import org.flywaydb.core.internal.database.postgresql.PostgreSQLDatabaseType;
import org.flywaydb.core.internal.jdbc.JdbcConnectionFactory;
import org.flywaydb.core.internal.jdbc.StatementInterceptor;

import java.sql.Connection;
import java.sql.SQLException;

/** GaussDB reuses PostgreSQL infrastructure with vendor-specific connection behavior. */
public class GaussDBDatabaseType extends PostgreSQLDatabaseType {
    @Override
    public String getName() {
        return "GaussDB";
    }

    @Override
    public int getPriority() {
        // GaussDB drivers can report PostgreSQL as the database product name.
        return 1;
    }

    @Override
    public boolean handlesJDBCUrl(String url) {
        return url != null && url.startsWith("jdbc:opengauss:");
    }

    @Override
    public String getDriverClass(String url, ClassLoader classLoader) {
        return "com.huawei.opengauss.jdbc.Driver";
    }

    @Override
    public boolean handlesDatabaseProductNameAndVersion(String productName, String productVersion,
                                                       Connection connection) {
        try {
            // Connection-based selection is separate from driver selection by URL.
            return this.handlesJDBCUrl(connection.getMetaData().getURL());
        } catch (SQLException e) {
            throw new FlywayException("Unable to determine the GaussDB connection URL", e);
        }
    }

    @Override
    public Database createDatabase(Configuration configuration, JdbcConnectionFactory connectionFactory,
                                   StatementInterceptor statementInterceptor) {
        return new GaussDBDatabase(configuration, connectionFactory, statementInterceptor);
    }
}
