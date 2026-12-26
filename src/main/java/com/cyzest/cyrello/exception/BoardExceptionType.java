package com.cyzest.cyrello.exception;

import io.github.cyzest.commons.spring.model.ExceptionType;
import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public enum BoardExceptionType implements ExceptionType {

    NOT_EXIST_BOARD(4201, "Not Exist Board", HttpStatus.BAD_REQUEST),
    NOT_EXIST_LIST(4202, "Not Exist List", HttpStatus.BAD_REQUEST),
    NOT_EXIST_CARD(4203, "Not Exist Card", HttpStatus.BAD_REQUEST),
    NOT_EXIST_LABEL(4204, "Not Exist Label", HttpStatus.BAD_REQUEST),
    NOT_EXIST_CHECKLIST_ITEM(4205, "Not Exist Checklist Item", HttpStatus.BAD_REQUEST),
    NOT_EXIST_COMMENT(4206, "Not Exist Comment", HttpStatus.BAD_REQUEST),
    NOT_EXIST_MEMBER_EMAIL(4207, "Not Exist Member Email", HttpStatus.BAD_REQUEST),
    ALREADY_BOARD_MEMBER(4208, "Already Board Member", HttpStatus.BAD_REQUEST),
    CANNOT_REMOVE_OWNER(4209, "Cannot Remove Board Owner", HttpStatus.BAD_REQUEST),
    INVALID_BOARD_RELATION(4210, "Invalid Board Relation", HttpStatus.BAD_REQUEST);

    private final int resultCode;
    private final String resultMessage;
    private final HttpStatus statusCode;

    BoardExceptionType(int resultCode, String resultMessage, HttpStatus statusCode) {
        this.resultCode = resultCode;
        this.resultMessage = resultMessage;
        this.statusCode = statusCode;
    }

}
