package com.collab.workspace.domain.channel;

import com.collab.workspace.domain.permission.PermissionCalculator;

import java.util.function.Predicate;

/**
 * Pattern: COMPOSITE | Role: Client/Iterator | Why: Filters an entire category/channel tree uniformly through ChannelNode operations.
 */
public final class ChannelTreeFilter {
    private ChannelTreeFilter() {
    }

    public static ChannelNode visibleTree(
            ChannelNode root,
            long roleMask,
            PermissionCalculator calc
    ) {
        return visibleTree(root, roleMask, calc, node -> node.isVisibleTo(roleMask, calc));
    }

    public static ChannelNode visibleTree(
            ChannelNode root,
            long roleMask,
            PermissionCalculator calc,
            Predicate<ChannelNode> canSee
    ) {
        if (root == null) {
            return null;
        }

        if (root instanceof CategoryNode category) {
            CategoryNode filtered = new CategoryNode(category.id(), category.name(), category.overwrite());
            for (ChannelNode child : category.children()) {
                ChannelNode visibleChild = visibleTree(child, roleMask, calc, canSee);
                if (visibleChild != null) {
                    filtered.addChild(visibleChild);
                }
            }
            return filtered.children().isEmpty() ? null : filtered;
        }

        if (!canSee.test(root)) {
            return null;
        }

        if (root instanceof TextChannel text) {
            return new TextChannel(text.id(), text.name(), text.overwrite(), text.syncPermissions());
        }
        if (root instanceof AnnouncementChannel announcement) {
            return new AnnouncementChannel(
                    announcement.id(),
                    announcement.name(),
                    announcement.overwrite(),
                    announcement.syncPermissions()
            );
        }
        if (root instanceof ReadOnlyChannel readOnly) {
            return new ReadOnlyChannel(
                    readOnly.id(),
                    readOnly.name(),
                    readOnly.overwrite(),
                    readOnly.syncPermissions()
            );
        }
        if (root instanceof VoiceChannel voice) {
            return new VoiceChannel(
                    voice.id(),
                    voice.name(),
                    voice.overwrite(),
                    voice.syncPermissions()
            );
        }
        return root;
    }
}
