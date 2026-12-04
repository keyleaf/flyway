# GaussDB support for Flyway 8.5.11

Add `org.flywaydb:flyway-gaussdb:8.5.11-iap` alongside Flyway core and provide
`com.huawei.opengauss.jdbc.Driver` separately. The extension selects `jdbc:opengauss:`
connections even when the driver reports PostgreSQL as the product name.

PostgreSQL parsing, schema management and migration infrastructure are reused.
GaussDB compatibility versions are not treated as PostgreSQL edition restrictions.
Role restoration is skipped because the tested account rejects SET ROLE to itself;
migrations and callbacks must retain the authenticated connection identity.
Schema and auto-commit restoration remain inherited. PostgreSQL and HighGo keep
using their existing implementations.

SQL compatibility must be tested for the actual GaussDB database mode. Reusing the
PostgreSQL infrastructure does not imply full PostgreSQL SQL compatibility.
