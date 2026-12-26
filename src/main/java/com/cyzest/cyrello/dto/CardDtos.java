package com.cyzest.cyrello.dto;

import com.cyzest.cyrello.dao.Card;
import com.cyzest.cyrello.dao.ChecklistItem;
import com.cyzest.cyrello.dao.Comment;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class CardDtos {

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CardCreateParam {
        @NotBlank
        @Size(max = 200)
        private String title;

        @Size(max = 4000)
        private String description;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CardUpdateParam {
        @Size(max = 200)
        private String title;

        @Size(max = 4000)
        private String description;

        private LocalDateTime dueDate;

        private Boolean clearDueDate;

        private Boolean completed;

        private Boolean archived;

        @Size(max = 20)
        private String coverColor;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CardMoveParam {
        @NotNull
        private Long targetListId;

        @NotNull
        private Integer position;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ChecklistItemParam {
        @NotBlank
        @Size(max = 200)
        private String content;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ChecklistItemUpdateParam {
        @Size(max = 200)
        private String content;

        private Boolean completed;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CommentParam {
        @NotBlank
        @Size(max = 2000)
        private String content;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ChecklistItemInfo {
        private Long id;
        private String content;
        private boolean completed;
        private int position;
        private LocalDateTime registerDate;

        public ChecklistItemInfo(ChecklistItem item) {
            this.id = item.getId();
            this.content = item.getContent();
            this.completed = item.isCompleted();
            this.position = item.getPosition();
            this.registerDate = item.getRegisterDate();
        }
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CommentInfo {
        private Long id;
        private String content;
        private UserInfo author;
        private LocalDateTime registerDate;
        private LocalDateTime updateDate;

        public CommentInfo(Comment comment) {
            this.id = comment.getId();
            this.content = comment.getContent();
            this.author = comment.getAuthor() != null ? new UserInfo(comment.getAuthor()) : null;
            this.registerDate = comment.getRegisterDate();
            this.updateDate = comment.getUpdateDate();
        }
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CardSummary {
        private Long id;
        private Long listId;
        private String listTitle;
        private String title;
        private boolean hasDescription;
        private int position;
        private LocalDateTime dueDate;
        private boolean completed;
        private boolean archived;
        private String coverColor;
        private List<BoardDtos.LabelInfo> labels;
        private List<UserInfo> assignees;
        private int checklistTotal;
        private int checklistCompleted;
        private int commentCount;
        private LocalDateTime registerDate;
        private LocalDateTime updateDate;

        public CardSummary(Card card, int checklistTotal, int checklistCompleted, int commentCount) {
            this.id = card.getId();
            this.listId = card.getBoardList().getId();
            this.listTitle = card.getBoardList().getTitle();
            this.title = card.getTitle();
            this.hasDescription = card.getDescription() != null && !card.getDescription().isBlank();
            this.position = card.getPosition();
            this.dueDate = card.getDueDate();
            this.completed = card.isCompleted();
            this.archived = card.isArchived();
            this.coverColor = card.getCoverColor();
            this.labels = card.getLabels().stream()
                    .sorted(Comparator.comparing(l -> l.getId() != null ? l.getId() : 0L))
                    .map(BoardDtos.LabelInfo::new)
                    .collect(Collectors.toList());
            this.assignees = card.getAssignees().stream()
                    .sorted(Comparator.comparing(u -> u.getEmail() != null ? u.getEmail() : ""))
                    .map(UserInfo::new)
                    .collect(Collectors.toList());
            this.checklistTotal = checklistTotal;
            this.checklistCompleted = checklistCompleted;
            this.commentCount = commentCount;
            this.registerDate = card.getRegisterDate();
            this.updateDate = card.getUpdateDate();
        }
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CardDetail {
        private Long id;
        private Long boardId;
        private Long listId;
        private String listTitle;
        private String title;
        private String description;
        private int position;
        private LocalDateTime dueDate;
        private boolean completed;
        private boolean archived;
        private String coverColor;
        private UserInfo creator;
        private List<BoardDtos.LabelInfo> labels;
        private List<UserInfo> assignees;
        private List<ChecklistItemInfo> checklistItems;
        private List<CommentInfo> comments;
        private LocalDateTime registerDate;
        private LocalDateTime updateDate;
    }

}
