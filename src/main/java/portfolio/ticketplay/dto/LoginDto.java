package portfolio.ticketplay.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class LoginDto {
    private String userId;
    private String password;
    private Boolean remember; // Boolean 대신 String으로 변경

    public LoginDto() {}
}
