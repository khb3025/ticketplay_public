package portfolio.ticketplay.dto;

import lombok.Data;

@Data
public class DuplicateUserIdResponseDto {
    private boolean duplicate;
    private String message;
}
