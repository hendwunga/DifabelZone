package difabelzone.backend.service;

public interface CaptchaService {
    boolean verifyToken(String token);
}
