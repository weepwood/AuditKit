package io.github.weepwood.auditkit.spring.support;

import io.github.weepwood.auditkit.core.AuditActor;
import io.github.weepwood.auditkit.core.AuditActorProvider;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public class SpringSecurityActorProvider implements AuditActorProvider {
    @Override
    public AuditActor currentActor() {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication == null || !authentication.isAuthenticated()) return AuditActor.anonymous();
            Object principal = authentication.getPrincipal();
            return new AuditActor(authentication.getName(), principal == null ? authentication.getName() : principal.toString());
        } catch (NoClassDefFoundError ignored) {
            return AuditActor.anonymous();
        }
    }
}
