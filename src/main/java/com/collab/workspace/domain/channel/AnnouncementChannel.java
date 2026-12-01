package com.collab.workspace.domain.channel;

import com.collab.workspace.domain.permission.PermissionBit;
import com.collab.workspace.domain.permission.PermissionOverwrite;

/**
 * Pattern: FACTORY METHOD | Role: ConcreteProduct | Why: Represents an announcement channel with administrator-only send behavior.
 */
public final class AnnouncementChannel extends ChannelLeaf {
    public AnnouncementChannel(Long id, String name, PermissionOverwrite overwrite, boolean syncPermissions) {
        super(id, name, overwrite, syncPermissions);
    }

    public AnnouncementChannel(Long id, String name) {
        this(id, name, PermissionOverwrite.EMPTY, false);
    }

    @Override
    public NodeType type() {
        return NodeType.ANNOUNCEMENT;
    }

    @Override
    protected long applyLeafRestriction(long mask) {
        if ((mask & PermissionBit.ADMIN.mask()) != 0L) {
            return mask;
        }
        return mask & ~PermissionBit.SEND_MESSAGE.mask();
    }
}
