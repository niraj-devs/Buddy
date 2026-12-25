package com.buddy.academic.dto.r23;

import java.util.List;

public record R23PreviewResponse(
    String regulation,
    String datasetVersion,
    Long collegeId,
    String collegeName,
    int branchCount,
    int semesterCount,
    int subjectCount,
    int unitCount,
    int topicCount,
    int experimentCount,
    int existingBranches,
    int newBranches,
    int existingSubjects,
    int newSubjects,
    List<BranchSummary> branches,
    List<String> errors,
    List<String> warnings,
    List<String> generatedCodes,
    boolean importReady
) {
    public record BranchSummary(
        String branchCode,
        String branchName,
        int semesterCount,
        int subjectCount,
        int unitCount,
        int topicCount,
        int experimentCount
    ) {}
}
