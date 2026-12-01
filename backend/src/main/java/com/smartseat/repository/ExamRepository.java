package com.smartseat.repository;

import com.smartseat.entity.Exam;
import com.smartseat.entity.ExamSession;
import com.smartseat.entity.ExamStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ExamRepository extends JpaRepository<Exam, Long> {
    Optional<Exam> findBySubjectCodeIgnoreCase(String subjectCode);
    boolean existsBySubjectCodeIgnoreCase(String subjectCode);
    List<Exam> findAllByOrderByExamDateAscStartTimeAscIdAsc();
    List<Exam> findByBranchIgnoreCaseOrderByExamDateAscStartTimeAsc(String branch);
    List<Exam> findByExamDateAndSessionOrderByIdAsc(LocalDate examDate, ExamSession session);
    List<Exam> findByExamDateOrderByStartTimeAscIdAsc(LocalDate examDate);
    List<Exam> findByDateLabelIgnoreCaseAndSessionOrderByIdAsc(String dateLabel, ExamSession session);
    boolean existsByBranchIgnoreCaseAndExamDateAndSession(String branch, LocalDate examDate, ExamSession session);
    long countByStatus(ExamStatus status);
}
