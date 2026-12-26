const BOARD_BACKGROUNDS = ["ocean", "emerald", "sunset", "violet", "rose", "slate", "midnight", "sky"];
const COVER_COLORS = ["", "#61bd4f", "#f2d600", "#ff9f1a", "#eb5a46", "#c377e0", "#0079bf", "#00c2e0", "#344563"];

const boardId = Number($('#boardPageBody').attr('data-board-id'));
let boardData = null;
let currentUser = null;
let activeCard = null;
let activeListMenuId = null;

// Drag & Drop state
let dragType = null; // 'card' | 'list'
let draggedCardId = null;
let draggedListId = null;

$(function() {
    $.ajaxSetup({ xhrFields: { withCredentials: true } });

    loadCurrentUser();
    loadBoard();

    $('#boardTitleInput').on('blur', saveBoardTitle).on('keydown', function(e) {
        if (e.key === 'Enter') { $(this).blur(); }
    });

    $('#modalCardTitle').on('blur', saveCardTitle).on('keydown', function(e) {
        if (e.key === 'Enter') { $(this).blur(); }
    });

    $('#filterQuery').on('input', renderBoard);
    $('#filterLabel').on('change', renderBoard);
    $('#filterMember').on('change', renderBoard);
});

function loadCurrentUser() {
    $.get('/api/users/me').done(function(res) {
        currentUser = res.extra.user;
        if (currentUser) {
            $('#userEmailLabel').text(currentUser.email);
            $('#userAvatar').text((currentUser.email || 'U').charAt(0).toUpperCase());
            $('#userPill').show();
        }
        renderDrawer();
    });
}

function loadBoard() {
    $.get('/api/boards/' + boardId).done(function(res) {
        boardData = res.extra.board;
        document.title = boardData.title + ' - Cyrello';
        applyBoardTheme(boardData.background);
        $('#boardTitleInput').val(boardData.title);
        $('#boardStarBtn').text(boardData.starred ? '★' : '☆').toggleClass('starred', !!boardData.starred);
        $('#drawerBoardDesc').val(boardData.description || '');
        $('#archiveBoardBtn').text(boardData.archived ? '↩ 보드 복원하기' : '🗄 보드 보관하기');

        renderFilterOptions();
        renderMembersStrip();
        renderBoard();
        renderDrawer();
    }).fail(function(err) {
        if (err.status === 401) {
            window.location.href = '/';
        } else {
            alert('보드를 불러올 수 없습니다.');
            window.location.href = '/';
        }
    });
}

function applyBoardTheme(bg) {
    const theme = bg || 'ocean';
    $('#boardPageBody').attr('class', 'board-page bg-' + theme);
}

function renderFilterOptions() {
    const prevLabel = $('#filterLabel').val();
    const prevMember = $('#filterMember').val();

    const $labelSel = $('#filterLabel').empty().append('<option value="">모든 라벨</option>');
    (boardData.labels || []).forEach(function(l) {
        $labelSel.append($('<option>').val(l.id).text(l.name || l.color));
    });
    $labelSel.val(prevLabel);

    const $memSel = $('#filterMember').empty().append('<option value="">모든 담당자</option>');
    (boardData.members || []).forEach(function(m) {
        $memSel.append($('<option>').val(m.id).text(m.email));
    });
    $memSel.val(prevMember);
}

function renderMembersStrip() {
    const $strip = $('#boardMembersStrip').empty();
    (boardData.members || []).slice(0, 6).forEach(function(m) {
        $strip.append(
            $('<span>').addClass('cy-avatar sm').attr('title', m.email).text(avatarInitial(m.email))
        );
    });
}

function clearFilters() {
    $('#filterQuery').val('');
    $('#filterLabel').val('');
    $('#filterMember').val('');
    renderBoard();
}

function cardMatchesFilters(card) {
    const q = $.trim($('#filterQuery').val()).toLowerCase();
    const labelId = $('#filterLabel').val();
    const memberId = $('#filterMember').val();

    if (q && !(card.title || '').toLowerCase().includes(q)) {
        return false;
    }
    if (labelId && !(card.labels || []).some(l => String(l.id) === String(labelId))) {
        return false;
    }
    if (memberId && !(card.assignees || []).some(u => u.id === memberId)) {
        return false;
    }
    return true;
}

