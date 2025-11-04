package com.housekeeping.studenthk.services;

import com.housekeeping.studenthk.models.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface StudentRepository extends JpaRepository<Student, Long> {
    boolean existsByStudentId(String studentId);
    boolean existsByEmail(String email);

    // NEW methods to check duplicates excluding a specific id
    boolean existsByStudentIdAndIdNot(String studentId, Long id);
    boolean existsByEmailAndIdNot(String email, Long id);
}
