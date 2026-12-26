package com.cyzest.cyrello.service;

import com.cyzest.cyrello.dao.*;
import com.cyzest.cyrello.dto.BoardDtos.LabelInfo;
import com.cyzest.cyrello.dto.CardDtos.*;
import com.cyzest.cyrello.dto.UserInfo;
import com.cyzest.cyrello.exception.BoardExceptionType;
import com.cyzest.cyrello.exception.CommonExceptionType;
import io.github.cyzest.commons.spring.model.BasedException;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@AllArgsConstructor
@Transactional
public class CardService {

    private final BoardService boardService;
    private final BoardListRepository boardListRepository;
    private final CardRepository cardRepository;
    private final LabelRepository labelRepository;
    private final ChecklistItemRepository checklistItemRepository;
    private final CommentRepository commentRepository;
    private final UserRepository userRepository;

    public CardSummary createCard(String userId, long listId, CardCreateParam param) throws BasedException {
        User user = boardService.getUser(userId);
        BoardList list = boardListRepository.findById(listId)
                .orElseThrow(() -> new BasedException(BoardExceptionType.NOT_EXIST_LIST));
        boardService.getAccessibleBoard(user, list.getBoard().getId());

        int nextPos = (int) cardRepository.countByBoardListAndArchived(list, false);
        LocalDateTime now = LocalDateTime.now();

        Card card = new Card();
        card.setBoardList(list);
        card.setCreator(user);
        card.setTitle(param.getTitle().trim());
        card.setDescription(param.getDescription());
        card.setPosition(nextPos);
        card.setRegisterDate(now);
        card.setUpdateDate(now);
        card = cardRepository.saveAndFlush(card);

        return new CardSummary(card, 0, 0, 0);
    }

    @Transactional(readOnly = true)
    public CardDetail getCardDetail(String userId, long cardId) throws BasedException {
        User user = boardService.getUser(userId);
        Card card = getAccessibleCard(user, cardId);
        return toCardDetail(card);
    }

    public CardDetail updateCard(String userId, long cardId, CardUpdateParam param) throws BasedException {
        User user = boardService.getUser(userId);
        Card card = getAccessibleCard(user, cardId);

        if (param.getTitle() != null && !param.getTitle().isBlank()) {
            card.setTitle(param.getTitle().trim());
        }
        if (param.getDescription() != null) {
            card.setDescription(param.getDescription());
        }
        if (Boolean.TRUE.equals(param.getClearDueDate())) {
            card.setDueDate(null);
        } else if (param.getDueDate() != null) {
            card.setDueDate(param.getDueDate());
        }
        if (param.getCompleted() != null) {
            card.setCompleted(param.getCompleted());
        }
        if (param.getArchived() != null) {
            card.setArchived(param.getArchived());
        }
        if (param.getCoverColor() != null) {
            card.setCoverColor(param.getCoverColor().isBlank() ? null : param.getCoverColor());
        }

        card.setUpdateDate(LocalDateTime.now());
        card = cardRepository.saveAndFlush(card);
        return toCardDetail(card);
    }

    public void moveCard(String userId, long cardId, CardMoveParam param) throws BasedException {
        User user = boardService.getUser(userId);
        Card card = getAccessibleCard(user, cardId);
        Board board = card.getBoardList().getBoard();

        BoardList targetList = boardListRepository.findById(param.getTargetListId())
                .orElseThrow(() -> new BasedException(BoardExceptionType.NOT_EXIST_LIST));
        if (!targetList.getBoard().getId().equals(board.getId())) {
            throw new BasedException(BoardExceptionType.INVALID_BOARD_RELATION);
        }

        BoardList sourceList = card.getBoardList();
        LocalDateTime now = LocalDateTime.now();

        if (sourceList.getId().equals(targetList.getId())) {
            List<Card> cards = cardRepository.findByBoardListAndArchivedOrderByPositionAscIdAsc(sourceList, false);
            cards.removeIf(c -> c.getId().equals(cardId));
            int insertPos = Math.max(0, Math.min(param.getPosition(), cards.size()));
            cards.add(insertPos, card);
            for (int i = 0; i < cards.size(); i++) {
                cards.get(i).setPosition(i);
            }
            card.setUpdateDate(now);
            cardRepository.saveAll(cards);
        } else {
            List<Card> sourceCards = cardRepository.findByBoardListAndArchivedOrderByPositionAscIdAsc(sourceList, false);
            sourceCards.removeIf(c -> c.getId().equals(cardId));
            for (int i = 0; i < sourceCards.size(); i++) {
                sourceCards.get(i).setPosition(i);
            }

            List<Card> targetCards = cardRepository.findByBoardListAndArchivedOrderByPositionAscIdAsc(targetList, false);
            targetCards.removeIf(c -> c.getId().equals(cardId));
            int insertPos = Math.max(0, Math.min(param.getPosition(), targetCards.size()));
            card.setBoardList(targetList);
            card.setUpdateDate(now);
            targetCards.add(insertPos, card);
            for (int i = 0; i < targetCards.size(); i++) {
                targetCards.get(i).setPosition(i);
            }

            cardRepository.saveAll(sourceCards);
            cardRepository.saveAll(targetCards);
        }
    }

