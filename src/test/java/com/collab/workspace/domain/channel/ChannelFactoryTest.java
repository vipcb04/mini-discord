package com.collab.workspace.domain.channel;

import com.collab.workspace.domain.permission.DefaultRole;
import com.collab.workspace.domain.permission.PermissionBit;
import com.collab.workspace.domain.permission.PermissionCalculator;
import com.collab.workspace.domain.permission.PermissionOverwrite;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ChannelFactoryTest {
    private final PermissionCalculator calculator = new PermissionCalculator();
    private final ChannelFactoryRegistry registry = ChannelFactoryRegistry.defaults();

    @Test
    @DisplayName("Registry tạo đúng concrete product và overwrite mặc định")
    void factoriesCreateExpectedProductsAndDefaultOverwrites() {
        ChannelLeaf text = registry.createChannel(ChannelType.TEXT, 1L, "general", null);
        ChannelLeaf announcement =
                registry.createChannel(ChannelType.ANNOUNCEMENT, 2L, "news", null);
        ChannelLeaf readOnly = registry.createChannel(ChannelType.READ_ONLY, 3L, "rules", null);

        assertThat(text).isExactlyInstanceOf(TextChannel.class);
        assertThat(text.overwrite()).isEqualTo(PermissionOverwrite.EMPTY);
        assertThat(text.syncPermissions()).isTrue();

        assertThat(announcement).isExactlyInstanceOf(AnnouncementChannel.class);
        assertThat(announcement.overwrite().deny()).isEqualTo(PermissionBit.SEND_MESSAGE.mask());
        assertThat(announcement.syncPermissions()).isTrue();

        assertThat(readOnly).isExactlyInstanceOf(ReadOnlyChannel.class);
        assertThat(readOnly.overwrite().deny()).isEqualTo(PermissionBit.SEND_MESSAGE.mask());
        assertThat(readOnly.syncPermissions()).isTrue();
    }

    @Test
    @DisplayName("Announcement không cho Member gửi nhưng Admin vẫn gửi được")
    void announcementRestrictsSendingToAdmins() {
        ChannelLeaf announcement =
                registry.createChannel(ChannelType.ANNOUNCEMENT, 1L, "news", null);

        long memberMask = announcement.effectiveMask(DefaultRole.MEMBER.baseMask(), calculator);
        long adminMask = announcement.effectiveMask(DefaultRole.ADMIN.baseMask(), calculator);

        assertThat(calculator.has(memberMask, PermissionBit.SEND_MESSAGE)).isFalse();
        assertThat(calculator.has(adminMask, PermissionBit.SEND_MESSAGE)).isTrue();
    }

    @Test
    @DisplayName("Tên rỗng hoặc dài hơn 100 ký tự bị từ chối")
    void invalidChannelNamesAreRejected() {
        assertThatThrownBy(() -> registry.createChannel(ChannelType.TEXT, 1L, "  ", null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> registry.createChannel(ChannelType.TEXT, 1L, "x".repeat(101), null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Creator tự gắn channel vào category cha")
    void createdChannelIsAttachedToParent() {
        CategoryNode parent = new CategoryNode(10L, "General");
        ChannelLeaf channel = registry.createChannel(ChannelType.TEXT, 11L, "chat", parent);

        assertThat(channel.parent()).contains(parent);
        assertThat(parent.children()).containsExactly(channel);
        assertThat(channel.syncPermissions()).isTrue();
    }

    @Test
    @DisplayName("Loại chưa đăng ký ném UnsupportedChannelTypeException")
    void unregisteredTypeIsRejected() {
        ChannelFactoryRegistry emptyRegistry = new ChannelFactoryRegistry(Map.of());

        assertThatThrownBy(() -> emptyRegistry.createChannel(ChannelType.TEXT, 1L, "chat", null))
                .isInstanceOf(UnsupportedChannelTypeException.class);
    }

    @Test
    @DisplayName("Có thể thêm Product và Creator mới mà không sửa creator hiện có")
    void customProductAndCreatorCanBeAddedIndependently() {
        ChannelFactory customCreator = new ChannelFactory() {
            @Override
            protected ChannelLeaf newChannel(Long id, String name) {
                return new CustomChannel(id, name);
            }
        };

        ChannelLeaf customChannel = customCreator.createChannel(1L, "custom", null);

        assertThat(customChannel).isExactlyInstanceOf(CustomChannel.class);
        assertThat(customChannel.syncPermissions()).isTrue();
    }

    private static final class CustomChannel extends ChannelLeaf {
        private CustomChannel(Long id, String name) {
            super(id, name, PermissionOverwrite.EMPTY, false);
        }

        @Override
        public NodeType type() {
            return NodeType.TEXT;
        }
    }
}
