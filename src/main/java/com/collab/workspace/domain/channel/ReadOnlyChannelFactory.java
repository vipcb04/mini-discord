package com.collab.workspace.domain.channel;

import com.collab.workspace.domain.permission.PermissionBit;
import com.collab.workspace.domain.permission.PermissionOverwrite;

/**
 * Pattern: FACTORY METHOD | Role: ConcreteCreator | Why: Creates read-only channel products with a default send-message deny.
 */
public final class ReadOnlyChannelFactory extends ChannelFactory {
    @Override
    protected ChannelLeaf newChannel(Long id, String name) {
        return new ReadOnlyChannel(
                id,
                name,
                new PermissionOverwrite(0L, PermissionBit.SEND_MESSAGE.mask()),
                true
        );
    }
}
