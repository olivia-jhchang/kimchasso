let gnbToggling = false;

function gnbMenu(){
  let $dim = $('.gnb-dim');
  let $header = $('.header');
  let $gnbSub = $('.gnb-sub');
  
  let gnbW = [190, 134, 190, 134, 134];
  $header.find('.gnb > li > a').each(function (i) {
    $(this).stop().animate({ width: gnbW[i] }, 300);
  });    

function slidein(index) {
  $header.addClass('on');
  $gnbSub.addClass('on');
  $dim.fadeIn();
  $gnbSub.slideDown();

  $header.find('.gnb > li > a').each(function (i) {
    $(this).stop().animate({ width:176}, 300);
  });
}

  function slideout() {
    $gnbSub.slideUp(function () {
      $header.removeClass('on');
      $gnbSub.removeClass('on');
      $dim.fadeOut();
    });

    $header.find('.gnb > li > a').each(function (i) {
      $(this).stop().animate({ width: gnbW[i] }, 300);
    });  
  }

  $(document).on('mouseover', '.header', function(e) {
    if($('.gnb, .gnb-sub').has(e.target).length){
      clearTimeout(gnbToggling);
      gnbToggling = setTimeout(slidein, 300);
    }else{
				clearTimeout(gnbToggling);
				gnbToggling = setTimeout(slideout, 300);
			}
  });
  $('.gnb, .gnb-sub').on('mouseleave', function(e) {
    clearTimeout(gnbToggling);
    gnbToggling = setTimeout(slideout, 300);
  });

  $(document).on('mouseenter', '.gnb-sub  > ul > li', function(e) {
    let index = $(this).index();
    $('.gnb li').eq(index).addClass('on');
  });
  $(document).on('mouseleave', '.gnb-sub  > ul > li', function(e) {
    let index = $(this).index();
    $('.gnb li').eq(index).removeClass('on');
  });  

}


function totalMenu(){
  $(document).on('click', '.btn-total', function(){
    $('.total-menu-wrap').fadeIn();
  });
  $(document).on('click', '.total-menu-wrap .btn-close', function(){
    $('.total-menu-wrap').fadeOut();
  });
}

function bodyScrolling() {
  $(window).on("scroll", function () {
    const scrollTop = $(this).scrollTop();
    const scrollLeft = $(this).scrollLeft();

    if (scrollTop > 0) {
      $("body").addClass("scrolling");
    } else {
      $("body").removeClass("scrolling");
    }

    $(".header, .total-menu-wrap").css("left", -scrollLeft + "px");
  });
}


function popClose(popup){
  let $popup = $(popup);
  $popup.fadeOut();
  $('body, html').css('overflow', '');
  $('body').removeClass('n-pop-open');
}

function popOpen(popup, callback){
  let $popup = $(popup);
  scrollPosition = $(window).scrollTop();

  $popup.fadeIn();
  $('body, html').css('overflow', 'hidden');
  $('body').addClass('n-pop-open');

  $popup.find('.btn-close').on('click', function(){
    $popup.hide();
    $('body, html').css('overflow', '');
    $('body').removeClass('n-pop-open');
  });

  if(callback) callback();
}


function customAlert(title, message, type = "") {
  return new Promise((resolve) => {
    $(".alert-popup").remove();

    const $popup = $(`
      <section class="alert-popup" style="display: block;">
        <div class="dim"></div>
        <div class="popup">
          <button type="button" class="btn-close"></button>
          <div class="pop-body">
            ${title ? `<h1 id="alert-title" class="alert-tit">${title}</h1>` : ""}
            <p id="alert-desc" class="alert-txt">${message}</p>
          </div>
          <div class="pop-footer"> 
            <div class="btn-wrap">
              ${
                type === "confirm" 
                ? `<button type="button" class="btn-alert st-gray btn-no">아니요</button>
                   <button type="button" class="btn-alert st-primary btn-yes">예</button>`
                : `<button type="button" class="btn-alert st-primary btn-yes">확인</button>`
              }
            </div>
          </div>
        </div>
      </section>
    `);

    $("body").append($popup);
    $popup.find(".popup").focus();

    $popup.on("click", ".btn-close, .btn-no", function () {
      $popup.remove();
      resolve(false);
    });

    $popup.on("click", ".btn-yes", function () {
      $popup.remove();
      resolve(true);
    });
  });
}


function addFile(obj, link=true){
  if (!obj || !obj.value) return;

  let val = obj.value;
  let list = $(obj).parents('.file-wrap').find('.file-list');
  let file = link ? '<a href="javascript:void(0);">'+val.split('fakepath\\')[1]+'</a>' : '<span>'+val.split('fakepath\\')[1]+'</span>';

  $('<li>'+
      '<i class="ico-clip"></i>'+
      '<p>'+ file +'</p>'+
      '<button class="del" onclick="fileDel(this)"></button>'+
      '</li>').prependTo(list);
}

function fileDel(obj){
  $(obj).parents('li').siblings('li.default').show();
  $(obj).parents('li').remove();
}

function floatingMenu() {
  const maxBottom = 255;
  let currentBottom = 0;
  let targetBottom = 0;
  let isAnimating = false;

  $(window).on('scroll', function () {
    const $btn = $('.floating-menu .btn-top');
    const windowHeight = $(window).height();
    const docHeight = $(document).height();
    const scrollTop = $(window).scrollTop();
    const scrollBottom = scrollTop + windowHeight;

    const distanceToBottom = docHeight - scrollBottom;

    // 바닥 가까워질수록 부드럽게 올라오게
    if (distanceToBottom <= maxBottom) {
      targetBottom = maxBottom - distanceToBottom;
    } else {
      targetBottom = 0;
    }

    // fade 조건 (화면 절반 이상 스크롤 시)
    if (docHeight > windowHeight) {
      const baseTop = windowHeight / 2;
      if (scrollTop > baseTop) {
        $btn.fadeIn();
      } else {
        $btn.fadeOut();
      }
    }

    if (!isAnimating) {
      animate();
    }
  });

  function animate() {
    isAnimating = true;

    currentBottom += (targetBottom - currentBottom) * 0.1;
    $('.floating-menu').css('bottom', currentBottom + 'px');

    if (Math.abs(currentBottom - targetBottom) > 0.5) {
      requestAnimationFrame(animate);
    } else {
      currentBottom = targetBottom;
      $('.floating-menu').css('bottom', currentBottom + 'px');
      isAnimating = false;
    }
  }

  $(window).trigger('scroll');
}



function footerMenu(){
  $(document).on('mouseover', '.footer-menu .inner-wrap a', function(){
    let index = $(this).index();
    $('.footer-menu .bg').eq(index).siblings('.bg').fadeOut(600);
    $('.footer-menu .bg').eq(index).fadeIn(450);
  }); 
}


// ready
$(function(){
  gnbMenu();
  totalMenu();
  bodyScrolling();
  addFile();
  floatingMenu();
  footerMenu();
})