function renderBoard() {
    if (!boardData) return;
    const $canvas = $('#boardCanvas').empty();

    (boardData.lists || []).forEach(function(list) {
        const $list = $('<div>')
            .addClass('kanban-list')
            .attr('data-list-id', list.id)
            .attr('draggable', true);

        // List drag events (for reordering lists)
        $list.on('dragstart', function(e) {
            if ($(e.target).closest('.kanban-card').length > 0) return;
            dragType = 'list';
            draggedListId = list.id;
            $list.addClass('dragging-list');
            e.originalEvent.dataTransfer.effectAllowed = 'move';
            e.originalEvent.dataTransfer.setData('text/plain', 'list:' + list.id);
        });
        $list.on('dragend', function() {
            dragType = null;
            draggedListId = null;
            $('.kanban-list').removeClass('dragging-list drag-over-list');
        });
        $list.on('dragover', function(e) {
            e.preventDefault();
            $list.addClass('drag-over-list');
        });
        $list.on('dragleave', function(e) {
            if (!$list[0].contains(e.relatedTarget)) {
                $list.removeClass('drag-over-list');
            }
        });
        $list.on('drop', function(e) {
            e.preventDefault();
            $list.removeClass('drag-over-list');
            if (dragType === 'list' && draggedListId && draggedListId !== list.id) {
                reorderListsByDrop(draggedListId, list.id);
            } else if (dragType === 'card' && draggedCardId) {
                // Dropped onto empty area of list -> append to end
                const targetCount = $(this).find('.kanban-card').length;
                moveCardApi(draggedCardId, list.id, targetCount);
            }
        });

        // Header
        const $header = $('<div>').addClass('list-header');
        const $titleInput = $('<input>')
            .attr('type', 'text')
            .attr('maxlength', 100)
            .addClass('list-title-input')
            .val(list.title)
            .on('blur', function() {
                const newTitle = $.trim($(this).val());
                if (newTitle && newTitle !== list.title) {
                    updateListTitle(list.id, newTitle);
                } else {
                    $(this).val(list.title);
                }
            })
            .on('keydown', function(e) {
                if (e.key === 'Enter') $(this).blur();
            });

        const visibleCards = (list.cards || []).filter(cardMatchesFilters);
        const $count = $('<span>').addClass('list-count').text(visibleCards.length);
        const $menuBtn = $('<button>')
            .addClass('list-menu-btn')
            .text('⋯')
            .attr('title', '리스트 옵션')
            .on('click', function() { openListActionModal(list); });

        $header.append($titleInput, $count, $menuBtn);

        // Cards Container
        const $cards = $('<div>').addClass('list-cards').attr('data-list-id', list.id);
        visibleCards.forEach(function(card, idx) {
            const $card = createCardElement(card, list.id, idx);
            $cards.append($card);
        });

        // Footer (Add Card)
        const $footer = $('<div>').addClass('list-footer');
        const $addBtn = $('<button>')
            .addClass('add-card-trigger')
            .text('+ 카드 추가')
            .on('click', function() {
                showAddCardForm($footer, list.id);
            });
        $footer.append($addBtn);

        $list.append($header, $cards, $footer);
        $canvas.append($list);
    });

    // Add List column
    const $addListWrap = $('<div>').addClass('add-list-wrapper');
    const $addListBtn = $('<button>')
        .addClass('add-list-trigger')
        .text('+ 다른 리스트 추가')
        .on('click', function() {
            showAddListForm($addListWrap);
        });
    $addListWrap.append($addListBtn);
    $canvas.append($addListWrap);
}

