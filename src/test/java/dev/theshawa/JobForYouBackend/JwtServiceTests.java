package dev.theshawa.JobForYouBackend;

import dev.theshawa.JobForYouBackend.entity.UserRoleEnum;
import dev.theshawa.JobForYouBackend.service.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
public class JwtServiceTests {
    @Autowired
    private JwtService underTest;

    @Test
    void testThatItCreatesAnValidAccessToken() {
        final String testingEmail = "mrclocktd@gmail.com";
        final UserRoleEnum testingRole = UserRoleEnum.JOB_SEEKER;
        final String token = underTest.generateAccessToken(testingEmail, testingRole);
        assertThat(token).isNotNull();

        final String emailFromToken = underTest.extractEmailFromToken(token);
        final UserRoleEnum roleFromToken = underTest.extractRoleFromToken(token);

        assertThat(emailFromToken).isEqualTo(testingEmail);
        assertThat(roleFromToken).isEqualTo(testingRole);
    }

    @Test
    void testThatItCreatesAnValidRefreshToken() {
        final String testingEmail = "mrclocktd@gmail.com";
        final UserRoleEnum testingRole = UserRoleEnum.JOB_SEEKER;
        final String token = underTest.generateRefreshToken(testingEmail, testingRole);
        assertThat(token).isNotNull();

        final String emailFromToken = underTest.extractEmailFromToken(token);
        final UserRoleEnum roleFromToken = underTest.extractRoleFromToken(token);

        assertThat(emailFromToken).isEqualTo(testingEmail);
        assertThat(roleFromToken).isEqualTo(testingRole);
    }
}
