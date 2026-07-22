package portfolio.ticketplay.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;

@AllArgsConstructor
@Data
public class ApiResponse<T> {

    private Integer status;
    private String message;
    private T data;

    public static <T> ApiResponse <T> success (T data) {
        return new ApiResponse<>(200, "success", data);
    }

    public static <T> ApiResponse <T> fail (Integer status, String message) {
        return new ApiResponse<>(status, message, null);
    }

}
