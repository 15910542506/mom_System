package com.mom.platform.ruoyi;

import cn.dev33.satoken.stp.StpUtil;
import com.mom.platform.security.AuthenticatedUserIdProvider;
import org.dromara.common.satoken.utils.LoginHelper;

/**
 * Bridges the pinned RuoYi-Vue-Plus Sa-Token login session to MOM security.
 * The explicit checkLogin makes this adapter safe even if MVC configurer ordering
 * places the MOM interceptor before RuoYi's global Sa-Token interceptor.
 */
public final class RuoYiAuthenticatedUserIdProvider implements AuthenticatedUserIdProvider {

    @Override
    public long requireUserId() {
        StpUtil.checkLogin();
        Long userId = LoginHelper.getUserId();
        if (userId == null || userId <= 0) {
            throw new IllegalStateException("No authenticated RuoYi user is available");
        }
        return userId;
    }
}
