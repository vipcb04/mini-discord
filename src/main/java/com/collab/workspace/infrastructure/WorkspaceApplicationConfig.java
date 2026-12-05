package com.collab.workspace.infrastructure;

import com.collab.shared.kernel.SnowflakeIdGenerator;
import com.collab.workspace.application.AuditLogService;
import com.collab.workspace.application.AssignRoleUseCase;
import com.collab.workspace.application.ChangePasswordUseCase;
import com.collab.workspace.application.CreateInviteUseCase;
import com.collab.workspace.application.CreateCategoryUseCase;
import com.collab.workspace.application.CreateChannelUseCase;
import com.collab.workspace.application.CreateServerUseCase;
import com.collab.workspace.application.DemoPermissionBenchmarkUseCase;
import com.collab.workspace.application.GetServerTreeUseCase;
import com.collab.workspace.application.GetUserServersUseCase;
import com.collab.workspace.application.GetServerRolesUseCase;
import com.collab.workspace.application.GetServerInvitesUseCase;
import com.collab.workspace.application.GetServerAuditLogUseCase;
import com.collab.workspace.application.GetProfileUseCase;
import com.collab.workspace.application.JoinServerByInviteUseCase;
import com.collab.workspace.application.LoginUseCase;
import com.collab.workspace.application.ManageCategoryUseCase;
import com.collab.workspace.application.ManageChannelUseCase;
import com.collab.workspace.application.RegisterUseCase;
import com.collab.workspace.application.RevokeRoleUseCase;
import com.collab.workspace.application.ServerPermissionChecker;
import com.collab.workspace.application.UpdateProfileUseCase;
import com.collab.workspace.application.UpdateChannelPermissionUseCase;
import com.collab.workspace.application.port.CategoryRepositoryPort;
import com.collab.workspace.application.port.AuditLogRepositoryPort;
import com.collab.workspace.application.port.ChannelRepositoryPort;
import com.collab.workspace.application.port.EventPublisherPort;
import com.collab.workspace.application.port.MemberRepositoryPort;
import com.collab.workspace.application.port.InviteRepositoryPort;
import com.collab.workspace.application.port.PasswordHasherPort;
import com.collab.workspace.application.port.PermissionCacheMetricsPort;
import com.collab.workspace.application.PermissionQueryPort;
import com.collab.workspace.application.port.RoleRepositoryPort;
import com.collab.workspace.application.port.RolePermissionOverwriteRepositoryPort;
import com.collab.workspace.application.port.ServerRepositoryPort;
import com.collab.workspace.application.port.TokenIssuerPort;
import com.collab.workspace.application.port.UserRepositoryPort;
import com.collab.workspace.application.port.WorkspaceTransactionPort;
import com.collab.workspace.domain.channel.ChannelFactoryRegistry;
import com.collab.workspace.domain.invite.CodeGenerator;
import com.collab.workspace.domain.permission.PermissionCalculator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.time.Clock;

@Configuration
public class WorkspaceApplicationConfig {
    @Bean
    public ServerPermissionChecker serverPermissionChecker(MemberRepositoryPort members) {
        return new ServerPermissionChecker(members);
    }

    @Bean
    public ChannelFactoryRegistry channelFactoryRegistry() {
        return ChannelFactoryRegistry.defaults();
    }

    @Bean
    public PermissionCalculator permissionCalculator() {
        return new PermissionCalculator();
    }

    @Bean
    public CreateServerUseCase createServerUseCase(
            ServerRepositoryPort servers,
            RoleRepositoryPort roles,
            MemberRepositoryPort members,
            WorkspaceTransactionPort transactions,
            SnowflakeIdGenerator ids
    ) {
        return new CreateServerUseCase(servers, roles, members, transactions, ids);
    }

    @Bean
    public CreateCategoryUseCase createCategoryUseCase(
            ServerRepositoryPort servers,
            CategoryRepositoryPort categories,
            ServerPermissionChecker permissions,
            WorkspaceTransactionPort transactions,
            SnowflakeIdGenerator ids
    ) {
        return new CreateCategoryUseCase(servers, categories, permissions, transactions, ids);
    }

    @Bean
    public ManageCategoryUseCase manageCategoryUseCase(
            CategoryRepositoryPort categories,
            ChannelRepositoryPort channels,
            ServerPermissionChecker permissions,
            WorkspaceTransactionPort transactions
    ) {
        return new ManageCategoryUseCase(categories, channels, permissions, transactions);
    }

    @Bean
    public ManageChannelUseCase manageChannelUseCase(
            ChannelRepositoryPort channels,
            CategoryRepositoryPort categories,
            ServerPermissionChecker permissions,
            WorkspaceTransactionPort transactions,
            RoleRepositoryPort roles,
            EventPublisherPort events,
            ChannelFactoryRegistry factories
    ) {
        return new ManageChannelUseCase(channels, categories, permissions, transactions, roles, events, factories);
    }

    @Bean
    public CreateChannelUseCase createChannelUseCase(
            ServerRepositoryPort servers,
            CategoryRepositoryPort categories,
            ChannelRepositoryPort channels,
            ServerPermissionChecker permissions,
            WorkspaceTransactionPort transactions,
            ChannelFactoryRegistry factories,
            SnowflakeIdGenerator ids
    ) {
        return new CreateChannelUseCase(
                servers,
                categories,
                channels,
                permissions,
                transactions,
                factories,
                ids
        );
    }

