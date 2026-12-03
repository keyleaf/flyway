# HighGo support for Flyway 8.5.13

Add `org.flywaydb:flyway-highgo:8.5.13-iap` alongside Flyway core.
The module discovers `jdbc:highgo:` connections before PostgreSQL, including drivers
that report PostgreSQL as their product name. No PostgreSQL JDBC driver is required
by this module; provide the HighGo JDBC driver separately.

The PostgreSQL parser, schemas, history table, locking and migration behavior are reused.
Only role restoration is disabled: HighGo security editions prohibit SET ROLE.
Migration scripts and callbacks must not change roles. Schema and auto-commit
restoration remain inherited. Genuine PostgreSQL connections keep their original behavior.
