package com.collab.workspace.infrastructure;

import com.collab.shared.kernel.SnowflakeIdGenerator;
import com.collab.workspace.application.port.CategoryRepositoryPort;
import com.collab.workspace.application.port.ChannelRepositoryPort;
import com.collab.workspace.application.port.MemberRepositoryPort;
import com.collab.workspace.application.port.PasswordHasherPort;
import com.collab.workspace.application.port.RoleRepositoryPort;
import com.collab.workspace.application.port.ServerRepositoryPort;
import com.collab.workspace.application.port.UserRepositoryPort;
import com.collab.workspace.application.port.WorkspaceTransactionPort;
import com.collab.workspace.domain.channel.CategoryData;
import com.collab.workspace.domain.channel.ChannelData;
import com.collab.workspace.domain.channel.ChannelType;
import com.collab.workspace.domain.permission.DefaultRole;
import com.collab.workspace.domain.permission.PermissionBit;
import com.collab.workspace.domain.permission.PermissionOverwrite;
import com.collab.workspace.domain.server.Server;
import com.collab.workspace.domain.server.ServerRole;
import com.collab.workspace.domain.user.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Component
@Profile("demo")
public class DemoDataSeeder implements CommandLineRunner {
    private static final Logger LOGGER = LoggerFactory.getLogger(DemoDataSeeder.class);
    private static final String DEMO_PASSWORD = "demo";
    private static final List<DemoUser> DEMO_USERS = List.of(
            new DemoUser("tv1@demo.com", "TV1"),
            new DemoUser("tv2@demo.com", "TV2"),
            new DemoUser("tv3@demo.com", "TV3")
    );

    private final UserRepositoryPort users;
    private final ServerRepositoryPort servers;
    private final RoleRepositoryPort roles;
    private final MemberRepositoryPort members;
    private final CategoryRepositoryPort categories;
    private final ChannelRepositoryPort channels;
    private final PasswordHasherPort passwordHasher;
    private final SnowflakeIdGenerator ids;
    private final WorkspaceTransactionPort transactions;

    public DemoDataSeeder(
            UserRepositoryPort users,
            ServerRepositoryPort servers,
            RoleRepositoryPort roles,
            MemberRepositoryPort members,
            CategoryRepositoryPort categories,
            ChannelRepositoryPort channels,
            PasswordHasherPort passwordHasher,
            SnowflakeIdGenerator ids,
            WorkspaceTransactionPort transactions
    ) {
        this.users = Objects.requireNonNull(users);
        this.servers = Objects.requireNonNull(servers);
        this.roles = Objects.requireNonNull(roles);
        this.members = Objects.requireNonNull(members);
        this.categories = Objects.requireNonNull(categories);
        this.channels = Objects.requireNonNull(channels);
        this.passwordHasher = Objects.requireNonNull(passwordHasher);
        this.ids = Objects.requireNonNull(ids);
        this.transactions = Objects.requireNonNull(transactions);
    }

    @Override
    public void run(String... args) {
        transactions.execute(() -> {
            seed();
            return null;
        });
    }

    private void seed() {
        List<User> demoUsers = DEMO_USERS.stream().map(this::ensureUser).toList();
        User owner = demoUsers.get(0);
        Server server = servers.findByOwnerIdAndName(owner.id(), "Demo")
                .orElseGet(() -> servers.save(new Server(ids.nextId(), "Demo", owner.id(), Instant.now())));
        Map<DefaultRole, ServerRole> serverRoles = ensureDefaultRoles(server.id());

        for (int index = 0; index < demoUsers.size(); index++) {
            User user = demoUsers.get(index);
            members.addMember(server.id(), user.id(), Instant.now());
            members.assignRole(
                    server.id(),
                    user.id(),
                    serverRoles.get(index == 0 ? DefaultRole.ADMIN : DefaultRole.MEMBER).id()
            );
        }

        CategoryData publicCategory = ensureCategory(
                server.id(),
                "Public",
                0,
                PermissionOverwrite.EMPTY
        );
        CategoryData staffCategory = ensureCategory(
                server.id(),
                "Staff",
                1,
                new PermissionOverwrite(0L, PermissionBit.VIEW_CHANNEL.mask())
        );

        ensureChannel(server.id(), publicCategory, "general", ChannelType.TEXT, 0, true,
                PermissionOverwrite.EMPTY);
        ensureChannel(server.id(), publicCategory, "announcements", ChannelType.ANNOUNCEMENT, 1, false,
                new PermissionOverwrite(0L, PermissionBit.SEND_MESSAGE.mask()));
        ensureChannel(server.id(), staffCategory, "dev-updates", ChannelType.TEXT, 0, true,
                PermissionOverwrite.EMPTY);
        ensureChannel(server.id(), staffCategory, "staff-chat", ChannelType.TEXT, 1, true,
                PermissionOverwrite.EMPTY);

        LOGGER.info(
                "Demo workspace ready: serverId={}, ownerId={}, memberIds={}",
                server.id(),
                owner.id(),
                demoUsers.stream().skip(1).map(User::id).toList()
        );
    }

    private User ensureUser(DemoUser demoUser) {
        return users.findByEmail(demoUser.email()).orElseGet(() -> users.save(new User(
                ids.nextId(),
                demoUser.email(),
                passwordHasher.hash(DEMO_PASSWORD),
                demoUser.displayName(),
                null
        )));
    }

    private Map<DefaultRole, ServerRole> ensureDefaultRoles(Long serverId) {
        Map<String, ServerRole> currentRoles = new HashMap<>();
        roles.findByServerId(serverId).forEach(role -> currentRoles.putIfAbsent(role.name(), role));

        Map<DefaultRole, ServerRole> desiredRoles = new EnumMap<>(DefaultRole.class);
        List<ServerRole> rolesToSave = java.util.Arrays.stream(DefaultRole.values())
                .map(defaultRole -> {
                    ServerRole current = currentRoles.get(defaultRole.name());
                    ServerRole desired = new ServerRole(
                            current == null ? ids.nextId() : current.id(),
                            serverId,
                            defaultRole.name(),
                            defaultRole.baseMask(),
                            true
                    );
                    desiredRoles.put(defaultRole, desired);
                    return desired;
                })
                .toList();
        roles.saveAll(rolesToSave);
        return desiredRoles;
    }

    private CategoryData ensureCategory(
            Long serverId,
            String name,
            int position,
            PermissionOverwrite overwrite
    ) {
        CategoryData current = categories.findByServerId(serverId).stream()
                .filter(category -> category.name().equals(name))
                .findFirst()
                .orElse(null);
        return categories.save(new CategoryData(
                current == null ? ids.nextId() : current.id(),
                serverId,
                name,
                position,
                true,
                overwrite
        ));
    }

    private void ensureChannel(
            Long serverId,
            CategoryData category,
            String name,
            ChannelType type,
            int position,
            boolean syncPermissions,
            PermissionOverwrite overwrite
    ) {
        ChannelData current = channels.findByServerId(serverId).stream()
                .filter(channel -> channel.name().equals(name))
                .findFirst()
                .orElse(null);
        channels.save(new ChannelData(
                current == null ? ids.nextId() : current.id(),
                serverId,
                category.id(),
                name,
                type,
                position,
                syncPermissions,
                0,
                overwrite
        ));
    }

    private record DemoUser(String email, String displayName) {
    }
}
