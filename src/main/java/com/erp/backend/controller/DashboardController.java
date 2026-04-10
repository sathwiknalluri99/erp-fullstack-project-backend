package com.erp.backend.controller;

import com.erp.backend.entity.Course;
import com.erp.backend.entity.Enrollment;
import com.erp.backend.entity.User;
import com.erp.backend.repository.CourseRepository;
import com.erp.backend.repository.EnrollmentRepository;
import com.erp.backend.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/dashboard")
@CrossOrigin(origins = "*")
public class DashboardController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private EnrollmentRepository enrollmentRepository;

    @GetMapping("/admin/stats")
    public ResponseEntity<Map<String, Object>> getAdminStats() {
        long totalStudents = userRepository.findAll().stream()
                .filter(u -> u.getRole().name().equals("STUDENT"))
                .count();
        long totalTeachers = userRepository.findAll().stream()
                .filter(u -> u.getRole().name().equals("TEACHER"))
                .count();
        long totalCourses = courseRepository.count();

        Map<String, Object> stats = new HashMap<>();
        stats.put("totalStudents", totalStudents);
        stats.put("totalTeachers", totalTeachers);
        stats.put("totalCourses", totalCourses);
        stats.put("activeSessions", 12); // Mock for now

        return ResponseEntity.ok(stats);
    }

    @GetMapping("/teacher/courses/{username}")
    public ResponseEntity<Map<String, Object>> getTeacherCourses(@PathVariable String username) {
        var courses = courseRepository.findAll().stream()
                .filter(c -> c.getTeacher() != null && c.getTeacher().getUsername().equals(username))
                .map(this::mapCourseMinimal)
                .toList();
        return ResponseEntity.ok(Map.of("success", true, "data", courses));
    }

    /**
     * Get all students enrolled in courses taught by a specific teacher
     * Fetches only students from database who are enrolled in teacher's courses
     */
    @GetMapping("/teacher/students/{username}")
    public ResponseEntity<Map<String, Object>> getTeacherStudents(@PathVariable String username) {
        try {
            // Step 1: Find the teacher
            Optional<User> teacherOpt = userRepository.findByUsername(username);
            if (teacherOpt.isEmpty()) {
                return ResponseEntity.ok(Map.of("success", false, "error", "Teacher not found", "data", List.of()));
            }

            User teacher = teacherOpt.get();

            // Step 2: Get all courses taught by this teacher
            List<Course> teacherCourses = courseRepository.findByTeacher(teacher);

            // Step 3: Get all unique students enrolled in these courses (from database only)
            Set<User> enrolledStudents = new HashSet<>();
            for (Course course : teacherCourses) {
                List<Enrollment> enrollments = enrollmentRepository.findByCourse(course);
                for (Enrollment enrollment : enrollments) {
                    if (enrollment.getStudent().getRole() == User.Role.STUDENT) {
                        enrolledStudents.add(enrollment.getStudent());
                    }
                }
            }

            // Step 4: Map to response format
            List<Map<String, Object>> studentsList = enrolledStudents.stream()
                    .map(this::mapStudentDetails)
                    .sorted(Comparator.comparing(s -> (String) s.get("username")))
                    .collect(Collectors.toList());

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "data", studentsList,
                    "count", studentsList.size()
            ));

        } catch (Exception e) {
            return ResponseEntity.ok(Map.of(
                    "success", false,
                    "error", "Error fetching students: " + e.getMessage(),
                    "data", List.of()
            ));
        }
    }

    private Map<String, Object> mapCourseMinimal(Course course) {
        Map<String, Object> res = new HashMap<>();
        res.put("id", course.getCourseCode());
        res.put("name", course.getCourseName());
        return res;
    }

    /**
     * Map student details from User entity
     * Only returns students from database
     */
    private Map<String, Object> mapStudentDetails(User student) {
        Map<String, Object> studentMap = new HashMap<>();
        studentMap.put("id", student.getId());
        studentMap.put("studentId", student.getId());
        studentMap.put("username", student.getUsername());
        studentMap.put("email", student.getEmail());
        studentMap.put("firstName", student.getFirstName());
        studentMap.put("lastName", student.getLastName());
        studentMap.put("name", student.getFirstName() + " " + student.getLastName());
        studentMap.put("role", student.getRole().toString());
        studentMap.put("status", student.isActive() ? "Active" : "Inactive");
        studentMap.put("verified", student.isVerified());
        studentMap.put("createdAt", student.getCreatedAt());
        return studentMap;
    }
}
