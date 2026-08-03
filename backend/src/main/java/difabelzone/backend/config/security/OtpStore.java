package difabelzone.backend.config.security;

public interface OtpStore {

    void saveOtp(String email, String code, long ttlMinutes);

    String getOtp(String email);

    void deleteOtp(String email);

    void incrementAttempts(String email);

    int getAttempts(String email);

    void resetAttempts(String email);
}
