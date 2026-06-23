package com.hr.performance.service;

import com.hr.performance.dto.AuditLogQuery;
import com.hr.performance.entity.AuditLog;
import com.hr.performance.entity.User;
import com.hr.performance.repository.AuditLogRepository;
import com.hr.performance.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import jakarta.persistence.criteria.Predicate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class AuditLogService {

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Autowired
    private UserRepository userRepository;

    @Async
    public void log(Integer userId, String username, String action, String entityType, Integer entityId, String details, String ipAddress) {
        AuditLog log = new AuditLog();
        log.setUserId(userId);
        if (username == null && userId != null) {
            User user = userRepository.findById(userId).orElse(null);
            username = user != null ? user.getName() : null;
        }
        log.setUsername(username);
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setDetails(details);
        log.setIpAddress(ipAddress);
        auditLogRepository.save(log);
    }

    public Page<AuditLog> query(AuditLogQuery query, Pageable pageable) {
        Specification<AuditLog> spec = (root, criteriaQuery, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (query.getUserId() != null) {
                predicates.add(cb.equal(root.get("userId"), query.getUserId()));
            }
            if (query.getAction() != null && !query.getAction().isBlank()) {
                predicates.add(cb.equal(root.get("action"), query.getAction()));
            }
            if (query.getEntityType() != null && !query.getEntityType().isBlank()) {
                predicates.add(cb.equal(root.get("entityType"), query.getEntityType()));
            }
            if (query.getStartDate() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), query.getStartDate()));
            }
            if (query.getEndDate() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), query.getEndDate()));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return auditLogRepository.findAll(spec, pageable);
    }

    public List<String> listActions() {
        return auditLogRepository.findDistinctActions();
    }
}
