package com.hr.performance.repository;

import com.hr.performance.entity.CalibrationMeeting;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CalibrationMeetingRepository extends JpaRepository<CalibrationMeeting, Integer> {
    List<CalibrationMeeting> findByCycleId(Integer cycleId);
    List<CalibrationMeeting> findByDepartmentId(Integer departmentId);
    List<CalibrationMeeting> findByHostUserId(Integer hostUserId);
}