package com.mom.platform.ruoyi;

import cn.dev33.satoken.stp.StpUtil;
import com.mom.manufacturing.api.ManufacturingPermissionChecker;

public final class RuoYiManufacturingPermissionChecker implements ManufacturingPermissionChecker {
    @Override
    public void requirePermission(String permission) {
        StpUtil.checkPermission(permission);
    }
}