let gnbToggling = false;

function gnbMenu(){
  let $dim = $('.gnb-dim');
  let $header = $('.header');
  let $gnbSub = $('.gnb-sub');
  let $gnbSubUl = $gnbSub.children('ul');

  function slidein(index) {
    $header.addClass('on');
    $gnbSub.addClass('on');
    $dim.fadeIn();
    $gnbSub.slideDown();
  }

  function slideout() {
    $gnbSub.slideUp(function () {
      $header.removeClass('on');
      $gnbSub.removeClass('on');
      $dim.fadeOut();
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


function bodyScrolling(){
  $(window).on("scroll", function () {
    if ($(this).scrollTop() > 0) {
      $("body").addClass("scrolling");
    } else {
      $("body").removeClass("scrolling");
    }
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


// ready
$(function(){
  gnbMenu();
  bodyScrolling();
})