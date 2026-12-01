package com.collab.workspace.domain.permission;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PermissionCalculatorTest {

    @Test
    @DisplayName("Vai trò mặc định có đúng base permission")
    void defaultRolesHaveExpectedMasks() {
        assertThat(PermissionCalculator.has(DefaultRole.ADMIN.baseMask(), PermissionBit.ADMIN)).isTrue();
        assertThat(PermissionCalculator.has(DefaultRole.ADMIN.baseMask(), PermissionBit.MANAGE_MESSAGES)).isTrue();

        assertThat(PermissionCalculator.has(DefaultRole.MOD.baseMask(), PermissionBit.MANAGE_MESSAGES)).isTrue();
        assertThat(PermissionCalculator.has(DefaultRole.MOD.baseMask(), PermissionBit.ADMIN)).isFalse();

        assertThat(PermissionCalculator.has(DefaultRole.MEMBER.baseMask(), PermissionBit.VIEW_CHANNEL)).isTrue();
        assertThat(PermissionCalculator.has(DefaultRole.MEMBER.baseMask(), PermissionBit.SEND_MESSAGE)).isTrue();
        assertThat(PermissionCalculator.has(DefaultRole.MEMBER.baseMask(), PermissionBit.MANAGE_MESSAGES)).isFalse();
    }

    @Test
    @DisplayName("Category deny ghi đè quyền có sẵn ở role")
    void categoryDenyOverridesBaseRole() {
        long result = PermissionCalculator.compute(
                DefaultRole.MEMBER.baseMask(),
                new PermissionOverwrite(0L, PermissionBit.SEND_MESSAGE.mask()),
                PermissionOverwrite.EMPTY
        );

        assertThat(PermissionCalculator.has(result, PermissionBit.VIEW_CHANNEL)).isTrue();
        assertThat(PermissionCalculator.has(result, PermissionBit.SEND_MESSAGE)).isFalse();
    }

    @Test
    @DisplayName("Channel allow ghi đè deny ở category")
    void channelAllowOverridesCategoryDeny() {
        long result = PermissionCalculator.compute(
                DefaultRole.MEMBER.baseMask(),
                new PermissionOverwrite(0L, PermissionBit.SEND_MESSAGE.mask()),
                new PermissionOverwrite(PermissionBit.SEND_MESSAGE.mask(), 0L)
        );

        assertThat(PermissionCalculator.has(result, PermissionBit.SEND_MESSAGE)).isTrue();
    }

    @Test
    @DisplayName("Quyền ADMIN bypass toàn bộ deny và allow")
    void adminBypassesAllOverwrites() {
        PermissionOverwrite denyAll = new PermissionOverwrite(
                0L,
                PermissionCalculator.combine(PermissionBit.values())
        );

        long result = PermissionCalculator.compute(
                DefaultRole.ADMIN.baseMask(),
                denyAll,
                denyAll
        );

        assertThat(result).isEqualTo(PermissionCalculator.mask(PermissionBit.values()));
        assertThat(PermissionCalculator.has(result, PermissionBit.VIEW_CHANNEL)).isTrue();
        assertThat(PermissionCalculator.has(result, PermissionBit.SEND_MESSAGE)).isTrue();
        assertThat(PermissionCalculator.has(result, PermissionBit.MANAGE_MESSAGES)).isTrue();
        assertThat(PermissionCalculator.has(result, PermissionBit.ADMIN)).isTrue();
    }

    @Test
    @DisplayName("Overwrite rỗng không làm thay đổi quyền role")
    void emptyOverwriteLeavesRoleMaskUnchanged() {
        long baseMask = DefaultRole.MOD.baseMask();

        long result = PermissionCalculator.compute(
                baseMask,
                PermissionOverwrite.EMPTY,
                PermissionOverwrite.EMPTY
        );

        assertThat(result).isEqualTo(baseMask);
    }

    @Test
    @DisplayName("Kết hợp nhiều PermissionBit tạo đúng bitmask")
    void combinesMultiplePermissionBits() {
        long combined = PermissionCalculator.combine(
                PermissionBit.VIEW_CHANNEL,
                PermissionBit.SEND_MESSAGE,
                PermissionBit.MANAGE_MESSAGES
        );

        assertThat(PermissionCalculator.has(combined, PermissionBit.VIEW_CHANNEL)).isTrue();
        assertThat(PermissionCalculator.has(combined, PermissionBit.SEND_MESSAGE)).isTrue();
        assertThat(PermissionCalculator.has(combined, PermissionBit.MANAGE_MESSAGES)).isTrue();
        assertThat(PermissionCalculator.has(combined, PermissionBit.ADMIN)).isFalse();
        assertThat(PermissionCalculator.mask(PermissionBit.VIEW_CHANNEL, PermissionBit.SEND_MESSAGE))
                .isEqualTo(PermissionBit.VIEW_CHANNEL.mask() | PermissionBit.SEND_MESSAGE.mask());
    }
}
