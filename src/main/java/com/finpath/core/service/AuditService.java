package com.finpath.core.service;

import com.finpath.core.entity.AuditAction;
import com.finpath.core.entity.AuditLog;
import com.finpath.core.entity.User;
import com.finpath.core.repository.AuditLogRepository;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Map;
import java.util.UUID;

/**
 * Service for audit logging.
 * All audit operations are asynchronous to not impact main request performance.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    /**
     * Log a create action.
     */
    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logCreate(String entityType, UUID entityId, Object newValues) {
        createAuditLog(AuditAction.CREATE, entityType, entityId, null, convertToMap(newValues));
    }

    /**
     * Log an update action with old and new values.
     */
    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logUpdate(String entityType, UUID entityId, Map<String, Object> oldValues, Map<String, Object> newValues) {
        createAuditLog(AuditAction.UPDATE, entityType, entityId, oldValues, newValues);
    }

    /**
     * Log an update action for a single field.
     */
    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logUpdate(String entityType, UUID entityId, String field, Object oldValue, Object newValue) {
        Map<String, Object> oldValues = field != null ? Map.of(field, oldValue != null ? oldValue : "") : null;
        Map<String, Object> newValues = field != null ? Map.of(field, newValue != null ? newValue : "") : null;
        createAuditLog(AuditAction.UPDATE, entityType, entityId, oldValues, newValues);
    }

    /**
     * Log a delete action.
     */
    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logDelete(String entityType, UUID entityId) {
        createAuditLog(AuditAction.DELETE, entityType, entityId, null, null);
    }

    /**
     * Log a view action.
     */
    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logView(String entityType, UUID entityId) {
        createAuditLog(AuditAction.VIEW, entityType, entityId, null, null);
    }

    /**
     * Log a login action.
     */
    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logLogin(User user) {
        AuditLog.AuditLogBuilder builder = AuditLog.builder()
                .action(AuditAction.LOGIN)
                .entityType("user")
                .entityId(user.getId())
                .userId(user.getId())
                .userEmail(user.getEmail())
                .success(true);

        enrichWithRequestContext(builder);
        
        auditLogRepository.save(builder.build());
        log.debug("Logged login for user: {}", user.getId());
    }

    /**
     * Log a logout action.
     */
    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logLogout(UUID userId, String email) {
        AuditLog.AuditLogBuilder builder = AuditLog.builder()
                .action(AuditAction.LOGOUT)
                .entityType("user")
                .entityId(userId)
                .userId(userId)
                .userEmail(email)
                .success(true);

        enrichWithRequestContext(builder);
        
        auditLogRepository.save(builder.build());
        log.debug("Logged logout for user: {}", userId);
    }

    /**
     * Log a failed action.
     */
    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logFailure(AuditAction action, String entityType, UUID entityId, String errorMessage) {
        AuditLog.AuditLogBuilder builder = AuditLog.builder()
                .action(action)
                .entityType(entityType)
                .entityId(entityId)
                .success(false)
                .errorMessage(errorMessage);

        enrichWithCurrentUser(builder);
        enrichWithRequestContext(builder);
        
        auditLogRepository.save(builder.build());
        log.debug("Logged failure for {} on {}/{}", action, entityType, entityId);
    }

    /**
     * Log data export action.
     */
    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logExport(UUID userId, String exportType, Map<String, Object> details) {
        AuditLog.AuditLogBuilder builder = AuditLog.builder()
                .action(AuditAction.EXPORT)
                .entityType(exportType)
                .userId(userId)
                .newValues(details)
                .success(true);

        enrichWithRequestContext(builder);
        
        auditLogRepository.save(builder.build());
        log.info("Logged data export for user: {}, type: {}", userId, exportType);
    }

    // Private helper methods

    private void createAuditLog(AuditAction action, String entityType, UUID entityId,
                                Map<String, Object> oldValues, Map<String, Object> newValues) {
        try {
            AuditLog.AuditLogBuilder builder = AuditLog.builder()
                    .action(action)
                    .entityType(entityType)
                    .entityId(entityId)
                    .oldValues(oldValues)
                    .newValues(newValues)
                    .success(true);

            enrichWithCurrentUser(builder);
            enrichWithRequestContext(builder);

            auditLogRepository.save(builder.build());
            log.debug("Created audit log: {} on {}/{}", action, entityType, entityId);
        } catch (Exception e) {
            // Don't let audit failures break the main flow
            log.error("Failed to create audit log: {}", e.getMessage(), e);
        }
    }

    private void enrichWithCurrentUser(AuditLog.AuditLogBuilder builder) {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal())) {
                String subject = auth.getName();
                builder.userEmail(subject);
                // Note: userId would need to be resolved from Auth0 ID
            }
        } catch (Exception e) {
            log.debug("Could not enrich audit log with user context: {}", e.getMessage());
        }
    }

    private void enrichWithRequestContext(AuditLog.AuditLogBuilder builder) {
        try {
            ServletRequestAttributes attributes = 
                    (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            
            if (attributes != null) {
                HttpServletRequest request = attributes.getRequest();
                
                builder.ipAddress(getClientIp(request))
                       .userAgent(request.getHeader("User-Agent"))
                       .endpoint(request.getRequestURI())
                       .httpMethod(request.getMethod())
                       .requestId(request.getHeader("X-Request-ID"));
            }
        } catch (Exception e) {
            log.debug("Could not enrich audit log with request context: {}", e.getMessage());
        }
    }

    private String getClientIp(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            return xForwardedFor.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> convertToMap(Object obj) {
        if (obj == null) return null;
        if (obj instanceof Map) return (Map<String, Object>) obj;
        
        // For entities, just store basic info to avoid sensitive data
        try {
            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            mapper.findAndRegisterModules();
            String json = mapper.writeValueAsString(obj);
            return mapper.readValue(json, Map.class);
        } catch (Exception e) {
            log.debug("Could not convert object to map: {}", e.getMessage());
            return Map.of("type", obj.getClass().getSimpleName());
        }
    }
}
