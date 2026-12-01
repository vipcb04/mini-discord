/**
 * Workspace use cases, application services, and module boundaries.
 *
 * <p>Outgoing ports are declared here and in {@code application.port}:
 * {@code UserRepositoryPort}, {@code ServerRepositoryPort},
 * {@code CategoryRepositoryPort}, {@code ChannelRepositoryPort},
 * {@code RoleRepositoryPort}, {@code MemberRepositoryPort},
 * {@code RolePermissionOverwriteRepositoryPort},
 * {@code InviteRepositoryPort}, {@code AuditLogRepositoryPort},
 * {@code PermissionCache}, {@code PermissionCacheMetricsPort}, {@code EventPublisherPort},
 * {@code WorkspaceTransactionPort}, {@code PasswordHasherPort},
 * and {@code TokenIssuerPort}. Public cross-module query ports are
 * {@code PermissionQueryPort} and {@code WorkspaceQueryPort}.
 * {@code RealtimeBroadcastPort} is supplied by the messaging module and is
 * consumed only through its port.
 *
 * <pre>
 * API / other modules
 *          |
 *          v
 * application use cases ---> domain
 *          |
 *          v
 *    outgoing ports
 *          ^
 *          |
 * infrastructure adapters ---> DB / Redis / RabbitMQ
 * </pre>
 */
package com.collab.workspace.application;