function createCardElement(card, listId, index) {
    const $card = $('<div>')
        .addClass('kanban-card')
        .attr('data-card-id', card.id)
        .attr('data-list-id', listId)
        .attr('draggable', true)
        .on('click', function() {
            openCardModal(card.id);
        });

    $card.on('dragstart', function(e) {
        e.stopPropagation();
        dragType = 'card';
        draggedCardId = card.id;
        setTimeout(function() { $card.addClass('dragging-card'); }, 0);
        e.originalEvent.dataTransfer.effectAllowed = 'move';
        e.originalEvent.dataTransfer.setData('text/plain', 'card:' + card.id);
    });
    $card.on('dragend', function() {
        dragType = null;
        draggedCardId = null;
        $('.kanban-card').removeClass('dragging-card drop-before');
        $('.kanban-list').removeClass('drag-over-list');
    });
    $card.on('dragover', function(e) {
        if (dragType !== 'card') return;
        e.preventDefault();
        e.stopPropagation();
        $('.kanban-card').removeClass('drop-before');
        $card.addClass('drop-before');
    });
    $card.on('drop', function(e) {
        if (dragType !== 'card' || !draggedCardId) return;
        e.preventDefault();
        e.stopPropagation();
        $('.kanban-card').removeClass('drop-before');
        if (draggedCardId !== card.id) {
            moveCardApi(draggedCardId, listId, index);
        }
    });

    if (card.coverColor) {
        $card.append($('<div>').addClass('card-cover').css('background-color', card.coverColor));
    }

    const $body = $('<div>').addClass('card-body-inner');

    if (card.labels && card.labels.length > 0) {
        const $labels = $('<div>').addClass('card-labels');
        card.labels.forEach(function(l) {
            $labels.append(
                $('<span>').addClass('label-pill').css('background-color', l.color).text(l.name || '')
            );
        });
        $body.append($labels);
    }

    $body.append(
        $('<div>').addClass('card-title-text' + (card.completed ? ' completed' : '')).text(card.title)
    );

    const $badges = $('<div>').addClass('card-badges');
    let hasBadges = false;

    if (card.dueDate) {
        hasBadges = true;
        const badgeClass = getDueBadgeClass(card.dueDate, card.completed);
        $badges.append(
            $('<span>').addClass('card-badge ' + badgeClass)
                .text('📅 ' + moment(card.dueDate).format('MM/DD'))
        );
    }
    if (card.hasDescription) {
        hasBadges = true;
        $badges.append($('<span>').addClass('card-badge').attr('title', '설명 있음').text('≡'));
    }
    if (card.checklistTotal > 0) {
        hasBadges = true;
        const allDone = card.checklistCompleted === card.checklistTotal;
        $badges.append(
            $('<span>').addClass('card-badge' + (allDone ? ' checklist-done' : ''))
                .text('☑ ' + card.checklistCompleted + '/' + card.checklistTotal)
        );
    }
    if (card.commentCount > 0) {
        hasBadges = true;
        $badges.append($('<span>').addClass('card-badge').text('💬 ' + card.commentCount));
    }
    if (hasBadges) {
        $body.append($badges);
    }

    if (card.assignees && card.assignees.length > 0) {
        const $assignees = $('<div>').addClass('card-assignees');
        card.assignees.forEach(function(u) {
            $assignees.append($('<span>').addClass('cy-avatar sm').attr('title', u.email).text(avatarInitial(u.email)));
        });
        $body.append($assignees);
    }

    $card.append($body);
    return $card;
}

function showAddCardForm($footer, listId) {
    $footer.empty();
    const $form = $('<div>').addClass('add-card-form');
    const $ta = $('<textarea>').attr('rows', 3).attr('maxlength', 200).attr('placeholder', '카드 제목을 입력하세요...');
    const $actions = $('<div>').addClass('d-flex align-items-center').css('gap', '6px');
    const $save = $('<button>').addClass('btn btn-primary btn-sm font-weight-bold').text('카드 추가');
    const $cancel = $('<button>').addClass('btn btn-light btn-sm').text('✕');

    const submit = function() {
        const title = $.trim($ta.val());
        if (!title) return;
        $.ajax({
            url: '/api/lists/' + listId + '/cards',
            type: 'POST',
            contentType: 'application/json; charset=UTF-8',
            data: JSON.stringify({ title: title }),
            success: loadBoard
        });
    };

    $save.on('click', submit);
    $ta.on('keydown', function(e) {
        if (e.key === 'Enter' && !e.shiftKey) {
            e.preventDefault();
            submit();
        } else if (e.key === 'Escape') {
            renderBoard();
        }
    });
    $cancel.on('click', renderBoard);

    $actions.append($save, $cancel);
    $form.append($ta, $actions);
    $footer.append($form);
    $ta.focus();
}

function showAddListForm($wrap) {
    $wrap.empty();
    const $form = $('<div>').addClass('add-list-form');
    const $input = $('<input>').attr('type', 'text').attr('maxlength', 100).attr('placeholder', '리스트 제목을 입력하세요...');
    const $actions = $('<div>').addClass('d-flex align-items-center').css('gap', '6px');
    const $save = $('<button>').addClass('btn btn-primary btn-sm font-weight-bold').text('리스트 추가');
    const $cancel = $('<button>').addClass('btn btn-light btn-sm').text('✕');

    const submit = function() {
        const title = $.trim($input.val());
        if (!title) return;
        $.ajax({
            url: '/api/boards/' + boardId + '/lists',
            type: 'POST',
            contentType: 'application/json; charset=UTF-8',
            data: JSON.stringify({ title: title }),
            success: loadBoard
        });
    };

    $save.on('click', submit);
    $input.on('keydown', function(e) {
        if (e.key === 'Enter') {
            e.preventDefault();
            submit();
        } else if (e.key === 'Escape') {
            renderBoard();
        }
    });
    $cancel.on('click', renderBoard);

    $actions.append($save, $cancel);
    $form.append($input, $actions);
    $wrap.append($form);
    $input.focus();
}

