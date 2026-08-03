package difabelzone.backend.service;

public interface EmailService {
    void sendEmail(String to, String subject, String body);
    void sendOrderConfirmation(String to, String orderNumber, String customerName);
    void sendDonationThankYou(String to, String donorName, String wishlistTitle, java.math.BigDecimal amount);
    void sendVerificationOtp(String to, String otpCode);
}
