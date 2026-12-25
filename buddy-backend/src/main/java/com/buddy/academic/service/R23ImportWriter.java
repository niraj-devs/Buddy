package com.buddy.academic.service;

import com.buddy.academic.entity.*;
import com.buddy.academic.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.*;

@Service
public class R23ImportWriter {
    private final ObjectMapper mapper;
    private final R23ImportService preview;
    private final CollegeRepository colleges;
    private final BranchRepository branches;
    private final SemesterRepository semesters;
    private final SubjectRepository subjects;
    private final UnitRepository units;
    private final TopicRepository topics;
    private final LabExperimentRepository experiments;

    public R23ImportWriter(ObjectMapper mapper, R23ImportService preview,
            CollegeRepository colleges, BranchRepository branches,
            SemesterRepository semesters, SubjectRepository subjects,
            UnitRepository units, TopicRepository topics,
            LabExperimentRepository experiments) {
        this.mapper = mapper;
        this.preview = preview;
        this.colleges = colleges;
        this.branches = branches;
        this.semesters = semesters;
        this.subjects = subjects;
        this.units = units;
        this.topics = topics;
        this.experiments = experiments;
    }

    @Transactional
    public Map<String,Object> importR23(Long collegeId, MultipartFile file) {
        var report = preview.preview(collegeId, file);
        if (!report.importReady())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Import blocked: preview contains validation errors.");

        try {
            JsonNode root = mapper.readTree(file.getBytes());
            College college = colleges.findById(collegeId).orElseThrow();
            Map<String,Integer> generated = new HashMap<>();
            int branchCount=0, subjectCount=0, unitCount=0,
                    topicCount=0, experimentCount=0;

            for (JsonNode program : root.path("programs")) {
                for (JsonNode b : program.path("branches")) {
                    String branchCode=b.path("branchCode").asText().trim();
                    Branch branch=branches.findByCollegeIdAndCode(collegeId,branchCode)
                            .orElseGet(Branch::new);
                    branch.setCollege(college);
                    branch.setCode(branchCode);
                    branch.setName(b.path("branchName").asText().trim());
                    branch=branches.save(branch);
                    branchCount++;

                    for (JsonNode sem : b.path("semesters")) {
                        short semNo=(short)sem.path("semesterNumber").asInt();
                        Semester semester=semesters.findByBranchIdAndSemesterNumber(
                                branch.getId(),semNo).orElseGet(Semester::new);
                        semester.setBranch(branch);
                        semester.setSemesterNumber(semNo);
                        semester=semesters.save(semester);

                        for (JsonNode s : sem.path("subjects")) {
                            String sourceCode=s.path("subjectCode").asText("").trim();
                            String type=s.path("subjectType").asText("");
                            boolean generatedCode=sourceCode.isBlank();
                            String code=sourceCode;
                            if(generatedCode) {
                                String key=branchCode+"-S"+semNo;
                                int n=generated.merge(key,1,Integer::sum);
                                code=String.format("R23-%s-S%d-INT-%02d",branchCode,semNo,n);
                            }

                            Subject subject=subjects.findBySemesterIdAndCode(
                                    semester.getId(),code).orElseGet(Subject::new);
                            subject.setSemester(semester);
                            subject.setCode(code);
                            subject.setName(s.path("subjectName").asText());
                            subject.setCredits(s.path("credits").isNumber()
                                    ? new BigDecimal(s.path("credits").asText())
                                    : BigDecimal.ZERO);
                            subject.setRegulation("R23");
                            subject.setCategory(s.path("category").asText(null));
                            subject.setSubjectType(type);
                            subject.setElectiveGroup(s.path("electiveGroup").asText(null));
                            subject.setElectiveAlternative(
                                    s.path("electiveAlternative").asText(null));
                            subject.setVerificationStatus(
                                    s.path("verificationStatus").asText(null));
                            JsonNode src=s.path("source");
                            subject.setSourceFilename(src.path("filename").asText(null));
                            subject.setCourseStructurePage(
                                    src.path("courseStructurePage").isNumber()
                                            ? src.path("courseStructurePage").asInt() : null);
                            subject.setDetailedSyllabusPage(
                                    src.path("detailedSyllabusPage").isNumber()
                                            ? src.path("detailedSyllabusPage").asInt() : null);
                            subject.setSourceSubjectCode(
                                    generatedCode ? null : sourceCode);
                            subject.setCodeGenerated(generatedCode);
                            subject=subjects.save(subject);
                            subjectCount++;

                            for(JsonNode u : s.path("units")) {
                                short unitNo=(short)u.path("unitNumber").asInt();
                                Unit unit=units.findBySubjectIdAndUnitNumber(
                                        subject.getId(),unitNo).orElseGet(Unit::new);
                                unit.setSubject(subject);
                                unit.setUnitNumber(unitNo);
                                unit.setTitle(u.path("unitTitle").asText());
                                unit=units.save(unit);
                                unitCount++;

                                int sequence=0;
                                for(JsonNode t : u.path("topics")) {
                                    sequence++;
                                    final short topicSequence = (short) sequence;
                                    var existing=topics.findByUnitIdOrderBySequenceNumber(
                                            unit.getId());
                                    Topic topic=existing.stream()
                                            .filter(x -> x.getSequenceNumber()==topicSequence)
                                            .findFirst().orElseGet(Topic::new);
                                    topic.setUnit(unit);
                                    topic.setSequenceNumber(topicSequence);
                                    topic.setTitle(t.asText());
                                    topics.save(topic);
                                    topicCount++;
                                }
                            }

                            int expNo=0;
                            for(JsonNode e : s.path("experiments")) {
                                expNo++;
                                final short number=(short)expNo;
                                LabExperiment experiment=experiments
                                        .findBySubjectIdOrderByExperimentNumber(subject.getId())
                                        .stream()
                                        .filter(x -> x.getExperimentNumber()==number)
                                        .findFirst().orElseGet(LabExperiment::new);
                                experiment.setSubject(subject);
                                experiment.setExperimentNumber(number);
                                experiment.setTitle(e.asText());
                                experiments.save(experiment);
                                experimentCount++;
                            }
                        }
                    }
                }
            }
            return Map.of("status","success","branches",branchCount,
                    "subjects",subjectCount,"units",unitCount,
                    "topics",topicCount,"experiments",experimentCount);
        } catch (ResponseStatusException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new IllegalStateException("R23 import failed; transaction rolled back.",ex);
        }
    }
}

