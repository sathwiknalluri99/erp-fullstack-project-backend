package com.erp.backend.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

/**
 * Stores individual questions within an assignment
 * Supports both descriptive and objective question formats
 */
@Entity
@Table(name = "assignment_questions")
public class AssignmentQuestion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assignment_id")
    private Assignment assignment;

    @NotBlank
    @Column(length = 1000)
    private String questionText;

    /**
     * Question type: DESCRIPTIVE or OBJECTIVE
     * DESCRIPTIVE: Requires text/file submission
     * OBJECTIVE: Multiple choice, true/false, etc.
     */
    @NotNull
    @Enumerated(EnumType.STRING)
    private QuestionType questionType;

    /**
     * Marks allocated for this question
     */
    @NotNull
    private Integer marks = 0;

    /**
     * Optional: For objective questions, store options
     * Format: "Option1|Option2|Option3|Option4"
     */
    @Column(length = 500)
    private String options;

    /**
     * Optional: Correct answer for objective questions
     */
    @Column(length = 200)
    private String correctAnswer;

    /**
     * Display order of question in assignment
     */
    private Integer questionNumber = 1;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public enum QuestionType {
        DESCRIPTIVE,      // Text/file submission required
        OBJECTIVE,        // Multiple choice
        TRUE_FALSE,       // True/False
        SHORT_ANSWER      // Short text answer
    }

    // Constructors
    public AssignmentQuestion() {}

    public AssignmentQuestion(Assignment assignment, String questionText, QuestionType questionType, Integer marks) {
        this.assignment = assignment;
        this.questionText = questionText;
        this.questionType = questionType;
        this.marks = marks;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Assignment getAssignment() { return assignment; }
    public void setAssignment(Assignment assignment) { this.assignment = assignment; }

    public String getQuestionText() { return questionText; }
    public void setQuestionText(String questionText) { this.questionText = questionText; }

    public QuestionType getQuestionType() { return questionType; }
    public void setQuestionType(QuestionType questionType) { this.questionType = questionType; }

    public Integer getMarks() { return marks; }
    public void setMarks(Integer marks) { this.marks = marks; }

    public String getOptions() { return options; }
    public void setOptions(String options) { this.options = options; }

    public String getCorrectAnswer() { return correctAnswer; }
    public void setCorrectAnswer(String correctAnswer) { this.correctAnswer = correctAnswer; }

    public Integer getQuestionNumber() { return questionNumber; }
    public void setQuestionNumber(Integer questionNumber) { this.questionNumber = questionNumber; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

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
