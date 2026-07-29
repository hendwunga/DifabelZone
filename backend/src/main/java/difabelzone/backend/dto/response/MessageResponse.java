package difabelzone.backend.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Simple message wrapper response")
public class MessageResponse {
     @Schema(description = "Response message", example = "Product created successfully")
     private String message;

     public MessageResponse(String message) {
          this.message = message;
     }

     public String getMessage() {
          return message;
     }

     public void setMessage(String message) {
          this.message = message;
     }
}
