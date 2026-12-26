package com.cyzest.cyrello.service;

import com.cyzest.cyrello.dao.*;
import com.cyzest.cyrello.dto.BoardDtos.*;
import com.cyzest.cyrello.dto.CardDtos.CardSummary;
import com.cyzest.cyrello.dto.UserInfo;
import com.cyzest.cyrello.exception.BoardExceptionType;
import com.cyzest.cyrello.exception.CommonExceptionType;
import io.github.cyzest.commons.spring.model.BasedException;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@AllArgsConstructor
@Transactional
public class BoardService {

    private static final List<String[]> DEFAULT_LABELS = Arrays.asList(
            new String[]{"우선순위 높음", "#eb5a46"},
            new String[]{"진행 중", "#f2d600"},
            new String[]{"기능 개발", "#0079bf"},
            new String[]{"디자인", "#c377e0"},
            new String[]{"완료", "#61bd4f"},
            new String[]{"참고", "#ff9f1a"}
    );

    private static final Set<String> VALID_BACKGROUNDS = new HashSet<>(Arrays.asList(
            "ocean", "emerald", "sunset", "violet", "rose", "slate", "midnight", "sky"
    ));

    private final BoardRepository boardRepository;
    private final BoardListRepository boardListRepository;
    private final CardRepository cardRepository;
    private final LabelRepository labelRepository;
    private final ChecklistItemRepository checklistItemRepository;
    private final CommentRepository commentRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public List<BoardSummary> getBoards(String userId, boolean includeArchived) throws BasedException {
        User user = getUser(userId);
        List<Board> boards = boardRepository.findAccessibleBoards(user, includeArchived);
        return boards.stream().map(board -> {
            int listCount = (int) boardListRepository.countByBoardAndArchived(board, false);
            int cardCount = cardRepository.findByBoardAndArchived(board, false).size();
            int memberCount = board.getMembers().size();
            return new BoardSummary(board, memberCount, listCount, cardCount);
        }).collect(Collectors.toList());
    }

    public BoardSummary createBoard(String userId, BoardCreateParam param) throws BasedException {
        User user = getUser(userId);
        LocalDateTime now = LocalDateTime.now();

        Board board = new Board();
        board.setTitle(param.getTitle().trim());
        board.setDescription(param.getDescription());
        board.setBackground(normalizeBackground(param.getBackground()));
        board.setOwner(user);
        board.setMembers(new HashSet<>(Collections.singletonList(user)));
        board.setRegisterDate(now);
        board.setUpdateDate(now);
        board = boardRepository.saveAndFlush(board);

        createDefaultLabels(board);

        int listCount = 0;
        if (param.isCreateDefaultLists()) {
            createListInternal(board, "할 일 (To Do)", 0, now);
            createListInternal(board, "진행 중 (Doing)", 1, now);
            createListInternal(board, "완료 (Done)", 2, now);
            listCount = 3;
        }

        return new BoardSummary(board, 1, listCount, 0);
    }

