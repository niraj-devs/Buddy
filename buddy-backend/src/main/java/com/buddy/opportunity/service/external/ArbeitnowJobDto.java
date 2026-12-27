package com.buddy.opportunity.service.external;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public class ArbeitnowJobDto {
    private String slug;
    private String companyName;
    private String title;
    private String description;
    private Boolean remote;
    private String url;
    private List<String> tags;

    @JsonProperty("job_types")
    private List<String> jobTypes;

    private String location;

    @JsonProperty("created_at")
    private String createdAt;

    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }

    @JsonProperty("company_name")
    public String getCompanyName() { return companyName; }
    @JsonProperty("company_name")
    public void setCompanyName(String companyName) { this.companyName = companyName; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Boolean getRemote() { return remote; }
    public void setRemote(Boolean remote) { this.remote = remote; }

    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }

    public List<String> getTags() { return tags; }
    public void setTags(List<String> tags) { this.tags = tags; }

    public List<String> getJobTypes() { return jobTypes; }
    public void setJobTypes(List<String> jobTypes) { this.jobTypes = jobTypes; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
}