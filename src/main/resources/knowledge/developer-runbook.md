## EMPLOYEE-RUNBOOK

For duplicate employee email incidents, first verify whether
the email already exists in the employee database. Review
case-insensitive email normalization, leading and trailing
spaces, and unique database constraints. Check whether the
application catches constraint violation exceptions and
returns a meaningful response. Avoid retrying employee
creation blindly because the original request may already
have succeeded. Review the employee-service application
logs using the request correlation ID. Record the affected
employee identifier and escalate unresolved issues to the
Employee Backend Team.

---

## PAYMENT-RUNBOOK

For duplicate payment incidents, verify the transaction
identifier and idempotency key. Check whether multiple
requests were submitted for the same transaction. A payment
timeout does not necessarily mean payment failed. Query the
payment provider for the final transaction status before
retrying. Review the payment-service logs for exceptions,
network failures and retry attempts. Reconcile internal
transaction records against the provider response.
Financial corrections require human approval and must
never be executed automatically by the assistant.

---

## TASK-RUNBOOK

For task assignment failures, verify that the employee
identifier exists and that the assigned employee is active.
Check whether the task has already been assigned to another
employee. Review the task-service validation errors and
database constraints. If employee-service is unavailable,
inspect timeout settings, circuit breaker status and
fallback behaviour. Do not repeatedly retry requests
without checking their idempotency. Record the task
identifier, timestamps and relevant error messages before
escalating the incident to the responsible support team.

---

## DATABASE-RUNBOOK

For database connectivity incidents, verify whether the
database server is reachable and whether connection pool
resources are available. Check connection timeout settings,
active connections and the maximum connection limit.
Inspect recent schema migration failures and transaction
rollback errors. Long-running queries may exhaust available
connections. Avoid restarting production databases without
approval. Collect relevant diagnostic metrics and identify
the affected service. Never include database passwords or
connection credentials in incident reports or AI prompts.

---

## MCP-RUNBOOK

For MCP connectivity failures, verify that the Spring Boot
application is running with the expected profile. Check
the configured MCP endpoint and transport type. Verify
that Claude Code has registered the correct server URL.
Authentication failures should be investigated separately
from JSON-RPC protocol failures. Check whether initialization
and tool discovery complete successfully. Confirm that the
requested tool is registered and that client-side
permission rules permit execution. Never bypass approval
requirements merely to make an MCP tool execute.

---

## DEPLOYMENT-RUNBOOK

Before deployment, confirm that the application compiles
and all required unit and integration tests pass. Review
configuration changes and ensure environment variables
are available without exposing secret values. Verify
dependency compatibility and inspect the build artifact.
Production deployment requires approval from the
responsible team. After deployment, monitor service health,
response latency, error rates and application logs. If
critical failures occur, follow the approved rollback
procedure. Record the deployment version and verification
results for future auditing and incident analysis.