    public BoardSummary createSampleBoard(String userId) throws BasedException {
        User user = getUser(userId);
        LocalDateTime now = LocalDateTime.now();

        Board board = new Board();
        board.setTitle("프로젝트 관리 보드");
        board.setDescription("Cyrello 트렐로 스타일 샘플 보드입니다. 카드를 드래그해 상태를 이동하거나 클릭해 세부 내용을 편집해 보세요.");
        board.setBackground("ocean");
        board.setStarred(true);
        board.setOwner(user);
        board.setMembers(new HashSet<>(Collections.singletonList(user)));
        board.setRegisterDate(now);
        board.setUpdateDate(now);
        board = boardRepository.saveAndFlush(board);

        List<Label> labels = createDefaultLabels(board);
        Label labelUrgent = labels.get(0);
        Label labelDoing = labels.get(1);
        Label labelFeature = labels.get(2);
        Label labelDesign = labels.get(3);
        Label labelDone = labels.get(4);

        BoardList todo = createListInternal(board, "백로그 / 할 일", 0, now);
        BoardList doing = createListInternal(board, "진행 중", 1, now);
        BoardList review = createListInternal(board, "검토 중", 2, now);
        BoardList done = createListInternal(board, "완료", 3, now);

        Card c1 = createCardInternal(todo, user, "요구사항 정의서 작성",
                "트렐로 주요 기능 범위와 우선순위를 정리합니다.\n- 보드/리스트/카드 CRUD\n- 드래그 앤 드롭\n- 라벨/체크리스트/댓글",
                0, now.plusDays(3), false, "#0079bf", Arrays.asList(labelFeature, labelUrgent), now);
        addChecklistInternal(c1, "핵심 기능 목록 정리", true, 0, now);
        addChecklistInternal(c1, "API 명세서 검토", false, 1, now);
        addChecklistInternal(c1, "팀원 리뷰 요청", false, 2, now);
        addCommentInternal(c1, user, "초안 작성을 마쳤습니다. 추가 아이디어가 있으면 댓글로 남겨주세요!", now);

        createCardInternal(todo, user, "디자인 시스템 컬러 선정",
                "보드 배경 테마와 라벨 컬러 팔레트를 정의합니다.",
                1, now.plusDays(5), false, "#c377e0", Collections.singletonList(labelDesign), now);

        Card c3 = createCardInternal(doing, user, "드래그 앤 드롭 인터랙션 구현",
                "HTML5 Drag & Drop API로 리스트 간 카드 이동과 순서 변경을 지원합니다.",
                0, now.plusDays(1), false, null, Arrays.asList(labelFeature, labelDoing), now);
        addChecklistInternal(c3, "같은 리스트 내 카드 재정렬", true, 0, now);
        addChecklistInternal(c3, "다른 리스트로 카드 이동", true, 1, now);
        addChecklistInternal(c3, "리스트 순서 변경", false, 2, now);

        createCardInternal(review, user, "카드 상세 모달 UX 개선",
                "체크리스트 진행률 바와 마감일 배지 스타일을 확인합니다.",
                0, now.minusDays(1), false, "#ff9f1a", Collections.singletonList(labelDesign), now);

        createCardInternal(done, user, "Spring Boot 프로젝트 환경 설정",
                "JPA, Security, H2, Lombok 설정을 완료했습니다.",
                0, null, true, "#61bd4f", Collections.singletonList(labelDone), now);

        return new BoardSummary(board, 1, 4, 5);
    }

    @Transactional(readOnly = true)
    public BoardDetail getBoardDetail(String userId, long boardId) throws BasedException {
        User user = getUser(userId);
        Board board = getAccessibleBoard(user, boardId);

        List<BoardList> allLists = boardListRepository.findByBoardOrderByPositionAscIdAsc(board);
        List<Card> allCards = cardRepository.findAllByBoard(board);
        List<Label> labels = labelRepository.findByBoardOrderByIdAsc(board);

        Map<Long, List<CardSummary>> cardsByListId = new HashMap<>();
        List<CardSummary> archivedCards = new ArrayList<>();

        for (Card card : allCards) {
            List<ChecklistItem> items = checklistItemRepository.findByCardOrderByPositionAscIdAsc(card);
            int checklistTotal = items.size();
            int checklistCompleted = (int) items.stream().filter(ChecklistItem::isCompleted).count();
            int commentCount = commentRepository.findByCardOrderByRegisterDateDescIdDesc(card).size();
            CardSummary summary = new CardSummary(card, checklistTotal, checklistCompleted, commentCount);

            if (card.isArchived()) {
                archivedCards.add(summary);
            } else {
                cardsByListId.computeIfAbsent(card.getBoardList().getId(), k -> new ArrayList<>()).add(summary);
            }
        }

        List<BoardListInfo> activeLists = new ArrayList<>();
        List<BoardListInfo> archivedLists = new ArrayList<>();
        for (BoardList list : allLists) {
            List<CardSummary> listCards = cardsByListId.getOrDefault(list.getId(), Collections.emptyList());
            BoardListInfo info = new BoardListInfo(list, listCards);
            if (list.isArchived()) {
                archivedLists.add(info);
            } else {
                activeLists.add(info);
            }
        }

        List<UserInfo> members = board.getMembers().stream()
                .sorted(Comparator.comparing(u -> u.getEmail() != null ? u.getEmail() : ""))
                .map(UserInfo::new)
                .collect(Collectors.toList());

        BoardDetail detail = new BoardDetail();
        detail.setId(board.getId());
        detail.setTitle(board.getTitle());
        detail.setDescription(board.getDescription());
        detail.setBackground(board.getBackground());
        detail.setStarred(board.isStarred());
        detail.setArchived(board.isArchived());
        detail.setOwner(new UserInfo(board.getOwner()));
        detail.setMembers(members);
        detail.setLabels(labels.stream().map(LabelInfo::new).collect(Collectors.toList()));
        detail.setLists(activeLists);
        detail.setArchivedLists(archivedLists);
        detail.setArchivedCards(archivedCards);
        detail.setRegisterDate(board.getRegisterDate());
        detail.setUpdateDate(board.getUpdateDate());
        return detail;
    }

