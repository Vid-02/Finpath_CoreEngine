package com.finpath.core.repository;

import com.finpath.core.entity.AuditAction;
import com.finpath.core.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Repository for AuditLog entity operations.
 * Note: Audit logs are immutable - no update operations.
 */
@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, UUID> {

    /**
     * Find audit logs by user ID with pagination.
     */
    Page<AuditLog> findByUserIdOrderByCreatedAtDesc(UUID userId, Pageable pageable);

    /**
     * Find audit logs by entity.
     */
    List<AuditLog> findByEntityTypeAndEntityIdOrderByCreatedAtDesc(String entityType, UUID entityId);

    /**
     * Find audit logs by action.
     */
    Page<AuditLog> findByActionOrderByCreatedAtDesc(AuditAction action, Pageable pageable);

    /**
     * Find audit logs within time range.
     */
    @Query("SELECT a FROM AuditLog a WHERE a.createdAt BETWEEN :start AND :end ORDER BY a.createdAt DESC")
    List<AuditLog> findByTimeRange(@Param("start") Instant start, @Param("end") Instant end);

    /**
     * Find failed actions.
     */
    Page<AuditLog> findBySuccessFalseOrderByCreatedAtDesc(Pageable pageable);

    /**
     * Count actions by type within time range.
     */
    @Query("SELECT a.action, COUNT(a) FROM AuditLog a WHERE a.createdAt BETWEEN :start AND :end GROUP BY a.action")
    List<Object[]> countByActionInTimeRange(@Param("start") Instant start, @Param("end") Instant end);

    /**
     * Find recent user activity.
     */
    @Query("SELECT a FROM AuditLog a WHERE a.userId = :userId AND a.action IN ('LOGIN', 'VIEW', 'UPDATE', 'CREATE') " +
           "ORDER BY a.createdAt DESC")
    List<AuditLog> findRecentUserActivity(@Param("userId") UUID userId, Pageable pageable);

    /**
     * Find security-related events (logins, failed attempts).
     */
    @Query("SELECT a FROM AuditLog a WHERE a.action IN ('LOGIN', 'LOGOUT') ORDER BY a.createdAt DESC")
    Page<AuditLog> findSecurityEvents(Pageable pageable);

    /**
     * Count logins by user in time range.
     */
    @Query("SELECT COUNT(a) FROM AuditLog a WHERE a.userId = :userId AND a.action = 'LOGIN' " +
           "AND a.createdAt BETWEEN :start AND :end")
    long countLoginsByUserInTimeRange(@Param("userId") UUID userId, @Param("start") Instant start, @Param("end") Instant end);
}
