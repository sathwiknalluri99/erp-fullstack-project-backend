package com.erp.backend.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "assignments")
public class Assignment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(length = 200)
    private String title;

    @Column(length = 1000)
    private String description;

    /**
     * Subject name (e.g., "Mathematics", "Physics", "Data Structures")
     * Can be extracted from course or explicitly set
     */
    @NotBlank
    @Column(length = 200)
    private String subject = "";

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "course_id")
    private Course course;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "teacher_id")
    private User teacher;

    @NotNull
    private LocalDateTime dueDate;

    /**
     * One-to-Many relationship with AssignmentQuestion
     * Cascade delete ensures questions are deleted when assignment is deleted
     * Fetch type EAGER to load questions with assignment
     */
    @OneToMany(mappedBy = "assignment", cascade = CascadeType.ALL, fetch = FetchType.EAGER, orphanRemoval = true)
    @OrderBy("questionNumber ASC")
    private List<AssignmentQuestion> questions = new ArrayList<>();

    @OneToMany(mappedBy = "assignment", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private Set<AssignmentSubmission> submissions = new HashSet<>();

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    // Constructors
    public Assignment() {}

    public Assignment(String title, String description, String subject, Course course, User teacher, LocalDateTime dueDate) {
        this.title = title;
        this.description = description;
        this.subject = subject;
        this.course = course;
        this.teacher = teacher;
        this.dueDate = dueDate;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }

    public Course getCourse() { return course; }
    public void setCourse(Course course) { this.course = course; }

    public User getTeacher() { return teacher; }
    public void setTeacher(User teacher) { this.teacher = teacher; }

    public LocalDateTime getDueDate() { return dueDate; }
    public void setDueDate(LocalDateTime dueDate) { this.dueDate = dueDate; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public List<AssignmentQuestion> getQuestions() { return questions; }
    public void setQuestions(List<AssignmentQuestion> questions) { this.questions = questions; }

    /**
     * Add a question to the assignment
     * Automatically sets the question number based on current questions
     */
    public void addQuestion(AssignmentQuestion question) {
        question.setAssignment(this);
        question.setQuestionNumber(this.questions.size() + 1);
        this.questions.add(question);
    }

    /**
     * Remove a question from the assignment
     */
    public void removeQuestion(AssignmentQuestion question) {
        this.questions.remove(question);
        question.setAssignment(null);
    }

    /**
     * Get total marks for all questions in assignment
     */
    public Integer getTotalMarks() {
        return this.questions.stream()
            .mapToInt(q -> q.getMarks() != null ? q.getMarks() : 0)
            .sum();
    }

    /**
     * Get teacher name for display
     */
    public String getTeacherName() {
        return teacher != null ? teacher.getFirstName() + " " + teacher.getLastName() : "Unknown";
    }

    public Set<AssignmentSubmission> getSubmissions() { return submissions; }
    public void setSubmissions(Set<AssignmentSubmission> submissions) { this.submissions = submissions; }

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}