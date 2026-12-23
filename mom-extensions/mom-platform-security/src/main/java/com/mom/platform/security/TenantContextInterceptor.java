package com.mom.platform.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.AsyncHandlerInterceptor;

import java.util.Optional;

/**
 * Opens a tenant context only after the host IAM interceptor has authenticated the request.
 * Register this interceptor AFTER the Sa-Token authentication interceptor and restrict its
 * path patterns to tenant-owned MOM APIs. The tenant header is an untrusted selector only.
 */
public final class TenantContextInterceptor implements AsyncHandlerInterceptor {
    public static final String TENANT_HEADER = "X-MOM-Tenant-Id";
    private static final String SCOPE_ATTRIBUTE = TenantContextInterceptor.class.getName() + ".scope";

    private final AuthenticatedUserIdProvider userIdProvider;
    private final JdbcTenantMembershipRepository membershipRepository;
    private final TenantMembershipValidator membershipValidator;

    public TenantContextInterceptor(
        AuthenticatedUserIdProvider userIdProvider,
        JdbcTenantMembershipRepository membershipRepository,
        TenantMembershipValidator membershipValidator
    ) {
        this.userIdProvider = userIdProvider;
        this.membershipRepository = membershipRepository;
        this.membershipValidator = membershipValidator;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        long userId = userIdProvider.requireUserId();
        String rawTenantId = request.getHeader(TENANT_HEADER);
        if (rawTenantId == null || rawTenantId.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Missing " + TENANT_HEADER);
        }

        final long tenantId;
        try {
            tenantId = Long.parseLong(rawTenantId);
        } catch (NumberFormatException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid tenant selector");
        }
        if (tenantId <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid tenant selector");
        }

        Optional<TenantMembership> membership = membershipRepository.find(userId, tenantId);
        final TenantIdentity identity;
        try {
            identity = membershipValidator.requireActive(membership.orElse(null));
        } catch (IllegalStateException ex) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Tenant membership is not active");
        }

        TenantContext.Scope scope = TenantContext.open(identity);
        request.setAttribute(SCOPE_ATTRIBUTE, scope);
        return true;
    }

    @Override
    public void afterCompletion(
        HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex
    ) {
        closeScope(request);
    }

    @Override
    public void afterConcurrentHandlingStarted(
        HttpServletRequest request, HttpServletResponse response, Object handler
    ) {
        // Servlet async processing releases the original request thread; never retain its ThreadLocal.
        closeScope(request);
    }

    private void closeScope(HttpServletRequest request) {
        Object value = request.getAttribute(SCOPE_ATTRIBUTE);
        if (value instanceof TenantContext.Scope scope) {
            request.removeAttribute(SCOPE_ATTRIBUTE);
            scope.close();
        }
    }
}
