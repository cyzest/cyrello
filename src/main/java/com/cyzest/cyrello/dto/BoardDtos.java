package com.cyzest.cyrello.dto;

import com.cyzest.cyrello.dao.Board;
import com.cyzest.cyrello.dao.BoardList;
import com.cyzest.cyrello.dao.Label;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.validation.constraints.Email;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.List;

public class BoardDtos {

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class BoardCreateParam {
        @NotBlank
        @Size(max = 100)
        private String title;

        @Size(max = 500)
        private String description;

        @Size(max = 40)
        private String background = "ocean";

        private boolean createDefaultLists = true;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class BoardUpdateParam {
        @Size(max = 100)
        private String title;

        @Size(max = 500)
        private String description;

        @Size(max = 40)
        private String background;

        private Boolean starred;

        private Boolean archived;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MemberInviteParam {
        @NotBlank
        @Email
        private String email;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LabelParam {
        @Size(max = 50)
        private String name;

        @NotBlank
        @Size(max = 20)
        private String color;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ListCreateParam {
        @NotBlank
        @Size(max = 100)
        private String title;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ListUpdateParam {
        @Size(max = 100)
        private String title;

        private Boolean archived;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ListReorderParam {
        @NotEmpty
        private List<Long> listIds;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MoveAllCardsParam {
        private Long targetListId;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LabelInfo {
        private Long id;
        private String name;
        private String color;

        public LabelInfo(Label label) {
            this.id = label.getId();
            this.name = label.getName();
            this.color = label.getColor();
        }
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class BoardSummary {
        private Long id;
        private String title;
        private String description;
        private String background;
        private boolean starred;
        private boolean archived;
        private UserInfo owner;
        private int memberCount;
        private int listCount;
        private int cardCount;
        private LocalDateTime registerDate;
        private LocalDateTime updateDate;

        public BoardSummary(Board board, int memberCount, int listCount, int cardCount) {
            this.id = board.getId();
            this.title = board.getTitle();
            this.description = board.getDescription();
            this.background = board.getBackground();
            this.starred = board.isStarred();
            this.archived = board.isArchived();
            this.owner = board.getOwner() != null ? new UserInfo(board.getOwner()) : null;
            this.memberCount = memberCount;
            this.listCount = listCount;
            this.cardCount = cardCount;
            this.registerDate = board.getRegisterDate();
            this.updateDate = board.getUpdateDate();
        }
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class BoardListInfo {
        private Long id;
        private String title;
        private int position;
        private boolean archived;
        private List<CardDtos.CardSummary> cards;
        private LocalDateTime registerDate;
        private LocalDateTime updateDate;

        public BoardListInfo(BoardList list, List<CardDtos.CardSummary> cards) {
            this.id = list.getId();
            this.title = list.getTitle();
            this.position = list.getPosition();
            this.archived = list.isArchived();
            this.cards = cards;
            this.registerDate = list.getRegisterDate();
            this.updateDate = list.getUpdateDate();
        }
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class BoardDetail {
        private Long id;
        private String title;
        private String description;
        private String background;
        private boolean starred;
        private boolean archived;
        private UserInfo owner;
        private List<UserInfo> members;
        private List<LabelInfo> labels;
        private List<BoardListInfo> lists;
        private List<BoardListInfo> archivedLists;
        private List<CardDtos.CardSummary> archivedCards;
        private LocalDateTime registerDate;
        private LocalDateTime updateDate;
    }

}
