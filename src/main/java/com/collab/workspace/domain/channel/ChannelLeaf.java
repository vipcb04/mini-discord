package com.collab.workspace.domain.channel;

import com.collab.workspace.domain.permission.PermissionBit;
import com.collab.workspace.domain.permission.PermissionCalculator;
import com.collab.workspace.domain.permission.PermissionOverwrite;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Pattern: FACTORY METHOD | Role: Product (Composite Leaf) | Why: Defines the common channel product contract while allowing concrete products to specialize behavior.
 */
public abstract class ChannelLeaf implements ChannelNode {
    private final Long id;
    private final String name;
    private PermissionOverwrite overwrite;
    private boolean syncPermissions;
    private ChannelNode parent;

    protected ChannelLeaf(
            Long id,
            String name,
            PermissionOverwrite overwrite,
            boolean syncPermissions
    ) {
        this.id = id;
        this.name = name;
        this.overwrite = overwrite == null ? PermissionOverwrite.EMPTY : overwrite;
        this.syncPermissions = syncPermissions;
    }

    void setParent(ChannelNode parent) {
        this.parent = parent;
    }

    void setSyncPermissions(boolean syncPermissions) {
        this.syncPermissions = syncPermissions;
    }

    public void configurePermissions(PermissionOverwrite overwrite, boolean syncPermissions) {
        this.overwrite = overwrite == null ? PermissionOverwrite.EMPTY : overwrite;
        this.syncPermissions = syncPermissions;
    }

    @Override
    public Long id() {
        return id;
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public Optional<ChannelNode> parent() {
        return Optional.ofNullable(parent);
    }

    @Override
    public PermissionOverwrite overwrite() {
        return overwrite;
    }

    @Override
    public boolean syncPermissions() {
        return syncPermissions;
    }

    @Override
    public List<ChannelNode> children() {
        return Collections.emptyList();
    }

    @Override
    public long effectiveMask(long baseRoleMask, PermissionCalculator calc) {
        PermissionOverwrite categoryOverwrite = PermissionOverwrite.EMPTY;
        PermissionOverwrite channelOverwrite = PermissionOverwrite.EMPTY;

        if (syncPermissions && parent instanceof CategoryNode category) {
            categoryOverwrite = category.overwrite();
        } else {
            channelOverwrite = overwrite;
        }

        long result = calc.compute(baseRoleMask, categoryOverwrite, channelOverwrite);
        return applyLeafRestriction(result);
    }

    protected long applyLeafRestriction(long mask) {
        return mask;
    }

    @Override
    public boolean isVisibleTo(long baseRoleMask, PermissionCalculator calc) {
        return calc.has(effectiveMask(baseRoleMask, calc), PermissionBit.VIEW_CHANNEL);
    }
}
