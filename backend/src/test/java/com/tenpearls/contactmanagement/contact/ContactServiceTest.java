package com.tenpearls.contactmanagement.contact;

import com.tenpearls.contactmanagement.common.exception.BadRequestException;
import com.tenpearls.contactmanagement.common.exception.ResourceNotFoundException;
import com.tenpearls.contactmanagement.common.response.PageResponse;
import com.tenpearls.contactmanagement.contact.dto.ContactRequest;
import com.tenpearls.contactmanagement.contact.dto.ContactResponse;
import com.tenpearls.contactmanagement.contact.dto.LabeledEmail;
import com.tenpearls.contactmanagement.contact.dto.LabeledPhone;
import com.tenpearls.contactmanagement.contact.entity.Contact;
import com.tenpearls.contactmanagement.contact.entity.ContactLabel;
import com.tenpearls.contactmanagement.contact.entity.EmailAddress;
import com.tenpearls.contactmanagement.contact.repository.ContactRepository;
import com.tenpearls.contactmanagement.contact.service.ContactService;
import com.tenpearls.contactmanagement.user.entity.User;
import com.tenpearls.contactmanagement.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ContactServiceTest {

    private static final User OWNER = new User("Owner", "One", "owner@example.com", null, "hash");

    @Mock
    private ContactRepository contactRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ContactService contactService;

    @Test
    void createSavesContactWithEmailsAndPhones() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(OWNER));
        when(contactRepository.save(any())).then(returnsFirstArg());
        ContactRequest request = new ContactRequest(" Ahmed ", " ", null, "met at work",
                List.of(new LabeledEmail(" ahmed@work.com ", ContactLabel.WORK)),
                List.of(new LabeledPhone("+923001234567", ContactLabel.HOME)));

        ContactResponse response = contactService.create(1L, request);

        assertThat(response.firstName()).isEqualTo("Ahmed");
        assertThat(response.lastName()).isNull();
        assertThat(response.notes()).isEqualTo("met at work");
        assertThat(response.emails()).containsExactly(new LabeledEmail("ahmed@work.com", ContactLabel.WORK));
        assertThat(response.phones()).containsExactly(new LabeledPhone("+923001234567", ContactLabel.HOME));
    }

    @Test
    void createForUnknownUserIsNotFound() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> contactService.create(99L, new ContactRequest("A", null, null, null, null, null)))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("User with id 99 not found");
        verify(contactRepository, never()).save(any());
    }

    @Test
    void updateReplacesFieldsAndEmails() {
        Contact contact = new Contact(OWNER, "Old", "Name");
        contact.setAddress("Old address");
        contact.addEmail(new EmailAddress("old@example.com", ContactLabel.HOME));
        when(contactRepository.findLockedByIdAndOwnerId(5L, 1L)).thenReturn(Optional.of(contact));

        ContactResponse response = contactService.update(1L, 5L, new ContactRequest("New", null, null, null,
                List.of(new LabeledEmail("new@example.com", ContactLabel.WORK)), null));

        assertThat(response.firstName()).isEqualTo("New");
        assertThat(response.lastName()).isNull();
        assertThat(response.address()).isNull();
        assertThat(response.emails()).containsExactly(new LabeledEmail("new@example.com", ContactLabel.WORK));
        assertThat(response.phones()).isEmpty();
    }

    @Test
    void contactOfAnotherUserIsNotFound() {
        when(contactRepository.findByIdAndOwnerId(5L, 2L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> contactService.get(2L, 5L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Contact with id 5 not found");
    }

    @Test
    void deleteMarksContactDeleted() {
        Contact contact = new Contact(OWNER, "Zara", null);
        when(contactRepository.findLockedByIdAndOwnerId(5L, 1L)).thenReturn(Optional.of(contact));

        contactService.delete(1L, 5L);

        assertThat(contact.isDeleted()).isTrue();
    }

    @Test
    void listAddsIdAsTieBreakerAndMapsThePage() {
        Contact contact = new Contact(OWNER, "Zara", null);
        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        when(contactRepository.findAll(ArgumentMatchers.<Specification<Contact>>any(), pageable.capture()))
                .thenAnswer(invocation -> new PageImpl<>(List.of(contact), invocation.getArgument(1), 21));

        PageResponse<ContactResponse> page = contactService.list(1L, " zara ",
                PageRequest.of(1, 10, Sort.by("lastName")));

        assertThat(pageable.getValue().getSort()).isEqualTo(Sort.by("lastName").and(Sort.by("id")));
        assertThat(page.content()).extracting(ContactResponse::firstName).containsExactly("Zara");
        assertThat(page.page()).isEqualTo(1);
        assertThat(page.size()).isEqualTo(10);
        assertThat(page.totalElements()).isEqualTo(21);
        assertThat(page.totalPages()).isEqualTo(3);
    }

    @Test
    void listRejectsSortingByOtherFields() {
        assertThatThrownBy(() -> contactService.list(1L, null, PageRequest.of(0, 20, Sort.by("owner.passwordHash"))))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Cannot sort by 'owner.passwordHash'; use firstName, lastName, createdAt or updatedAt");
        verifyNoInteractions(contactRepository);
    }

    @Test
    void listRejectsTheSameSortFieldTwice() {
        Sort twice = Sort.by("firstName").and(Sort.by(Sort.Direction.DESC, "firstName"));

        assertThatThrownBy(() -> contactService.list(1L, null, PageRequest.of(0, 20, twice)))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Cannot sort by 'firstName' more than once");
        verifyNoInteractions(contactRepository);
    }

    @Test
    void listRejectsPagesBeyondTheLargestOffset() {
        assertThatThrownBy(() -> contactService.list(1L, null, PageRequest.of(Integer.MAX_VALUE, 100)))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Page number is too large");
        verifyNoInteractions(contactRepository);
    }
}