    public BoardSummary updateBoard(String userId, long boardId, BoardUpdateParam param) throws BasedException {
        User user = getUser(userId);
        Board board = getAccessibleBoard(user, boardId);

        if (param.getTitle() != null && !param.getTitle().isBlank()) {
            board.setTitle(param.getTitle().trim());
        }
        if (param.getDescription() != null) {
            board.setDescription(param.getDescription());
        }
        if (param.getBackground() != null) {
            board.setBackground(normalizeBackground(param.getBackground()));
        }
        if (param.getStarred() != null) {
            board.setStarred(param.getStarred());
        }
        if (param.getArchived() != null) {
            board.setArchived(param.getArchived());
        }
        board.setUpdateDate(LocalDateTime.now());
        boardRepository.saveAndFlush(board);

        int listCount = (int) boardListRepository.countByBoardAndArchived(board, false);
        int cardCount = cardRepository.findByBoardAndArchived(board, false).size();
        return new BoardSummary(board, board.getMembers().size(), listCount, cardCount);
    }

    public void deleteBoard(String userId, long boardId) throws BasedException {
        User user = getUser(userId);
        Board board = boardRepository.findById(boardId)
                .orElseThrow(() -> new BasedException(BoardExceptionType.NOT_EXIST_BOARD));
        if (!board.getOwner().getId().equals(user.getId())) {
            throw new BasedException(CommonExceptionType.FORBIDDEN);
        }

        List<Card> cards = cardRepository.findAllByBoard(board);
        if (!cards.isEmpty()) {
            checklistItemRepository.deleteByCardIn(cards);
            commentRepository.deleteByCardIn(cards);
            cardRepository.deleteAll(cards);
        }

        List<BoardList> lists = boardListRepository.findByBoardOrderByPositionAscIdAsc(board);
        boardListRepository.deleteAll(lists);

        List<Label> labels = labelRepository.findByBoardOrderByIdAsc(board);
        labelRepository.deleteAll(labels);

        boardRepository.delete(board);
    }

    public UserInfo inviteMember(String userId, long boardId, MemberInviteParam param) throws BasedException {
        User user = getUser(userId);
        Board board = getAccessibleBoard(user, boardId);

        User member = userRepository.findByEmail(param.getEmail().trim())
                .orElseThrow(() -> new BasedException(BoardExceptionType.NOT_EXIST_MEMBER_EMAIL));

        boolean alreadyMember = board.getMembers().stream().anyMatch(m -> m.getId().equals(member.getId()));
        if (alreadyMember) {
            throw new BasedException(BoardExceptionType.ALREADY_BOARD_MEMBER);
        }

        board.getMembers().add(member);
        board.setUpdateDate(LocalDateTime.now());
        boardRepository.saveAndFlush(board);
        return new UserInfo(member);
    }

    public void removeMember(String userId, long boardId, String memberId) throws BasedException {
        User user = getUser(userId);
        Board board = getAccessibleBoard(user, boardId);

        if (board.getOwner().getId().equals(memberId)) {
            throw new BasedException(BoardExceptionType.CANNOT_REMOVE_OWNER);
        }

        if (!board.getOwner().getId().equals(user.getId()) && !user.getId().equals(memberId)) {
            throw new BasedException(CommonExceptionType.FORBIDDEN);
        }

        board.getMembers().removeIf(m -> m.getId().equals(memberId));
        board.setUpdateDate(LocalDateTime.now());
        boardRepository.saveAndFlush(board);
    }

    public LabelInfo createLabel(String userId, long boardId, LabelParam param) throws BasedException {
        User user = getUser(userId);
        Board board = getAccessibleBoard(user, boardId);

        Label label = new Label();
        label.setName(param.getName() != null ? param.getName().trim() : "");
        label.setColor(param.getColor().trim());
        label.setBoard(board);
        return new LabelInfo(labelRepository.saveAndFlush(label));
    }

    public LabelInfo updateLabel(String userId, long boardId, long labelId, LabelParam param) throws BasedException {
        User user = getUser(userId);
        Board board = getAccessibleBoard(user, boardId);

        Label label = labelRepository.findById(labelId)
                .orElseThrow(() -> new BasedException(BoardExceptionType.NOT_EXIST_LABEL));
        if (!label.getBoard().getId().equals(board.getId())) {
            throw new BasedException(BoardExceptionType.INVALID_BOARD_RELATION);
        }
        if (param.getName() != null) {
            label.setName(param.getName().trim());
        }
        if (param.getColor() != null && !param.getColor().isBlank()) {
            label.setColor(param.getColor().trim());
        }
        return new LabelInfo(labelRepository.saveAndFlush(label));
    }