    public void deleteCard(String userId, long cardId) throws BasedException {
        User user = boardService.getUser(userId);
        Card card = getAccessibleCard(user, cardId);
        BoardList list = card.getBoardList();

        checklistItemRepository.deleteByCard(card);
        commentRepository.deleteByCard(card);
        cardRepository.delete(card);

        List<Card> remaining = cardRepository.findByBoardListAndArchivedOrderByPositionAscIdAsc(list, false);
        for (int i = 0; i < remaining.size(); i++) {
            remaining.get(i).setPosition(i);
        }
        cardRepository.saveAll(remaining);
    }

    public CardDetail toggleLabel(String userId, long cardId, long labelId) throws BasedException {
        User user = boardService.getUser(userId);
        Card card = getAccessibleCard(user, cardId);

        Label label = labelRepository.findById(labelId)
                .orElseThrow(() -> new BasedException(BoardExceptionType.NOT_EXIST_LABEL));
        if (!label.getBoard().getId().equals(card.getBoardList().getBoard().getId())) {
            throw new BasedException(BoardExceptionType.INVALID_BOARD_RELATION);
        }

        boolean removed = card.getLabels().removeIf(l -> l.getId().equals(labelId));
        if (!removed) {
            card.getLabels().add(label);
        }
        card.setUpdateDate(LocalDateTime.now());
        return toCardDetail(cardRepository.saveAndFlush(card));
    }

    public CardDetail toggleAssignee(String userId, long cardId, String assigneeId) throws BasedException {
        User user = boardService.getUser(userId);
        Card card = getAccessibleCard(user, cardId);
        Board board = card.getBoardList().getBoard();

        boolean isBoardMember = board.getOwner().getId().equals(assigneeId)
                || board.getMembers().stream().anyMatch(m -> m.getId().equals(assigneeId));
        if (!isBoardMember) {
            throw new BasedException(BoardExceptionType.INVALID_BOARD_RELATION);
        }

        User assignee = userRepository.findById(assigneeId)
                .orElseThrow(() -> new BasedException(BoardExceptionType.NOT_EXIST_MEMBER_EMAIL));

        boolean removed = card.getAssignees().removeIf(u -> u.getId().equals(assigneeId));
        if (!removed) {
            card.getAssignees().add(assignee);
        }
        card.setUpdateDate(LocalDateTime.now());
        return toCardDetail(cardRepository.saveAndFlush(card));
    }

    public ChecklistItemInfo addChecklistItem(String userId, long cardId, ChecklistItemParam param) throws BasedException {
        User user = boardService.getUser(userId);
        Card card = getAccessibleCard(user, cardId);

        int nextPos = checklistItemRepository.findByCardOrderByPositionAscIdAsc(card).size();
        ChecklistItem item = new ChecklistItem();
        item.setCard(card);
        item.setContent(param.getContent().trim());
        item.setCompleted(false);
        item.setPosition(nextPos);
        item.setRegisterDate(LocalDateTime.now());
        return new ChecklistItemInfo(checklistItemRepository.saveAndFlush(item));
    }

    public ChecklistItemInfo updateChecklistItem(
            String userId, long cardId, long itemId, ChecklistItemUpdateParam param) throws BasedException {
        User user = boardService.getUser(userId);
        Card card = getAccessibleCard(user, cardId);

        ChecklistItem item = checklistItemRepository.findById(itemId)
                .orElseThrow(() -> new BasedException(BoardExceptionType.NOT_EXIST_CHECKLIST_ITEM));
        if (!item.getCard().getId().equals(card.getId())) {
            throw new BasedException(BoardExceptionType.INVALID_BOARD_RELATION);
        }
        if (param.getContent() != null && !param.getContent().isBlank()) {
            item.setContent(param.getContent().trim());
        }
        if (param.getCompleted() != null) {
            item.setCompleted(param.getCompleted());
        }
        return new ChecklistItemInfo(checklistItemRepository.saveAndFlush(item));
    }

