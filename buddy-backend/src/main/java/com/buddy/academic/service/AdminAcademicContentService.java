package com.buddy.academic.service;

import com.buddy.academic.dto.AdminPyqDetailsRequest;
import com.buddy.academic.dto.AdminQuestionRequest;
import com.buddy.academic.dto.AdminResourceRequest;
import com.buddy.academic.entity.Question;
import com.buddy.academic.entity.PyqDetails;
import com.buddy.academic.entity.Topic;
import com.buddy.academic.entity.TopicResource;
import com.buddy.academic.repository.PyqDetailsRepository;
import com.buddy.academic.repository.QuestionRepository;
import com.buddy.academic.repository.StudentQuestionAttemptRepository;
import com.buddy.academic.repository.TopicRepository;
import com.buddy.academic.repository.TopicResourceRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@Transactional
public class AdminAcademicContentService {

    private static final Set<String> RESOURCE_TYPES =
            Set.of("VIDEO", "ARTICLE", "DOCUMENT", "NOTES", "OTHER");

    private static final Set<String> QUESTION_TYPES =
            Set.of("MCQ", "SHORT_ANSWER", "LONG_ANSWER", "CODING", "DESCRIPTIVE");

    private static final Set<String> DIFFICULTIES =
            Set.of("EASY", "MEDIUM", "HARD");

    private static final Set<String> SOURCE_TYPES =
            Set.of("QUESTION_BANK", "PYQ");

    private final TopicRepository topicRepository;
    private final TopicResourceRepository resourceRepository;
    private final QuestionRepository questionRepository;
    private final PyqDetailsRepository pyqRepository;
    private final StudentQuestionAttemptRepository attemptRepository;

    public AdminAcademicContentService(
            TopicRepository topicRepository,
            TopicResourceRepository resourceRepository,
            QuestionRepository questionRepository,
            PyqDetailsRepository pyqRepository,
            StudentQuestionAttemptRepository attemptRepository) {
        this.topicRepository = topicRepository;
        this.resourceRepository = resourceRepository;
        this.questionRepository = questionRepository;
        this.pyqRepository = pyqRepository;
        this.attemptRepository = attemptRepository;
    }

    // -------------------- TOPIC RESOURCES --------------------

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getResources(Long topicId) {
        requireTopic(topicId);
        return resourceRepository.findByTopicId(topicId)
                .stream().map(this::resourceMap).toList();
    }

    public Map<String, Object> createResource(AdminResourceRequest request) {
        TopicResource resource = new TopicResource();
        applyResource(resource, request);
        return resourceMap(resourceRepository.save(resource));
    }

    public Map<String, Object> updateResource(Long id, AdminResourceRequest request) {
        TopicResource resource = resourceRepository.findById(id)
                .orElseThrow(() -> notFound("Topic resource", id));
        applyResource(resource, request);
        return resourceMap(resourceRepository.save(resource));
    }

    public void deleteResource(Long id) {
        TopicResource resource = resourceRepository.findById(id)
                .orElseThrow(() -> notFound("Topic resource", id));
        resourceRepository.delete(resource);
    }

    private void applyResource(TopicResource resource, AdminResourceRequest request) {
        if (request.resourceType() == null ||
                !RESOURCE_TYPES.contains(request.resourceType().toUpperCase())) {
            throw badRequest("Invalid resource type.");
        }

        resource.setTopic(requireTopic(request.topicId()));
        resource.setResourceType(request.resourceType().toUpperCase());
        resource.setTitle(request.title().trim());
        resource.setUrl(request.url().trim());
        resource.setDescription(request.description());
    }

