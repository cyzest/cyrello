package com.cyzest.cyrello.service;

import com.cyzest.cyrello.dto.BoardDtos.*;
import com.cyzest.cyrello.dto.CardDtos.*;
import com.cyzest.cyrello.dto.UserInfo;
import com.cyzest.cyrello.dto.UserRegParam;
import com.cyzest.cyrello.exception.CommonExceptionType;
import io.github.cyzest.commons.spring.model.BasedException;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

@SpringBootTest
@Transactional
public class TrelloBoardIntegrationTest {

    @Autowired
    private UserService userService;

    @Autowired
    private BoardService boardService;

    @Autowired
    private CardService cardService;

    private UserInfo owner;
    private UserInfo collaborator;
    private UserInfo outsider;

    @BeforeEach
    public void setUp() throws Exception {
        owner = userService.registerUser(new UserRegParam("owner@cyrello.test", "pw1234"));
        collaborator = userService.registerUser(new UserRegParam("collab@cyrello.test", "pw1234"));
        outsider = userService.registerUser(new UserRegParam("outsider@cyrello.test", "pw1234"));
    }

    @Test
    @DisplayName("보드 생성, 기본 리스트/라벨 생성 및 샘플 보드 생성 검증")
    public void createBoardAndSampleBoardTest() throws Exception {
        BoardSummary created = boardService.createBoard(owner.getId(),
                new BoardCreateParam("스프린트 1", "테스트 보드", "emerald", true));

        Assertions.assertEquals("스프린트 1", created.getTitle());
        Assertions.assertEquals("emerald", created.getBackground());
        Assertions.assertEquals(3, created.getListCount());
        Assertions.assertEquals(0, created.getCardCount());

        BoardDetail detail = boardService.getBoardDetail(owner.getId(), created.getId());
        Assertions.assertEquals(3, detail.getLists().size());
        Assertions.assertEquals(6, detail.getLabels().size());

        BoardSummary sample = boardService.createSampleBoard(owner.getId());
        Assertions.assertEquals(4, sample.getListCount());
        Assertions.assertEquals(5, sample.getCardCount());
        Assertions.assertTrue(sample.isStarred());
    }

    @Test
    @DisplayName("카드 이동, 재정렬, 라벨/담당자/체크리스트/댓글 전체 플로우 검증")
    public void cardWorkflowTest() throws Exception {
        BoardSummary board = boardService.createBoard(owner.getId(),
                new BoardCreateParam("워크플로우", null, "ocean", true));
        BoardDetail detail = boardService.getBoardDetail(owner.getId(), board.getId());
        Long todoId = detail.getLists().get(0).getId();
        Long doingId = detail.getLists().get(1).getId();
        Long labelId = detail.getLabels().get(0).getId();

        // 멤버 초대 및 권한 검증
        boardService.inviteMember(owner.getId(), board.getId(), new MemberInviteParam(collaborator.getEmail()));
        Assertions.assertThrows(BasedException.class, () ->
                boardService.getBoardDetail(outsider.getId(), board.getId()));

        try {
            boardService.getBoardDetail(outsider.getId(), board.getId());
        } catch (BasedException e) {
            Assertions.assertEquals(CommonExceptionType.FORBIDDEN.getResultCode(), e.getExceptionType().getResultCode());
        }

        // 카드 2개 생성
        CardSummary c1 = cardService.createCard(owner.getId(), todoId, new CardCreateParam("카드 1", "설명 1"));
        CardSummary c2 = cardService.createCard(collaborator.getId(), todoId, new CardCreateParam("카드 2", null));

        // 같은 리스트 내 순서 변경 (c2를 0번으로)
        cardService.moveCard(owner.getId(), c2.getId(), new CardMoveParam(todoId, 0));
        BoardDetail afterSameListMove = boardService.getBoardDetail(owner.getId(), board.getId());
        Assertions.assertEquals(c2.getId(), afterSameListMove.getLists().get(0).getCards().get(0).getId());

        // 다른 리스트로 이동 (c2 -> doing)
        cardService.moveCard(collaborator.getId(), c2.getId(), new CardMoveParam(doingId, 0));
        BoardDetail afterCrossListMove = boardService.getBoardDetail(owner.getId(), board.getId());
        Assertions.assertEquals(1, afterCrossListMove.getLists().get(0).getCards().size());
        Assertions.assertEquals(1, afterCrossListMove.getLists().get(1).getCards().size());
        Assertions.assertEquals(c2.getId(), afterCrossListMove.getLists().get(1).getCards().get(0).getId());

        // 라벨, 담당자, 마감일, 완료 상태 토글
        cardService.toggleLabel(owner.getId(), c1.getId(), labelId);
        cardService.toggleAssignee(owner.getId(), c1.getId(), collaborator.getId());
        CardUpdateParam updateParam = new CardUpdateParam();
        updateParam.setDueDate(LocalDateTime.now().plusDays(2));
        updateParam.setCompleted(true);
        updateParam.setCoverColor("#0079bf");
        CardDetail updated = cardService.updateCard(owner.getId(), c1.getId(), updateParam);

        Assertions.assertEquals(1, updated.getLabels().size());
        Assertions.assertEquals(1, updated.getAssignees().size());
        Assertions.assertTrue(updated.isCompleted());
        Assertions.assertEquals("#0079bf", updated.getCoverColor());
        Assertions.assertNotNull(updated.getDueDate());

        // 체크리스트 추가 및 완료 처리
        ChecklistItemInfo item = cardService.addChecklistItem(owner.getId(), c1.getId(), new ChecklistItemParam("서브 태스크"));
        ChecklistItemInfo toggledItem = cardService.updateChecklistItem(
                collaborator.getId(), c1.getId(), item.getId(), new ChecklistItemUpdateParam(null, true));
        Assertions.assertTrue(toggledItem.isCompleted());

        // 댓글 추가, 수정, 삭제
        CommentInfo comment = cardService.addComment(collaborator.getId(), c1.getId(), new CommentParam("좋습니다!"));
        CommentInfo edited = cardService.updateComment(collaborator.getId(), c1.getId(), comment.getId(), new CommentParam("수정된 댓글"));
        Assertions.assertEquals("수정된 댓글", edited.getContent());
        cardService.deleteComment(owner.getId(), c1.getId(), comment.getId());

        CardDetail finalCard = cardService.getCardDetail(owner.getId(), c1.getId());
        Assertions.assertEquals(1, finalCard.getChecklistItems().size());
        Assertions.assertEquals(0, finalCard.getComments().size());

        // 리스트 순서 변경
        Long doneId = detail.getLists().get(2).getId();
        boardService.reorderLists(owner.getId(), board.getId(), new ListReorderParam(Arrays.asList(doneId, todoId, doingId)));
        List<BoardListInfo> reordered = boardService.getBoardDetail(owner.getId(), board.getId()).getLists();
        Assertions.assertEquals(doneId, reordered.get(0).getId());
        Assertions.assertEquals(todoId, reordered.get(1).getId());
        Assertions.assertEquals(doingId, reordered.get(2).getId());

        // 보드 삭제
        boardService.deleteBoard(owner.getId(), board.getId());
        Assertions.assertTrue(boardService.getBoards(owner.getId(), true).isEmpty());
    }

}
