
package com.skillsync.controller;

import com.skillsync.dto.StudentProfileDto;
import com.skillsync.model.Availability;
import com.skillsync.model.Student;
import com.skillsync.model.StudentSkill;
import com.skillsync.service.MatchingService;
import com.skillsync.service.StudentService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/students")
public class StudentController {

    private final StudentService studentService;
    private final MatchingService matchingService;

    public StudentController(
            StudentService studentService,
            MatchingService matchingService) {

        this.studentService = studentService;
        this.matchingService = matchingService;
    }

    // Get all students
    @GetMapping
    public ResponseEntity<List<Student>> getAllStudents() {

        return ResponseEntity.ok(
                studentService.searchStudents(null)
        );
    }

    // Search students by name or department
    @GetMapping("/search")
    public ResponseEntity<List<Student>> searchStudents(
            @RequestParam(value = "q", required = false) String query) {

        return ResponseEntity.ok(
                studentService.searchStudents(query)
        );
    }

    // Get student profile
    @GetMapping("/{id}")
    public ResponseEntity<StudentProfileDto> getStudentProfile(
            @PathVariable("id") Integer id) {

        return ResponseEntity.ok(
                studentService.getProfile(id)
        );
    }

    // Update student profile
    @PutMapping("/{id}")
    public ResponseEntity<Student> updateProfile(
            @PathVariable("id") Integer id,
            @RequestBody Student studentData) {

        return ResponseEntity.ok(
                studentService.updateProfile(id, studentData)
        );
    }

    // Add or update a student skill
    @PostMapping("/{id}/skills")
    public ResponseEntity<StudentSkill> addSkill(
            @PathVariable("id") Integer id,
            @RequestBody StudentSkill skillData) {

        return ResponseEntity.ok(
                studentService.addOrUpdateSkill(id, skillData)
        );
    }

    // Remove a student skill
    @DeleteMapping("/{id}/skills/{skillId}")
    public ResponseEntity<Void> removeSkill(
            @PathVariable("id") Integer id,
            @PathVariable("skillId") Integer skillId,
            @RequestParam("skillType") String skillType) {

        studentService.removeSkill(id, skillId, skillType);

        return ResponseEntity.noContent().build();
    }

    // Update student availability
    @PutMapping("/{id}/availability")
    public ResponseEntity<Void> updateAvailability(
            @PathVariable("id") Integer id,
            @RequestBody List<Availability> slots) {

        studentService.updateAvailability(id, slots);

        return ResponseEntity.ok().build();
    }

    // Get recommended tutors for a learner
    @GetMapping("/{id}/matches")
    public ResponseEntity<List<MatchingService.RecommendationResult>> getMatches(
            @PathVariable("id") Integer id) {

        return ResponseEntity.ok(
                matchingService.findMatchesForLearner(id)
        );
    }
}
