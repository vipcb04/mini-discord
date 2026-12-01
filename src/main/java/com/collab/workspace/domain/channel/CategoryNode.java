package com.collab.workspace.domain.channel;

import com.collab.workspace.domain.permission.PermissionBit;
import com.collab.workspace.domain.permission.PermissionCalculator;
import com.collab.workspace.domain.permission.PermissionOverwrite;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Pattern: COMPOSITE | Role: Composite | Why: Represents a category and applies its overwrite to an ordered collection of channel leaves.
 */
public final class CategoryNode implements ChannelNode {
    private final Long id;
    private final String name;
    private final PermissionOverwrite overwrite;
    private final Map<Long, ChannelNode> children = new LinkedHashMap<>();

    public CategoryNode(Long id, String name, PermissionOverwrite overwrite) {
        this.id = id;
        this.name = name;
        this.overwrite = overwrite == null ? PermissionOverwrite.EMPTY : overwrite;
    }

    public CategoryNode(Long id, String name) {
        this(id, name, PermissionOverwrite.EMPTY);
    }

    public void addChild(ChannelNode child) {
        if (child == null) {
            throw new IllegalArgumentException("Child cannot be null");
        }
        if (child instanceof CategoryNode) {
            throw new IllegalArgumentException("A category cannot contain another category");
        }
        if (children.containsKey(child.id())) {
            throw new IllegalArgumentException("Duplicate channel id: " + child.id());
        }
        if (child.parent().isPresent()) {
            throw new IllegalArgumentException("Child already belongs to a category");
        }
        children.put(child.id(), child);
        attachParent(child, this);
    }

    public boolean removeChild(ChannelNode child) {
        if (child == null) {
            return false;
        }
        ChannelNode removed = children.remove(child.id());
        if (removed != null) {
            detachParent(removed);
        }
        return removed != null;
    }

    private void attachParent(ChannelNode child, CategoryNode parent) {
        if (child instanceof ChannelLeaf leaf) {
            leaf.setParent(parent);
        }
    }

    private void detachParent(ChannelNode child) {
        if (child instanceof ChannelLeaf leaf) {
            leaf.setParent(null);
        }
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
    public NodeType type() {
        return NodeType.CATEGORY;
    }

    @Override
    public Optional<ChannelNode> parent() {
        return Optional.empty();
    }

    @Override
    public PermissionOverwrite overwrite() {
        return overwrite;
    }

    @Override
    public boolean syncPermissions() {
        return true;
    }

    @Override
    public List<ChannelNode> children() {
        return Collections.unmodifiableList(new ArrayList<>(children.values()));
    }

    @Override
    public long effectiveMask(long baseRoleMask, PermissionCalculator calc) {
        return calc.compute(baseRoleMask, overwrite, PermissionOverwrite.EMPTY);
    }

    @Override
    public boolean isVisibleTo(long baseRoleMask, PermissionCalculator calc) {
        return calc.has(effectiveMask(baseRoleMask, calc), PermissionBit.VIEW_CHANNEL);
    }
}
