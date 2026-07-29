package difabelzone.backend.service.impl;

import difabelzone.backend.exception.APIException;
import difabelzone.backend.service.FileService;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Set;
import java.util.UUID;

@Service
public class FileServiceImpl implements FileService {

     private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
             "image/jpeg", "image/png", "image/webp", "image/gif"
     );
     private static final long MAX_FILE_SIZE = 5 * 1024 * 1024;

     @Override
     public String uploadImage(String path, MultipartFile file) throws IOException {
          String contentType = file.getContentType();
          if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType)) {
               throw new APIException("Invalid file type. Allowed: " + String.join(", ", ALLOWED_CONTENT_TYPES));
          }

          if (file.getSize() > MAX_FILE_SIZE) {
               throw new APIException("File too large. Maximum size is 5MB");
          }

          File dir = new File(path);
          if (!dir.exists()) {
               dir.mkdirs();
          }

          String originalName = file.getOriginalFilename();
          String extension = "";
          if (originalName != null && originalName.contains(".")) {
               extension = originalName.substring(originalName.lastIndexOf("."));
          }
          String fileName = UUID.randomUUID() + extension;

          String fullPath = path + File.separator + fileName;
          File dest = new File(fullPath);

          if (dest.exists()) {
               dest.delete();
          }

          Files.copy(file.getInputStream(), dest.toPath());
          return fileName;
     }
}
