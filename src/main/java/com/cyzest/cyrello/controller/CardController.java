package com.cyzest.cyrello.controller;

import com.cyzest.cyrello.dto.CardDtos.*;
import com.cyzest.cyrello.service.CardService;
import io.github.cyzest.commons.spring.web.ApiResponse;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

@Slf4j
@RestController
@AllArgsConstructor
@RequestMapping("api/cards")
public class CardController {

    private final CardService cardService;

    @GetMapping("/{cardId}")
    public ApiResponse getCardDetail(
            @PathVariable long cardId,
            Authentication authentication) throws Exception {

        CardDetail card = cardService.getCardDetail(authentication.getName(), cardId);
        ApiResponse apiResponse = new ApiResponse();
        apiResponse.putExtra("card", card);
        return apiResponse;
    }

    @PutMapping("/{cardId}")
    public ApiResponse updateCard(
            @PathVariable long cardId,
            @RequestBody @Valid CardUpdateParam param,
            Authentication authentication) throws Exception {

        CardDetail card = cardService.updateCard(authentication.getName(), cardId, param);
        ApiResponse apiResponse = new ApiResponse();
        apiResponse.putExtra("card", card);
        return apiResponse;
    }

    @PutMapping("/{cardId}/move")
    public ApiResponse moveCard(
            @PathVariable long cardId,
            @RequestBody @Valid CardMoveParam param,
            Authentication authentication) throws Exception {

        cardService.moveCard(authentication.getName(), cardId, param);
        return new ApiResponse();
    }

    @DeleteMapping("/{cardId}")
    public ApiResponse deleteCard(
            @PathVariable long cardId,
            Authentication authentication) throws Exception {

        cardService.deleteCard(authentication.getName(), cardId);
        return new ApiResponse();
    }

    @PutMapping("/{cardId}/labels/{labelId}")
    public ApiResponse toggleLabel(
            @PathVariable long cardId,
            @PathVariable long labelId,
            Authentication authentication) throws Exception {

        CardDetail card = cardService.toggleLabel(authentication.getName(), cardId, labelId);
        ApiResponse apiResponse = new ApiResponse();
        apiResponse.putExtra("card", card);
        return apiResponse;
    }

    @PutMapping("/{cardId}/assignees/{userId}")
    public ApiResponse toggleAssignee(
            @PathVariable long cardId,
            @PathVariable String userId,
            Authentication authentication) throws Exception {

        CardDetail card = cardService.toggleAssignee(authentication.getName(), cardId, userId);
        ApiResponse apiResponse = new ApiResponse();
        apiResponse.putExtra("card", card);
        return apiResponse;
    }

    @PostMapping("/{cardId}/checklists")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse addChecklistItem(
            @PathVariable long cardId,
            @RequestBody @Valid ChecklistItemParam param,
            Authentication authentication) throws Exception {

        ChecklistItemInfo item = cardService.addChecklistItem(authentication.getName(), cardId, param);
        ApiResponse apiResponse = new ApiResponse(HttpStatus.CREATED);
        apiResponse.putExtra("item", item);
        return apiResponse;
    }

    @PutMapping("/{cardId}/checklists/{itemId}")
    public ApiResponse updateChecklistItem(
            @PathVariable long cardId,
            @PathVariable long itemId,
            @RequestBody @Valid ChecklistItemUpdateParam param,
            Authentication authentication) throws Exception {

        ChecklistItemInfo item = cardService.updateChecklistItem(authentication.getName(), cardId, itemId, param);
        ApiResponse apiResponse = new ApiResponse();
        apiResponse.putExtra("item", item);
        return apiResponse;
    }

    @DeleteMapping("/{cardId}/checklists/{itemId}")
    public ApiResponse deleteChecklistItem(
            @PathVariable long cardId,
            @PathVariable long itemId,
            Authentication authentication) throws Exception {

        cardService.deleteChecklistItem(authentication.getName(), cardId, itemId);
        return new ApiResponse();
    }

    @PostMapping("/{cardId}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse addComment(
            @PathVariable long cardId,
            @RequestBody @Valid CommentParam param,
            Authentication authentication) throws Exception {

        CommentInfo comment = cardService.addComment(authentication.getName(), cardId, param);
        ApiResponse apiResponse = new ApiResponse(HttpStatus.CREATED);
        apiResponse.putExtra("comment", comment);
        return apiResponse;
    }

    @PutMapping("/{cardId}/comments/{commentId}")
    public ApiResponse updateComment(
            @PathVariable long cardId,
            @PathVariable long commentId,
            @RequestBody @Valid CommentParam param,
            Authentication authentication) throws Exception {

        CommentInfo comment = cardService.updateComment(authentication.getName(), cardId, commentId, param);
        ApiResponse apiResponse = new ApiResponse();
        apiResponse.putExtra("comment", comment);
        return apiResponse;
    }

    @DeleteMapping("/{cardId}/comments/{commentId}")
    public ApiResponse deleteComment(
            @PathVariable long cardId,
            @PathVariable long commentId,
            Authentication authentication) throws Exception {

        cardService.deleteComment(authentication.getName(), cardId, commentId);
        return new ApiResponse();
    }

}
