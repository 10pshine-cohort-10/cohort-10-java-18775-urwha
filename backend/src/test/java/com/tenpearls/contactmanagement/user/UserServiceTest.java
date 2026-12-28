package com.tenpearls.contactmanagement.user;

import com.tenpearls.contactmanagement.common.exception.BadRequestException;
import com.tenpearls.contactmanagement.common.exception.ResourceNotFoundException;
import com.tenpearls.contactmanagement.user.dto.ChangePasswordRequest;
import com.tenpearls.contactmanagement.user.entity.User;
import com.tenpearls.contactmanagement.user.repository.UserRepository;
import com.tenpearls.contactmanagement.user.service.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    @Test
    void changePasswordStoresNewHash() {
        User user = new User("Urwha", "Nisar", "urwha@example.com", null, "old-hash");
        when(userRepository.findLockedById(1L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("oldPass1", "old-hash")).thenReturn(true);
        when(passwordEncoder.encode("newPass1")).thenReturn("new-hash");

        userService.changePassword(1L, new ChangePasswordRequest("oldPass1", "newPass1"));

        assertThat(user.getPasswordHash()).isEqualTo("new-hash");
    }

    @Test
    void wrongCurrentPasswordIsRejected() {
        User user = new User("Urwha", "Nisar", "urwha@example.com", null, "old-hash");
        when(userRepository.findLockedById(1L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrongPass1", "old-hash")).thenReturn(false);

        assertThatThrownBy(() -> userService.changePassword(1L, new ChangePasswordRequest("wrongPass1", "newPass1")))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Current password is incorrect");
        assertThat(user.getPasswordHash()).isEqualTo("old-hash");
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void newPasswordSameAsCurrentIsRejected() {
        User user = new User("Urwha", "Nisar", "urwha@example.com", null, "old-hash");
        when(userRepository.findLockedById(1L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("samePass1", "old-hash")).thenReturn(true);

        assertThatThrownBy(() -> userService.changePassword(1L, new ChangePasswordRequest("samePass1", "samePass1")))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("New password must be different from the current password");
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void unknownUserIsNotFound() {
        when(userRepository.findLockedById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.changePassword(99L, new ChangePasswordRequest("oldPass1", "newPass1")))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("User with id 99 not found");
    }
}
