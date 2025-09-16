// 페이지 로드 시 또는 AJAX로 콘텐츠가 로드될 때마다 실행될 초기화 함수
function applyValidation() {

    // [1] 사업자등록번호: 숫자만, 자동 하이픈 (-)
    // 사용법: <input type="text" class="format-brn">
    $(document).off('input.brn').on('input.brn', '.format-brn', function() {
        let value = $(this).val().replace(/[^0-9]/g, '');
        let formatted = '';
        if (value.length > 3) {
            formatted += value.substring(0, 3) + '-';
            if (value.length > 5) {
                formatted += value.substring(3, 5) + '-';
                formatted += value.substring(5, 10);
            } else {
                formatted += value.substring(3);
            }
        } else {
            formatted = value;
        }
        $(this).val(formatted);
    });

    // [2] 연락처(전화번호): 숫자만, 자동 하이픈 (-)
    // 사용법: <input type="text" class="format-phone">
    $(document).off('input.phone').on('input.phone', '.format-phone', function() {
        let value = $(this).val().replace(/[^0-9]/g, '');
        let formatted = '';
        if (value.length > 2 && value.startsWith('02')) { // 서울 지역번호
            if (value.length <= 6) {
                formatted = value.substring(0, 2) + '-' + value.substring(2);
            } else if (value.length <= 10) {
                formatted = value.substring(0, 2) + '-' + value.substring(2, 6) + '-' + value.substring(6);
            } else {
                formatted = value.substring(0, 2) + '-' + value.substring(2, 6) + '-' + value.substring(6, 10);
            }
        } else if (value.length > 3) { // 그 외 번호
            if (value.length <= 7) {
                formatted = value.substring(0, 3) + '-' + value.substring(3);
            } else if (value.length <= 11) {
                formatted = value.substring(0, 3) + '-' + value.substring(3, 7) + '-' + value.substring(7);
            } else {
                formatted = value.substring(0, 3) + '-' + value.substring(3, 7) + '-' + value.substring(7, 11);
            }
        } else {
            formatted = value;
        }
        $(this).val(formatted);
    });

    // [3] 금액: 숫자만, 자동 콤마 (,)
    // 사용법: <input type="text" class="format-amount">
    $(document).off('input.amount').on('input.amount', '.format-amount', function() {
        let value = $(this).val().replace(/[^0-9]/g, '');
        $(this).val(value.replace(/\B(?=(\d{3})+(?!\d))/g, ','));
    });

    // [4] 숫자만 입력
    // 사용법: <input type="text" class="format-number-only">
    $(document).off('input.numberOnly').on('input.numberOnly', '.format-number-only', function() {
        $(this).val($(this).val().replace(/[^0-9]/g, ''));
    });
}

// 최초 페이지 로드 시 적용
$(document).ready(function() {
    applyValidation();

    // AJAX로 콘텐츠가 로드될 때마다 다시 적용 (SPA 환경 대응)
    // #content 영역에 내용이 바뀔 때마다 applyValidation() 함수를 호출합니다.
    const observer = new MutationObserver(function(mutations) {
        mutations.forEach(function(mutation) {
            if (mutation.addedNodes.length) {
                applyValidation();
            }
        });
    });
    const contentNode = document.getElementById('content');
    if (contentNode) {
        observer.observe(contentNode, { childList: true, subtree: true });
    }
});