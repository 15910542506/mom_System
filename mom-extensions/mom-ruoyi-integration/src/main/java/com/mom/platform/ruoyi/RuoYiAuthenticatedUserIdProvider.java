package com.mom.platform.ruoyi;

import com.mom.platform.security.AuthenticatedUserIdProvider;
import org.dromara.common.satoken.utils.LoginHelper;

/**
 * Bridges the pinned RuoYi-Vue-Plus Sa-Token login session to MOM security.
 * LoginHelper.getUserId() reads the authenticated Sa-Token extra, not request input.
 */
public final class RuoYiAuthenticatedUserIdProvider implements AuthenticatedUserIdProvider {

    @Override
    public long requireUserId() {
        Long userId = LoginHelper.getUserId();
        if (userId == null || userId <= 0) {
            throw new IllegalStateException("No authenticated RuoYi user is available");
        }
        return userId;
    }
}
