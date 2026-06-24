package com.hr.performance.repository;

import com.hr.performance.entity.CalibrationRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CalibrationRecordRepository extends JpaRepository<CalibrationRecord, Integer> {
    List<CalibrationRecord> findByMeetingId(Integer meetingId);
    Optional<CalibrationRecord> findByMeetingIdAndEmployeeId(Integer meetingId, Integer employeeId);
}