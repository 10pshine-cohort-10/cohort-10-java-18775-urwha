package com.tenpearls.contactmanagement.contact.controller;

import com.tenpearls.contactmanagement.common.response.PageResponse;
import com.tenpearls.contactmanagement.config.OpenApiConfig;
import com.tenpearls.contactmanagement.contact.dto.ContactRequest;
import com.tenpearls.contactmanagement.contact.dto.ContactResponse;
import com.tenpearls.contactmanagement.contact.service.ContactService;
import com.tenpearls.contactmanagement.security.CurrentUserId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Contacts")
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
@RestController
@RequestMapping(value = "/api/contacts", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class ContactController {

    private final ContactService contactService;

    @Operation(summary = "List your contacts",
            description = "search matches first name, last name, any email or any phone number (case-insensitive)."
                    + " sort accepts firstName, lastName, createdAt or updatedAt, e.g. sort=lastName,desc.")
    @GetMapping
    public PageResponse<ContactResponse> list(@CurrentUserId Long userId,
                                              @RequestParam(required = false) @Size(max = 100) String search,
                                              @ParameterObject @PageableDefault(size = 20, sort = "firstName")
                                              Pageable pageable) {
        return contactService.list(userId, search, pageable);
    }

    @Operation(summary = "Create a contact")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ContactResponse create(@CurrentUserId Long userId, @Valid @RequestBody ContactRequest request) {
        return contactService.create(userId, request);
    }

    @Operation(summary = "Get one of your contacts")
    @GetMapping("/{id}")
    public ContactResponse get(@CurrentUserId Long userId, @PathVariable Long id) {
        return contactService.get(userId, id);
    }

    @Operation(summary = "Replace a contact, including its emails and phones")
    @PutMapping("/{id}")
    public ContactResponse update(@CurrentUserId Long userId, @PathVariable Long id,
                                  @Valid @RequestBody ContactRequest request) {
        return contactService.update(userId, id, request);
    }

    @Operation(summary = "Delete a contact")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@CurrentUserId Long userId, @PathVariable Long id) {
        contactService.delete(userId, id);
    }
}
