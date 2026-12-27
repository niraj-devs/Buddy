package com.buddy.opportunity.service.external;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.Collections;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public class ArbeitnowResponseDto {

    private List<ArbeitnowJobDto> data;
    private Links links;

    public List<ArbeitnowJobDto> getData() {
        return data != null ? data : Collections.emptyList();
    }

    public void setData(List<ArbeitnowJobDto> data) {
        this.data = data;
    }

    public boolean hasData() {
        return data != null;
    }

    public Links getLinks() {
        return links;
    }

    public void setLinks(Links links) {
        this.links = links;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Links {
        private String next;

        public String getNext() { return next; }
        public void setNext(String next) { this.next = next; }
    }
}