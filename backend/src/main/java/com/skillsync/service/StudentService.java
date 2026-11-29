
package com.skillsync.service;

import com.skillsync.dto.StudentProfileDto;
import com.skillsync.exception.ResourceNotFoundException;
import com.skillsync.model.Availability;
import com.skillsync.model.Student;
import com.skillsync.model.StudentSkill;
import com.skillsync.repository.AvailabilityRepository;
import com.skillsync.repository.FeedbackRepository;
import com.skillsync.repository.SessionRepository;
import com.skillsync.repository.SkillRepository;
import com.skillsync.repository.StudentRepository;
import com.skillsync.repository.StudentSkillRepository;

import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class StudentService {

    private final StudentRepository studentRepository;
    private final StudentSkillRepository studentSkillRepository;
    private final AvailabilityRepository availabilityRepository;
    private final SkillRepository skillRepository;
    private final FeedbackRepository feedbackRepository;
    private final SessionRepository sessionRepository;

    public StudentService(
            StudentRepository studentRepository,
            StudentSkillRepository studentSkillRepository,
            AvailabilityRepository availabilityRepository,
            SkillRepository skillRepository,
            FeedbackRepository feedbackRepository,
            SessionRepository sessionRepository) {

        this.studentRepository = studentRepository;
        this.studentSkillRepository = studentSkillRepository;
        this.availabilityRepository = availabilityRepository;
        this.skillRepository = skillRepository;
        this.feedbackRepository = feedbackRepository;
        this.sessionRepository = sessionRepository;
    }

    // Search students by name or department
    public List<Student> searchStudents(String query) {

        if (query == null || query.trim().isEmpty()) {
            return studentRepository.findAll();
        }

        return studentRepository.searchByNameOrDept(query.trim());
    }

    // Get all student profiles with their teaching skills
    public List<StudentProfileDto> getAllStudentProfiles() {

        return studentRepository.findAll()
                .stream()
                .map(student -> getProfile(student.getStudentId()))
                .collect(Collectors.toList());
    }

    // Search student profiles with teaching skills
    public List<StudentProfileDto> searchStudentProfiles(String query) {

        List<Student> students;

        if (query == null || query.trim().isEmpty()) {
            students = studentRepository.findAll();
        } else {
            students = studentRepository.searchByNameOrDept(
                    query.trim());
        }

        return students.stream()
                .map(student -> getProfile(student.getStudentId()))
                .collect(Collectors.toList());
    }

    // Get complete student profile
    public StudentProfileDto getProfile(Integer studentId) {

        Student student = studentRepository.findById(studentId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Student not found with ID: " + studentId));

        StudentProfileDto profile = new StudentProfileDto();

        profile.setStudentId(student.getStudentId());
        profile.setFullName(student.getFullName());
        profile.setEmail(student.getEmail());
        profile.setRegistrationNumber(student.getRegistrationNumber());
        profile.setDepartment(student.getDepartment());
        profile.setAcademicYear(student.getAcademicYear());
        profile.setBio(student.getBio());
        profile.setAvatarUrl(student.getAvatarUrl());
        profile.setRole(student.getRole());
        profile.setAccountStatus(student.getAccountStatus());
        profile.setCreditBalance(student.getCreditBalance());

        // Teaching skills
        profile.setTeachSkills(
                studentSkillRepository.findByStudentIdAndType(
                        studentId, "TEACH"));

        // Learning skills
        profile.setLearnSkills(
                studentSkillRepository.findByStudentIdAndType(
                        studentId, "LEARN"));

        // Availability
        profile.setAvailabilitySlots(
                availabilityRepository.findByStudentId(studentId));

        // Completed sessions
        profile.setCompletedSessionsCount(
                sessionRepository.countCompletedByStudentId(studentId));

        // Ratings and reviews
        try {
            Double rating =
                    feedbackRepository.getAverageRatingForTeacher(
                            studentId);

            Integer reviews =
                    feedbackRepository.getReviewCountForTeacher(
                            studentId);

            profile.setAverageRating(
                    rating != null ? rating : 0.0);

            profile.setTotalReviews(
                    reviews != null ? reviews : 0);

        } catch (DataAccessException e) {
            profile.setAverageRating(0.0);
            profile.setTotalReviews(0);
        }

        return profile;
    }

    // Update student profile
    public Student updateProfile(
            Integer studentId,
            Student studentData) {

        Student existing = studentRepository.findById(studentId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Student not found with ID: " + studentId));

        if (studentData.getFullName() != null) {
            existing.setFullName(studentData.getFullName());
        }

        if (studentData.getDepartment() != null) {
            existing.setDepartment(studentData.getDepartment());
        }

        if (studentData.getAcademicYear() != null) {
            existing.setAcademicYear(studentData.getAcademicYear());
        }

        if (studentData.getBio() != null) {
            existing.setBio(studentData.getBio());
        }

        if (studentData.getAvatarUrl() != null) {
            existing.setAvatarUrl(studentData.getAvatarUrl());
        }

        return studentRepository.save(existing);
    }

    // Add or update teaching or learning skill
    @Transactional
    public StudentSkill addOrUpdateSkill(
            Integer studentId,
            StudentSkill skillData) {

        studentRepository.findById(studentId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Student not found with ID: " + studentId));

        if (skillData.getSkillId() == null ||
                skillRepository.findById(
                        skillData.getSkillId()).isEmpty()) {

            throw new ResourceNotFoundException("Skill not found");
        }

        if (skillData.getSkillType() == null) {
            throw new IllegalArgumentException(
                    "Skill type must be TEACH or LEARN");
        }

        String skillType = skillData.getSkillType()
                .trim()
                .toUpperCase();

        if (!skillType.equals("TEACH") &&
                !skillType.equals("LEARN")) {

            throw new IllegalArgumentException(
                    "Skill type must be TEACH or LEARN");
        }

        skillData.setStudentId(studentId);
        skillData.setSkillType(skillType);

        return studentSkillRepository.addSkill(skillData);
    }

    // Remove student skill
    @Transactional
    public void removeSkill(
            Integer studentId,
            Integer skillId,
            String skillType) {

        studentRepository.findById(studentId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Student not found with ID: " + studentId));

        if (skillType == null) {
            throw new IllegalArgumentException(
                    "Skill type is required");
        }

        studentSkillRepository.removeSkill(
                studentId,
                skillId,
                skillType.trim().toUpperCase());
    }

    // Update weekly availability
    @Transactional
    public void updateAvailability(
            Integer studentId,
            List<Availability> slots) {

        studentRepository.findById(studentId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Student not found with ID: " + studentId));

        if (slots != null) {
            for (Availability slot : slots) {
                slot.setStudentId(studentId);
            }
        }

        availabilityRepository.replaceStudentAvailability(
                studentId, slots);
    }
}
