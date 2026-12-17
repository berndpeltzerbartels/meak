# AGENTS

This module is the public SQL integration for MEAK.

End-user relevance:
- Users may depend on `meak-sql` directly for repositories, entities, transactions, and SQL-backed auth credential stores.
- The current DDL API lives in `dev.meak.ddl`; avoid resurrecting the old `dev.meak.sql.ddl` package unless a deliberate
  compatibility decision is made.

Example guidance:
- Use `@Entity`, repository interfaces, `CrudRepository`, `@Select`, `@Insert`, `@Update`, `@Delete`, `@Param`, and
  `@Transactional` before hand-written JDBC in examples.
- Prefer named placeholders such as `{id}` plus `@Param("id")` where that is clearer for users.
- Raw SQL annotations are public API, but values must still be bound as parameters rather than string-concatenated.

Security-sensitive areas:
- SQL placeholder parsing and binding.
- Entity-generated SQL for insert/update/delete.
- Transaction boundaries and connection reuse.
- SQL statement logging; do not log credentials or parameter values casually.

Important files:
- `src/main/java/dev/meak/sql/Repository.java`
- `src/main/java/dev/meak/sql/CrudRepository.java`
- `src/main/java/dev/meak/sql/Select.java`
- `src/main/java/dev/meak/sql/SQLMethodSupport.java`
- `src/main/java/dev/meak/sql/TransactionManager.java`
- `src/main/java/dev/meak/sql/Transactional.java`
- `src/main/java/dev/meak/ddl/DDL.java`
