package com.codejudge.service;

import com.codejudge.model.Problem;
import com.codejudge.model.Submission;
import com.codejudge.model.TestCase;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
interface ProblemRepository extends JpaRepository<Problem, Long> {
    List<Problem> findByDifficulty(Problem.Difficulty difficulty);
}

@Repository
interface TestCaseRepository extends JpaRepository<TestCase, Long> {
    List<TestCase> findByProblemId(Long problemId);
    List<TestCase> findByProblemIdAndHidden(Long problemId, boolean hidden);
}

@Repository
interface SubmissionRepository extends JpaRepository<Submission, Long> {
    List<Submission> findByUsernameOrderBySubmittedAtDesc(String username);
    List<Submission> findByProblemIdOrderBySubmittedAtDesc(Long problemId);

    @Query("SELECT DISTINCT s.problem.id FROM Submission s WHERE s.username = :username AND s.status = 'ACCEPTED'")
    List<Long> findSolvedProblemIdsByUsername(String username);
}
