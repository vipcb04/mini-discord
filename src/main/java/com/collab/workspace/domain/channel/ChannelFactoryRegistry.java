package com.collab.workspace.domain.channel;

import com.collab.workspace.domain.permission.PermissionOverwrite;

import java.util.Map;
import java.util.Objects;

/**
 * Pattern: FACTORY METHOD | Role: Creator Registry | Why: Resolves channel creators from type keys without branching on channel type.
 */
public final class ChannelFactoryRegistry {
    private final Map<ChannelType, ChannelFactory> factories;

    public ChannelFactoryRegistry(Map<ChannelType, ChannelFactory> factories) {
        Objects.requireNonNull(factories, "factories must not be null");
        this.factories = Map.copyOf(factories);
    }

    public ChannelLeaf createChannel(ChannelType type, Long id, String name, CategoryNode parent) {
        ChannelFactory factory = factories.get(type);
        if (factory == null) {
            throw new UnsupportedChannelTypeException(type);
        }
        return factory.createChannel(id, name, parent);
    }

    public ChannelLeaf createChannel(
            ChannelType type,
            Long id,
            String name,
            CategoryNode parent,
            PermissionOverwrite overwrite,
            boolean syncPermissions
    ) {
        ChannelLeaf channel = createChannel(type, id, name, parent);
        channel.configurePermissions(overwrite, syncPermissions);
        return channel;
    }

    public static ChannelFactoryRegistry defaults() {
        return new ChannelFactoryRegistry(Map.of(
                ChannelType.TEXT, new TextChannelFactory(),
                ChannelType.ANNOUNCEMENT, new AnnouncementChannelFactory(),
                ChannelType.READ_ONLY, new ReadOnlyChannelFactory(),
                ChannelType.VOICE, new VoiceChannelFactory()
        ));
    }
}
