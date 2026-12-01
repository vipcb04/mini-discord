package com.collab.workspace.domain.channel;

import com.collab.workspace.domain.permission.PermissionBit;
import com.collab.workspace.domain.permission.PermissionOverwrite;

/**
 * Pattern: FACTORY METHOD | Role: ConcreteProduct | Why: Represents a read-only channel with administrator-only send behavior.
 */
public final class ReadOnlyChannel extends ChannelLeaf {
    public ReadOnlyChannel(Long id, String name, PermissionOverwrite overwrite, boolean syncPermissions) {
        super(id, name, overwrite, syncPermissions);
    }

    public ReadOnlyChannel(Long id, String name) {
        this(id, name, PermissionOverwrite.EMPTY, false);
    }

    @Override
    public NodeType type() {
        return NodeType.READ_ONLY;
    }

    @Override
    protected long applyLeafRestriction(long mask) {
        if ((mask & PermissionBit.ADMIN.mask()) != 0L) {
            return mask;
        }
        return mask & ~PermissionBit.SEND_MESSAGE.mask();
    }
}
