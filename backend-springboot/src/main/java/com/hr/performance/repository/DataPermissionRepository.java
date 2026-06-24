package com.hr.performance.repository;

import com.hr.performance.entity.DataPermission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface DataPermissionRepository extends JpaRepository<DataPermission, Integer> {
    Optional<DataPermission> findByUserId(Integer userId);
}
