package com.trendvex.backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ContactEnquiryRequest {

    @NotBlank(message = "Full name is required.")
    @Size(max = 150, message = "Name must be at most 150 characters.")
    private String name;

    @NotBlank(message = "Email address is required.")
    @Email(message = "Please enter a valid email address.")
    @Size(max = 200, message = "Email must be at most 200 characters.")
    private String email;

    @Size(max = 150, message = "Company or brand must be at most 150 characters.")
    private String company;

    @Size(max = 200, message = "Subject must be at most 200 characters.")
    private String subject;

    // Legacy compatibility alias for older callers
    @Size(max = 150, message = "Service selection is too long.")
    private String service;

    @NotBlank(message = "Message is required.")
    @Size(min = 10, max = 3000, message = "Message must be between 10 and 3000 characters.")
    private String message;

    // Anti-spam honeypot field — must stay empty
    private String website;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getCompany() { return company; }
    public void setCompany(String company) { this.company = company; }

    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }

    public String getService() { return service; }
    public void setService(String service) { this.service = service; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public String getWebsite() { return website; }
    public void setWebsite(String website) { this.website = website; }

    public String resolveSubject() {
        if (subject != null && !subject.isBlank()) return subject.trim();
        if (service != null && !service.isBlank()) return service.trim();
        return "";
    }
}
