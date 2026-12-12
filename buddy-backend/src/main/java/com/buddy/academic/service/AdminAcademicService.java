package com.buddy.academic.service;

import com.buddy.academic.dto.*;
import com.buddy.academic.entity.*;
import com.buddy.academic.repository.*;
import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional
public class AdminAcademicService {

    private final CollegeRepository colleges;
    private final BranchRepository branches;
    private final SemesterRepository semesters;
    private final SubjectRepository subjects;
    private final SectionRepository sections;
    private final UnitRepository units;
    private final TopicRepository topics;

    public AdminAcademicService(
            CollegeRepository colleges,
            BranchRepository branches,
            SemesterRepository semesters,
            SubjectRepository subjects,
            SectionRepository sections,
            UnitRepository units,
            TopicRepository topics) {
        this.colleges = colleges;
        this.branches = branches;
        this.semesters = semesters;
        this.subjects = subjects;
        this.sections = sections;
        this.units = units;
        this.topics = topics;
    }

    private <T> T required(Optional<T> result, String type) {
        return result.orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, type + " not found"));
    }

    private void conflict(String message) {
        throw new ResponseStatusException(HttpStatus.CONFLICT, message);
    }

    private void invalid(String message) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private Map<String, Object> collegeMap(College c) {
        return Map.of("id", c.getId(), "name", c.getName(),
                "city", c.getCity() == null ? "" : c.getCity(),
                "state", c.getState() == null ? "" : c.getState());
    }

    private Map<String, Object> branchMap(Branch b) {
        return Map.of("id", b.getId(), "collegeId", b.getCollege().getId(),
                "name", b.getName(), "code", b.getCode());
    }

    private Map<String, Object> semesterMap(Semester s) {
        return Map.of("id", s.getId(), "branchId", s.getBranch().getId(),
                "semesterNumber", s.getSemesterNumber());
    }

    private Map<String, Object> subjectMap(Subject s) {
        return Map.of("id", s.getId(), "semesterId", s.getSemester().getId(),
                "name", s.getName(), "code", s.getCode(), "credits", s.getCredits());
    }

    private Map<String, Object> sectionMap(Section s) {
        return Map.of("id", s.getId(), "semesterId", s.getSemester().getId(),
                "name", s.getName());
    }

    private Map<String, Object> unitMap(Unit u) {
        return Map.of("id", u.getId(), "subjectId", u.getSubject().getId(),
                "unitNumber", u.getUnitNumber(), "title", u.getTitle());
    }

    private Map<String, Object> topicMap(Topic t) {
        return Map.of("id", t.getId(), "unitId", t.getUnit().getId(),
                "title", t.getTitle(),
                "description", t.getDescription() == null ? "" : t.getDescription(),
                "sequenceNumber", t.getSequenceNumber(),
                "prerequisiteIds", t.getPrerequisites().stream()
                        .map(Topic::getId).sorted().toList());
    }

    // COLLEGES

    public List<Map<String, Object>> getColleges() {
        return colleges.findAll().stream().map(this::collegeMap).toList();
    }

    public Map<String, Object> createCollege(AdminCollegeRequest r) {
        College c = new College();
        c.setName(r.name().trim());
        c.setCity(r.city());
        c.setState(r.state());
        return collegeMap(colleges.save(c));
    }

    public Map<String, Object> updateCollege(Long id, AdminCollegeRequest r) {
        College c = required(colleges.findById(id), "College");
        c.setName(r.name().trim());
        c.setCity(r.city());
        c.setState(r.state());
        return collegeMap(colleges.save(c));
    }

    public void deleteCollege(Long id) {
        College c = required(colleges.findById(id), "College");
        if (!branches.findByCollegeId(id).isEmpty())
            conflict("Delete or move this college's branches first.");
        colleges.delete(c);
    }

    // BRANCHES

    public List<Map<String, Object>> getBranches(Long collegeId) {
        required(colleges.findById(collegeId), "College");
        return branches.findByCollegeId(collegeId).stream().map(this::branchMap).toList();
    }

    public Map<String, Object> createBranch(AdminBranchRequest r) {
        Branch b = new Branch();
        b.setCollege(required(colleges.findById(r.collegeId()), "College"));
        b.setName(r.name().trim());
        b.setCode(r.code().trim().toUpperCase());
        return branchMap(branches.save(b));
    }

    public Map<String, Object> updateBranch(Long id, AdminBranchRequest r) {
        Branch b = required(branches.findById(id), "Branch");
        b.setCollege(required(colleges.findById(r.collegeId()), "College"));
        b.setName(r.name().trim());
        b.setCode(r.code().trim().toUpperCase());
        return branchMap(branches.save(b));
    }

    public void deleteBranch(Long id) {
        Branch b = required(branches.findById(id), "Branch");
        if (!semesters.findByBranchIdOrderBySemesterNumber(id).isEmpty())
            conflict("Delete this branch's semesters first.");
        branches.delete(b);
    }

    // SEMESTERS

    public List<Map<String, Object>> getSemesters(Long branchId) {
        required(branches.findById(branchId), "Branch");
        return semesters.findByBranchIdOrderBySemesterNumber(branchId)
                .stream().map(this::semesterMap).toList();
    }

    public Map<String, Object> createSemester(AdminSemesterRequest r) {
        validateSemesterNumber(r.semesterNumber());
        Semester s = new Semester();
        s.setBranch(required(branches.findById(r.branchId()), "Branch"));
        s.setSemesterNumber(r.semesterNumber());
        return semesterMap(semesters.save(s));
    }

    public Map<String, Object> updateSemester(Long id, AdminSemesterRequest r) {
        validateSemesterNumber(r.semesterNumber());
        Semester s = required(semesters.findById(id), "Semester");
        s.setBranch(required(branches.findById(r.branchId()), "Branch"));
        s.setSemesterNumber(r.semesterNumber());
        return semesterMap(semesters.save(s));
    }

    private void validateSemesterNumber(Short n) {
        if (n == null || n < 1 || n > 12) invalid("Semester number must be between 1 and 12.");
    }

    public void deleteSemester(Long id) {
        Semester s = required(semesters.findById(id), "Semester");
        if (!subjects.findBySemesterId(id).isEmpty()
                || !sections.findBySemesterId(id).isEmpty())
            conflict("Delete this semester's subjects and sections first.");
        semesters.delete(s);
    }

    // SUBJECTS

    public List<Map<String, Object>> getSubjects(Long semesterId) {
        required(semesters.findById(semesterId), "Semester");
        return subjects.findBySemesterId(semesterId).stream()
                .map(this::subjectMap).toList();
    }

    public Map<String, Object> createSubject(AdminSubjectRequest r) {
        Subject s = new Subject();
        s.setSemester(required(semesters.findById(r.semesterId()), "Semester"));
        s.setName(r.name().trim());
        s.setCode(r.code().trim().toUpperCase());
        s.setCredits(r.credits());
        return subjectMap(subjects.save(s));
    }

    public Map<String, Object> updateSubject(Long id, AdminSubjectRequest r) {
        Subject s = required(subjects.findById(id), "Subject");
        s.setSemester(required(semesters.findById(r.semesterId()), "Semester"));
        s.setName(r.name().trim());
        s.setCode(r.code().trim().toUpperCase());
        s.setCredits(r.credits());
        return subjectMap(subjects.save(s));
    }

    public void deleteSubject(Long id) {
        Subject s = required(subjects.findById(id), "Subject");
        if (!units.findBySubjectIdOrderByUnitNumber(id).isEmpty())
            conflict("Delete this subject's units first.");
        subjects.delete(s);
    }

    // SECTIONS

    public List<Map<String, Object>> getSections(Long semesterId) {
        required(semesters.findById(semesterId), "Semester");
        return sections.findBySemesterId(semesterId).stream()
                .map(this::sectionMap).toList();
    }

    public Map<String, Object> createSection(AdminSectionRequest r) {
        Section s = new Section();
        s.setSemester(required(semesters.findById(r.semesterId()), "Semester"));
        s.setName(r.name().trim());
        return sectionMap(sections.save(s));
    }

    public Map<String, Object> updateSection(Long id, AdminSectionRequest r) {
        Section s = required(sections.findById(id), "Section");
        s.setSemester(required(semesters.findById(r.semesterId()), "Semester"));
        s.setName(r.name().trim());
        return sectionMap(sections.save(s));
    }

    public void deleteSection(Long id) {
        sections.delete(required(sections.findById(id), "Section"));
    }

    // UNITS

    public List<Map<String, Object>> getUnits(Long subjectId) {
        required(subjects.findById(subjectId), "Subject");
        return units.findBySubjectIdOrderByUnitNumber(subjectId)
                .stream().map(this::unitMap).toList();
    }

    public Map<String, Object> createUnit(AdminUnitRequest r) {
        validatePositive(r.unitNumber(), "Unit number");
        Unit u = new Unit();
        u.setSubject(required(subjects.findById(r.subjectId()), "Subject"));
        u.setUnitNumber(r.unitNumber());
        u.setTitle(r.title().trim());
        return unitMap(units.save(u));
    }

    public Map<String, Object> updateUnit(Long id, AdminUnitRequest r) {
        validatePositive(r.unitNumber(), "Unit number");
        Unit u = required(units.findById(id), "Unit");
        u.setSubject(required(subjects.findById(r.subjectId()), "Subject"));
        u.setUnitNumber(r.unitNumber());
        u.setTitle(r.title().trim());
        return unitMap(units.save(u));
    }

    public void deleteUnit(Long id) {
        Unit u = required(units.findById(id), "Unit");
        if (!topics.findByUnitIdOrderBySequenceNumber(id).isEmpty())
            conflict("Delete this unit's topics first.");
        units.delete(u);
    }

    private void validatePositive(Short n, String field) {
        if (n == null || n < 1) invalid(field + " must be at least 1.");
    }

    // TOPICS

    public List<Map<String, Object>> getTopics(Long unitId) {
        required(units.findById(unitId), "Unit");
        return topics.findByUnitIdOrderBySequenceNumber(unitId)
                .stream().map(this::topicMap).toList();
    }

    public Map<String, Object> createTopic(AdminTopicRequest r) {
        validatePositive(r.sequenceNumber(), "Sequence number");
        Topic t = new Topic();
        t.setUnit(required(units.findById(r.unitId()), "Unit"));
        t.setTitle(r.title().trim());
        t.setDescription(r.description());
        t.setSequenceNumber(r.sequenceNumber());
        return topicMap(topics.save(t));
    }

    public Map<String, Object> updateTopic(Long id, AdminTopicRequest r) {
        validatePositive(r.sequenceNumber(), "Sequence number");
        Topic t = required(topics.findById(id), "Topic");
        t.setUnit(required(units.findById(r.unitId()), "Unit"));
        t.setTitle(r.title().trim());
        t.setDescription(r.description());
        t.setSequenceNumber(r.sequenceNumber());
        return topicMap(topics.save(t));
    }

    public void deleteTopic(Long id) {
        Topic t = required(topics.findById(id), "Topic");
        if (!topics.findByPrerequisitesId(id).isEmpty())
            conflict("This topic is a prerequisite for another topic. Remove those links first.");
        if (!t.getPrerequisites().isEmpty())
            conflict("Remove this topic's prerequisites first.");
        // Student progress and question attempts must be preserved.
        conflict("Topic deletion is disabled until dependent student progress and attempts can be safely handled.");
    }

    // PREREQUISITES

    public Map<String, Object> replacePrerequisites(Long topicId, List<Long> prerequisiteIds) {
        Topic topic = required(topics.findById(topicId), "Topic");
        Set<Long> ids = new HashSet<>(prerequisiteIds);

        if (ids.size() != prerequisiteIds.size())
            invalid("Duplicate prerequisite IDs are not allowed.");
        if (ids.contains(topicId))
            invalid("A topic cannot be its own prerequisite.");

        Set<Topic> prerequisites = new HashSet<>();
        for (Long prerequisiteId : ids) {
            Topic prerequisite = required(topics.findById(prerequisiteId), "Prerequisite topic");
            if (reachesTopic(prerequisite, topicId, new HashSet<>()))
                invalid("This prerequisite would create a dependency cycle.");
            prerequisites.add(prerequisite);
        }

        topic.setPrerequisites(prerequisites);
        return topicMap(topics.save(topic));
    }

    private boolean reachesTopic(Topic current, Long targetId, Set<Long> visited) {
        if (current.getId().equals(targetId)) return true;
        if (!visited.add(current.getId())) return false;

        for (Topic prerequisite : current.getPrerequisites()) {
            if (reachesTopic(prerequisite, targetId, visited)) return true;
        }
        return false;
    }
}