package com.tenpearls.contactmanagement.user;

import com.tenpearls.contactmanagement.config.JpaAuditingConfig;
import com.tenpearls.contactmanagement.user.entity.User;
import com.tenpearls.contactmanagement.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE) // use the MSSQL-mode H2 + Flyway
@Import(JpaAuditingConfig.class)
@ActiveProfiles("test")
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Test
    void savesUserAndFillsAuditTimestamps() {
        User saved = userRepository.saveAndFlush(user("ali@example.com", null));

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getUpdatedAt()).isNotNull();
    }

    @Test
    void findsUserByEmailPhoneOrLockedId() {
        User saved = userRepository.saveAndFlush(user("sara@example.com", "+923001234567"));

        assertThat(userRepository.findByEmail("sara@example.com")).isPresent();
        assertThat(userRepository.findByPhone("+923001234567")).isPresent();
        assertThat(userRepository.existsByEmail("nobody@example.com")).isFalse();
        assertThat(userRepository.existsByPhone("+920000000000")).isFalse();
        assertThat(userRepository.findLockedById(saved.getId())).isPresent();
    }

    @Test
    void allowsManyUsersWithoutPhoneOrWithoutEmail() {
        userRepository.saveAndFlush(user("a@example.com", null));
        userRepository.saveAndFlush(user("b@example.com", null));
        userRepository.saveAndFlush(user(null, "+923001111111"));
        userRepository.saveAndFlush(user(null, "+923002222222"));

        assertThat(userRepository.count()).isEqualTo(4);
    }

    @Test
    void rejectsDuplicateEmail() {
        userRepository.saveAndFlush(user("dup@example.com", null));

        assertThatThrownBy(() -> userRepository.saveAndFlush(user("dup@example.com", null)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void rejectsDuplicatePhone() {
        userRepository.saveAndFlush(user(null, "+923009999999"));

        assertThatThrownBy(() -> userRepository.saveAndFlush(user(null, "+923009999999")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void rejectsUserWithNeitherEmailNorPhone() {
        assertThatThrownBy(() -> userRepository.saveAndFlush(user(null, null)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private static User user(String email, String phone) {
        return new User("Test", "User", email, phone, "$2a$10$hashedPasswordPlaceholder");
    }
}
