package com.buddy.academic.service;

import com.buddy.academic.dto.r23.R23PreviewResponse;
import com.buddy.academic.entity.Branch;
import com.buddy.academic.entity.College;
import com.buddy.academic.entity.Semester;
import com.buddy.academic.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.*;

@Service
public class R23ImportService {

    private final ObjectMapper mapper;
    private final CollegeRepository colleges;
    private final BranchRepository branches;
    private final SemesterRepository semesters;
    private final SubjectRepository subjects;

    public R23ImportService(
            ObjectMapper mapper,
            CollegeRepository colleges,
            BranchRepository branches,
            SemesterRepository semesters,
            SubjectRepository subjects) {
        this.mapper = mapper;
        this.colleges = colleges;
        this.branches = branches;
        this.semesters = semesters;
        this.subjects = subjects;
    }

    public R23PreviewResponse preview(Long collegeId, MultipartFile file) {
        if (file == null || file.isEmpty())
            throw new IllegalArgumentException("Upload a JSON file.");

        if (file.getSize() > 5 * 1024 * 1024)
            throw new IllegalArgumentException("File exceeds the 5 MB limit.");

        College college = colleges.findById(collegeId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "College not found."));

        final JsonNode root;
        try {
            root = mapper.readTree(file.getBytes());
        } catch (Exception ex) {
            throw new IllegalArgumentException("Invalid JSON file.");
        }

        List<String> errors = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        List<String> generatedCodes = new ArrayList<>();
        List<R23PreviewResponse.BranchSummary> summaries = new ArrayList<>();

        if (!"R23".equalsIgnoreCase(root.path("regulation").asText()))
            errors.add("Dataset regulation must be R23.");

        JsonNode programs = root.path("programs");
        if (!programs.isArray())
            throw new IllegalArgumentException("Missing programs array.");

        Set<String> branchKeys = new HashSet<>();
        Set<String> subjectKeys = new HashSet<>();
        Map<String, Integer> generatedCounters = new HashMap<>();

        int branchCount = 0, semesterCount = 0, subjectCount = 0;
        int unitCount = 0, topicCount = 0, experimentCount = 0;
        int existingBranches = 0, existingSubjects = 0;

