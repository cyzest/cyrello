package com.cyzest.cyrello.controller;

import com.cyzest.cyrello.dto.BoardDtos.BoardListInfo;
import com.cyzest.cyrello.dto.BoardDtos.ListUpdateParam;
import com.cyzest.cyrello.dto.BoardDtos.MoveAllCardsParam;
import com.cyzest.cyrello.dto.CardDtos.CardCreateParam;
import com.cyzest.cyrello.dto.CardDtos.CardSummary;
import com.cyzest.cyrello.service.BoardService;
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
@RequestMapping("api/lists")
public class BoardListController {

    private final BoardService boardService;
    private final CardService cardService;

    @PutMapping("/{listId}")
    public ApiResponse updateList(
            @PathVariable long listId,
            @RequestBody @Valid ListUpdateParam param,
            Authentication authentication) throws Exception {

        BoardListInfo list = boardService.updateList(authentication.getName(), listId, param);
        ApiResponse apiResponse = new ApiResponse();
        apiResponse.putExtra("list", list);
        return apiResponse;
    }

    @DeleteMapping("/{listId}")
    public ApiResponse deleteList(
            @PathVariable long listId,
            Authentication authentication) throws Exception {

        boardService.deleteList(authentication.getName(), listId);
        return new ApiResponse();
    }

    @PostMapping("/{listId}/cards")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse createCard(
            @PathVariable long listId,
            @RequestBody @Valid CardCreateParam param,
            Authentication authentication) throws Exception {

        CardSummary card = cardService.createCard(authentication.getName(), listId, param);
        ApiResponse apiResponse = new ApiResponse(HttpStatus.CREATED);
        apiResponse.putExtra("card", card);
        return apiResponse;
    }

    @PostMapping("/{listId}/archive-cards")
    public ApiResponse archiveAllCards(
            @PathVariable long listId,
            Authentication authentication) throws Exception {

        boardService.archiveAllCardsInList(authentication.getName(), listId);
        return new ApiResponse();
    }

    @PostMapping("/{listId}/move-cards")
    public ApiResponse moveAllCards(
            @PathVariable long listId,
            @RequestBody MoveAllCardsParam param,
            Authentication authentication) throws Exception {

        boardService.moveAllCardsToList(authentication.getName(), listId, param.getTargetListId());
        return new ApiResponse();
    }

}
