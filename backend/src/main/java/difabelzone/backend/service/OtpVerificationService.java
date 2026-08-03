package difabelzone.backend.service;

public interface OtpVerificationService {

    void sendOtp(String email);

    void verifyOtp(String email, String code);
}
