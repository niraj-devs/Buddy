package com.buddy.opportunity.service.external;

/**
 * Wrapper for Remotive API response body.
 * The official Remotive API returns a JSON object with the following structure:
 * <pre>
 * {
 *   "0-legal-notice": "...",
 *   "job-count": 1,
 *   "jobs": [...]
 * }
 * </pre>
 * Jackson deserialization is handled by Spring's configured MessageConverter,
 * not by manual ObjectMapper instantiation in the DTO.
 */
public class RemotiveResponseDto {

    @com.fasterxml.jackson.annotation.JsonProperty("0-legal-notice")
    private String legalNotice;

    @com.fasterxml.jackson.annotation.JsonProperty("job-count")
    private Integer jobCount;

    private java.util.List<RemotiveJobDto> jobs;

    /**
     * Default constructor.
     */
    public RemotiveResponseDto() {
        // Preserve null when the API omits the jobs field.
    }

    /**
     * Constructor with jobs list.
     *
     * @param jobs the list of jobs
     */
    public RemotiveResponseDto(java.util.List<RemotiveJobDto> jobs) {
        this.jobs = jobs;
    }

    /**
     * Gets the legal notice.
     *
     * @return the legal notice, or null if not present
     */
    public String getLegalNotice() {
        return legalNotice;
    }

    /**
     * Sets the legal notice.
     *
     * @param legalNotice the legal notice to set
     */
    public void setLegalNotice(String legalNotice) {
        this.legalNotice = legalNotice;
    }

    /**
     * Gets the job count.
     *
     * @return the job count, or null if not present
     */
    public Integer getJobCount() {
        return jobCount;
    }

    /**
     * Sets the job count.
     *
     * @param jobCount the job count to set
     */
    public void setJobCount(Integer jobCount) {
        this.jobCount = jobCount;
    }

    /**
     * Gets the jobs list.
     *
     * @return the jobs list, or an empty list if null
     */
    public java.util.List<RemotiveJobDto> getJobs() {
        return jobs != null ? jobs : java.util.Collections.emptyList();
    }

    /**
     * Sets the jobs list.
     *
     * @param jobs the jobs list to set
     */
    public void setJobs(java.util.List<RemotiveJobDto> jobs) {
        this.jobs = jobs;
    }

    /**
     * Checks if the jobs list is empty.
     *
     * @return true if the jobs list is empty, false otherwise
     */
    public boolean hasJobs() {
        return jobs != null;
    }

    public boolean isEmpty() {
        return getJobs().isEmpty();
    }
}