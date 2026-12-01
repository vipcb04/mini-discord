package com.collab.workspace.domain.invite;

/**
 * Port for generating invite code values.
 */
@FunctionalInterface
public interface CodeGenerator {
    String generate();
}