function moveCardApi(cardId, targetListId, position) {
    $.ajax({
        url: '/api/cards/' + cardId + '/move',
        type: 'PUT',
        contentType: 'application/json; charset=UTF-8',
        data: JSON.stringify({ targetListId: targetListId, position: position }),
        success: loadBoard
    });
}

function reorderListsByDrop(fromListId, toListId) {
    const ids = (boardData.lists || []).map(l => l.id);
    const fromIdx = ids.indexOf(fromListId);
    const toIdx = ids.indexOf(toListId);
    if (fromIdx < 0 || toIdx < 0) return;
    ids.splice(fromIdx, 1);
    ids.splice(toIdx, 0, fromListId);

    $.ajax({
        url: '/api/boards/' + boardId + '/lists/reorder',
        type: 'PUT',
        contentType: 'application/json; charset=UTF-8',
        data: JSON.stringify({ listIds: ids }),
        success: loadBoard
    });
}

function updateListTitle(listId, title) {
    $.ajax({
        url: '/api/lists/' + listId,
        type: 'PUT',
        contentType: 'application/json; charset=UTF-8',
        data: JSON.stringify({ title: title }),
        success: loadBoard
    });
}

// Board header & drawer actions
function saveBoardTitle() {
    const title = $.trim($('#boardTitleInput').val());
    if (!title || !boardData || title === boardData.title) {
        if (boardData) $('#boardTitleInput').val(boardData.title);
        return;
    }
    $.ajax({
        url: '/api/boards/' + boardId,
        type: 'PUT',
        contentType: 'application/json; charset=UTF-8',
        data: JSON.stringify({ title: title }),
        success: loadBoard
    });
}

function toggleBoardStar() {
    $.ajax({
        url: '/api/boards/' + boardId,
        type: 'PUT',
        contentType: 'application/json; charset=UTF-8',
        data: JSON.stringify({ starred: !boardData.starred }),
        success: loadBoard
    });
}

function toggleBoardDrawer() {
    $('#boardDrawer').toggleClass('open');
}

function renderDrawer() {
    if (!boardData) return;

    const $sw = $('#drawerBgSwatches').empty();
    BOARD_BACKGROUNDS.forEach(function(bg) {
        $sw.append(
            $('<div>')
                .addClass('bg-swatch bg-' + bg + (boardData.background === bg ? ' selected' : ''))
                .on('click', function() {
                    $.ajax({
                        url: '/api/boards/' + boardId,
                        type: 'PUT',
                        contentType: 'application/json; charset=UTF-8',
                        data: JSON.stringify({ background: bg }),
                        success: loadBoard
                    });
                })
        );
    });

    const isOwner = currentUser && boardData.owner && currentUser.id === boardData.owner.id;
    $('#deleteBoardBtn').toggle(!!isOwner);

    const $members = $('#drawerMembersList').empty();
    (boardData.members || []).forEach(function(m) {
        const memberIsOwner = boardData.owner && m.id === boardData.owner.id;
        const $row = $('<div>').addClass('d-flex align-items-center justify-content-between mb-1');
        const $info = $('<div>').addClass('d-flex align-items-center').css('gap', '6px');
        $info.append($('<span>').addClass('cy-avatar sm').text(avatarInitial(m.email)));
        $info.append($('<span>').css('font-size', '12px').text(m.email + (memberIsOwner ? ' (소유자)' : '')));
        $row.append($info);

        if (!memberIsOwner && (isOwner || (currentUser && currentUser.id === m.id))) {
            $row.append(
                $('<button>').addClass('btn btn-link btn-sm text-danger p-0').text('제거')
                    .on('click', function() { removeMember(m.id); })
            );
        }
        $members.append($row);
    });

    const $labels = $('#drawerLabelsList').empty();
    (boardData.labels || []).forEach(function(l) {
        const $row = $('<div>').addClass('d-flex align-items-center justify-content-between mb-1');
        $row.append(
            $('<span>').addClass('label-pill flex-fill mr-2').css({ 'background-color': l.color, 'height': '22px', 'line-height': '22px' })
                .text(l.name || '(이름 없음)')
        );
        $row.append(
            $('<button>').addClass('btn btn-link btn-sm text-danger p-0').text('삭제')
                .on('click', function() { deleteLabel(l.id); })
        );
        $labels.append($row);
    });

    const $archived = $('#drawerArchivedItems').empty();
    const archLists = boardData.archivedLists || [];
    const archCards = boardData.archivedCards || [];
    if (archLists.length === 0 && archCards.length === 0) {
        $archived.append($('<div>').addClass('text-muted').text('보관된 항목이 없습니다.'));
    } else {
        archLists.forEach(function(l) {
            const $item = $('<div>').addClass('d-flex justify-content-between align-items-center mb-1 p-1 bg-white rounded border');
            $item.append($('<span>').text('[리스트] ' + l.title));
            $item.append($('<button>').addClass('btn btn-link btn-sm p-0').text('복원').on('click', function() {
                $.ajax({
                    url: '/api/lists/' + l.id,
                    type: 'PUT',
                    contentType: 'application/json; charset=UTF-8',
                    data: JSON.stringify({ archived: false }),
                    success: loadBoard
                });
            }));
            $archived.append($item);
        });
        archCards.forEach(function(c) {
            const $item = $('<div>').addClass('d-flex justify-content-between align-items-center mb-1 p-1 bg-white rounded border');
            $item.append($('<span>').text('[카드] ' + c.title));
            $item.append($('<button>').addClass('btn btn-link btn-sm p-0').text('복원').on('click', function() {
                $.ajax({
                    url: '/api/cards/' + c.id,
                    type: 'PUT',
                    contentType: 'application/json; charset=UTF-8',
                    data: JSON.stringify({ archived: false }),
                    success: loadBoard
                });
            }));
            $archived.append($item);
        });
    }
}

