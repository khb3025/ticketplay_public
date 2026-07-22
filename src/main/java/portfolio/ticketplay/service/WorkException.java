package portfolio.ticketplay.service;

import lombok.Getter;

@Getter
public class WorkException extends RuntimeException {

    private final int status;

    public WorkException(int status, String message) {
        super(message);
        this.status = status;
    }

}
