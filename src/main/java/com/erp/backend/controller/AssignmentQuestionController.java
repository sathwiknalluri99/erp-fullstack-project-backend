package com.erp.backend.controller;

import com.erp.backend.entity.*;
import com.erp.backend.repository.AssignmentQuestionRepository;
import com.erp.backend.repository.AssignmentRepository;
import com.erp.backend.repository.AssignmentSubmissionRepository;
import com.erp.backend.repository.CourseRepository;
import com.erp.backend.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * API Controller for Assignment Questions and Submissions
 * Handles creating questions, student submissions, and teacher evaluation
 */
@RestController
@RequestMapping("/api/assignments")
@CrossOrigin(origins = "*")
public class AssignmentQuestionController {

    @Autowired
    private AssignmentRepository assignmentRepository;

    @Autowired
    private AssignmentQuestionRepository questionRepository;

    @Autowired
    private AssignmentSubmissionRepository submissionRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private UserRepository userRepository;

    /**
     * CREATE ASSIGNMENT WITH QUESTIONS
     * POST /api/assignments/create
     * Request body includes assignment details and questions
     */
    @PostMapping("/create")
    public ResponseEntity<Map<String, Object>> createAssignmentWithQuestions(@RequestBody CreateAssignmentRequest request) {
        try {
            // Teacher ID is optional - if not provided, assignment will be created without a teacher
            User teacher = null;
            if (request.getTeacherId() != null && request.getTeacherId() > 0) {
                Optional<User> teacherOpt = userRepository.findById(request.getTeacherId());
                if (teacherOpt.isEmpty()) {
                    return ResponseEntity.badRequest().body(Map.of(
                        "success", false,
                        "error", "Teacher not found"
                    ));
                }
                teacher = teacherOpt.get();
            }

            // Validate course exists - try by ID first, then by course code
            Optional<Course> courseOpt = Optional.empty();
            
            // Try to find by numeric courseId if it's valid
            if (request.getCourseId() != null && request.getCourseId() > 0) {
                courseOpt = courseRepository.findById(request.getCourseId());
            }
            
            // If not found and courseCode is provided, try by course code
            if (courseOpt.isEmpty() && request.getCourseCode() != null && !request.getCourseCode().isEmpty()) {
                courseOpt = courseRepository.findByCourseCode(request.getCourseCode());
            }
            
            if (courseOpt.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "error", "Course not found"
                ));
            }

            Course course = courseOpt.get();

            // Create assignment
            Assignment assignment = new Assignment();
            assignment.setTitle(request.getTitle());
            assignment.setDescription(request.getDescription());
            assignment.setSubject(request.getSubject());
            if (teacher != null) {
                assignment.setTeacher(teacher);
            }
            assignment.setCourse(course);
            assignment.setDueDate(request.getDueDate());

            // Save assignment first
            Assignment savedAssignment = assignmentRepository.save(assignment);

            // Add questions
            if (request.getQuestions() != null && !request.getQuestions().isEmpty()) {
                int questionNumber = 1;
                for (QuestionDTO questionDTO : request.getQuestions()) {
                    AssignmentQuestion question = new AssignmentQuestion();
                    question.setAssignment(savedAssignment);
                    question.setQuestionText(questionDTO.getQuestionText());
                    question.setQuestionType(AssignmentQuestion.QuestionType.valueOf(questionDTO.getQuestionType()));
                    question.setMarks(questionDTO.getMarks());
                    question.setQuestionNumber(questionNumber);
                    question.setOptions(questionDTO.getOptions());
                    question.setCorrectAnswer(questionDTO.getCorrectAnswer());

                    questionRepository.save(question);
                    questionNumber++;
                }
            }