    public void deleteLabel(String userId, long boardId, long labelId) throws BasedException {
        User user = getUser(userId);
        Board board = getAccessibleBoard(user, boardId);

        Label label = labelRepository.findById(labelId)
                .orElseThrow(() -> new BasedException(BoardExceptionType.NOT_EXIST_LABEL));
        if (!label.getBoard().getId().equals(board.getId())) {
            throw new BasedException(BoardExceptionType.INVALID_BOARD_RELATION);
        }

        List<Card> cards = cardRepository.findByLabelsContaining(label);
        for (Card card : cards) {
            card.getLabels().remove(label);
        }
        cardRepository.saveAll(cards);
        labelRepository.delete(label);
    }

    public BoardListInfo createList(String userId, long boardId, ListCreateParam param) throws BasedException {
        User user = getUser(userId);
        Board board = getAccessibleBoard(user, boardId);
        LocalDateTime now = LocalDateTime.now();

        int nextPos = (int) boardListRepository.countByBoardAndArchived(board, false);
        BoardList list = createListInternal(board, param.getTitle().trim(), nextPos, now);
        board.setUpdateDate(now);
        boardRepository.saveAndFlush(board);

        return new BoardListInfo(list, Collections.emptyList());
    }

    public void reorderLists(String userId, long boardId, ListReorderParam param) throws BasedException {
        User user = getUser(userId);
        Board board = getAccessibleBoard(user, boardId);

        List<BoardList> boardLists = boardListRepository.findByBoardAndArchivedOrderByPositionAscIdAsc(board, false);
        Map<Long, BoardList> byId = boardLists.stream().collect(Collectors.toMap(BoardList::getId, l -> l));

        int pos = 0;
        Set<Long> updated = new HashSet<>();
        LocalDateTime now = LocalDateTime.now();
        for (Long listId : param.getListIds()) {
            BoardList list = byId.get(listId);
            if (list != null && updated.add(listId)) {
                list.setPosition(pos++);
                list.setUpdateDate(now);
            }
        }
        for (BoardList list : boardLists) {
            if (!updated.contains(list.getId())) {
                list.setPosition(pos++);
                list.setUpdateDate(now);
            }
        }
        boardListRepository.saveAll(boardLists);
    }

    public BoardListInfo updateList(String userId, long listId, ListUpdateParam param) throws BasedException {
        User user = getUser(userId);
        BoardList list = boardListRepository.findById(listId)
                .orElseThrow(() -> new BasedException(BoardExceptionType.NOT_EXIST_LIST));
        getAccessibleBoard(user, list.getBoard().getId());

        if (param.getTitle() != null && !param.getTitle().isBlank()) {
            list.setTitle(param.getTitle().trim());
        }
        if (param.getArchived() != null) {
            list.setArchived(param.getArchived());
        }
        list.setUpdateDate(LocalDateTime.now());
        list = boardListRepository.saveAndFlush(list);

        return new BoardListInfo(list, Collections.emptyList());
    }

    public void deleteList(String userId, long listId) throws BasedException {
        User user = getUser(userId);
        BoardList list = boardListRepository.findById(listId)
                .orElseThrow(() -> new BasedException(BoardExceptionType.NOT_EXIST_LIST));
        Board board = getAccessibleBoard(user, list.getBoard().getId());

        List<Card> cards = cardRepository.findByBoardListOrderByPositionAscIdAsc(list);
        if (!cards.isEmpty()) {
            checklistItemRepository.deleteByCardIn(cards);
            commentRepository.deleteByCardIn(cards);
            cardRepository.deleteAll(cards);
        }
        boardListRepository.delete(list);

        List<BoardList> remaining = boardListRepository.findByBoardAndArchivedOrderByPositionAscIdAsc(board, false);
        for (int i = 0; i < remaining.size(); i++) {
            remaining.get(i).setPosition(i);
        }
        boardListRepository.saveAll(remaining);
    }

    public void archiveAllCardsInList(String userId, long listId) throws BasedException {
        User user = getUser(userId);
        BoardList list = boardListRepository.findById(listId)
                .orElseThrow(() -> new BasedException(BoardExceptionType.NOT_EXIST_LIST));
        getAccessibleBoard(user, list.getBoard().getId());

        List<Card> cards = cardRepository.findByBoardListAndArchivedOrderByPositionAscIdAsc(list, false);
        LocalDateTime now = LocalDateTime.now();
        for (Card card : cards) {
            card.setArchived(true);
            card.setUpdateDate(now);
        }
        cardRepository.saveAll(cards);
    }

