StockWise JDBC Driver Directory (Zero-Maven Setup)
====================================================

Per project guidelines, Maven is NOT used to download dependencies.
To enable live SQL persistence via JDBC:

Option A: SQLite (Recommended for local standalone demo)
1. Download `sqlite-jdbc-<version>.jar` manually.
2. Place the JAR file inside this `lib/` folder.
3. Update `config/db.properties` to use `org.sqlite.JDBC` and `jdbc:sqlite:data/stockwise.db`.
4. Run `./compile.sh` and `./run.sh`.

Option B: MySQL 8.x
1. Download `mysql-connector-j-<version>.jar` manually.
2. Place the JAR file inside this `lib/` folder.
3. Ensure MySQL Server is running and update `config/db.properties` credentials.
4. Run `./compile.sh` and `./run.sh`.

Fallback Behavior:
If no JDBC driver JAR is present in `lib/` (or the database server is offline),
StockWise automatically falls back to thread-safe In-Memory Java Collections
while keeping all JDBC repository classes compiled and ready.

