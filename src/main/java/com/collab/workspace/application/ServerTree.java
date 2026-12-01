package com.collab.workspace.application;

import com.collab.workspace.domain.channel.ChannelNode;
import com.collab.workspace.domain.server.Server;
import com.collab.workspace.domain.permission.PermissionOverwrite;

import java.util.List;
import java.util.Map;

public record ServerTree(
        Server server,
        List<ChannelNode> nodes,
        Map<Long, Map<Long, PermissionOverwrite>> roleOverwrites
) {
    public ServerTree {
        nodes = List.copyOf(nodes);
        roleOverwrites = Map.copyOf(roleOverwrites);
    }

    public ServerTree(Server server, List<ChannelNode> nodes) {
        this(server, nodes, Map.of());
    }
}
