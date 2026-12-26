const BACKGROUNDS = ["ocean", "emerald", "sunset", "violet", "rose", "slate", "midnight", "sky"];
let selectedBg = "ocean";
let showArchived = false;

$(function() {
    $.ajaxSetup({ xhrFields: { withCredentials: true } });

    loadCurrentUser();
    renderBgSwatches();
    loadBoards();

    $('#newBoardTitle').on('input', function() {
        const val = $.trim($(this).val());
        $('#boardPreviewTitle').text(val || '보드 제목 미리보기');
    });
});

function loadCurrentUser() {
    $.get('/api/users/me').done(function(res) {
        const user = res.extra.user;
        if (user) {
            $('#userEmailLabel').text(user.email);
            $('#userAvatar').text((user.email || 'U').charAt(0).toUpperCase());
            $('#userPill').show();
        }
    });
}

function renderBgSwatches() {
    const $row = $('#newBoardBgSwatches').empty();
    BACKGROUNDS.forEach(function(bg) {
        const $s = $('<div>')
            .addClass('bg-swatch bg-' + bg)
            .toggleClass('selected', bg === selectedBg)
            .attr('title', bg)
            .on('click', function() {
                selectedBg = bg;
                $('#newBoardBgSwatches .bg-swatch').removeClass('selected');
                $(this).addClass('selected');
                $('#boardPreview').attr('class', 'board-tile mb-3 bg-' + bg);
            });
        $row.append($s);
    });
}

function loadBoards() {
    $.get('/api/boards?includeArchived=' + showArchived).done(function(res) {
        const boards = res.extra.boards || [];
        const active = boards.filter(b => !b.archived);
        const starred = active.filter(b => b.starred);
        const archived = boards.filter(b => b.archived);

        if (starred.length > 0) {
            $('#starredSection').show();
            renderBoardGrid('#starredBoardsGrid', starred, false);
        } else {
            $('#starredSection').hide();
        }

        renderBoardGrid('#boardsGrid', active, true);

        if (showArchived && archived.length > 0) {
            $('#archivedSection').show();
            renderBoardGrid('#archivedBoardsGrid', archived, false);
        } else {
            $('#archivedSection').hide();
        }
    }).fail(function(err) {
        if (err.status === 401) {
            window.location.href = '/';
        }
    });
}

function renderBoardGrid(selector, boards, includeCreateTile) {
    const $grid = $(selector).empty();
    boards.forEach(function(b) {
        const $tile = $('<a>')
            .addClass('board-tile bg-' + (b.background || 'ocean'))
            .attr('href', '/boards/' + b.id);

        const $content = $('<div>').addClass('board-tile-content');
        $content.append($('<div>').addClass('board-tile-title').text(b.title));

        const $meta = $('<div>').addClass('board-tile-meta');
        $meta.append($('<span>').text('리스트 ' + b.listCount + ' · 카드 ' + b.cardCount + ' · 멤버 ' + b.memberCount));

        const $star = $('<button>')
            .attr('type', 'button')
            .addClass('board-star-btn' + (b.starred ? ' starred' : ''))
            .text(b.starred ? '★' : '☆')
            .attr('title', '즐겨찾기 토글')
            .on('click', function(e) {
                e.preventDefault();
                e.stopPropagation();
                toggleStar(b.id, !b.starred);
            });
        $meta.append($star);

        $tile.append($content).append($meta);
        $grid.append($tile);
    });

    if (includeCreateTile) {
        const $create = $('<div>')
            .addClass('board-tile board-tile-create')
            .on('click', openCreateBoardModal)
            .append($('<div>').html('<div style="font-size:15px;">+ 새 보드 만들기</div><small class="text-muted">클릭하여 보드 생성</small>'));
        $grid.append($create);
    }
}

function toggleStar(boardId, starred) {
    $.ajax({
        url: '/api/boards/' + boardId,
        type: 'PUT',
        contentType: 'application/json; charset=UTF-8',
        data: JSON.stringify({ starred: starred }),
        success: loadBoards
    });
}

function toggleArchived() {
    showArchived = !showArchived;
    $('#toggleArchivedBtn').text(showArchived ? '보관된 보드 숨기기' : '보관된 보드 보기');
    loadBoards();
}

function openCreateBoardModal() {
    $('#newBoardTitle').val('');
    $('#newBoardDesc').val('');
    $('#boardPreviewTitle').text('보드 제목 미리보기');
    selectedBg = 'ocean';
    $('#boardPreview').attr('class', 'board-tile mb-3 bg-ocean');
    renderBgSwatches();
    $('#createDefaultLists').prop('checked', true);
    $('#createBoardModal').modal('show');
    setTimeout(function() { $('#newBoardTitle').focus(); }, 250);
}

function submitCreateBoard() {
    const title = $.trim($('#newBoardTitle').val());
    if (!title) {
        alert('보드 제목을 입력하세요.');
        return false;
    }

    $.ajax({
        url: '/api/boards',
        type: 'POST',
        contentType: 'application/json; charset=UTF-8',
        data: JSON.stringify({
            title: title,
            description: $.trim($('#newBoardDesc').val()),
            background: selectedBg,
            createDefaultLists: $('#createDefaultLists').is(':checked')
        }),
        success: function(res) {
            $('#createBoardModal').modal('hide');
            const created = res.extra.board;
            if (created && created.id) {
                window.location.href = '/boards/' + created.id;
            } else {
                loadBoards();
            }
        },
        error: function(err) {
            alert('보드 생성에 실패했습니다. (' + (err.responseJSON ? err.responseJSON.message : err.status) + ')');
        }
    });
    return false;
}

function createSampleBoard() {
    $.ajax({
        url: '/api/boards/sample',
        type: 'POST',
        contentType: 'application/json; charset=UTF-8',
        success: function(res) {
            const created = res.extra.board;
            if (created && created.id) {
                window.location.href = '/boards/' + created.id;
            } else {
                loadBoards();
            }
        }
    });
}

function logout() {
    $.post('/api/users/logout').always(function() {
        window.location.href = '/';
    });
}
