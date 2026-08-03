package difabelzone.backend.service.impl;

import com.sendgrid.Method;
import com.sendgrid.Request;
import com.sendgrid.Response;
import com.sendgrid.SendGrid;
import com.sendgrid.helpers.mail.Mail;
import com.sendgrid.helpers.mail.objects.Content;
import com.sendgrid.helpers.mail.objects.Email;
import difabelzone.backend.service.EmailService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
public class EmailServiceImpl implements EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailServiceImpl.class);

    private final SendGrid sendGrid;
    private final String fromEmail;

    public EmailServiceImpl(@Value("${sendgrid.api-key:}") String apiKey,
                            @Value("${sendgrid.from-email:noreply@difabelzone.com}") String fromEmail) {
        this.sendGrid = apiKey != null && !apiKey.isBlank() ? new SendGrid(apiKey) : null;
        this.fromEmail = fromEmail;
    }

    @Override
    public void sendEmail(String to, String subject, String body) {
        if (sendGrid == null) {
            log.warn("SendGrid API key not configured. Skipping email to: {}", to);
            return;
        }
        try {
            Email from = new Email(fromEmail);
            Email toEmail = new Email(to);
            Content content = new Content("text/html", body);
            Mail mail = new Mail(from, subject, toEmail, content);
            Request request = new Request();
            request.setMethod(Method.POST);
            request.setEndpoint("mail/send");
            request.setBody(mail.build());
            Response response = sendGrid.api(request);
            log.info("Email sent to {}: status={}", to, response.getStatusCode());
        } catch (Exception e) {
            log.error("Failed to send email to {}: {}", to, e.getMessage());
        }
    }

    @Override
    public void sendOrderConfirmation(String to, String orderNumber, String customerName) {
        String subject = "Order Confirmation - #" + orderNumber;
        String body = """
            <h2>Thank you for your order, %s!</h2>
            <p>Your order <strong>#%s</strong> has been received and is being processed.</p>
            <p>We will notify you when your order status changes.</p>
            <br/>
            <p>Best regards,<br/>DifabelZone Team</p>
            """.formatted(customerName, orderNumber);
        sendEmail(to, subject, body);
    }

    @Override
    public void sendDonationThankYou(String to, String donorName, String wishlistTitle, BigDecimal amount) {
        String subject = "Thank You for Your Donation!";
        String body = """
            <h2>Thank you, %s!</h2>
            <p>Your donation of <strong>Rp %s</strong> to <strong>%s</strong> has been received.</p>
            <p>Your contribution makes a real difference in someone's life.</p>
            <br/>
            <p>Best regards,<br/>DifabelZone Team</p>
            """.formatted(donorName, amount.toPlainString(), wishlistTitle);
        sendEmail(to, subject, body);
    }

    @Override
    public void sendVerificationOtp(String to, String otpCode) {
        log.info("Email verification OTP for {} is {}", to, otpCode);
        if (sendGrid == null) {
            log.info("DEV MODE (SendGrid not configured): skipping actual email send to {}", to);
            return;
        }
        String subject = "Your DifabelZone Email Verification Code";
        String body = """
            <h2>Welcome to DifabelZone!</h2>
            <p>Use the code below to verify your email address:</p>
            <h1 style="letter-spacing: 8px; color: #1a237e;">%s</h1>
            <p>This code is valid for a limited time. If you did not create an account, you can ignore this email.</p>
            <br/>
            <p>Best regards,<br/>DifabelZone Team</p>
            """.formatted(otpCode);
        sendEmail(to, subject, body);
    }
}
