package com.achievemore.query.model;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TaskViewRepository extends JpaRepository<TaskView, String> {
    List<TaskView> findAllByOrderByUpdatedAtDesc();
    List<TaskView> findByAssigneeOrderByUpdatedAtDesc(String assignee);
    List<TaskView> findByStatusOrderByUpdatedAtDesc(String status);
}