    public void moveAllCardsToList(String userId, long sourceListId, long targetListId) throws BasedException {
        if (sourceListId == targetListId) {
            return;
        }
        User user = getUser(userId);
        BoardList source = boardListRepository.findById(sourceListId)
                .orElseThrow(() -> new BasedException(BoardExceptionType.NOT_EXIST_LIST));
        BoardList target = boardListRepository.findById(targetListId)
                .orElseThrow(() -> new BasedException(BoardExceptionType.NOT_EXIST_LIST));
        Board board = getAccessibleBoard(user, source.getBoard().getId());
        if (!target.getBoard().getId().equals(board.getId())) {
            throw new BasedException(BoardExceptionType.INVALID_BOARD_RELATION);
        }

        List<Card> sourceCards = cardRepository.findByBoardListAndArchivedOrderByPositionAscIdAsc(source, false);
        int startPos = (int) cardRepository.countByBoardListAndArchived(target, false);
        LocalDateTime now = LocalDateTime.now();
        for (int i = 0; i < sourceCards.size(); i++) {
            Card card = sourceCards.get(i);
            card.setBoardList(target);
            card.setPosition(startPos + i);
            card.setUpdateDate(now);
        }
        cardRepository.saveAll(sourceCards);
    }

    public User getUser(String userId) throws BasedException {
        return userRepository.findById(userId)
                .orElseThrow(() -> new BasedException(CommonExceptionType.UNAUTHORIZED));
    }

    public Board getAccessibleBoard(User user, long boardId) throws BasedException {
        Board board = boardRepository.findById(boardId)
                .orElseThrow(() -> new BasedException(BoardExceptionType.NOT_EXIST_BOARD));
        boolean isOwner = board.getOwner().getId().equals(user.getId());
        boolean isMember = board.getMembers().stream().anyMatch(m -> m.getId().equals(user.getId()));
        if (!isOwner && !isMember) {
            throw new BasedException(CommonExceptionType.FORBIDDEN);
        }
        return board;
    }

    private String normalizeBackground(String background) {
        if (background == null || !VALID_BACKGROUNDS.contains(background)) {
            return "ocean";
        }
        return background;
    }

    private List<Label> createDefaultLabels(Board board) {
        List<Label> created = new ArrayList<>();
        for (String[] def : DEFAULT_LABELS) {
            Label label = new Label();
            label.setName(def[0]);
            label.setColor(def[1]);
            label.setBoard(board);
            created.add(labelRepository.saveAndFlush(label));
        }
        return created;
    }

    private BoardList createListInternal(Board board, String title, int position, LocalDateTime now) {
        BoardList list = new BoardList();
        list.setTitle(title);
        list.setPosition(position);
        list.setBoard(board);
        list.setRegisterDate(now);
        list.setUpdateDate(now);
        return boardListRepository.saveAndFlush(list);
    }

    private Card createCardInternal(BoardList list, User creator, String title, String description,
                                    int position, LocalDateTime dueDate, boolean completed,
                                    String coverColor, List<Label> labels, LocalDateTime now) {
        Card card = new Card();
        card.setBoardList(list);
        card.setCreator(creator);
        card.setTitle(title);
        card.setDescription(description);
        card.setPosition(position);
        card.setDueDate(dueDate);
        card.setCompleted(completed);
        card.setCoverColor(coverColor);
        card.setLabels(new HashSet<>(labels));
        card.setAssignees(new HashSet<>(Collections.singletonList(creator)));
        card.setRegisterDate(now);
        card.setUpdateDate(now);
        return cardRepository.saveAndFlush(card);
    }

    private void addChecklistInternal(Card card, String content, boolean completed, int position, LocalDateTime now) {
        ChecklistItem item = new ChecklistItem();
        item.setCard(card);
        item.setContent(content);
        item.setCompleted(completed);
        item.setPosition(position);
        item.setRegisterDate(now);
        checklistItemRepository.saveAndFlush(item);
    }

    private void addCommentInternal(Card card, User author, String content, LocalDateTime now) {
        Comment comment = new Comment();
        comment.setCard(card);
        comment.setAuthor(author);
        comment.setContent(content);
        comment.setRegisterDate(now);
        comment.setUpdateDate(now);
        commentRepository.saveAndFlush(comment);
    }

}
