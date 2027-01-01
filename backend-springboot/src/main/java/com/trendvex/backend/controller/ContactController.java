package com.trendvex.backend.controller;

import com.trendvex.backend.dto.ContactEnquiryRequest;
import com.trendvex.backend.service.ContactService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class ContactController {

    private final ContactService contactService;

    public ContactController(ContactService contactService) {
        this.contactService = contactService;
    }

    @PostMapping("/contact")
    public ResponseEntity<Map<String, Object>> submitContact(
            @Valid @RequestBody ContactEnquiryRequest request,
            HttpServletRequest httpRequest
    ) {
        Map<String, Object> result = contactService.submitEnquiry(request, httpRequest.getRemoteAddr());
        boolean accepted = Boolean.TRUE.equals(result.get("email_accepted"))
                || Boolean.TRUE.equals(result.get("email_delivered"));
        // 200 OK when relay/provider accepted or delivered; 202 Accepted when persisted in DB pending config/retry
        return ResponseEntity.status(accepted ? HttpStatus.OK : HttpStatus.ACCEPTED).body(result);
    }
}
