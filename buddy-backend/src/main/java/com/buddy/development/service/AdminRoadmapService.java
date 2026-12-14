package com.buddy.development.service;

import com.buddy.development.entity.*;
import com.buddy.development.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

@Service
public class AdminRoadmapService {

    private final CareerPathRepository careerPathRepository;
    private final RoadmapRepository roadmapRepository;
    private final RoadmapSkillRepository roadmapSkillRepository;
    private final SkillRepository skillRepository;
    private final SkillPrerequisiteRepository prerequisiteRepository;

    public AdminRoadmapService(
            CareerPathRepository careerPathRepository,
            RoadmapRepository roadmapRepository,
            RoadmapSkillRepository roadmapSkillRepository,
            SkillRepository skillRepository,
            SkillPrerequisiteRepository prerequisiteRepository
    ) {
        this.careerPathRepository = careerPathRepository;
        this.roadmapRepository = roadmapRepository;
        this.roadmapSkillRepository = roadmapSkillRepository;
        this.skillRepository = skillRepository;
        this.prerequisiteRepository = prerequisiteRepository;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getCareerPaths() {
        return careerPathRepository.findAll().stream()
                .map(this::careerPathMap).toList();
    }

    @Transactional
    public Map<String, Object> createCareerPath(Map<String, String> request) {
        String name = required(request.get("name"), "Career path name");
        if (careerPathRepository.existsByName(name)) {
            throw badRequest("Career path name already exists");
        }
        CareerPath path = new CareerPath();
        path.setName(name);
        path.setDescription(request.get("description"));
        path.setActive(true);
        return careerPathMap(careerPathRepository.save(path));
    }

    @Transactional
    public Map<String, Object> updateCareerPath(Long id, Map<String, String> request) {
        CareerPath path = careerPath(id);
        String name = required(request.get("name"), "Career path name");
        careerPathRepository.findByName(name).ifPresent(existing -> {
            if (!existing.getId().equals(id)) throw badRequest("Career path name already exists");
        });
        path.setName(name);
        path.setDescription(request.get("description"));
        return careerPathMap(path);
    }

    @Transactional
    public Map<String, Object> setCareerPathStatus(Long id, boolean active) {
        CareerPath path = careerPath(id);
        path.setActive(active);
        return careerPathMap(path);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getRoadmaps(Long careerPathId) {
        careerPath(careerPathId);
        return roadmapRepository.findByCareerPathId(careerPathId).stream()
                .map(this::roadmapMap).toList();
    }

    @Transactional
    public Map<String, Object> createRoadmap(Long careerPathId, Map<String, Object> request) {
        CareerPath path = careerPath(careerPathId);
        String name = required((String) request.get("name"), "Roadmap name");
        Integer version = integer(request.get("version"), 1);
        if (version < 1) throw badRequest("Version must be at least 1");
        if (roadmapRepository.findByCareerPathIdAndVersion(careerPathId, version).isPresent()) {
            throw badRequest("This roadmap version already exists");
        }
        Roadmap roadmap = new Roadmap();
        roadmap.setCareerPath(path);
        roadmap.setName(name);
        roadmap.setDescription((String) request.get("description"));
        roadmap.setVersion(version);
        roadmap.setActive(true);
        return roadmapMap(roadmapRepository.save(roadmap));
    }

    @Transactional
    public Map<String, Object> updateRoadmap(Long id, Map<String, Object> request) {
        Roadmap roadmap = roadmap(id);
        if (request.containsKey("name")) {
            roadmap.setName(required((String) request.get("name"), "Roadmap name"));
        }
        if (request.containsKey("description")) {
            roadmap.setDescription((String) request.get("description"));
        }
        if (request.containsKey("version")) {
            Integer version = integer(request.get("version"), roadmap.getVersion());
            if (version < 1) throw badRequest("Version must be at least 1");
            roadmapRepository.findByCareerPathIdAndVersion(roadmap.getCareerPath().getId(), version)
                    .ifPresent(existing -> {
                        if (!existing.getId().equals(id)) throw badRequest("This roadmap version already exists");
                    });
            roadmap.setVersion(version);
        }
        return roadmapMap(roadmap);
    }

    @Transactional
    public Map<String, Object> setRoadmapStatus(Long id, boolean active) {
        Roadmap roadmap = roadmap(id);
        roadmap.setActive(active);
        return roadmapMap(roadmap);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getRoadmapSkills(Long roadmapId) {
        roadmap(roadmapId);
        return roadmapSkillRepository.findByRoadmapIdOrderBySequenceOrder(roadmapId)
                .stream().map(this::roadmapSkillMap).toList();
    }

    @Transactional
    public Map<String, Object> addSkill(Long roadmapId, Long skillId, Integer sequence, boolean core) {
        Roadmap roadmap = roadmap(roadmapId);
        Skill skill = skill(skillId);
        if (roadmapSkillRepository.findByRoadmapIdAndSkillId(roadmapId, skillId).isPresent()) {
            throw badRequest("Skill is already assigned to this roadmap");
        }
        RoadmapSkill item = new RoadmapSkill();
        item.setRoadmap(roadmap);
        item.setSkill(skill);
        item.setSequenceOrder(sequence == null ? nextSequence(roadmapId) : sequence);
        item.setCore(core);
        return roadmapSkillMap(roadmapSkillRepository.save(item));
    }

    @Transactional
    public void removeSkill(Long roadmapId, Long skillId) {
        RoadmapSkill item = roadmapSkillRepository.findByRoadmapIdAndSkillId(roadmapId, skillId)
                .orElseThrow(() -> notFound("Roadmap skill not found"));
        roadmapSkillRepository.delete(item);
    }

    @Transactional
    public List<Map<String, Object>> reorderSkills(Long roadmapId, List<Map<String, Object>> items) {
        roadmap(roadmapId);

        if (items == null || items.isEmpty()) {
            throw badRequest("At least one roadmap skill is required");
        }

        Set<Long> seenSkillIds = new HashSet<>();
        Set<Integer> seenSequences = new HashSet<>();
        List<RoadmapSkill> rows = new ArrayList<>();
        List<Integer> sequences = new ArrayList<>();

        for (Map<String, Object> item : items) {
            if (item == null || item.get("skillId") == null || item.get("sequenceOrder") == null) {
                throw badRequest("Each item must contain skillId and sequenceOrder");
            }

            Long skillId;
            Integer sequence;

            try {
                skillId = Long.valueOf(item.get("skillId").toString());
                sequence = Integer.valueOf(item.get("sequenceOrder").toString());
            } catch (NumberFormatException ex) {
                throw badRequest("Skill IDs and sequence orders must be valid integers");
            }

            if (skillId < 1) {
                throw badRequest("Skill ID must be greater than 0");
            }
            if (sequence < 1) {
                throw badRequest("Sequence order must be at least 1");
            }
            if (!seenSkillIds.add(skillId)) {
                throw badRequest("Duplicate skill ID: " + skillId);
            }
            if (!seenSequences.add(sequence)) {
                throw badRequest("Duplicate sequence order: " + sequence);
            }

            RoadmapSkill row = roadmapSkillRepository.findByRoadmapIdAndSkillId(roadmapId, skillId)
                    .orElseThrow(() -> notFound("Skill is not assigned to this roadmap: " + skillId));

            rows.add(row);
            sequences.add(sequence);
        }

        for (int i = 0; i < rows.size(); i++) {
            rows.get(i).setSequenceOrder(sequences.get(i));
        }

        return getRoadmapSkills(roadmapId);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getPrerequisites(Long skillId) {
        skill(skillId);
        return prerequisiteRepository.findBySkillId(skillId).stream().map(p -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", p.getId());
            m.put("skillId", p.getSkill().getId());
            m.put("prerequisiteSkillId", p.getPrerequisiteSkill().getId());
            m.put("prerequisiteSkillName", p.getPrerequisiteSkill().getName());
            return m;
        }).toList();
    }

    @Transactional
    public Map<String, Object> addPrerequisite(Long skillId, Long prerequisiteSkillId) {
        Skill target = skill(skillId);
        Skill prerequisite = skill(prerequisiteSkillId);
        if (skillId.equals(prerequisiteSkillId)) throw badRequest("A skill cannot depend on itself");
        if (reaches(prerequisiteSkillId, skillId, new HashSet<>())) {
            throw badRequest("This prerequisite would create a dependency cycle");
        }
        boolean exists = prerequisiteRepository.findBySkillId(skillId).stream()
                .anyMatch(p -> p.getPrerequisiteSkill().getId().equals(prerequisiteSkillId));
        if (exists) throw badRequest("Prerequisite already exists");
        SkillPrerequisite row = new SkillPrerequisite();
        row.setSkill(target);
        row.setPrerequisiteSkill(prerequisite);
        row = prerequisiteRepository.save(row);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", row.getId());
        result.put("skillId", skillId);
        result.put("prerequisiteSkillId", prerequisiteSkillId);
        result.put("prerequisiteSkillName", prerequisite.getName());
        return result;
    }

    @Transactional
    public void removePrerequisite(Long id) {
        if (!prerequisiteRepository.existsById(id)) throw notFound("Prerequisite not found");
        prerequisiteRepository.deleteById(id);
    }

    private boolean reaches(Long current, Long target, Set<Long> visited) {
        if (current.equals(target)) return true;
        if (!visited.add(current)) return false;
        return prerequisiteRepository.findBySkillId(current).stream()
                .anyMatch(p -> reaches(p.getPrerequisiteSkill().getId(), target, visited));
    }

    private int nextSequence(Long roadmapId) {
        return roadmapSkillRepository.findByRoadmapIdOrderBySequenceOrder(roadmapId)
                .stream().mapToInt(RoadmapSkill::getSequenceOrder).max().orElse(0) + 1;
    }

    private Map<String, Object> careerPathMap(CareerPath p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", p.getId()); m.put("name", p.getName());
        m.put("description", p.getDescription()); m.put("active", p.isActive());
        return m;
    }

    private Map<String, Object> roadmapMap(Roadmap r) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", r.getId()); m.put("careerPathId", r.getCareerPath().getId());
        m.put("name", r.getName()); m.put("description", r.getDescription());
        m.put("version", r.getVersion()); m.put("active", r.isActive());
        return m;
    }

    private Map<String, Object> roadmapSkillMap(RoadmapSkill r) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("skillId", r.getSkill().getId()); m.put("name", r.getSkill().getName());
        m.put("category", r.getSkill().getCategory());
        m.put("description", r.getSkill().getDescription());
        m.put("sequenceOrder", r.getSequenceOrder()); m.put("core", r.isCore());
        return m;
    }

    private CareerPath careerPath(Long id) {
        return careerPathRepository.findById(id).orElseThrow(() -> notFound("Career path not found"));
    }
    private Roadmap roadmap(Long id) {
        return roadmapRepository.findById(id).orElseThrow(() -> notFound("Roadmap not found"));
    }
    private Skill skill(Long id) {
        return skillRepository.findById(id).orElseThrow(() -> notFound("Skill not found"));
    }
    private String required(String value, String field) {
        if (value == null || value.isBlank()) throw badRequest(field + " is required");
        return value.trim();
    }
    private Integer integer(Object value, Integer fallback) {
        return value == null ? fallback : Integer.valueOf(value.toString());
    }
    private ResponseStatusException notFound(String message) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, message);
    }
    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}