        for (JsonNode program : programs) {
            JsonNode branchArray = program.path("branches");

            if (!branchArray.isArray()) {
                errors.add("Program has no valid branches array.");
                continue;
            }

            for (JsonNode branchNode : branchArray) {
                String branchCode = branchNode.path("branchCode").asText("").trim();
                String branchName = branchNode.path("branchName").asText("").trim();

                if (branchCode.isBlank() || branchName.isBlank()) {
                    errors.add("Branch code or name is missing.");
                    continue;
                }

                if (!branchKeys.add(branchCode)) {
                    errors.add("Duplicate branch code: " + branchCode);
                    continue;
                }

                branchCount++;

                Optional<Branch> existingBranch =
                        branches.findByCollegeIdAndCode(collegeId, branchCode);

                Branch dbBranch = existingBranch.orElse(null);
                if (dbBranch != null) existingBranches++;

                int branchSemesters = 0, branchSubjects = 0;
                int branchUnits = 0, branchTopics = 0, branchExperiments = 0;

                JsonNode semesterArray = branchNode.path("semesters");
                if (!semesterArray.isArray()) {
                    errors.add(branchCode + ": missing semesters array.");
                    continue;
                }

                Set<Integer> semesterKeys = new HashSet<>();

                for (JsonNode semesterNode : semesterArray) {
                    int semesterNumber = semesterNode.path("semesterNumber").asInt(-1);

                    if (semesterNumber < 1 || semesterNumber > 8) {
                        errors.add(branchCode + ": invalid semester number.");
                        continue;
                    }

                    if (!semesterKeys.add(semesterNumber)) {
                        errors.add(branchCode + ": duplicate semester " + semesterNumber);
                        continue;
                    }

                    semesterCount++;
                    branchSemesters++;

                    Semester dbSemester = dbBranch == null ? null :
                            semesters.findByBranchIdAndSemesterNumber(
                                    dbBranch.getId(), (short) semesterNumber
                            ).orElse(null);

                    JsonNode subjectArray = semesterNode.path("subjects");
                    if (!subjectArray.isArray()) {
                        errors.add(branchCode + " semester " + semesterNumber
                                + ": missing subjects array.");
                        continue;
                    }

                    for (JsonNode subjectNode : subjectArray) {
                        subjectCount++;
                        branchSubjects++;

                        String code = subjectNode.path("subjectCode").asText("").trim();
                        String type = subjectNode.path("subjectType").asText("").trim();

                        if (code.isBlank()) {
                            if (!"INTERNSHIP".equalsIgnoreCase(type)) {
                                errors.add(branchCode + " semester " + semesterNumber
                                        + ": missing subject code.");
                                continue;
                            }

                            String counterKey = branchCode + "-S" + semesterNumber;
                            int sequence = generatedCounters.merge(counterKey, 1, Integer::sum);
                            code = String.format(
                                    "R23-%s-S%d-INT-%02d",
                                    branchCode, semesterNumber, sequence
                            );
                            generatedCodes.add(code);
                        }

                        String subjectKey = branchCode + ":" + semesterNumber + ":" + code;
                        if (!subjectKeys.add(subjectKey)) {
                            errors.add("Duplicate subject code: " + subjectKey);
                        } else if (dbSemester != null &&
                                subjects.findBySemesterIdAndCode(
                                        dbSemester.getId(), code).isPresent()) {
                            existingSubjects++;
                        }

                        if (subjectNode.path("category").asText("").isBlank())
                            warnings.add(branchCode + " " + code + ": category is missing.");

                        JsonNode units = subjectNode.path("units");
                        if (!units.isArray()) {
                            errors.add(branchCode + " " + code + ": invalid units array.");
                        } else {
                            Set<Integer> unitNumbers = new HashSet<>();

                            for (JsonNode unit : units) {
                                unitCount++;
                                branchUnits++;

                                int number = unit.path("unitNumber").asInt(-1);
                                if (number < 1 || number > Short.MAX_VALUE ||
                                        !unitNumbers.add(number))
                                    errors.add(branchCode + " " + code
                                            + ": invalid or duplicate unit number.");

                                JsonNode topics = unit.path("topics");
                                if (!topics.isArray()) {
                                    errors.add(branchCode + " " + code
                                            + ": invalid topics array.");
                                } else {
                                    for (JsonNode topic : topics) {
                                        topicCount++;
                                        branchTopics++;
                                        if (!topic.isTextual() || topic.asText().isBlank())
                                            errors.add(branchCode + " " + code
                                                    + ": empty or invalid topic.");
                                    }
                                }
                            }
                        }

                        JsonNode experiments = subjectNode.path("experiments");
                        if (experiments.isArray()) {
                            for (JsonNode experiment : experiments) {
                                experimentCount++;
                                branchExperiments++;
                                if (!experiment.isTextual() ||
                                        experiment.asText().isBlank())
                                    errors.add(branchCode + " " + code
                                            + ": empty or invalid experiment.");
                            }
                        }
                    }
                }

                summaries.add(new R23PreviewResponse.BranchSummary(
                        branchCode, branchName, branchSemesters,
                        branchSubjects, branchUnits, branchTopics,
                        branchExperiments
                ));
            }
        }

        checkCount("branches", branchCount, 6, errors);
        checkCount("semesters", semesterCount, 18, errors);
        checkCount("subjects", subjectCount, 189, errors);
        checkCount("units", unitCount, 623, errors);
        checkCount("topics", topicCount, 1331, errors);
        checkCount("experiments", experimentCount, 889, errors);

        int newSubjects = subjectCount - existingSubjects;

        return new R23PreviewResponse(
                root.path("regulation").asText(),
                root.path("datasetVersion").asText(),
                collegeId,
                college.getName(),
                branchCount,
                semesterCount,
                subjectCount,
                unitCount,
                topicCount,
                experimentCount,
                existingBranches,
                branchCount - existingBranches,
                existingSubjects,
                newSubjects,
                summaries,
                errors,
                warnings,
                generatedCodes,
                errors.isEmpty()
        );
    }

    private void checkCount(
            String label, int actual, int expected, List<String> errors) {
        if (actual != expected)
            errors.add("Expected " + expected + " " + label
                    + " but found " + actual + ".");
    }
}
