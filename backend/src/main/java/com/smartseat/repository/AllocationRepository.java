package com.smartseat.repository;

import com.smartseat.entity.Allocation;
import com.smartseat.entity.ExamSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface AllocationRepository extends JpaRepository<Allocation, Long> {

    @Query("""
        SELECT a FROM Allocation a
        JOIN FETCH a.student s
        JOIN FETCH a.exam e
        JOIN FETCH a.seat st
        JOIN FETCH st.room r
        ORDER BY e.examDate ASC, e.session ASC, r.id ASC, st.rowNumber ASC, st.columnNumber ASC
        """)
    List<Allocation> findAllWithDetails();

    @Query("""
        SELECT a FROM Allocation a
        JOIN FETCH a.student s
        JOIN FETCH a.exam e
        JOIN FETCH a.seat st
        JOIN FETCH st.room r
        WHERE a.published = true
        ORDER BY e.examDate ASC, e.session ASC, r.id ASC, st.rowNumber ASC, st.columnNumber ASC
        """)
    List<Allocation> findAllPublishedWithDetails();

    @Query("""
        SELECT a FROM Allocation a
        JOIN FETCH a.student s
        JOIN FETCH a.exam e
        JOIN FETCH a.seat st
        JOIN FETCH st.room r
        WHERE e.id = :examId
        ORDER BY r.id ASC, st.rowNumber ASC, st.columnNumber ASC
        """)
    List<Allocation> findByExamIdWithDetails(@Param("examId") Long examId);

    @Query("""
        SELECT a FROM Allocation a
        JOIN FETCH a.student s
        JOIN FETCH a.exam e
        JOIN FETCH a.seat st
        JOIN FETCH st.room r
        WHERE e.examDate = :examDate AND e.session = :session
        ORDER BY r.id ASC, st.rowNumber ASC, st.columnNumber ASC
        """)
    List<Allocation> findBySlotWithDetails(@Param("examDate") LocalDate examDate, @Param("session") ExamSession session);

    @Query("""
        SELECT a FROM Allocation a
        JOIN FETCH a.student s
        JOIN FETCH a.exam e
        JOIN FETCH a.seat st
        JOIN FETCH st.room r
        WHERE s.rollNumber = :rollNumber
        ORDER BY e.examDate ASC, e.session ASC
        """)
    List<Allocation> findByStudentRollNumberWithDetails(@Param("rollNumber") String rollNumber);

    @Query("""
        SELECT a FROM Allocation a
        JOIN FETCH a.student s
        JOIN FETCH a.exam e
        JOIN FETCH a.seat st
        JOIN FETCH st.room r
        WHERE s.rollNumber = :rollNumber AND a.published = true
        ORDER BY e.examDate ASC, e.session ASC
        """)
    List<Allocation> findPublishedByStudentRollNumberWithDetails(@Param("rollNumber") String rollNumber);

    @Query("""
        SELECT a FROM Allocation a
        JOIN FETCH a.student s
        JOIN FETCH a.exam e
        JOIN FETCH a.seat st
        JOIN FETCH st.room r
        WHERE r.id = :roomId AND e.id = :examId
        ORDER BY st.rowNumber ASC, st.columnNumber ASC
        """)
    List<Allocation> findByRoomIdAndExamIdWithDetails(@Param("roomId") Long roomId, @Param("examId") Long examId);

    @Query("""
        SELECT a FROM Allocation a
        JOIN FETCH a.student s
        JOIN FETCH a.exam e
        JOIN FETCH a.seat st
        JOIN FETCH st.room r
        WHERE r.id = :roomId AND e.examDate = :examDate AND e.session = :session
        ORDER BY st.rowNumber ASC, st.columnNumber ASC
        """)
    List<Allocation> findByRoomIdAndSlotWithDetails(
        @Param("roomId") Long roomId,
        @Param("examDate") LocalDate examDate,
        @Param("session") ExamSession session
    );

    boolean existsByExamIdAndPublishedTrue(Long examId);

    long countByExamId(Long examId);

    @Query("SELECT COUNT(DISTINCT a.student.id) FROM Allocation a")
    long countDistinctAllocatedStudents();

    @Modifying
    @Query("DELETE FROM Allocation a WHERE a.exam.id = :examId")
    void deleteByExamId(@Param("examId") Long examId);

    @Modifying
    @Query("DELETE FROM Allocation a WHERE a.exam.id IN :examIds")
    void deleteByExamIdIn(@Param("examIds") List<Long> examIds);

    @Modifying
    @Query("DELETE FROM Allocation a WHERE a.student.id = :studentId")
    void deleteByStudentId(@Param("studentId") Long studentId);
}