function saveBoardDescription() {
    $.ajax({
        url: '/api/boards/' + boardId,
        type: 'PUT',
        contentType: 'application/json; charset=UTF-8',
        data: JSON.stringify({ description: $('#drawerBoardDesc').val() }),
        success: function() {
            loadBoard();
            alert('보드 설명이 저장되었습니다.');
        }
    });
}

function inviteMember() {
    const email = $.trim($('#inviteEmailInput').val());
    if (!email) return false;
    $.ajax({
        url: '/api/boards/' + boardId + '/members',
        type: 'POST',
        contentType: 'application/json; charset=UTF-8',
        data: JSON.stringify({ email: email }),
        success: function() {
            $('#inviteEmailInput').val('');
            loadBoard();
        },
        error: function(err) {
            const code = err.responseJSON ? err.responseJSON.code : 0;
            if (code === 4207) alert('가입되지 않은 이메일입니다.');
            else if (code === 4208) alert('이미 보드에 참여 중인 멤버입니다.');
            else alert('멤버 초대에 실패했습니다.');
        }
    });
    return false;
}

function removeMember(memberId) {
    if (!confirm('이 멤버를 보드에서 제거하시겠습니까?')) return;
    $.ajax({
        url: '/api/boards/' + boardId + '/members/' + memberId,
        type: 'DELETE',
        success: loadBoard
    });
}

function createLabel() {
    const name = $.trim($('#newLabelName').val());
    const color = $('#newLabelColor').val();
    $.ajax({
        url: '/api/boards/' + boardId + '/labels',
        type: 'POST',
        contentType: 'application/json; charset=UTF-8',
        data: JSON.stringify({ name: name, color: color }),
        success: function() {
            $('#newLabelName').val('');
            loadBoard();
        }
    });
    return false;
}

function deleteLabel(labelId) {
    if (!confirm('이 라벨을 삭제하시겠습니까?')) return;
    $.ajax({
        url: '/api/boards/' + boardId + '/labels/' + labelId,
        type: 'DELETE',
        success: loadBoard
    });
}

function toggleBoardArchive() {
    $.ajax({
        url: '/api/boards/' + boardId,
        type: 'PUT',
        contentType: 'application/json; charset=UTF-8',
        data: JSON.stringify({ archived: !boardData.archived }),
        success: loadBoard
    });
}

function deleteCurrentBoard() {
    if (!confirm('정말 이 보드와 모든 리스트/카드를 영구 삭제하시겠습니까?')) return;
    $.ajax({
        url: '/api/boards/' + boardId,
        type: 'DELETE',
        success: function() { window.location.href = '/'; }
    });
}

// List Action Modal
function openListActionModal(list) {
    activeListMenuId = list.id;
    $('#listActionModalTitle').text(list.title);
    const $sel = $('#moveAllTargetListSelect').empty();
    (boardData.lists || []).forEach(function(l) {
        if (l.id !== list.id) {
            $sel.append($('<option>').val(l.id).text(l.title));
        }
    });
    $('#listActionModal').modal('show');
}

