# Claude Developer Assistant

## Technology Stack
- Java 17
- Spring Boot 4.1.0
- Maven
- Existing Anthropic Java SDK
- Base package: com.vishwambhar.claude

## Architecture
- Controllers handle REST requests.
- Services implement business logic.
- DTOs define request and response contracts.
- DeveloperTools provides mock tool implementations.
- AgentSessionMemory manages conversation sessions.

## Development Rules
- Explore existing code before making changes.
- Preserve existing working functionality.
- Verify SDK method signatures before implementation.
- Avoid unnecessary dependencies and refactoring.
- Use application-owned DTOs for REST responses.
- Never hardcode or expose API keys.
- Obtain approval before making unrelated changes.

## Testing
- Use existing testing dependencies.
- Run relevant tests using Maven.
- Avoid paid API calls during unit testing.

## Workflow
- Explore, plan, implement and verify.
- Review changed files after implementation.