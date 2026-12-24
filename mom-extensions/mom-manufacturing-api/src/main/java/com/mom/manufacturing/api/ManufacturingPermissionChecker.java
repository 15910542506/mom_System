package com.mom.manufacturing.api;
@FunctionalInterface
public interface ManufacturingPermissionChecker {
    void requirePermission(String permission);
}