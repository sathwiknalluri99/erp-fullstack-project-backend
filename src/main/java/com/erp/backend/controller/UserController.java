package com.erp.backend.controller;

import com.erp.backend.entity.User;
import com.erp.backend.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin/students")
@CrossOrigin(origins = "*", methods = {RequestMethod.GET, RequestMethod.POST, RequestMethod.PUT, RequestMethod.DELETE}, allowedHeaders = "*")
public class UserController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @GetMapping
    public ResponseEntity<Map<String, Object>> getAllStudents() {
        try {
            List<User> students = userRepository.findByRole(User.Role.STUDENT);
            List<Map<String, Object>> mappedStudents = students.stream()
                    .map(this::mapStudentDetails)
                    .collect(Collectors.toList());

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "data", mappedStudents
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "error", e.getMessage()
            ));
        }
    }

    /**
     * Get all users from database (for admin user management)
     * GET /api/admin/students/all-users
     */
    @GetMapping("/all-users")
    public ResponseEntity<?> getAllUsers() {
        try {
            System.out.println("== getAllUsers() called ==");
            
            List<User> users = userRepository.findAll();
            System.out.println("Found " + users.size() + " users total");
            
            List<Map<String, Object>> mappedUsers = users.stream()
                    .map(user -> {
                        Map<String, Object> map = new HashMap<>();
                        map.put("id", user.getId());
                        map.put("username", user.getUsername());
                        map.put("fullName", user.getFirstName() + " " + user.getLastName());
                        map.put("firstName", user.getFirstName());
                        map.put("lastName", user.getLastName());
                        map.put("email", user.getEmail());
                        map.put("role", user.getRole() != null ? user.getRole().toString() : "UNKNOWN");
                        map.put("status", user.isActive() ? "Active" : "Inactive");
                        map.put("lastLogin", user.getUpdatedAt() != null ? user.getUpdatedAt().toString() : null);
                        return map;
                    })
                    .collect(Collectors.toList());
            
            System.out.println("Returning " + mappedUsers.size() + " mapped users");
            
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "data", mappedUsers
            ));
        } catch (Exception e) {
            System.err.println("Error in getAllUsers: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.status(500).body(Map.of(
                    "success", false,
                    "error", "Error fetching users: " + e.getMessage()
            ));
        }
    }

    // ============== TEACHER/FACULTY ENDPOINTS ==============

    /**
     * Get all teachers from database
     * GET /api/admin/students/teachers
     */
    @GetMapping("/teachers")
    public ResponseEntity<?> getAllTeachers() {
        try {
            System.out.println("== getAllTeachers() called ==");
            
            List<User> teachers = userRepository.findByRole(User.Role.TEACHER);
            System.out.println("Found " + teachers.size() + " teachers");
            
            List<Map<String, Object>> mappedTeachers = teachers.stream()
                    .map(this::mapTeacherDetails)
                    .collect(Collectors.toList());
            
            System.out.println("Returning mapped teachers: " + mappedTeachers.size());
            return ResponseEntity.ok(mappedTeachers);
        } catch (Exception e) {
            System.err.println("Error in getAllTeachers: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.status(500).body(Map.of(
                "success", false,
                "error", "Error fetching teachers: " + e.getMessage()
            ));
        }
    }

    /**
     * Create a new teacher with user account
     * POST /api/admin/teachers/create
     */
    @PostMapping("/teachers/create")
    public ResponseEntity<Map<String, Object>> createTeacher(@RequestBody CreateTeacherRequest request) {
        try {
            // Validate required fields
            if (request.getName() == null || request.getName().trim().isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "error", "Name is required"
                ));
            }

            if (request.getEmail() == null || request.getEmail().trim().isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "error", "Email is required"
                ));
            }

            // Check if email already exists
            if (userRepository.findByEmail(request.getEmail()).isPresent()) {
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "error", "Email already exists"
                ));
            }

            // Create username from email if not provided
            String username = request.getUsername() != null && !request.getUsername().trim().isEmpty() 
                ? request.getUsername() 
                : request.getEmail().split("@")[0];

            // Check if username already exists
            if (userRepository.findByUsername(username).isPresent()) {
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "error", "Username already exists"
                ));
            }

            // Create new teacher user
            User teacher = new User();
            teacher.setUsername(username);
            teacher.setEmail(request.getEmail());
            
            // Split name into first and last name
            String[] nameParts = request.getName().split(" ", 2);
            teacher.setFirstName(nameParts[0]);
            teacher.setLastName(nameParts.length > 1 ? nameParts[1] : "");
            
            // Set password - encoded as "123456"
            teacher.setPassword(passwordEncoder.encode("123456"));
            
            // Set role as TEACHER
            teacher.setRole(User.Role.TEACHER);
            
            // Set teacher-specific fields
            teacher.setDepartment(request.getDepartment());
            teacher.setPosition(request.getPosition());
            teacher.setQualification(request.getQualification());
            
            // Set timestamps
            teacher.setCreatedAt(LocalDateTime.now());
            teacher.setUpdatedAt(LocalDateTime.now());
            
            // Set active by default
            teacher.setActive(true);
            teacher.setVerified(false);
            
            // Save the teacher
            User savedTeacher = userRepository.save(teacher);

            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Teacher account created successfully with default password '123456'",
                "data", mapTeacherDetails(savedTeacher)
            ));

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "error", "Error creating teacher account: " + e.getMessage()
            ));
        }
    }

    /**
     * Update teacher information
     * PUT /api/admin/teachers/{id}
     */
    @PutMapping("/teachers/{id}")
    public ResponseEntity<Map<String, Object>> updateTeacher(@PathVariable Long id, @RequestBody UpdateTeacherRequest request) {
        try {
            var teacher = userRepository.findById(id);
            if (teacher.isEmpty()) {
                return ResponseEntity.notFound().build();
            }

            User teacherEntity = teacher.get();

            if (request.getName() != null && !request.getName().isEmpty()) {
                String[] nameParts = request.getName().split(" ", 2);
                teacherEntity.setFirstName(nameParts[0]);
                teacherEntity.setLastName(nameParts.length > 1 ? nameParts[1] : "");
            }

            if (request.getEmail() != null && !request.getEmail().isEmpty()) {
                teacherEntity.setEmail(request.getEmail());
            }

            if (request.getDepartment() != null && !request.getDepartment().isEmpty()) {
                teacherEntity.setDepartment(request.getDepartment());
            }

            if (request.getPosition() != null && !request.getPosition().isEmpty()) {
                teacherEntity.setPosition(request.getPosition());
            }

            if (request.getQualification() != null && !request.getQualification().isEmpty()) {
                teacherEntity.setQualification(request.getQualification());
            }

            if (request.getActive() != null) {
                teacherEntity.setActive(request.getActive());
            }

            teacherEntity.setUpdatedAt(LocalDateTime.now());

            User updatedTeacher = userRepository.save(teacherEntity);

            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Teacher updated successfully",
                "data", mapTeacherDetails(updatedTeacher)
            ));

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "error", "Error updating teacher: " + e.getMessage()
            ));
        }
    }

    /**
     * Delete teacher
     * DELETE /api/admin/teachers/{id}
     */
    @DeleteMapping("/teachers/{id}")
    public ResponseEntity<Map<String, Object>> deleteTeacher(@PathVariable Long id) {
        try {
            if (!userRepository.existsById(id)) {
                return ResponseEntity.notFound().build();
            }
            userRepository.deleteById(id);
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Teacher deleted successfully"
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "error", "Error deleting teacher: " + e.getMessage()
            ));
        }
    }

    /**
     * Map teacher details from User entity to response format
     */
    private Map<String, Object> mapTeacherDetails(User teacher) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", teacher.getId());
        map.put("username", teacher.getUsername());
        map.put("name", teacher.getFirstName() + " " + teacher.getLastName());
        map.put("firstName", teacher.getFirstName());
        map.put("lastName", teacher.getLastName());
        map.put("email", teacher.getEmail());
        map.put("department", teacher.getDepartment());
        map.put("position", teacher.getPosition());
        map.put("qualification", teacher.getQualification());
        map.put("status", teacher.isActive() ? "Active" : "Inactive");
        map.put("active", teacher.isActive());
        map.put("createdAt", teacher.getCreatedAt() != null ? teacher.getCreatedAt().toString() : "");
        return map;
    }

    /**
     * Create a new student with user account
     * POST /api/admin/students/create-with-account
     * Creates a student user account with default password "123456"
     */
    @PostMapping("/create-with-account")
    public ResponseEntity<Map<String, Object>> createStudentWithAccount(@RequestBody CreateStudentRequest request) {
        try {
            // Validate required fields
            if (request.getUsername() == null || request.getUsername().trim().isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "error", "Username is required"
                ));
            }

            if (request.getName() == null || request.getName().trim().isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "error", "Name is required"
                ));
            }

            if (request.getEmail() == null || request.getEmail().trim().isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "error", "Email is required"
                ));
            }

            // Check if username already exists
            if (userRepository.findByUsername(request.getUsername()).isPresent()) {
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "error", "Username already exists"
                ));
            }

            // Create new student user
            User student = new User();
            student.setUsername(request.getUsername());
            student.setEmail(request.getEmail());
            
            // Split name into first and last name
            String[] nameParts = request.getName().split(" ", 2);
            student.setFirstName(nameParts[0]);
            student.setLastName(nameParts.length > 1 ? nameParts[1] : "");
            
            // Set password - encoded as "123456"
            student.setPassword(passwordEncoder.encode("123456"));
            
            // Set role as STUDENT
            student.setRole(User.Role.STUDENT);
            
            // Set timestamps
            student.setCreatedAt(LocalDateTime.now());
            student.setUpdatedAt(LocalDateTime.now());
            
            // Set active by default
            student.setActive(true);
            student.setVerified(false);
            
            // Save the student
            User savedStudent = userRepository.save(student);

            // Return the created student details
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Student account created successfully with default password '123456'",
                "data", mapStudentDetails(savedStudent)
            ));

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "error", "Error creating student account: " + e.getMessage()
            ));
        }
    }

    /**
     * Map student details from User entity to response format
     * Returns all student information from database
     */
    private Map<String, Object> mapStudentDetails(User student) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", student.getId().toString());
        map.put("studentId", student.getId().toString());
        map.put("username", student.getUsername());
        map.put("name", student.getFirstName() + " " + student.getLastName());
        map.put("firstName", student.getFirstName());
        map.put("lastName", student.getLastName());
        map.put("email", student.getEmail());
        map.put("grade", "Grade 10A"); // Default grade - can be extended with actual grades from database
        String enrollmentDate = student.getCreatedAt() != null ? student.getCreatedAt().toString().split("T")[0] : "2024-01-15";
        map.put("enrollmentDate", enrollmentDate);
        map.put("status", student.isActive() ? "Active" : "Inactive");
        map.put("phone", ""); // Can be extended if phone field is added to User entity
        map.put("address", ""); // Can be extended if address field is added to User entity
        map.put("dob", ""); // Can be extended if DOB field is added to User entity
        map.put("verified", student.isVerified());
        map.put("createdAt", student.getCreatedAt());
        return map;
    }

    /**
     * Map generic user details from User entity to response format
     * Used for admin user management
     */
    private Map<String, Object> mapUserDetails(User user) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", user.getId());
        map.put("username", user.getUsername());
        map.put("fullName", user.getFirstName() + " " + user.getLastName());
        map.put("firstName", user.getFirstName());
        map.put("lastName", user.getLastName());
        map.put("email", user.getEmail());
        map.put("role", user.getRole().toString());
        map.put("status", user.isActive() ? "Active" : "Inactive");
        map.put("lastLogin", user.getUpdatedAt() != null ? user.getUpdatedAt().toString() : null);
        map.put("verified", user.isVerified());
        map.put("createdAt", user.getCreatedAt());
        return map;
    }

    /**
     * DTO for creating student with account request
     */
    public static class CreateStudentRequest {
        private String username;
        private String name;
        private String email;
        private String phone;
        private String address;
        private String dob;
        private String grade;
        private String enrollmentDate;
        private String status;
        private String defaultPassword;

        // Getters and Setters
        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }

        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }

        public String getPhone() { return phone; }
        public void setPhone(String phone) { this.phone = phone; }

        public String getAddress() { return address; }
        public void setAddress(String address) { this.address = address; }

        public String getDob() { return dob; }
        public void setDob(String dob) { this.dob = dob; }

        public String getGrade() { return grade; }
        public void setGrade(String grade) { this.grade = grade; }

        public String getEnrollmentDate() { return enrollmentDate; }
        public void setEnrollmentDate(String enrollmentDate) { this.enrollmentDate = enrollmentDate; }

        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }

        public String getDefaultPassword() { return defaultPassword; }
        public void setDefaultPassword(String defaultPassword) { this.defaultPassword = defaultPassword; }
    }

    /**
     * DTO for creating teacher request
     */
    public static class CreateTeacherRequest {
        private String username;
        private String name;
        private String email;
        private String department;
        private String position;
        private String qualification;

        // Getters and Setters
        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }

        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }

        public String getDepartment() { return department; }
        public void setDepartment(String department) { this.department = department; }

        public String getPosition() { return position; }
        public void setPosition(String position) { this.position = position; }

        public String getQualification() { return qualification; }
        public void setQualification(String qualification) { this.qualification = qualification; }
    }

    /**
     * DTO for updating teacher request
     */
    public static class UpdateTeacherRequest {
        private String name;
        private String email;
        private String department;
        private String position;
        private String qualification;
        private Boolean active;

        // Getters and Setters
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }

        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }

        public String getDepartment() { return department; }
        public void setDepartment(String department) { this.department = department; }

        public String getPosition() { return position; }
        public void setPosition(String position) { this.position = position; }

        public String getQualification() { return qualification; }
        public void setQualification(String qualification) { this.qualification = qualification; }

        public Boolean getActive() { return active; }
        public void setActive(Boolean active) { this.active = active; }
    }
}