function archiveListFromMenu() {
    $.ajax({
        url: '/api/lists/' + activeListMenuId,
        type: 'PUT',
        contentType: 'application/json; charset=UTF-8',
        data: JSON.stringify({ archived: true }),
        success: function() {
            $('#listActionModal').modal('hide');
            loadBoard();
        }
    });
}

function archiveAllCardsInListFromMenu() {
    $.post('/api/lists/' + activeListMenuId + '/archive-cards').done(function() {
        $('#listActionModal').modal('hide');
        loadBoard();
    });
}

function moveAllCardsFromMenu() {
    const targetListId = Number($('#moveAllTargetListSelect').val());
    if (!targetListId) {
        alert('이동할 리스트가 없습니다.');
        return;
    }
    $.ajax({
        url: '/api/lists/' + activeListMenuId + '/move-cards',
        type: 'POST',
        contentType: 'application/json; charset=UTF-8',
        data: JSON.stringify({ targetListId: targetListId }),
        success: function() {
            $('#listActionModal').modal('hide');
            loadBoard();
        }
    });
}

function deleteListFromMenu() {
    if (!confirm('이 리스트와 내부 카드를 모두 삭제하시겠습니까?')) return;
    $.ajax({
        url: '/api/lists/' + activeListMenuId,
        type: 'DELETE',
        success: function() {
            $('#listActionModal').modal('hide');
            loadBoard();
        }
    });
}

// Card Detail Modal
function openCardModal(cardId) {
    $.get('/api/cards/' + cardId).done(function(res) {
        activeCard = res.extra.card;
        renderCardModal();
        $('#cardDetailModal').modal('show');
    });
}

function refreshActiveCard() {
    if (!activeCard) return;
    $.get('/api/cards/' + activeCard.id).done(function(res) {
        activeCard = res.extra.card;
        renderCardModal();
        loadBoard();
    });
}

