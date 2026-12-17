# AGENTS

This module is the MEAK dependency-injection, component, AOP, scheduling, and property runtime.

End-user relevance:
- Users may see annotations such as `@Component`, `@Service`, `@Bean`, `@Value`, and `@Scheduled` through public modules,
  but most internals are framework infrastructure.

Working rules:
- Do not bypass normal component discovery in examples unless the task is explicitly about low-level integration tests.
- `@DefaultComponent` replacement behavior is important for framework defaults and test overrides.
- Interface advice and proxies affect security and transaction behavior; changes here can alter authorization or SQL
  semantics.

Security-sensitive areas:
- Component discovery boundaries.
- Proxy/advice invocation order.
- Property injection of secrets.
- Scheduled job execution context.

Important files:
- `src/main/java/dev/meak/context/AppContext.java`
- `src/main/java/dev/meak/context/AppContextBuilder.java`
- `src/main/java/dev/meak/context/DefaultComponent.java`
- `src/main/java/dev/meak/context/UseAdvice.java`
- `src/main/java/dev/meak/context/Value.java`
