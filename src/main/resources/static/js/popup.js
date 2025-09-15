var initialFormState = "";

function captureInitialFormState() {
    const $form = $("#content form");
    if ($form.length) {
        initialFormState = $form.serialize();
    } else {
        initialFormState = "";
    }
}

// 팝업 열기
$(document).on("click", "[data-popup]", function (e) {
    e.preventDefault();
    popupTriggerElement = this;
    const target = $(this).data("popup"); // cancel, voucher, adjust, return
    $("#popup-overlay").show();
    $("#popup-" + target).show();
});

// 팝업 닫기
$(document).on("click", ".popup-close, #popup-overlay", function () {
    $(".popup-wrap").hide();
    $("#popup-overlay").hide();
});

// 팝업 닫기 (관리자페이지)
$(document).on("click", ".admin-popup-close, #admin-popup-overlay", function () {
    $(".popup-wrap, #admin-popup-overlay").hide();
});

// // 현재 화면이 바우처인지 정산인지 판단해서 리스트로 이동
// function goListByContext() {
//     if ($("#saveAdjustForm").length || (location.hash || "").startsWith("#adjust")) {
//         location.hash = "adjust-list";
//     } else {
//         location.hash = "voucher-list";
//     }
// }

// 팝업 확인 버튼
$(document).on("click", ".popup-confirm", function () {
    const action = $(this).data("action");

    if (action === "cancel") {
        let mode;
        let requestNum;

        if ($('#request_num_adjust').length > 0) {
            mode = 'adjust';
            requestNum = $('#request_num_adjust').val();
        } else {
            mode = 'voucher';
            requestNum = $('#request_num').val();
        }

        if (!requestNum) {
            alert("신청 번호를 찾을 수 없습니다.");
            return;
        }

        const url = (mode === "voucher")
            ? `/request/delete/${requestNum}`
            : `/request/delete_adjust/${requestNum}`;

        $.ajax({
            type: "GET",
            url: url,
            success: function(res) {
                if (res === "OK") {
                    alert("신청이 정상적으로 취소되었습니다.");
                    $('#content').load('/request/main');
                } else {
                    alert("취소 처리 중 오류가 발생했습니다.");
                }
            },
            error: function(xhr) {
                alert("요청 실패: " + xhr.status);
            },
            complete: function() {
                $(".popup-wrap, #popup-overlay").hide();
            }
        });
        return;
    }

    if (action === "return") {
        // 해시 라우팅으로만 이동
        $('#content').load('/request/main');
        // $(window).trigger("hashchange");
        $(".popup-wrap").hide();
        $("#popup-overlay").hide();
        return;
    }

    // 팝업 첩부파일 삭제
    if (action === "delete-file") {
        if (!popupTriggerElement) return
        
        const type = $(popupTriggerElement).data('target-prefix');

        $('#existing-file-view-' + type).hide();
        $('#new-file-upload-view-' + type).show();
        $('#delete_' + type + '_docs').val('true');

        // 팝업 닫기 및 변수 초기화
        $(".popup-wrap, #popup-overlay").hide();
        popupTriggerElement = null;
        return;
    }

    // 바우처 저장/수정
    if (action === "voucher") {
        const year = $("#yearSelect").val();
        const quarter = $("#quarterSelect").val();
        $("#app_period").val(year + "/" + quarter);

        const fd = new FormData($("#saveRequestForm")[0]);
        const requestNum = ($("#request_num").val() || "").trim();
        const url = requestNum ? `/request/update/${requestNum}` : '/request/save';

        $.ajax({
            type: "POST",
            url,
            data: fd,
            processData: false,
            contentType: false,
            success: function(res) {
                if (res.code === 200) {
                    alert(res.message);
                    // location.hash = "voucher-list";
                    // $(window).trigger("hashchange");
                    $('#content').load('/request/main');
                } else {
                    alert(res.message || "처리 중 오류가 발생했습니다.");
                }
            },
            error: function(xhr) {
                alert("요청 실패: " + (xhr.responseText || xhr.status));
            },
            complete: function() {
                $(".popup-wrap").hide();
                $("#popup-overlay").hide();
            }
        });

        return;
    }

    // === 정산 저장/수정 ===
    if (action === "adjust") {
        const year = $("#yearSelectAdjust").val();
        const quarter = $("#quarterSelectAdjust").val();
        $("#app_period_adjust").val(year + "/" + quarter);

        const fd = new FormData($("#saveAdjustForm")[0]);
        const requestNum = ($("#request_num_adjust").val() || "").trim();
        const url = requestNum ? `/request/update_adjust/${requestNum}` : '/request/save_adjust';

        $.ajax({
            type: "POST",
            url,
            data: fd,
            processData: false,
            contentType: false,
            success: function(res) {
                if (res.code === 200) {
                    alert(res.message);
                    // location.hash = "adjust-list";
                    // $(window).trigger("hashchange");
                    $('#content').load('/request/main');
                } else {
                    alert(res.message || "처리 중 오류가 발생했습니다.");
                }
            },
            error: function(xhr) {
                alert("요청 실패: " + (xhr.responseText || xhr.status));
            },
            complete: function() {
                $(".popup-wrap").hide();
                $("#popup-overlay").hide();
            }
        });

    }
});