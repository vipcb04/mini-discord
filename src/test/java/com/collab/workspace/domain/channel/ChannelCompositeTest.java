package com.collab.workspace.domain.channel;

import com.collab.workspace.domain.permission.DefaultRole;
import com.collab.workspace.domain.permission.PermissionBit;
import com.collab.workspace.domain.permission.PermissionCalculator;
import com.collab.workspace.domain.permission.PermissionOverwrite;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ChannelCompositeTest {

    private final PermissionCalculator calculator = new PermissionCalculator();

    @Test
    @DisplayName("Category khóa VIEW_CHANNEL thì Member không thấy category và kênh con")
    void categoryViewDenyHidesCategoryAndChildrenFromMember() {
        CategoryNode category = new CategoryNode(
                1L,
                "Locked",
                new PermissionOverwrite(0L, PermissionBit.VIEW_CHANNEL.mask())
        );
        TextChannel text = new TextChannel(2L, "general", PermissionOverwrite.EMPTY, true);
        AnnouncementChannel announcement =
                new AnnouncementChannel(3L, "news", PermissionOverwrite.EMPTY, true);
        category.addChild(text);
        category.addChild(announcement);

        ChannelNode memberTree = ChannelTreeFilter.visibleTree(
                category,
                DefaultRole.MEMBER.baseMask(),
                calculator
        );
        ChannelNode adminTree = ChannelTreeFilter.visibleTree(
                category,
                DefaultRole.ADMIN.baseMask(),
                calculator
        );

        assertThat(memberTree).isNull();
        assertThat(adminTree).isInstanceOf(CategoryNode.class);
        assertThat(((CategoryNode) adminTree).children()).hasSize(2);
    }

    @Test
    @DisplayName("Category rỗng vẫn hiển thị sau khi được tạo")
    void emptyCategoryRemainsVisible() {
        CategoryNode category = new CategoryNode(1L, "New category");

        ChannelNode tree = ChannelTreeFilter.visibleTree(
                category,
                DefaultRole.MEMBER.baseMask(),
                calculator
        );

        assertThat(tree).isInstanceOf(CategoryNode.class);
        assertThat(tree.children()).isEmpty();
    }

    @Test
    @DisplayName("Kênh con đồng bộ false dùng overwrite riêng thay cho category")
    void unsyncedLeafUsesOwnOverwrite() {
        CategoryNode category = new CategoryNode(
                1L,
                "Category",
                new PermissionOverwrite(PermissionBit.VIEW_CHANNEL.mask(), 0L)
        );
        TextChannel unsynced = new TextChannel(
                2L,
                "private",
                new PermissionOverwrite(0L, PermissionBit.VIEW_CHANNEL.mask()),
                false
        );
        category.addChild(unsynced);

        assertThat(unsynced.isVisibleTo(DefaultRole.MEMBER.baseMask(), calculator)).isFalse();
    }

    @Test
    @DisplayName("Thêm và gỡ leaf cập nhật quan hệ parent")
    void addAndRemoveUpdateParent() {
        CategoryNode category = new CategoryNode(1L, "Category");
        TextChannel channel = new TextChannel(2L, "general");

        assertThat(channel.parent()).isEmpty();
        category.addChild(channel);
        assertThat(channel.parent()).contains(category);

        assertThat(category.removeChild(channel)).isTrue();
        assertThat(channel.parent()).isEmpty();
        assertThat(category.children()).doesNotContain(channel);
    }

    @Test
    @DisplayName("Composite cấm lồng category và gỡ trùng channel")
    void categoryRejectsNestedCategoryAndDuplicateChannel() {
        CategoryNode outer = new CategoryNode(1L, "Outer");
        CategoryNode nested = new CategoryNode(2L, "Nested");
        TextChannel channel = new TextChannel(3L, "general");

        outer.addChild(channel);
        assertThatThrownBy(() -> outer.addChild(nested))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> outer.addChild(new TextChannel(3L, "duplicate")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Announcement và ReadOnly chặn Member gửi tin nhưng Admin vẫn gửi được")
    void restrictedChannelsAllowSendOnlyForAdmin() {
        AnnouncementChannel announcement = new AnnouncementChannel(1L, "news");
        ReadOnlyChannel readOnly = new ReadOnlyChannel(2L, "rules");

        assertThat(PermissionCalculator.has(
                announcement.effectiveMask(DefaultRole.MEMBER.baseMask(), calculator),
                PermissionBit.SEND_MESSAGE
        )).isFalse();
        assertThat(PermissionCalculator.has(
                readOnly.effectiveMask(DefaultRole.MEMBER.baseMask(), calculator),
                PermissionBit.SEND_MESSAGE
        )).isFalse();
        assertThat(PermissionCalculator.has(
                announcement.effectiveMask(DefaultRole.ADMIN.baseMask(), calculator),
                PermissionBit.SEND_MESSAGE
        )).isTrue();
        assertThat(PermissionCalculator.has(
                readOnly.effectiveMask(DefaultRole.ADMIN.baseMask(), calculator),
                PermissionBit.SEND_MESSAGE
        )).isTrue();
    }
}
