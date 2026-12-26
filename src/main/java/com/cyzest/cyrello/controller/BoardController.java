package com.cyzest.cyrello.controller;

import com.cyzest.cyrello.dto.BoardDtos.*;
import com.cyzest.cyrello.dto.UserInfo;
import com.cyzest.cyrello.service.BoardService;
import io.github.cyzest.commons.spring.web.ApiResponse;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

@Slf4j
@RestController
@AllArgsConstructor
@RequestMapping("api/boards")
public class BoardController {

    private final BoardService boardService;

    @GetMapping
    public ApiResponse getBoards(
            @RequestParam(defaultValue = "false") boolean includeArchived,
            Authentication authentication) throws Exception {

        List<BoardSummary> boards = boardService.getBoards(authentication.getName(), includeArchived);
        ApiResponse apiResponse = new ApiResponse();
        apiResponse.putExtra("boards", boards);
        return apiResponse;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse createBoard(
            @RequestBody @Valid BoardCreateParam param,
            Authentication authentication) throws Exception {

        BoardSummary board = boardService.createBoard(authentication.getName(), param);
        ApiResponse apiResponse = new ApiResponse(HttpStatus.CREATED);
        apiResponse.putExtra("board", board);
        return apiResponse;
    }

    @PostMapping("/sample")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse createSampleBoard(Authentication authentication) throws Exception {

        BoardSummary board = boardService.createSampleBoard(authentication.getName());
        ApiResponse apiResponse = new ApiResponse(HttpStatus.CREATED);
        apiResponse.putExtra("board", board);
        return apiResponse;
    }

    @GetMapping("/{boardId}")
    public ApiResponse getBoardDetail(
            @PathVariable long boardId,
            Authentication authentication) throws Exception {

        BoardDetail detail = boardService.getBoardDetail(authentication.getName(), boardId);
        ApiResponse apiResponse = new ApiResponse();
        apiResponse.putExtra("board", detail);
        return apiResponse;
    }

    @PutMapping("/{boardId}")
    public ApiResponse updateBoard(
            @PathVariable long boardId,
            @RequestBody @Valid BoardUpdateParam param,
            Authentication authentication) throws Exception {

        BoardSummary board = boardService.updateBoard(authentication.getName(), boardId, param);
        ApiResponse apiResponse = new ApiResponse();
        apiResponse.putExtra("board", board);
        return apiResponse;
    }

    @DeleteMapping("/{boardId}")
    public ApiResponse deleteBoard(
            @PathVariable long boardId,
            Authentication authentication) throws Exception {

        boardService.deleteBoard(authentication.getName(), boardId);
        return new ApiResponse();
    }

    @PostMapping("/{boardId}/members")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse inviteMember(
            @PathVariable long boardId,
            @RequestBody @Valid MemberInviteParam param,
            Authentication authentication) throws Exception {

        UserInfo member = boardService.inviteMember(authentication.getName(), boardId, param);
        ApiResponse apiResponse = new ApiResponse(HttpStatus.CREATED);
        apiResponse.putExtra("member", member);
        return apiResponse;
    }

    @DeleteMapping("/{boardId}/members/{memberId}")
    public ApiResponse removeMember(
            @PathVariable long boardId,
            @PathVariable String memberId,
            Authentication authentication) throws Exception {

        boardService.removeMember(authentication.getName(), boardId, memberId);
        return new ApiResponse();
    }

    @PostMapping("/{boardId}/labels")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse createLabel(
            @PathVariable long boardId,
            @RequestBody @Valid LabelParam param,
            Authentication authentication) throws Exception {

        LabelInfo label = boardService.createLabel(authentication.getName(), boardId, param);
        ApiResponse apiResponse = new ApiResponse(HttpStatus.CREATED);
        apiResponse.putExtra("label", label);
        return apiResponse;
    }

    @PutMapping("/{boardId}/labels/{labelId}")
    public ApiResponse updateLabel(
            @PathVariable long boardId,
            @PathVariable long labelId,
            @RequestBody @Valid LabelParam param,
            Authentication authentication) throws Exception {

        LabelInfo label = boardService.updateLabel(authentication.getName(), boardId, labelId, param);
        ApiResponse apiResponse = new ApiResponse();
        apiResponse.putExtra("label", label);
        return apiResponse;
    }

    @DeleteMapping("/{boardId}/labels/{labelId}")
    public ApiResponse deleteLabel(
            @PathVariable long boardId,
            @PathVariable long labelId,
            Authentication authentication) throws Exception {

        boardService.deleteLabel(authentication.getName(), boardId, labelId);
        return new ApiResponse();
    }

    @PostMapping("/{boardId}/lists")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse createList(
            @PathVariable long boardId,
            @RequestBody @Valid ListCreateParam param,
            Authentication authentication) throws Exception {

        BoardListInfo list = boardService.createList(authentication.getName(), boardId, param);
        ApiResponse apiResponse = new ApiResponse(HttpStatus.CREATED);
        apiResponse.putExtra("list", list);
        return apiResponse;
    }

    @PutMapping("/{boardId}/lists/reorder")
    public ApiResponse reorderLists(
            @PathVariable long boardId,
            @RequestBody @Valid ListReorderParam param,
            Authentication authentication) throws Exception {

        boardService.reorderLists(authentication.getName(), boardId, param);
        return new ApiResponse();
    }

}
