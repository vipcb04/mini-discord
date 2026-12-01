package com.collab.workspace.domain.channel;

import com.collab.workspace.domain.permission.PermissionBit;
import com.collab.workspace.domain.permission.PermissionOverwrite;

/**
 * Pattern: FACTORY METHOD | Role: ConcreteCreator | Why: Creates announcement channels with a default deny on sending messages.
 */
public final class AnnouncementChannelFactory extends ChannelFactory {
    @Override
    protected ChannelLeaf newChannel(Long id, String name) {
        return new AnnouncementChannel(
                id,
                name,
                new PermissionOverwrite(0L, PermissionBit.SEND_MESSAGE.mask()),
                true
        );
    }
}
