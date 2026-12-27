package com.buddy.opportunity.service.external;

import jakarta.validation.constraints.*;
import java.time.LocalDateTime;

/**
 * Remotive API response DTO for a single job listing.
 * Uses only the fields documented in the official Remotive API schema.
 * Do not add fields named remote, apply_url, date, or tags.
 * publication_date is supplied as a timestamp (e.g., 2020-02-15T10:23:26).
 */
public class RemotiveJobDto {

    @NotBlank(message = "Remotive job ID must not be blank")
    @Size(max = 100, message = "Remotive job ID must not exceed 100 characters")
    private String id;

    @NotBlank(message = "Remotive job URL must not be blank")
    private String url;

    @Size(max = 200, message = "Job title must not exceed 200 characters")
    @NotBlank(message = "Job title must not be blank")
    private String title;

    @Size(max = 200, message = "Company name must not exceed 200 characters")
    @NotBlank(message = "Company name must not be blank")
    private String company_name;

    private String category;

    @Size(max = 30, message = "Job type must not exceed 30 characters")
    private String job_type;

    private LocalDateTime publication_date;

    @Size(max = 200, message = "Location must not exceed 200 characters")
    private String candidate_required_location;

    private String salary;

    // Description stored in TEXT column — no arbitrary length limit
    private String description;

    // Default constructor for deserialization
    public RemotiveJobDto() {}

    // Getters and setters for Jackson/Orm mapping
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getCompany_name() { return company_name; }
    public void setCompany_name(String company_name) { this.company_name = company_name; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getJob_type() { return job_type; }
    public void setJob_type(String job_type) { this.job_type = job_type; }

    public LocalDateTime getPublication_date() { return publication_date; }
    public void setPublication_date(LocalDateTime publication_date) { this.publication_date = publication_date; }

    public String getCandidate_required_location() { return candidate_required_location; }
    public void setCandidate_required_location(String candidate_required_location) { this.candidate_required_location = candidate_required_location; }

    public String getSalary() { return salary; }
    public void setSalary(String salary) { this.salary = salary; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}