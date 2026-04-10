package com.erp.backend.repository;

import com.erp.backend.entity.Assignment;
import com.erp.backend.entity.AssignmentQuestion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AssignmentQuestionRepository extends JpaRepository<AssignmentQuestion, Long> {
    
    /**
     * Find all questions for a specific assignment
     */
    List<AssignmentQuestion> findByAssignment(Assignment assignment);
    
    /**
     * Find questions and sort by question number
     */
    List<AssignmentQuestion> findByAssignmentOrderByQuestionNumber(Assignment assignment);
    
    /**
     * Count questions in an assignment
     */
    long countByAssignment(Assignment assignment);
    
    /**
     * Delete all questions for an assignment
     */
    void deleteByAssignment(Assignment assignment);
}
