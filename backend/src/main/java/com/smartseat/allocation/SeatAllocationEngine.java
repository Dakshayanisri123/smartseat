package com.smartseat.allocation;

import com.smartseat.entity.*;
import com.smartseat.exception.InsufficientCapacityException;
import com.smartseat.exception.InvalidAllocationException;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class SeatAllocationEngine {

    public record ExamCohort(Exam exam, List<Student> students) {}

    public record RoomSeats(Room room, List<Seat> seats) {}

    public record PlannedSeatAssignment(Exam exam, Student student, Seat seat) {}

    public record EngineResult(String strategy, List<PlannedSeatAssignment> assignments, int availableSeats) {}

    public EngineResult allocate(List<ExamCohort> cohorts, List<RoomSeats> roomSeatsList) {
        if (cohorts == null || cohorts.isEmpty()) {
            throw new InvalidAllocationException("At least one exam must be selected for allocation.");
        }

        // Validate no duplicate student registrations across cohorts in the same slot
        Set<Long> seenStudentIds = new HashSet<>();
        int totalStudents = 0;
        for (ExamCohort cohort : cohorts) {
            for (Student st : cohort.students()) {
                if (!seenStudentIds.add(st.getId())) {
                    throw new InvalidAllocationException(
                        "Student " + st.getRollNumber() + " is registered for multiple exams in the same time slot."
                    );
                }
                totalStudents++;
            }
        }
        if (totalStudents == 0) {
            throw new InvalidAllocationException("No registered students found for the selected exam(s).");
        }

        List<RoomSeats> activeRooms = new ArrayList<>();
        List<Seat> allUsableSeats = new ArrayList<>();
        for (RoomSeats rs : roomSeatsList) {
            if (rs.room().getStatus() == RoomStatus.UNAVAILABLE) {
                continue;
            }
            List<Seat> usable = rs.seats().stream()
                .filter(s -> s.getStatus() != SeatStatus.BROKEN && s.getStatus() != SeatStatus.BLOCKED)
                .sorted(Comparator.comparingInt(Seat::getRowNumber).thenComparingInt(Seat::getColumnNumber))
                .toList();
            if (!usable.isEmpty()) {
                activeRooms.add(new RoomSeats(rs.room(), usable));
                allUsableSeats.addAll(usable);
            }
        }

        int availableSeats = allUsableSeats.size();
        if (availableSeats < totalStudents) {
            throw new InsufficientCapacityException(
                totalStudents,
                availableSeats,
                String.format(
                    "Insufficient capacity: %d seats required, but only %d usable seats are available. "
                        + "Please add more rooms or change the exam schedule.",
                    totalStudents,
                    availableSeats
                )
            );
        }

        // Group cohorts by branch to check whether checkerboard (<=2 branches) or graph-coloring (3+ branches) applies
        Map<String, List<ExamCohort>> byBranch = new LinkedHashMap<>();
        for (ExamCohort cohort : cohorts) {
            byBranch.computeIfAbsent(cohort.exam().getBranch().toUpperCase(Locale.ROOT), k -> new ArrayList<>())
                .add(cohort);
        }

        if (byBranch.size() <= 2) {
            return allocateCheckerboard(cohorts, activeRooms, availableSeats);
        }
        return allocateMultiBranchGraphColoring(cohorts, activeRooms, availableSeats);
    }

    private EngineResult allocateCheckerboard(
        List<ExamCohort> cohorts,
        List<RoomSeats> activeRooms,
        int availableSeats
    ) {
        List<Seat> evenSeats = new ArrayList<>();
        List<Seat> oddSeats = new ArrayList<>();

        for (RoomSeats rs : activeRooms) {
            for (Seat seat : rs.seats()) {
                if ((seat.getRowNumber() + seat.getColumnNumber()) % 2 == 0) {
                    evenSeats.add(seat);
                } else {
                    oddSeats.add(seat);
                }
            }
        }

        // Merge cohorts if same branch appeared in multiple exams (defensive, though conflict rule prevents it)
        List<ExamCohort> orderedCohorts = new ArrayList<>(cohorts);
        if (orderedCohorts.size() == 1) {
            ExamCohort only = orderedCohorts.get(0);
            int needed = only.students().size();
            List<Seat> targetParity = evenSeats.size() >= needed ? evenSeats
                : (oddSeats.size() >= needed ? oddSeats : null);

            if (targetParity == null) {
                int maxParity = Math.max(evenSeats.size(), oddSeats.size());
                throw new InsufficientCapacityException(
                    needed,
                    maxParity,
                    String.format(
                        "Insufficient checkerboard capacity for single-branch exam (%s): %d non-adjacent seats required, "
                            + "but maximum non-adjacent capacity in selected rooms is %d. Add more rooms or pair with another branch.",
                        only.exam().getBranch(),
                        needed,
                        maxParity
                    )
                );
            }

            List<PlannedSeatAssignment> result = new ArrayList<>(needed);
            for (int i = 0; i < needed; i++) {
                result.add(new PlannedSeatAssignment(only.exam(), only.students().get(i), targetParity.get(i)));
            }
            return new EngineResult("Checkerboard (Single-Branch Alternating)", result, availableSeats);
        }

        ExamCohort cohortA = orderedCohorts.get(0);
        ExamCohort cohortB = orderedCohorts.get(1);
        int countA = cohortA.students().size();
        int countB = cohortB.students().size();

        List<Seat> seatsForA;
        List<Seat> seatsForB;
        if (countA <= evenSeats.size() && countB <= oddSeats.size()) {
            seatsForA = evenSeats;
            seatsForB = oddSeats;
        } else if (countA <= oddSeats.size() && countB <= evenSeats.size()) {
            seatsForA = oddSeats;
            seatsForB = evenSeats;
        } else {
            throw new InsufficientCapacityException(
                countA + countB,
                availableSeats,
                String.format(
                    "Checkerboard parity capacity exceeded: %s=%d, %s=%d cannot fit into even=%d / odd=%d seats "
                        + "without violating same-branch adjacency. Add more rooms.",
                    cohortA.exam().getBranch(), countA,
                    cohortB.exam().getBranch(), countB,
                    evenSeats.size(), oddSeats.size()
                )
            );
        }

        List<PlannedSeatAssignment> result = new ArrayList<>(countA + countB);
        for (int i = 0; i < countA; i++) {
            result.add(new PlannedSeatAssignment(cohortA.exam(), cohortA.students().get(i), seatsForA.get(i)));
        }
        for (int i = 0; i < countB; i++) {
            result.add(new PlannedSeatAssignment(cohortB.exam(), cohortB.students().get(i), seatsForB.get(i)));
        }

        return new EngineResult("Checkerboard (2-Branch)", result, availableSeats);
    }

    private EngineResult allocateMultiBranchGraphColoring(
        List<ExamCohort> cohorts,
        List<RoomSeats> activeRooms,
        int availableSeats
    ) {
        // Prepare deterministic queues per cohort
        List<ExamCohort> sortedCohorts = cohorts.stream()
            .sorted(Comparator.comparingInt((ExamCohort c) -> c.students().size()).reversed()
                .thenComparing(c -> c.exam().getBranch()))
            .toList();

        // Strategy 1: Greedy highest-remaining-quota coloring
        List<PlannedSeatAssignment> attempt = runGreedyColoring(sortedCohorts, activeRooms, false);
        int expectedTotal = sortedCohorts.stream().mapToInt(c -> c.students().size()).sum();

        if (attempt.size() < expectedTotal) {
            // Strategy 2: Parity-preferred largest-branch greedy coloring
            List<PlannedSeatAssignment> attempt2 = runGreedyColoring(sortedCohorts, activeRooms, true);
            if (attempt2.size() > attempt.size()) {
                attempt = attempt2;
            }
        }

        if (attempt.size() < expectedTotal) {
            throw new InvalidAllocationException(
                String.format(
                    "Unable to find a conflict-free multi-branch seating arrangement for %d students across %d seats "
                        + "without violating the same-branch adjacency rule (placed %d/%d). Add rooms or adjust exam cohorts.",
                    expectedTotal,
                    availableSeats,
                    attempt.size(),
                    expectedTotal
                )
            );
        }

        return new EngineResult("Constraint Graph-Coloring (Multi-Branch)", attempt, availableSeats);
    }

    private List<PlannedSeatAssignment> runGreedyColoring(
        List<ExamCohort> cohorts,
        List<RoomSeats> activeRooms,
        boolean parityBiasLargest
    ) {
        Map<String, ExamCohort> cohortByKey = new LinkedHashMap<>();
        Map<String, Integer> nextIndex = new LinkedHashMap<>();
        for (ExamCohort c : cohorts) {
            String key = c.exam().getBranch().toUpperCase(Locale.ROOT) + "::" + c.exam().getId();
            cohortByKey.put(key, c);
            nextIndex.put(key, 0);
        }
        String largestKey = cohorts.get(0).exam().getBranch().toUpperCase(Locale.ROOT) + "::" + cohorts.get(0).exam().getId();

        // Map of roomId -> ("r-c" -> assigned branch upper)
        Map<Long, Map<String, String>> roomColorMap = new HashMap<>();
        List<PlannedSeatAssignment> assignments = new ArrayList<>();

        for (RoomSeats rs : activeRooms) {
            Long roomId = rs.room().getId();
            Map<String, String> colorMap = roomColorMap.computeIfAbsent(roomId, k -> new HashMap<>());

            for (Seat seat : rs.seats()) {
                int r = seat.getRowNumber();
                int c = seat.getColumnNumber();

                Set<String> forbiddenBranches = new HashSet<>();
                addIfPresent(forbiddenBranches, colorMap.get((r - 1) + "-" + c));
                addIfPresent(forbiddenBranches, colorMap.get((r + 1) + "-" + c));
                addIfPresent(forbiddenBranches, colorMap.get(r + "-" + (c - 1)));
                addIfPresent(forbiddenBranches, colorMap.get(r + "-" + (c + 1)));

                String chosenKey = null;
                int bestScore = -1;

                for (Map.Entry<String, ExamCohort> entry : cohortByKey.entrySet()) {
                    String key = entry.getKey();
                    ExamCohort cohort = entry.getValue();
                    int used = nextIndex.get(key);
                    int remaining = cohort.students().size() - used;
                    if (remaining <= 0) {
                        continue;
                    }
                    String branchUpper = cohort.exam().getBranch().toUpperCase(Locale.ROOT);
                    if (forbiddenBranches.contains(branchUpper)) {
                        continue;
                    }

                    int score = remaining * 10;
                    if (parityBiasLargest && key.equals(largestKey) && (r + c) % 2 == 0) {
                        score += 5;
                    }
                    if (score > bestScore) {
                        bestScore = score;
                        chosenKey = key;
                    }
                }

                if (chosenKey != null) {
                    ExamCohort chosen = cohortByKey.get(chosenKey);
                    int idx = nextIndex.get(chosenKey);
                    Student student = chosen.students().get(idx);
                    nextIndex.put(chosenKey, idx + 1);

                    colorMap.put(r + "-" + c, chosen.exam().getBranch().toUpperCase(Locale.ROOT));
                    assignments.add(new PlannedSeatAssignment(chosen.exam(), student, seat));
                }
            }
        }

        return assignments;
    }

    private void addIfPresent(Set<String> set, String value) {
        if (value != null) {
            set.add(value);
        }
    }
}