    public void deleteChecklistItem(String userId, long cardId, long itemId) throws BasedException {
        User user = boardService.getUser(userId);
        Card card = getAccessibleCard(user, cardId);

        ChecklistItem item = checklistItemRepository.findById(itemId)
                .orElseThrow(() -> new BasedException(BoardExceptionType.NOT_EXIST_CHECKLIST_ITEM));
        if (!item.getCard().getId().equals(card.getId())) {
            throw new BasedException(BoardExceptionType.INVALID_BOARD_RELATION);
        }
        checklistItemRepository.delete(item);
    }

    public CommentInfo addComment(String userId, long cardId, CommentParam param) throws BasedException {
        User user = boardService.getUser(userId);
        Card card = getAccessibleCard(user, cardId);
        LocalDateTime now = LocalDateTime.now();

        Comment comment = new Comment();
        comment.setCard(card);
        comment.setAuthor(user);
        comment.setContent(param.getContent().trim());
        comment.setRegisterDate(now);
        comment.setUpdateDate(now);
        return new CommentInfo(commentRepository.saveAndFlush(comment));
    }

    public CommentInfo updateComment(String userId, long cardId, long commentId, CommentParam param) throws BasedException {
        User user = boardService.getUser(userId);
        Card card = getAccessibleCard(user, cardId);

        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new BasedException(BoardExceptionType.NOT_EXIST_COMMENT));
        if (!comment.getCard().getId().equals(card.getId())) {
            throw new BasedException(BoardExceptionType.INVALID_BOARD_RELATION);
        }
        if (!comment.getAuthor().getId().equals(user.getId())) {
            throw new BasedException(CommonExceptionType.FORBIDDEN);
        }
        comment.setContent(param.getContent().trim());
        comment.setUpdateDate(LocalDateTime.now());
        return new CommentInfo(commentRepository.saveAndFlush(comment));
    }

    public void deleteComment(String userId, long cardId, long commentId) throws BasedException {
        User user = boardService.getUser(userId);
        Card card = getAccessibleCard(user, cardId);

        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new BasedException(BoardExceptionType.NOT_EXIST_COMMENT));
        if (!comment.getCard().getId().equals(card.getId())) {
            throw new BasedException(BoardExceptionType.INVALID_BOARD_RELATION);
        }
        boolean isOwner = card.getBoardList().getBoard().getOwner().getId().equals(user.getId());
        if (!comment.getAuthor().getId().equals(user.getId()) && !isOwner) {
            throw new BasedException(CommonExceptionType.FORBIDDEN);
        }
        commentRepository.delete(comment);
    }

    private Card getAccessibleCard(User user, long cardId) throws BasedException {
        Card card = cardRepository.findById(cardId)
                .orElseThrow(() -> new BasedException(BoardExceptionType.NOT_EXIST_CARD));
        boardService.getAccessibleBoard(user, card.getBoardList().getBoard().getId());
        return card;
    }

    private CardDetail toCardDetail(Card card) {
        List<ChecklistItemInfo> checklistItems = checklistItemRepository
                .findByCardOrderByPositionAscIdAsc(card).stream()
                .map(ChecklistItemInfo::new)
                .collect(Collectors.toList());
        List<CommentInfo> comments = commentRepository
                .findByCardOrderByRegisterDateDescIdDesc(card).stream()
                .map(CommentInfo::new)
                .collect(Collectors.toList());

        CardDetail detail = new CardDetail();
        detail.setId(card.getId());
        detail.setBoardId(card.getBoardList().getBoard().getId());
        detail.setListId(card.getBoardList().getId());
        detail.setListTitle(card.getBoardList().getTitle());
        detail.setTitle(card.getTitle());
        detail.setDescription(card.getDescription());
        detail.setPosition(card.getPosition());
        detail.setDueDate(card.getDueDate());
        detail.setCompleted(card.isCompleted());
        detail.setArchived(card.isArchived());
        detail.setCoverColor(card.getCoverColor());
        detail.setCreator(new UserInfo(card.getCreator()));
        detail.setLabels(card.getLabels().stream()
                .sorted(Comparator.comparing(l -> l.getId() != null ? l.getId() : 0L))
                .map(LabelInfo::new)
                .collect(Collectors.toList()));
        detail.setAssignees(card.getAssignees().stream()
                .sorted(Comparator.comparing(u -> u.getEmail() != null ? u.getEmail() : ""))
                .map(UserInfo::new)
                .collect(Collectors.toList()));
        detail.setChecklistItems(checklistItems);
        detail.setComments(comments);
        detail.setRegisterDate(card.getRegisterDate());
        detail.setUpdateDate(card.getUpdateDate());
        return detail;
    }

}
