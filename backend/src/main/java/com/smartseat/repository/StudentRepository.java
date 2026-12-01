package com.smartseat.repository;

import com.smartseat.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Long> {
    Optional<Student> findByRollNumber(String rollNumber);
    boolean existsByRollNumber(String rollNumber);
    boolean existsByEmailIgnoreCase(String email);
    List<Student> findByBranchIgnoreCaseOrderByRollNumberAsc(String branch);
    List<Student> findAllByOrderByRollNumberAsc();
    List<Student> findByRollNumberInOrderByRollNumberAsc(List<String> rollNumbers);

    @Query("""
        SELECT s FROM Student s
        WHERE (:branch IS NULL OR LOWER(s.branch) = LOWER(:branch))
          AND (:query IS NULL OR LOWER(s.rollNumber) LIKE LOWER(CONCAT('%', :query, '%'))
               OR LOWER(s.fullName) LIKE LOWER(CONCAT('%', :query, '%'))
               OR LOWER(s.branch) LIKE LOWER(CONCAT('%', :query, '%')))
        ORDER BY s.rollNumber ASC
        """)
    List<Student> searchStudents(@Param("query") String query, @Param("branch") String branch);
}
