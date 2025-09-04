package dev.theshawa.JobForYouBackend;

import dev.theshawa.JobForYouBackend.service.EmailService;
import jakarta.mail.MessagingException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
public class EmailServiceTests {
    @Autowired
    private EmailService underTest;

    @Test
    void testThatItSendsEmailSuccessfully() throws MessagingException {
        final String testingEmail = "dasungunasiri1@gmail.com";
        underTest.sendEmail(testingEmail, "TEST EMAIL", "emailService.sendEmail() works!");
    }
}
