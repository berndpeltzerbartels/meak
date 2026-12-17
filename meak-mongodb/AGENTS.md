# AGENTS

This module is the public MongoDB integration for MEAK.

End-user relevance:
- Users may depend on `meak-mongodb` for Mongo document repositories and change/watch support.

Example guidance:
- Use `@MongoDocument`, `MongoRepository`, `MongoCrudRepository`, `@MongoQuery`, and `@MongoWatch` before direct driver
  code in examples.
- Keep examples small and explicit about document ids and field mapping.

Security-sensitive areas:
- Query construction and parameter binding.
- Watch/change dispatch.
- Connection configuration.

Important files:
- `src/main/java/dev/meak/mongodb/MongoRepository.java`
- `src/main/java/dev/meak/mongodb/MongoCrudRepository.java`
- `src/main/java/dev/meak/mongodb/MongoRepositoryProxyMethodHandler.java`
- `src/main/java/dev/meak/mongodb/MongoMapper.java`
