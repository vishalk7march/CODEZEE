package com.codejudge.service;

import com.codejudge.model.Problem;
import com.codejudge.model.TestCase;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements CommandLineRunner {

    private final ProblemRepository problemRepo;
    private final TestCaseRepository testCaseRepo;

    @Override
    public void run(String... args) {
        if (problemRepo.count() > 0) return; // already seeded
        log.info("Seeding problems...");
        seedTwoSum();
        seedValidParentheses();
        seedLongestSubstring();
        seedMergeIntervals();
        seedClimbingStairs();
        log.info("Seeding complete.");
    }

    // ── 1. Two Sum ───────────────────────────────────────────────────────────

    private void seedTwoSum() {
        Problem p = problemRepo.save(Problem.builder()
                .title("Two Sum")
                .difficulty(Problem.Difficulty.EASY)
                .description("Given an array of integers <code>nums</code> and an integer <code>target</code>, " +
                        "return indices of the two numbers such that they add up to <code>target</code>. " +
                        "You may assume that each input would have exactly one solution.")
                .constraints("2 ≤ nums.length ≤ 10⁴\n-10⁹ ≤ nums[i] ≤ 10⁹\nOnly one valid answer exists.")
                .examples("[{\"input\":\"nums=[2,7,11,15], target=9\",\"output\":\"[0,1]\",\"explain\":\"nums[0]+nums[1]=9\"}" +
                        ",{\"input\":\"nums=[3,2,4], target=6\",\"output\":\"[1,2]\"}]")
                .starterCodeJava("""
import java.util.HashMap;
import java.util.Map;

class Solution {
    public int[] twoSum(int[] nums, int target) {
        // Write your solution here
        return new int[]{};
    }
}""")
                .starterCodePython("""
class Solution:
    def twoSum(self, nums: list[int], target: int) -> list[int]:
        # Write your solution here
        pass
""")
                .starterCodeCpp("""
#include <vector>
using namespace std;

class Solution {
public:
    vector<int> twoSum(vector<int>& nums, int target) {
        // Write your solution here
        return {};
    }
};""")
                .build());

        // Sample (visible) test cases
        testCaseRepo.save(tc(p, "[2,7,11,15]\n9", "[0, 1]", false));
        testCaseRepo.save(tc(p, "[3,2,4]\n6", "[1, 2]", false));
        // Hidden test cases
        testCaseRepo.save(tc(p, "[3,3]\n6", "[0, 1]", true));
        testCaseRepo.save(tc(p, "[1,5,3,7]\n8", "[1, 3]", true));
    }

    // ── 2. Valid Parentheses ─────────────────────────────────────────────────

    private void seedValidParentheses() {
        Problem p = problemRepo.save(Problem.builder()
                .title("Valid Parentheses")
                .difficulty(Problem.Difficulty.EASY)
                .description("Given a string <code>s</code> containing just the characters " +
                        "<code>'('</code>, <code>')'</code>, <code>'{'</code>, <code>'}'</code>, " +
                        "<code>'['</code> and <code>']'</code>, determine if the input string is valid.")
                .constraints("1 ≤ s.length ≤ 10⁴\ns consists of parentheses only '()[]{}'")
                .examples("[{\"input\":\"s=\\\"()\\\"\",\"output\":\"true\"},{\"input\":\"s=\\\"()[]{}\\\"\",\"output\":\"true\"},{\"input\":\"s=\\\"(]\\\"\",\"output\":\"false\"}]")
                .starterCodeJava("""
import java.util.Stack;

class Solution {
    public boolean isValid(String s) {
        // Write your solution here
        return false;
    }
}""")
                .starterCodePython("""
class Solution:
    def isValid(self, s: str) -> bool:
        # Write your solution here
        pass
""")
                .starterCodeCpp("""
#include <string>
using namespace std;

class Solution {
public:
    bool isValid(string s) {
        // Write your solution here
        return false;
    }
};""")
                .build());

        testCaseRepo.save(tc(p, "()", "true", false));
        testCaseRepo.save(tc(p, "()[]{}", "true", false));
        testCaseRepo.save(tc(p, "(]", "false", true));
        testCaseRepo.save(tc(p, "([)]", "false", true));
        testCaseRepo.save(tc(p, "{[]}", "true", true));
    }

    // ── 3. Longest Substring Without Repeating Characters ───────────────────

    private void seedLongestSubstring() {
        Problem p = problemRepo.save(Problem.builder()
                .title("Longest Substring Without Repeating Characters")
                .difficulty(Problem.Difficulty.MEDIUM)
                .description("Given a string <code>s</code>, find the length of the longest substring " +
                        "without repeating characters.")
                .constraints("0 ≤ s.length ≤ 5×10⁴\ns consists of English letters, digits, symbols and spaces.")
                .examples("[{\"input\":\"s=\\\"abcabcbb\\\"\",\"output\":\"3\",\"explain\":\"\\\"abc\\\" has length 3\"},{\"input\":\"s=\\\"bbbbb\\\"\",\"output\":\"1\"}]")
                .starterCodeJava("""
import java.util.HashMap;

class Solution {
    public int lengthOfLongestSubstring(String s) {
        // Write your solution here
        return 0;
    }
}""")
                .starterCodePython("""
class Solution:
    def lengthOfLongestSubstring(self, s: str) -> int:
        # Write your solution here
        pass
""")
                .starterCodeCpp("""
#include <string>
#include <unordered_map>
using namespace std;

class Solution {
public:
    int lengthOfLongestSubstring(string s) {
        // Write your solution here
        return 0;
    }
};""")
                .build());

        testCaseRepo.save(tc(p, "abcabcbb", "3", false));
        testCaseRepo.save(tc(p, "bbbbb", "1", false));
        testCaseRepo.save(tc(p, "pwwkew", "3", true));
        testCaseRepo.save(tc(p, "", "0", true));
        testCaseRepo.save(tc(p, "au", "2", true));
    }

    // ── 4. Merge Intervals ───────────────────────────────────────────────────

    private void seedMergeIntervals() {
        Problem p = problemRepo.save(Problem.builder()
                .title("Merge Intervals")
                .difficulty(Problem.Difficulty.MEDIUM)
                .description("Given an array of <code>intervals</code> where <code>intervals[i] = [starti, endi]</code>, " +
                        "merge all overlapping intervals, and return an array of the non-overlapping intervals.")
                .constraints("1 ≤ intervals.length ≤ 10⁴\nintervals[i].length == 2\n0 ≤ starti ≤ endi ≤ 10⁴")
                .examples("[{\"input\":\"[[1,3],[2,6],[8,10],[15,18]]\",\"output\":\"[[1,6],[8,10],[15,18]]\"}]")
                .starterCodeJava("""
import java.util.Arrays;
import java.util.ArrayList;
import java.util.List;

class Solution {
    public int[][] merge(int[][] intervals) {
        // Write your solution here
        return new int[][]{};
    }
}""")
                .starterCodePython("""
class Solution:
    def merge(self, intervals: list[list[int]]) -> list[list[int]]:
        # Write your solution here
        pass
""")
                .starterCodeCpp("""
#include <vector>
#include <algorithm>
using namespace std;

class Solution {
public:
    vector<vector<int>> merge(vector<vector<int>>& intervals) {
        // Write your solution here
        return {};
    }
};""")
                .build());

        testCaseRepo.save(tc(p, "[[1,3],[2,6],[8,10],[15,18]]", "[[1,6],[8,10],[15,18]]", false));
        testCaseRepo.save(tc(p, "[[1,4],[4,5]]", "[[1,5]]", false));
        testCaseRepo.save(tc(p, "[[1,4],[2,3]]", "[[1,4]]", true));
    }

    // ── 5. Climbing Stairs ───────────────────────────────────────────────────

    private void seedClimbingStairs() {
        Problem p = problemRepo.save(Problem.builder()
                .title("Climbing Stairs")
                .difficulty(Problem.Difficulty.EASY)
                .description("You are climbing a staircase. It takes <code>n</code> steps to reach the top. " +
                        "Each time you can either climb <code>1</code> or <code>2</code> steps. " +
                        "In how many distinct ways can you climb to the top?")
                .constraints("1 ≤ n ≤ 45")
                .examples("[{\"input\":\"n=2\",\"output\":\"2\",\"explain\":\"1+1, 2\"},{\"input\":\"n=3\",\"output\":\"3\"}]")
                .starterCodeJava("""
class Solution {
    public int climbStairs(int n) {
        // Write your solution here
        return 0;
    }
}""")
                .starterCodePython("""
class Solution:
    def climbStairs(self, n: int) -> int:
        # Write your solution here
        pass
""")
                .starterCodeCpp("""
class Solution {
public:
    int climbStairs(int n) {
        // Write your solution here
        return 0;
    }
};""")
                .build());

        testCaseRepo.save(tc(p, "2", "2", false));
        testCaseRepo.save(tc(p, "3", "3", false));
        testCaseRepo.save(tc(p, "10", "89", true));
        testCaseRepo.save(tc(p, "1", "1", true));
    }

    // ── Helper ───────────────────────────────────────────────────────────────

    private TestCase tc(Problem p, String input, String expected, boolean hidden) {
        return TestCase.builder()
                .problem(p)
                .input(input)
                .expectedOutput(expected)
                .hidden(hidden)
                .build();
    }
}