    @Bean
    public UpdateChannelPermissionUseCase updateChannelPermissionUseCase(
            ChannelRepositoryPort channels,
            ServerRepositoryPort servers,
            ServerPermissionChecker permissions,
            WorkspaceTransactionPort transactions,
            RoleRepositoryPort roles,
            AuditLogService auditLog,
            EventPublisherPort events,
            RolePermissionOverwriteRepositoryPort roleOverwrites
    ) {
        return new UpdateChannelPermissionUseCase(
                channels, servers, permissions, transactions, roles, auditLog, events, roleOverwrites
        );
    }

    @Bean
    public AssignRoleUseCase assignRoleUseCase(
            RoleRepositoryPort roles,
            MemberRepositoryPort members,
            ServerPermissionChecker permissions,
            ChannelRepositoryPort channels,
            WorkspaceTransactionPort transactions,
            AuditLogService auditLog,
            EventPublisherPort events
    ) {
        return new AssignRoleUseCase(roles, members, permissions, channels, transactions, auditLog, events);
    }

    @Bean
    public RevokeRoleUseCase revokeRoleUseCase(
            RoleRepositoryPort roles,
            MemberRepositoryPort members,
            ServerPermissionChecker permissions,
            ChannelRepositoryPort channels,
            WorkspaceTransactionPort transactions,
            AuditLogService auditLog,
            EventPublisherPort events
    ) {
        return new RevokeRoleUseCase(roles, members, permissions, channels, transactions, auditLog, events);
    }

    @Bean
    public GetServerTreeUseCase getServerTreeUseCase(
            ServerRepositoryPort servers,
            CategoryRepositoryPort categories,
            ChannelRepositoryPort channels,
            PermissionQueryPort permissions,
            ChannelFactoryRegistry factories,
            PermissionCalculator calculator,
            RolePermissionOverwriteRepositoryPort roleOverwrites
    ) {
        return new GetServerTreeUseCase(
                servers, categories, channels, permissions, factories, calculator, roleOverwrites
        );
    }

    @Bean
    public GetUserServersUseCase getUserServersUseCase(
            ServerRepositoryPort servers,
            MemberRepositoryPort members
    ) {
        return new GetUserServersUseCase(servers, members);
    }

    @Bean
    public GetServerRolesUseCase getServerRolesUseCase(
            ServerRepositoryPort servers,
            MemberRepositoryPort members,
            RoleRepositoryPort roles
    ) {
        return new GetServerRolesUseCase(servers, members, roles);
    }

    @Bean
    public CreateInviteUseCase createInviteUseCase(
            ServerRepositoryPort servers,
            InviteRepositoryPort invites,
            ServerPermissionChecker permissions,
            WorkspaceTransactionPort transactions,
            CodeGenerator codeGenerator,
            Clock clock,
            AuditLogService auditLog
    ) {
        return new CreateInviteUseCase(servers, invites, permissions, transactions, codeGenerator, clock, auditLog);
    }

    @Bean
    public JoinServerByInviteUseCase joinServerByInviteUseCase(
            InviteRepositoryPort invites,
            MemberRepositoryPort members,
            RoleRepositoryPort roles,
            WorkspaceTransactionPort transactions,
            Clock clock
    ) {
        return new JoinServerByInviteUseCase(invites, members, roles, transactions, clock);
    }

    @Bean
    public GetServerInvitesUseCase getServerInvitesUseCase(
            ServerRepositoryPort servers,
            InviteRepositoryPort invites,
            ServerPermissionChecker permissions
    ) {
        return new GetServerInvitesUseCase(servers, invites, permissions);
    }

    @Bean
    public AuditLogService auditLogService(AuditLogRepositoryPort auditLog, SnowflakeIdGenerator ids, Clock clock) {
        return new AuditLogService(auditLog, ids, clock);
    }

    @Bean
    public GetServerAuditLogUseCase getServerAuditLogUseCase(
            ServerRepositoryPort servers,
            AuditLogRepositoryPort auditLog,
            ServerPermissionChecker permissions
    ) {
        return new GetServerAuditLogUseCase(servers, auditLog, permissions);
    }

    @Bean
    public RegisterUseCase registerUseCase(
            UserRepositoryPort users,
            PasswordHasherPort passwordHasher,
            TokenIssuerPort tokenIssuer,
            SnowflakeIdGenerator idGenerator
    ) {
        return new RegisterUseCase(users, passwordHasher, tokenIssuer, idGenerator);
    }

    @Bean
    public LoginUseCase loginUseCase(
            UserRepositoryPort users,
            PasswordHasherPort passwordHasher,
            TokenIssuerPort tokenIssuer
    ) {
        return new LoginUseCase(users, passwordHasher, tokenIssuer);
    }

    @Bean
    public UpdateProfileUseCase updateProfileUseCase(UserRepositoryPort users) {
        return new UpdateProfileUseCase(users);
    }

    @Bean
    public ChangePasswordUseCase changePasswordUseCase(
            UserRepositoryPort users,
            PasswordHasherPort passwordHasher
    ) {
        return new ChangePasswordUseCase(users, passwordHasher);
    }

    @Bean
    public GetProfileUseCase getProfileUseCase(UserRepositoryPort users) {
        return new GetProfileUseCase(users);
    }

    @Bean
    @Profile("demo")
    public DemoPermissionBenchmarkUseCase demoPermissionBenchmarkUseCase(
            UserRepositoryPort users,
            ServerRepositoryPort servers,
            ChannelRepositoryPort channels,
            PermissionQueryPort permissions,
            PermissionCacheMetricsPort cacheMetrics
    ) {
        return new DemoPermissionBenchmarkUseCase(users, servers, channels, permissions, cacheMetrics);
    }
}
