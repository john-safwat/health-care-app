package com.elevate.health_care.common.exception;

/**
 * Raised when a lookup by id (a repository {@code findById(...)}) misses. Mapped to {@code 404}
 * with the localized {@code error.entityNotFound} message (CLAUDE.md §10). The message here is a
 * generic, PII-free string for server-side logging; the client-facing message comes from the
 * i18n bundle — no entity type or id is included, so nothing about the target leaks.
 */
public class EntityNotFoundException extends RuntimeException {

    public EntityNotFoundException() {
        super("Entity not found");
    }
}
