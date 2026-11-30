package com.collab;

import com.collab.shared.kernel.PermissionBit;
import com.collab.shared.kernel.SnowflakeIdGenerator;
import com.collab.workspace.domain.InviteCodeBuilder;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DomainStarterTest {

    @Test
    void snowflakeIdsAreStrictlyIncreasing() {
        SnowflakeIdGenerator generator = new SnowflakeIdGenerator(1);
        long first = generator.nextId();
        long second = generator.nextId();
        assertThat(second).isGreaterThan(first);
    }

    @Test
    void inviteCodeBuilderProducesValidSixCharCode() {
        InviteCodeBuilder.InviteCodeSpec spec = new InviteCodeBuilder()
                .forServer(100L)
                .createdBy(1L)
                .maxUses(25)
                .build();

        assertThat(spec.code()).hasSize(6);
        assertThat(spec.maxUses()).isEqualTo(25);
    }

    @Test
    void adminBitImpliesAllChannelPermissions() {
        long adminMask = PermissionBit.ADMIN.getMask();
        assertThat(PermissionBit.hasPermission(adminMask, PermissionBit.VIEW_CHANNEL)).isTrue();
        assertThat(PermissionBit.hasPermission(adminMask, PermissionBit.SEND_MESSAGE)).isTrue();
        assertThat(PermissionBit.hasPermission(adminMask, PermissionBit.MANAGE_MESSAGES)).isTrue();
    }
}
