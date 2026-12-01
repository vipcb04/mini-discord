package com.collab.workspace.infrastructure;

import com.collab.workspace.application.WorkspaceQueryPort;
import com.collab.workspace.application.WorkspaceQueryPort.ChannelMetadata;
import com.collab.workspace.application.port.RolePermissionOverwriteRepositoryPort;
import com.collab.workspace.application.port.UserRepositoryPort;
import com.collab.shared.kernel.SnowflakeIdGenerator;
import com.collab.workspace.domain.channel.ChannelType;
import com.collab.workspace.domain.permission.PermissionOverwrite;
import com.collab.workspace.infrastructure.persistence.ChannelRepositoryAdapter;
import com.collab.workspace.infrastructure.persistence.MemberRepositoryAdapter;
import com.collab.workspace.infrastructure.persistence.MemberRoleJpaEntity;
import com.collab.workspace.infrastructure.persistence.PermissionOverwriteRepositoryAdapter;
import com.collab.workspace.infrastructure.persistence.SpringDataPermissionOverwriteRepository;
import com.collab.workspace.infrastructure.persistence.SpringDataChannelRepository;
import com.collab.workspace.infrastructure.persistence.SpringDataMemberRoleRepository;
import com.collab.workspace.infrastructure.persistence.SpringDataServerMemberRepository;
import com.collab.workspace.infrastructure.persistence.ServerMemberJpaEntity;
import com.collab.workspace.infrastructure.persistence.WorkspaceChannelEntity;
import com.collab.workspace.domain.permission.PermissionOverwriteTarget;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.util.List;
import java.util.Map;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:workspace_iam;MODE=MySQL;DB_CLOSE_DELAY=-1;INIT=CREATE SCHEMA IF NOT EXISTS WORKSPACE_IAM",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({WorkspaceQueryAdapter.class, ChannelRepositoryAdapter.class, MemberRepositoryAdapter.class})
class WorkspaceQueryAdapterJpaTest {
    @MockBean
    private UserRepositoryPort users;

    @Autowired
    private WorkspaceQueryPort workspaceQueryPort;

    @Autowired
    private SpringDataChannelRepository channels;

    @Autowired
    private SpringDataMemberRoleRepository memberRoles;

    @Autowired
    private SpringDataServerMemberRepository serverMembers;

    @Autowired
    private SpringDataPermissionOverwriteRepository permissionOverwrites;

    @Test
    @DisplayName("Public query port trả metadata đã map và member IDs theo role")
    void exposesChannelMetadataAndRoleMembersThroughThePort() {
        channels.save(new WorkspaceChannelEntity(
                100L,
                200L,
                null,
                "general",
                ChannelType.ANNOUNCEMENT.name(),
                0,
                true,
                30,
                PermissionOverwrite.EMPTY.allow(),
                PermissionOverwrite.EMPTY.deny()
        ));
        memberRoles.saveAll(List.of(
                new MemberRoleJpaEntity(200L, 303L, 401L),
                new MemberRoleJpaEntity(200L, 301L, 401L),
                new MemberRoleJpaEntity(200L, 302L, 402L)
        ));

        ChannelMetadata channel = workspaceQueryPort.getChannelInfo(100L);
        List<Long> roleMembers = workspaceQueryPort.getMemberIdsByRole(200L, 401L);

        assertThat(channel).isEqualTo(new ChannelMetadata(
                100L,
                200L,
                "general",
                ChannelType.ANNOUNCEMENT,
                30
        ));
        assertThat(roleMembers).containsExactly(301L, 303L);
    }

    @Test
    @DisplayName("Public query port trả server và channel IDs theo member")
    void exposesMemberServerIdsAndServerChannelIdsThroughThePort() {
        channels.save(new WorkspaceChannelEntity(
                100L,
                200L,
                null,
                "general",
                ChannelType.TEXT.name(),
                0,
                true,
                0,
                PermissionOverwrite.EMPTY.allow(),
                PermissionOverwrite.EMPTY.deny()
        ));
        serverMembers.save(new ServerMemberJpaEntity(200L, 300L, Instant.EPOCH));

        assertThat(workspaceQueryPort.getServerIdsByMemberId(300L)).containsExactly(200L);
        assertThat(workspaceQueryPort.getChannelIdsByServerId(200L)).containsExactly(100L);
    }

    @Test
    @DisplayName("Module tiêu thụ workspace chỉ cần phụ thuộc WorkspaceQueryPort")
    void consumerCanDependOnlyOnPublicPort() {
        ExampleExternalModule consumer = new ExampleExternalModule(workspaceQueryPort);

        assertThat(consumer.workspace).isSameAs(workspaceQueryPort);
    }

    @Test
    @DisplayName("Role overwrite được lưu và đọc qua application port")
    void persistsRoleSpecificChannelPermissionOverwrites() {
        RolePermissionOverwriteRepositoryPort adapter = new PermissionOverwriteRepositoryAdapter(
                permissionOverwrites,
                new SnowflakeIdGenerator(1)
        );
        PermissionOverwrite overwrite = new PermissionOverwrite(2L, 1L);

        adapter.replaceByTarget(
                PermissionOverwriteTarget.CHANNEL,
                900L,
                Map.of(401L, overwrite)
        );

        assertThat(adapter.findByTarget(PermissionOverwriteTarget.CHANNEL, 900L))
                .containsEntry(401L, overwrite);
    }

    private static final class ExampleExternalModule {
        private final WorkspaceQueryPort workspace;

        private ExampleExternalModule(WorkspaceQueryPort workspace) {
            this.workspace = workspace;
        }

    }
}