            // Fetch assignment with questions
            Assignment assignmentWithQuestions = assignmentRepository.findById(savedAssignment.getId()).orElse(savedAssignment);

            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Assignment created successfully with " + assignmentWithQuestions.getQuestions().size() + " questions",
                "assignment", mapAssignmentResponse(assignmentWithQuestions)
            ));

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "error", "Error creating assignment: " + e.getMessage()
            ));
        }
    }

    /**
     * GET ASSIGNMENT WITH QUESTIONS FOR STUDENT VIEW
     * GET /api/assignments/{assignmentId}
     */
    @GetMapping("/{assignmentId}")
    public ResponseEntity<Map<String, Object>> getAssignmentForStudent(@PathVariable Long assignmentId) {
        try {
            Optional<Assignment> assignmentOpt = assignmentRepository.findById(assignmentId);
            if (assignmentOpt.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "error", "Assignment not found"
                ));
            }

            Assignment assignment = assignmentOpt.get();

            return ResponseEntity.ok(Map.of(
                "success", true,
                "assignment", mapAssignmentResponse(assignment)
            ));

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "error", "Error fetching assignment: " + e.getMessage()
            ));
        }
    }

    /**
     * SUBMIT ASSIGNMENT (STUDENT)
     * POST /api/assignments/{assignmentId}/submit
     * Student submits answers (text or file)
     */
    @PostMapping("/{assignmentId}/submit")
    public ResponseEntity<Map<String, Object>> submitAssignment(
            @PathVariable Long assignmentId,
            @RequestBody StudentSubmissionRequest request) {
        try {
            // Get assignment
            Optional<Assignment> assignmentOpt = assignmentRepository.findById(assignmentId);
            if (assignmentOpt.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "error", "Assignment not found"
                ));
            }

            // Get student
            Optional<User> studentOpt = userRepository.findById(request.getStudentId());
            if (studentOpt.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "error", "Student not found"
                ));
            }

            Assignment assignment = assignmentOpt.get();
            User student = studentOpt.get();

            // Check if student already submitted
            Optional<AssignmentSubmission> existing = submissionRepository.findByAssignmentAndStudent(assignment, student);
            if (existing.isPresent()) {
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "error", "You have already submitted this assignment. Only one submission is allowed."
                ));
            }

            // Create submission
            AssignmentSubmission submission = new AssignmentSubmission();
            submission.setAssignment(assignment);
            submission.setStudent(student);
            submission.setSubmissionText(request.getSubmissionText());
            submission.setFileUrl(request.getFileUrl());
            submission.setSubmittedAt(LocalDateTime.now());

            // Check if late
            if (LocalDateTime.now().isAfter(assignment.getDueDate())) {
                submission.setStatus(AssignmentSubmission.SubmissionStatus.LATE);
            } else {
                submission.setStatus(AssignmentSubmission.SubmissionStatus.SUBMITTED);
            }

            AssignmentSubmission savedSubmission = submissionRepository.save(submission);

            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Assignment submitted successfully",
                "submission", mapSubmissionResponse(savedSubmission)
            ));

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "error", "Error submitting assignment: " + e.getMessage()
            ));
        }
    }

    /**
     * GET ALL SUBMISSIONS FOR AN ASSIGNMENT (TEACHER VIEW)
     * GET /api/assignments/{assignmentId}/submissions
     */
    @GetMapping("/{assignmentId}/submissions")
    public ResponseEntity<Map<String, Object>> getSubmissions(
            @PathVariable Long assignmentId,
            @RequestParam(required = false) String filterStatus) {
        try {
            Optional<Assignment> assignmentOpt = assignmentRepository.findById(assignmentId);
            if (assignmentOpt.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "error", "Assignment not found"
                ));
            }

            Assignment assignment = assignmentOpt.get();
            List<AssignmentSubmission> submissions = submissionRepository.findByAssignment(assignment);

            // Filter by status if provided
            if (filterStatus != null && !filterStatus.isEmpty()) {
                submissions = submissions.stream()
                    .filter(s -> s.getStatus().toString().equals(filterStatus))
                    .collect(Collectors.toList());
            }

            List<Map<String, Object>> mappedSubmissions = submissions.stream()
                .map(this::mapSubmissionResponse)
                .collect(Collectors.toList());

            return ResponseEntity.ok(Map.of(
                "success", true,
                "submissions", mappedSubmissions,
                "count", mappedSubmissions.size(),
                "totalStudents", assignment.getCourse() != null ? "TBD" : "Unknown",
                "graded", submissions.stream().filter(s -> s.getMarks() != null).count(),
                "pending", submissions.stream().filter(s -> s.getMarks() == null).count()
            ));

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "error", "Error fetching submissions: " + e.getMessage()
            ));
        }
    }

    /**
     * GRADE/EVALUATE SUBMISSION (TEACHER)
     * PUT /api/assignments/submissions/{submissionId}/grade
     */
    @PutMapping("/submissions/{submissionId}/grade")
    public ResponseEntity<Map<String, Object>> gradeSubmission(
            @PathVariable Long submissionId,
            @RequestBody GradeSubmissionRequest request) {
        try {
            Optional<AssignmentSubmission> submissionOpt = submissionRepository.findById(submissionId);
            if (submissionOpt.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "error", "Submission not found"
                ));
            }

            AssignmentSubmission submission = submissionOpt.get();

            // Update marks and feedback
            submission.setMarks(request.getMarks());
            submission.setFeedback(request.getFeedback());
            submission.setStatus(AssignmentSubmission.SubmissionStatus.GRADED);
            submission.setGradedAt(LocalDateTime.now());

            AssignmentSubmission updatedSubmission = submissionRepository.save(submission);

            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Submission graded successfully",
                "submission", mapSubmissionResponse(updatedSubmission)
            ));

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "error", "Error grading submission: " + e.getMessage()
            ));
        }
    }

    /**
     * GET SUBMISSION DETAILS (STUDENT OR TEACHER)
     * GET /api/assignments/submissions/{submissionId}
     */
    @GetMapping("/submissions/{submissionId}")
    public ResponseEntity<Map<String, Object>> getSubmissionDetails(@PathVariable Long submissionId) {
        try {
            Optional<AssignmentSubmission> submissionOpt = submissionRepository.findById(submissionId);
            if (submissionOpt.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "error", "Submission not found"
                ));
            }

            AssignmentSubmission submission = submissionOpt.get();

            return ResponseEntity.ok(Map.of(
                "success", true,
                "submission", mapSubmissionResponseDetailed(submission)
            ));

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "error", "Error fetching submission: " + e.getMessage()
            ));
        }
    }

    /**
     * GET STUDENT'S SUBMISSIONS FOR AN ASSIGNMENT
     * GET /api/assignments/{assignmentId}/my-submission/{studentId}
     */
    @GetMapping("/{assignmentId}/my-submission/{studentId}")
    public ResponseEntity<Map<String, Object>> getMySubmission(
            @PathVariable Long assignmentId,
            @PathVariable Long studentId) {
        try {
            Optional<Assignment> assignmentOpt = assignmentRepository.findById(assignmentId);
            if (assignmentOpt.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "error", "Assignment not found"
                ));
            }

            Optional<User> studentOpt = userRepository.findById(studentId);
            if (studentOpt.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "error", "Student not found"
                ));
            }

            Optional<AssignmentSubmission> submissionOpt = submissionRepository.findByAssignmentAndStudent(
                assignmentOpt.get(),
                studentOpt.get()
            );

            if (submissionOpt.isEmpty()) {
                return ResponseEntity.ok(Map.of(
                    "success", false,
                    "message", "No submission found for this assignment",
                    "submitted", false
                ));
            }

            return ResponseEntity.ok(Map.of(
                "success", true,
                "submitted", true,
                "submission", mapSubmissionResponseDetailed(submissionOpt.get())
            ));

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "error", "Error fetching submission: " + e.getMessage()
            ));
        }
    }

    /**
     * GET ALL ASSIGNMENTS FOR A COURSE (FOR STUDENTS)
     * GET /api/assignments/course/{courseId}
     */
    @GetMapping("/course/{courseId}")
    public ResponseEntity<Map<String, Object>> getAssignmentsByCourse(@PathVariable Long courseId) {
        try {
            // This implementation assumes assignments are linked to courses
            List<Assignment> assignments = assignmentRepository.findAll().stream()
                .filter(a -> a.getCourse() != null && a.getCourse().getId().equals(courseId))
                .collect(Collectors.toList());

            List<Map<String, Object>> mappedAssignments = assignments.stream()
                .map(this::mapAssignmentResponse)
                .collect(Collectors.toList());

            return ResponseEntity.ok(Map.of(
                "success", true,
                "assignments", mappedAssignments,
                "count", mappedAssignments.size()
            ));

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "error", "Error fetching assignments: " + e.getMessage()
            ));
        }
    }

    // ==================== HELPER METHODS ====================

    /**
     * Map assignment to response with questions included
     */
    private Map<String, Object> mapAssignmentResponse(Assignment assignment) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", assignment.getId());
        map.put("title", assignment.getTitle());
        map.put("description", assignment.getDescription());
        map.put("subject", assignment.getSubject());
        map.put("teacherName", assignment.getTeacherName());
        map.put("teacherId", assignment.getTeacher().getId());
        map.put("dueDate", assignment.getDueDate());
        map.put("totalMarks", assignment.getTotalMarks());
        map.put("questionCount", assignment.getQuestions().size());

        // Map questions
        List<Map<String, Object>> questionsMap = assignment.getQuestions().stream()
            .map(this::mapQuestionForStudent)
            .collect(Collectors.toList());
        map.put("questions", questionsMap);

        map.put("createdAt", assignment.getCreatedAt());
        return map;
    }

    /**
     * Map question for student view (hide correct answers)
     */
    private Map<String, Object> mapQuestionForStudent(AssignmentQuestion question) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", question.getId());
        map.put("questionNumber", question.getQuestionNumber());
        map.put("questionText", question.getQuestionText());
        map.put("questionType", question.getQuestionType().toString());
        map.put("marks", question.getMarks());
        map.put("options", question.getOptions()); // Show options for MCQ
        // Do NOT include correctAnswer for student view
        return map;
    }

    /**
     * Map submission for listing (brief view)
     */
    private Map<String, Object> mapSubmissionResponse(AssignmentSubmission submission) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", submission.getId());
        map.put("studentName", submission.getStudent().getFirstName() + " " + submission.getStudent().getLastName());
        map.put("studentId", submission.getStudent().getId());
        map.put("status", submission.getStatus().toString());
        map.put("submittedAt", submission.getSubmittedAt());
        map.put("marks", submission.getMarks());
        map.put("isGraded", submission.getMarks() != null);
        map.put("feedback", submission.getFeedback() != null ? submission.getFeedback().substring(0, Math.min(50, submission.getFeedback().length())) + "..." : null);
        return map;
    }

    /**
     * Map submission with full details
     */
    private Map<String, Object> mapSubmissionResponseDetailed(AssignmentSubmission submission) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", submission.getId());
        map.put("studentName", submission.getStudent().getFirstName() + " " + submission.getStudent().getLastName());
        map.put("studentId", submission.getStudent().getId());
        map.put("studentEmail", submission.getStudent().getEmail());
        map.put("assignmentTitle", submission.getAssignment().getTitle());
        map.put("status", submission.getStatus().toString());
        map.put("submittedAt", submission.getSubmittedAt());
        map.put("submissionText", submission.getSubmissionText());
        map.put("fileUrl", submission.getFileUrl());
        map.put("marks", submission.getMarks());
        map.put("feedback", submission.getFeedback());
        map.put("gradedAt", submission.getGradedAt());
        return map;
    }

    // ==================== REQUEST DTOs ====================

    public static class CreateAssignmentRequest {
        private String title;
        private String description;
        private String subject;
        private Long courseId;
        private String courseCode;  // Add support for course code
        private Long teacherId;
        private LocalDateTime dueDate;
        private List<QuestionDTO> questions;

        // Getters and Setters
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }

        public String getSubject() { return subject; }
        public void setSubject(String subject) { this.subject = subject; }

        public Long getCourseId() { return courseId; }
        public void setCourseId(Long courseId) { this.courseId = courseId; }

        public String getCourseCode() { return courseCode; }
        public void setCourseCode(String courseCode) { this.courseCode = courseCode; }

        public Long getTeacherId() { return teacherId; }
        public void setTeacherId(Long teacherId) { this.teacherId = teacherId; }

        public LocalDateTime getDueDate() { return dueDate; }
        public void setDueDate(LocalDateTime dueDate) { this.dueDate = dueDate; }

        public List<QuestionDTO> getQuestions() { return questions; }
        public void setQuestions(List<QuestionDTO> questions) { this.questions = questions; }
    }

    public static class QuestionDTO {
        private String questionText;
        private String questionType; // DESCRIPTIVE, OBJECTIVE, TRUE_FALSE, SHORT_ANSWER
        private Integer marks;
        private String options; // For MCQ: "option1|option2|option3|option4"
        private String correctAnswer; // For objective questions

        // Getters and Setters
        public String getQuestionText() { return questionText; }
        public void setQuestionText(String questionText) { this.questionText = questionText; }

        public String getQuestionType() { return questionType; }
        public void setQuestionType(String questionType) { this.questionType = questionType; }

        public Integer getMarks() { return marks; }
        public void setMarks(Integer marks) { this.marks = marks; }

        public String getOptions() { return options; }
        public void setOptions(String options) { this.options = options; }

        public String getCorrectAnswer() { return correctAnswer; }
        public void setCorrectAnswer(String correctAnswer) { this.correctAnswer = correctAnswer; }
    }

    public static class StudentSubmissionRequest {
        private Long studentId;
        private String submissionText;
        private String fileUrl;

        // Getters and Setters
        public Long getStudentId() { return studentId; }
        public void setStudentId(Long studentId) { this.studentId = studentId; }

        public String getSubmissionText() { return submissionText; }
        public void setSubmissionText(String submissionText) { this.submissionText = submissionText; }

        public String getFileUrl() { return fileUrl; }
        public void setFileUrl(String fileUrl) { this.fileUrl = fileUrl; }
    }

    public static class GradeSubmissionRequest {
        private Integer marks;
        private String feedback;

        // Getters and Setters
        public Integer getMarks() { return marks; }
        public void setMarks(Integer marks) { this.marks = marks; }

        public String getFeedback() { return feedback; }
        public void setFeedback(String feedback) { this.feedback = feedback; }
    }
}
