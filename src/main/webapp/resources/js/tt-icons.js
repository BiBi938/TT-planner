/*
 * Font Awesome 아이콘 → Lucide 아이콘으로 바꿔 그리기 (담당: 윤아연, 원톤 블루 테마 · 목업 D)
 * 불러오는 곳: includes/footer.jsp (Lucide 0.460.0 바로 다음 줄)
 *
 * 흐름
 *   화면이 열림 → 아래 MAP에 있는 <i class="fa fa-xxx"> 를 찾음
 *   → window.lucide.icons 의 같은 모양으로 <svg class="tt-ic ..."> 를 만들어 바꿔 끼움
 *   → 나중에 스크립트가 넣는 아이콘(예: 장소 검색의 "지도 위치가 지정되었습니다")도 MutationObserver로 바꿈
 *
 * - 팀원 JSP는 고치지 않는다. JSP에는 지금처럼 <i class="fa fa-map-marker"></i> 를 쓰면 된다.
 * - MAP에 없는 아이콘(예: fa-heart)은 Font Awesome 그대로 둔다.
 * - Lucide를 못 불러오면(인터넷 없음) 아무것도 바꾸지 않고 Font Awesome이 그대로 보인다.
 * - 원래 <i>의 fa 이외 클래스(예: text-success)와 title은 그대로 옮긴다.
 */
(function () {
	'use strict';

	// Font Awesome 이름 → Lucide 이름 (lucide.icons 의 키)
	var MAP = {
		'fa-suitcase': 'Luggage',      // 내 여행
		'fa-globe': 'Earth',           // 공개 여행
		'fa-cog': 'Settings',          // 설정
		'fa-sign-in': 'LogIn',         // 로그인
		'fa-user-plus': 'UserPlus',    // 회원가입
		'fa-map-marker': 'MapPin',     // 장소 · DAY [지도] 버튼
		'fa-map-o': 'Map',             // 지도 칸 제목
		'fa-calendar': 'Calendar',     // 공개 여행 카드 기간
		'fa-search': 'Search',         // 검색 버튼
		'fa-heart-o': 'Heart'          // 공개 여행 카드 제목 옆 좋아요 수
	};
	var ARROW = 'ChevronDown';         // 사이드바 [설정] 오른쪽 화살표 (<span class="fa arrow">)
	var SVG_NS = 'http://www.w3.org/2000/svg';

	function iconNode(name) {
		var icons = window.lucide && window.lucide.icons;
		var node = icons && icons[name];
		if (!node) {
			return null;
		}
		// 버전에 따라 ['svg', 속성, [자식...]] 또는 [자식...] 모양이다
		return node[0] === 'svg' ? node[2] : node;
	}

	function makeSvg(name, extraClass, title) {
		var children = iconNode(name);
		if (!children) {
			return null;
		}
		var svg = document.createElementNS(SVG_NS, 'svg');
		svg.setAttribute('viewBox', '0 0 24 24');
		svg.setAttribute('class', ('tt-ic ' + (extraClass || '')).trim());
		if (title) {
			svg.setAttribute('role', 'img');
			svg.setAttribute('aria-label', title);
			var t = document.createElementNS(SVG_NS, 'title');
			t.textContent = title;
			svg.appendChild(t);
		} else {
			svg.setAttribute('aria-hidden', 'true');
		}
		for (var i = 0; i < children.length; i++) {
			var tag = children[i][0], attrs = children[i][1] || {};
			var el = document.createElementNS(SVG_NS, tag);
			for (var k in attrs) {
				if (Object.prototype.hasOwnProperty.call(attrs, k) && k !== 'key') {
					el.setAttribute(k, attrs[k]);
				}
			}
			svg.appendChild(el);
		}
		return svg;
	}

	// <i class="fa fa-xxx ..."> 하나를 바꾼다
	function swapIcon(i) {
		var classes = (i.getAttribute('class') || '').split(/\s+/);
		var name = null, rest = [];
		for (var n = 0; n < classes.length; n++) {
			var c = classes[n];
			if (MAP[c]) {
				name = MAP[c];
			} else if (c && c !== 'fa' && c.indexOf('fa-') !== 0) {
				rest.push(c);
			}
		}
		if (!name) {
			return;
		}
		var svg = makeSvg(name, rest.join(' '), i.getAttribute('title'));
		if (svg) {
			i.parentNode.replaceChild(svg, i);
		}
	}

	// 사이드바 화살표: Font Awesome 글자(:before) 대신 Lucide 화살표를 넣는다
	function swapArrow(span) {
		var svg = makeSvg(ARROW);
		if (svg) {
			span.classList.remove('fa');
			span.appendChild(svg);
		}
	}

	function convert(root) {
		if (!root.querySelectorAll) {
			return;
		}
		var list = root.querySelectorAll('i.fa');
		for (var n = 0; n < list.length; n++) {
			swapIcon(list[n]);
		}
		if (root.matches && root.matches('i.fa')) {
			swapIcon(root);
		}
		var arrows = root.querySelectorAll('span.fa.arrow');
		for (var a = 0; a < arrows.length; a++) {
			swapArrow(arrows[a]);
		}
	}

	function start() {
		if (!(window.lucide && window.lucide.icons)) {
			return; // Lucide 없음 → Font Awesome 그대로
		}
		convert(document.body);
		if (window.MutationObserver) {
			var iconObserver = new MutationObserver(function (records) {
				for (var r = 0; r < records.length; r++) {
					var added = records[r].addedNodes;
					for (var n = 0; n < added.length; n++) {
						if (added[n].nodeType === 1) {
							convert(added[n]);
						}
					}
				}
			});
			iconObserver.observe(document.body, { childList: true, subtree: true });
		}
	}

	if (document.readyState === 'loading') {
		document.addEventListener('DOMContentLoaded', start);
	} else {
		start();
	}
})();
