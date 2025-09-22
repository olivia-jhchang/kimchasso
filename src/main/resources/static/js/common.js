$(function() {

    $(function() {
        $('body').on('click', 'a[data-page]', function(e) {
            e.preventDefault();
            let pageValue = $(this).data("page");
            const currentPath = window.location.pathname;

            const parts = (pageValue || "").toString().split('#');
            let page = parts[0];
            const anchor = parts.length > 1 ? parts[1] : null;

            if (typeof isFormDirty !== 'undefined' && isFormDirty &&
                (currentPath.includes('/save') || currentPath.includes('/modify'))) {

                let destinationUrl = "/" + page;
                if (page === "mypage") {
                    const memberNum = $("#mypage").data("member-num");
                    destinationUrl = "/mypage/" + memberNum;
                } else if (page === "") {
                    destinationUrl = "/";
                }

                // 이동할 주소를 임시로 저장하고, 경고 팝업을 띄운 뒤, 함수를 종료합니다.
                pendingNavigationUrl = destinationUrl;
                $('#popup-dirty-form-warning').show();
                return;
            }

            $(this).closest('.alert-popup, .popup-wrap').hide();
            $('#popup-overlay').hide();

            if (page === "mypage") {
                const memberNum = $("#mypage").data("member-num");
                page = page + "/" + memberNum;
            }

            if (page === "") {
                $("#content").load("/main-content", function () {
                    if (anchor) scrollToAnchor(anchor);
                    isFormDirty = false;
                });
                history.pushState({path: "/"}, '', "/");
                return;
            }

            const url = "/" + page;
            let urlToLoad = url;

            const pathSegments = page.split('/');
            if ((pathSegments[0] === 'customer' || pathSegments[0] === 'nav') && pathSegments.length > 1) {
                // 실제 AJAX로 불러올 주소는 껍데기인 /customer로 변경
                urlToLoad = '/' + pathSegments[0];
            }

            $(document).off('.admin .customer .request .popup .cs');
            $('#content').off('.admin .customer .request .cs');

            $("#content").load(urlToLoad, function (response, status, xhr) {
                if (xhr.status === 401) {
                    $('#popup-login-required').show();
                }
                if (typeof isFormDirty !== 'undefined') {
                    isFormDirty = false; // 페이지 로드 후 상태 초기화
                }
            });
            if (anchor) scrollToAnchor(anchor);
            const historyUrl = anchor ? url + "#" + anchor : url;
            history.pushState({path: historyUrl}, '', historyUrl); // 주소창 URL 변경
        });

        function scrollToAnchor(anchorId) {
            const $target = $('#' + anchorId);
            if ($target.length) {
                $('html, body').animate({
                    scrollTop: $target.offset().top - 60 // 헤더 높이(60px)만큼 빼서 정확한 위치로 이동
                }, 800);
            }
        }
    });
});

//     $(function (){
//     const urlParams = new URLSearchParams(window.location.search);
//     if (urlParams.get('error') === 'unauthorized') {
//     history.replaceState({}, null, location.pathname);
// }
// })

    const urlParams = new URLSearchParams(window.location.search);
    if (urlParams.has('loginRequired')) {
        $('#popup-login-required').show(); // 1단계에서 만든 팝업을 띄웁니다.

        const newUrl = window.location.pathname;
        history.replaceState({}, document.title, newUrl);
    }

    $(function(){
    $.get("/login/status", function(res){
        if(res.isLogin){
            $("#login")
                .text("로그아웃")
                .attr("data-page", "")
                .attr("id", "logout");
            $("#mypage")
                .removeClass("none");
        } else {
            $("#login")
                .text("로그인")
                .attr("data-page", "login/loginForm");
            $("#mypage")
                .addClass("none");
        }
    });
});

$(document).off('click').on("click", "#logout", function(e){
    e.preventDefault();
    e.stopImmediatePropagation();

    $('#popup-logout, #popup-overlay').show();
});