function renderCardModal() {
    if (!activeCard) return;

    if (activeCard.coverColor) {
        $('#modalCoverBar').css('background-color', activeCard.coverColor).show();
    } else {
        $('#modalCoverBar').hide();
    }

    $('#modalCardTitle').val(activeCard.title);
    $('#modalCardListTitle').text(activeCard.listTitle);
    $('#modalCardDescription').val(activeCard.description || '');
    $('#modalArchivedNotice').toggle(!!activeCard.archived);
    $('#modalCompletedNotice').toggle(!!activeCard.completed);
    $('#modalCompleteBtn').text(activeCard.completed ? '↩ 완료 취소' : '✓ 완료로 표시');
    $('#modalArchiveBtn').text(activeCard.archived ? '↩ 카드 복원' : '🗄 보관하기');

    // Labels display
    const labels = activeCard.labels || [];
    if (labels.length > 0) {
        $('#modalLabelsDisplayWrap').show();
        const $ld = $('#modalLabelsDisplay').empty();
        labels.forEach(function(l) {
            $ld.append($('<span>').addClass('label-pill').css({ 'background-color': l.color, 'height': '22px', 'line-height': '22px' }).text(l.name || ''));
        });
    } else {
        $('#modalLabelsDisplayWrap').hide();
    }

    // Assignees display
    const assignees = activeCard.assignees || [];
    if (assignees.length > 0) {
        $('#modalAssigneesDisplayWrap').show();
        const $ad = $('#modalAssigneesDisplay').empty();
        assignees.forEach(function(u) {
            $ad.append($('<span>').addClass('cy-avatar sm').attr('title', u.email).text(avatarInitial(u.email)));
        });
    } else {
        $('#modalAssigneesDisplayWrap').hide();
    }

    // Due date display
    if (activeCard.dueDate) {
        $('#modalDueDisplayWrap').show();
        const cls = getDueBadgeClass(activeCard.dueDate, activeCard.completed);
        $('#modalDueDisplay').html('<span class="card-badge ' + cls + '">' + moment(activeCard.dueDate).format('YYYY-MM-DD HH:mm') + '</span>');
        $('#modalDueDateInput').val(moment(activeCard.dueDate).format('YYYY-MM-DDTHH:mm'));
    } else {
        $('#modalDueDisplayWrap').hide();
        $('#modalDueDateInput').val('');
    }

    // Label picker
    const $lp = $('#modalLabelPicker').empty();
    (boardData.labels || []).forEach(function(l) {
        const selected = labels.some(cl => cl.id === l.id);
        $lp.append(
            $('<div>').addClass('label-toggle-item').css('background-color', l.color)
                .append($('<span>').text(l.name || '(이름 없음)'))
                .append($('<span>').text(selected ? '✓' : ''))
                .on('click', function() { toggleCardLabel(l.id); })
        );
    });

    // Assignee picker
    const $ap = $('#modalAssigneePicker').empty();
    (boardData.members || []).forEach(function(m) {
        const selected = assignees.some(au => au.id === m.id);
        $ap.append(
            $('<button>').addClass('sidebar-btn d-flex justify-content-between align-items-center')
                .css('font-size', '12px')
                .append($('<span>').text(m.email.split('@')[0]))
                .append($('<span>').text(selected ? '✓' : ''))
                .on('click', function() { toggleCardAssignee(m.id); })
        );
    });

    // Cover picker
    const $cp = $('#modalCoverPicker').empty();
    COVER_COLORS.forEach(function(c) {
        const $sw = $('<div>')
            .addClass('cover-swatch' + ((activeCard.coverColor || '') === c ? ' selected' : ''))
            .css('background', c || '#e2e4e6')
            .attr('title', c || '커버 없음')
            .on('click', function() {
                $.ajax({
                    url: '/api/cards/' + activeCard.id,
                    type: 'PUT',
                    contentType: 'application/json; charset=UTF-8',
                    data: JSON.stringify({ coverColor: c }),
                    success: refreshActiveCard
                });
            });
        $cp.append($sw);
    });

    // Move list select
    const $moveSel = $('#modalMoveListSelect').empty();
    (boardData.lists || []).forEach(function(l) {
        $moveSel.append($('<option>').val(l.id).text(l.title).prop('selected', l.id === activeCard.listId));
    });

    // Checklist
    const items = activeCard.checklistItems || [];
    const doneCount = items.filter(i => i.completed).length;
    if (items.length > 0) {
        const pct = Math.round((doneCount / items.length) * 100);
        $('#checklistRatioText').text('(' + doneCount + '/' + items.length + ', ' + pct + '%)');
        $('#checklistProgressWrap').show();
        $('#checklistProgressBar').css('width', pct + '%').toggleClass('done', pct === 100);
    } else {
        $('#checklistRatioText').text('');
        $('#checklistProgressWrap').hide();
    }

    const $cl = $('#modalChecklistItems').empty();
    items.forEach(function(item) {
        const $row = $('<div>').addClass('checklist-row');
        const $cb = $('<input>').attr('type', 'checkbox').prop('checked', item.completed)
            .on('change', function() {
                $.ajax({
                    url: '/api/cards/' + activeCard.id + '/checklists/' + item.id,
                    type: 'PUT',
                    contentType: 'application/json; charset=UTF-8',
                    data: JSON.stringify({ completed: $(this).is(':checked') }),
                    success: refreshActiveCard
                });
            });
        const $txt = $('<span>').addClass('flex-fill' + (item.completed ? ' done' : '')).css('font-size', '13px').text(item.content);
        const $del = $('<button>').addClass('btn btn-link btn-sm text-danger p-0').text('삭제')
            .on('click', function() {
                $.ajax({
                    url: '/api/cards/' + activeCard.id + '/checklists/' + item.id,
                    type: 'DELETE',
                    success: refreshActiveCard
                });
            });
        $row.append($cb, $txt, $del);
        $cl.append($row);
    });

    // Comments
    const $cm = $('#modalComments').empty();
    (activeCard.comments || []).forEach(function(c) {
        const authorEmail = c.author ? c.author.email : 'unknown';
        const canDelete = currentUser && (
            (c.author && c.author.id === currentUser.id) ||
            (boardData.owner && boardData.owner.id === currentUser.id)
        );
        const $item = $('<div>').addClass('comment-item');
        const $top = $('<div>').addClass('d-flex justify-content-between align-items-center mb-1');
        $top.append(
            $('<div>').css('font-size', '12px')
                .append($('<strong>').text(authorEmail + ' '))
                .append($('<span>').addClass('text-muted').text(moment(c.registerDate).format('YYYY-MM-DD HH:mm')))
        );
        if (canDelete) {
            $top.append($('<button>').addClass('btn btn-link btn-sm text-danger p-0').text('삭제').on('click', function() {
                $.ajax({
                    url: '/api/cards/' + activeCard.id + '/comments/' + c.id,
                    type: 'DELETE',
                    success: refreshActiveCard
                });
            }));
        }
        $item.append($top, $('<div>').css({ 'font-size': '13px', 'white-space': 'pre-wrap' }).text(c.content));
        $cm.append($item);
    });
}

