# ADR-003: Redis TTL Presence and Asynchronous Mention Notifications

## Status
Accepted

## Context
Presence is ephemeral and changes frequently across multiple backend instances. Persisting every heartbeat to MySQL would create unnecessary write load, while synchronous email delivery would add latency to message creation and couple chat availability to the mail server.

## Decision
- Store each user's presence and active channel in Redis with a 35-second TTL. The browser sends a heartbeat every 20 seconds; hidden/closed tabs report or age into `OFFLINE`.
- Route `MentionDetectedEvent` asynchronously from RabbitMQ. A recipient viewing the same channel gets no duplicate notification; `ONLINE` and `IDLE` recipients receive a private STOMP notification; `DO_NOT_DISTURB` remains silent; `OFFLINE` recipients receive email.
- Retry notification consumption three times with exponential backoff. Failed deliveries are rejected to the existing engagement dead-letter queue for inspection.

## Consequences
- Presence does not write to SQL and naturally expires after a client disconnects.
- RabbitMQ keeps chat writes independent from notification delivery, but email is at-least-once across retries and consumers must avoid adding non-idempotent side effects.
- DND and same-channel behavior are explicit routing rules and can be verified independently.