$(document).on("click", "#logout-confirm-btn", function() {
    $.ajax({
        url: "/logout",
        type: "GET",
        success: function(res) {
            if (res.code === 200) {
                // 성공 시 메인 페이지로 이동
                location.replace('/');
            } else {
                customAlert('알림', "로그아웃 중 문제가 발생했습니다.");
            }
        },
        error: function(xhr) {
            customAlert("로그아웃 실패", xhr.status);
        },
        complete: function() {
            // 성공/실패와 관계없이 팝업을 닫습니다.
            $(".popup-wrap, #popup-overlay").hide();
        }
    });
});

//로그인/회원가입
$(document).off("click", "#btnCheckCompany")
    .on("click", "#btnCheckCompany", function() {
    let data = {
        company_num: $("#company_num").val(),
        company_name: $("#company_name").val()
    };

    $.ajax({
        type: "POST",
        url: "/register/check",
        contentType: "application/json",
        data: JSON.stringify(data),
        success: function(res) {
            if (res.code === 200) {
                customAlert('알림', res.message);
                $("#register-step1").hide();
                $("#register-step2").show();
                $("#checked_company_num").val(data.company_num);
                $("#checked_company_name").val(data.company_name);
            } else if (res.code === 409) {
                $.get("/common/registerror_popup2", function(html) {
                    $("body").append(html);
                });
            } else {
                $.get("/common/registerror_popup1", function(html) {
                    $("body").append(html);
                });
            }
        }
    });
});

$(document).on("change", "#agreeTerms, #agreeTerms2", function() {
    const isAllChecked = $("#agreeTerms").is(":checked") && $("#agreeTerms2").is(":checked");
    $("#btnNextStep").prop("disabled", !isAllChecked);
});

$(document).on("click", "#btnNextStep", function() {
    $("#register-step2").hide();
    $("#register-step3").show();
});

$(document).on("click", "#btnRegisterFinal", function() {
    let data = {
        company_num: $("#checked_company_num").val(),
        company_name: $("#checked_company_name").val(),
        manager_phone: $("#manager_phone").val(),
        email: $("#email").val(),
        phone_num: $("#phone_num").val(),
        phone_promo: $("#phone_promo").is(":checked") ? "Y" : "N",
        email_promo: $("#email_promo").is(":checked") ? "Y" : "N"
    };

    if (data.company_name.toLowerCase() === "administrator") {
        customAlert('알림', "해당 회사명은 사용할 수 없습니다.");
        return;
    }

    $.ajax({
        type: "POST",
        url: "/register",
        contentType: "application/json",
        data: JSON.stringify(data),
        success: function (res) {
            if (res.code === 200) {
                $("#content").load("/welcome");
            } else {
                customAlert('알림', res.message);
            }
        }
    });

    $(function () {
        const $content = $("#content");

        $content.on('click', '#btn-go-login', function () {
            $content.load('/login/loginForm');
            history.pushState({ path: "login" }, '', login);;
        });

        $content.on('click', '#btn-go-home', function () {
            location.href = "/"; // 메인 페이지로 전체 이동
        });
    });
});

/*입력된 숫자에 콤마*/
function formatNumberWithCommas(value) {
    // 1. 입력된 값에서 숫자 이외의 모든 문자(콤마 포함)를 제거
    const number = String(value).replace(/[^0-9]/g, '');
    // 2. 숫자에 콤마를 추가하여 반환
    return number.replace(/\B(?=(\d{3})+(?!\d))/g, ',');
}

let loadingTimer;

// AJAX 요청이 시작될 때 로딩 화면을 표시합니다
$(document).ajaxStart(function() {
    loadingTimer = setTimeout(function() {
        $('#global-loader').show();
    }, 50);
});


// 모든 AJAX 요청이 끝났을 때 로딩 화면을 숨깁니다
$(document).ajaxStop(function() {
    //만약 로딩이 너무 빨리끝나면..?
    clearTimeout(loadingTimer);
    // 로딩이 너무 빨리 끝나서 깜빡이는 것을 방지하기 위해 약간의 지연을 줍니다.
    $('#global-loader').hide();
});