function saveCardTitle() {
    if (!activeCard) return;
    const title = $.trim($('#modalCardTitle').val());
    if (!title || title === activeCard.title) {
        $('#modalCardTitle').val(activeCard.title);
        return;
    }
    $.ajax({
        url: '/api/cards/' + activeCard.id,
        type: 'PUT',
        contentType: 'application/json; charset=UTF-8',
        data: JSON.stringify({ title: title }),
        success: refreshActiveCard
    });
}

function saveCardDescription() {
    if (!activeCard) return;
    $.ajax({
        url: '/api/cards/' + activeCard.id,
        type: 'PUT',
        contentType: 'application/json; charset=UTF-8',
        data: JSON.stringify({ description: $('#modalCardDescription').val() }),
        success: refreshActiveCard
    });
}

function toggleCardCompleted() {
    if (!activeCard) return;
    $.ajax({
        url: '/api/cards/' + activeCard.id,
        type: 'PUT',
        contentType: 'application/json; charset=UTF-8',
        data: JSON.stringify({ completed: !activeCard.completed }),
        success: refreshActiveCard
    });
}

function toggleCardArchive() {
    if (!activeCard) return;
    $.ajax({
        url: '/api/cards/' + activeCard.id,
        type: 'PUT',
        contentType: 'application/json; charset=UTF-8',
        data: JSON.stringify({ archived: !activeCard.archived }),
        success: function() {
            $('#cardDetailModal').modal('hide');
            loadBoard();
        }
    });
}

function saveCardDueDate() {
    const val = $('#modalDueDateInput').val();
    if (!val) return;
    $.ajax({
        url: '/api/cards/' + activeCard.id,
        type: 'PUT',
        contentType: 'application/json; charset=UTF-8',
        data: JSON.stringify({ dueDate: val + ':00' }),
        success: refreshActiveCard
    });
}

function clearCardDueDate() {
    $.ajax({
        url: '/api/cards/' + activeCard.id,
        type: 'PUT',
        contentType: 'application/json; charset=UTF-8',
        data: JSON.stringify({ clearDueDate: true }),
        success: refreshActiveCard
    });
}

function toggleCardLabel(labelId) {
    $.ajax({
        url: '/api/cards/' + activeCard.id + '/labels/' + labelId,
        type: 'PUT',
        success: refreshActiveCard
    });
}

function toggleCardAssignee(userId) {
    $.ajax({
        url: '/api/cards/' + activeCard.id + '/assignees/' + userId,
        type: 'PUT',
        success: refreshActiveCard
    });
}

function moveCardFromModal() {
    const targetListId = Number($('#modalMoveListSelect').val());
    if (!targetListId || targetListId === activeCard.listId) return;
    $.ajax({
        url: '/api/cards/' + activeCard.id + '/move',
        type: 'PUT',
        contentType: 'application/json; charset=UTF-8',
        data: JSON.stringify({ targetListId: targetListId, position: 9999 }),
        success: refreshActiveCard
    });
}

function deleteCardFromModal() {
    if (!confirm('이 카드를 영구 삭제하시겠습니까?')) return;
    $.ajax({
        url: '/api/cards/' + activeCard.id,
        type: 'DELETE',
        success: function() {
            $('#cardDetailModal').modal('hide');
            loadBoard();
        }
    });
}

function addChecklistItem() {
    const content = $.trim($('#newChecklistContent').val());
    if (!content) return false;
    $.ajax({
        url: '/api/cards/' + activeCard.id + '/checklists',
        type: 'POST',
        contentType: 'application/json; charset=UTF-8',
        data: JSON.stringify({ content: content }),
        success: function() {
            $('#newChecklistContent').val('');
            refreshActiveCard();
        }
    });
    return false;
}

function addComment() {
    const content = $.trim($('#newCommentContent').val());
    if (!content) return false;
    $.ajax({
        url: '/api/cards/' + activeCard.id + '/comments',
        type: 'POST',
        contentType: 'application/json; charset=UTF-8',
        data: JSON.stringify({ content: content }),
        success: function() {
            $('#newCommentContent').val('');
            refreshActiveCard();
        }
    });
    return false;
}

function getDueBadgeClass(dueDate, completed) {
    if (completed) return 'due-done';
    const due = moment(dueDate);
    if (due.isBefore(moment())) return 'due-overdue';
    if (due.isBefore(moment().add(24, 'hours'))) return 'due-soon';
    return '';
}

function avatarInitial(email) {
    return (email || 'U').charAt(0).toUpperCase();
}

function logout() {
    $.post('/api/users/logout').always(function() {
        window.location.href = '/';
    });
}