    private Map<String, Object> resourceMap(TopicResource resource) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", resource.getId());
        result.put("topicId", resource.getTopic().getId());
        result.put("resourceType", resource.getResourceType());
        result.put("title", resource.getTitle());
        result.put("url", resource.getUrl());
        result.put("description", resource.getDescription());
        result.put("createdAt", resource.getCreatedAt());
        return result;
    }

    // -------------------- QUESTION BANK --------------------

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getQuestions(Long topicId) {
        requireTopic(topicId);
        return questionRepository.findByTopicId(topicId)
                .stream().map(this::questionMap).toList();
    }

    public Map<String, Object> createQuestion(AdminQuestionRequest request) {
        Question question = new Question();
        applyQuestion(question, request);
        question = questionRepository.save(question);
        return questionMap(question);
    }

    public Map<String, Object> updateQuestion(Long id, AdminQuestionRequest request) {
        Question question = questionRepository.findById(id)
                .orElseThrow(() -> notFound("Question", id));

        boolean hasPyqDetails = pyqRepository.existsById(id);
        if (hasPyqDetails && !"PYQ".equalsIgnoreCase(request.sourceType())) {
            throw conflict("Delete the PYQ details before changing this question's source type.");
        }

        applyQuestion(question, request);
        return questionMap(questionRepository.save(question));
    }

    public void deleteQuestion(Long id) {
        Question question = questionRepository.findById(id)
                .orElseThrow(() -> notFound("Question", id));

        if (attemptRepository.existsByQuestionId(id)) {
            throw conflict("Cannot delete this question because students have attempted it.");
        }

        questionRepository.delete(question);
    }

    private void applyQuestion(Question question, AdminQuestionRequest request) {
        String type = upper(request.questionType());
        String difficulty = upper(request.difficulty());
        String source = upper(request.sourceType());

        if (!QUESTION_TYPES.contains(type)) {
            throw badRequest("Invalid question type.");
        }
        if (!DIFFICULTIES.contains(difficulty)) {
            throw badRequest("Invalid question difficulty.");
        }
        if (!SOURCE_TYPES.contains(source)) {
            throw badRequest("Invalid question source type.");
        }

        question.setTopic(requireTopic(request.topicId()));
        question.setQuestionText(request.questionText().trim());
        question.setQuestionType(type);
        question.setDifficulty(difficulty);
        question.setMarks(request.marks());
        question.setSourceType(source);
        question.setAnswer(request.answer());
        question.setExplanation(request.explanation());
    }

    private Map<String, Object> questionMap(Question question) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", question.getId());
        result.put("topicId", question.getTopic().getId());
        result.put("questionText", question.getQuestionText());
        result.put("questionType", question.getQuestionType());
        result.put("difficulty", question.getDifficulty());
        result.put("marks", question.getMarks());
        result.put("sourceType", question.getSourceType());
        result.put("answer", question.getAnswer());
        result.put("explanation", question.getExplanation());
        result.put("createdAt", question.getCreatedAt());
        result.put("updatedAt", question.getUpdatedAt());
        return result;
    }

    // -------------------- PYQ DETAILS --------------------

    @Transactional(readOnly = true)
    public Map<String, Object> getPyqDetails(Long questionId) {
        requireQuestion(questionId);
        return pyqRepository.findById(questionId)
                .map(this::pyqMap)
                .orElseThrow(() -> notFound("PYQ details", questionId));
    }

    public Map<String, Object> savePyqDetails(
            Long questionId, AdminPyqDetailsRequest request) {

        Question question = requireQuestion(questionId);
        if (!"PYQ".equalsIgnoreCase(question.getSourceType())) {
            throw badRequest("PYQ details can only be added to a PYQ question.");
        }

        PyqDetails details = pyqRepository.findById(questionId)
                .orElseGet(PyqDetails::new);

        details.setQuestion(question);
        details.setExamYear(request.examYear());
        details.setExamSession(request.examSession());
        details.setUniversity(request.university());
        details.setPaperCode(request.paperCode());

        return pyqMap(pyqRepository.save(details));
    }

    public void deletePyqDetails(Long questionId) {
        if (!pyqRepository.existsById(questionId)) {
            throw notFound("PYQ details", questionId);
        }
        pyqRepository.deleteById(questionId);
    }

    private Map<String, Object> pyqMap(PyqDetails details) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("questionId", details.getQuestionId());
        result.put("examYear", details.getExamYear());
        result.put("examSession", details.getExamSession());
        result.put("university", details.getUniversity());
        result.put("paperCode", details.getPaperCode());
        return result;
    }

    // -------------------- HELPERS --------------------

    private Topic requireTopic(Long id) {
        return topicRepository.findById(id)
                .orElseThrow(() -> notFound("Topic", id));
    }

    private Question requireQuestion(Long id) {
        return questionRepository.findById(id)
                .orElseThrow(() -> notFound("Question", id));
    }

    private String upper(String value) {
        return value == null ? "" : value.trim().toUpperCase();
    }

    private ResponseStatusException notFound(String type, Long id) {
        return new ResponseStatusException(
                HttpStatus.NOT_FOUND, type + " not found: " + id);
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
