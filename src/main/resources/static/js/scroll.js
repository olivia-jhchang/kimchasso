function initFullpage() {
    const $footer = $(".footer-wrap");
    const $introWrap = $("#intro-wrap");
    if (!$introWrap.length) return;

    const $sections = $introWrap.find(".section");
    const sectionCount = $sections.length;
    let idx = 0;
    let locked = false;


    // wheel 이벤트 위임
    $(document).off("wheel.fullpage").on("wheel.fullpage", "#intro-wrap", function (e) {
        if (locked) { e.preventDefault(); return; }

        const $wrap = $(this);
        const $sections = $wrap.find(".section");
        const delta = e.originalEvent.deltaY;

        if (delta > 0) { // 아래로
            if (idx < $sections.length - 1) {
                idx++;
                scrollToSection($wrap, idx);
            } else {
                $footer.addClass("visible"); // 마지막 이후 → footer 등장
            }
        } else if (delta < 0) { // 위로
            if ($footer.hasClass("visible")) {
                $footer.removeClass("visible");
            } else if (idx > 0) {
                idx--;
                scrollToSection($wrap, idx);
            }
        }
        e.preventDefault();
    });

    // 키보드 이벤트
    $(document).off("keydown.fullpage").on("keydown.fullpage", function (e) {
        const $wrap = $("#intro-wrap");
        if ($wrap.length === 0) return;

        const $sections = $wrap.find(".section");
        let changed = false;

        if (e.key === "ArrowDown" || e.key === "PageDown") {
            if (idx < $sections.length - 1) { idx++; changed = true; }
            else $footer.addClass("visible");
        } else if (e.key === "ArrowUp" || e.key === "PageUp") {
            if ($footer.hasClass("visible")) $footer.removeClass("visible");
            else if (idx > 0) { idx--; changed = true; }
        }

        if (changed) scrollToSection($wrap, idx);
    });

    function scrollToSection($wrap, i) {
        locked = true;
        const sectionH = $wrap.innerHeight();
        $wrap.stop().animate(
            { scrollTop: sectionH * i },
            700,
            () => locked = false
        );
    }

    function scrollToAnchor() {
        // URL에서 # 뒤의 앵커 이름을 가져옵니다. (예: #about)
        const anchor = window.location.hash.substring(1);
        if (anchor) {
            // 앵커 이름과 동일한 id를 가진 섹션을 찾습니다.
            let targetIndex = -1;
            $sections.each(function(i) {
                if ($(this).attr('id') === anchor) {
                    targetIndex = i;
                    return false; // 루프 종료
                }
            });

            // 해당 섹션이 존재하면, 그 위치로 스크롤합니다.
            if (targetIndex !== -1) {
                // 부드러운 효과를 위해 약간의 지연 후 스크롤
                setTimeout(() => {
                    scrollToSection($introWrap, targetIndex);
                }, 100);
            }
        }
    }
    scrollToAnchor();
}