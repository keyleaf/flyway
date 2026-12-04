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

import org.flywaydb.core.api.configuration.Configuration;
import org.flywaydb.core.internal.database.postgresql.PostgreSQLDatabase;
import org.flywaydb.core.internal.jdbc.JdbcConnectionFactory;
import org.flywaydb.core.internal.jdbc.StatementInterceptor;

import java.sql.Connection;

public class GaussDBDatabase extends PostgreSQLDatabase {
    public GaussDBDatabase(Configuration configuration, JdbcConnectionFactory connectionFactory,
                          StatementInterceptor statementInterceptor) {
        super(configuration, connectionFactory, statementInterceptor);
    }

    @Override
    public void ensureSupported() {
        // GaussDB reports PostgreSQL compatibility versions, not its kernel release.
        ensureDatabaseIsRecentEnough("9.0");
    }

    @Override
    protected GaussDBConnection doGetConnection(Connection connection) {
        return new GaussDBConnection(this, connection);
    }
}
