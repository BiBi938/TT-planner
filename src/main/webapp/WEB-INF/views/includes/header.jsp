<%@ page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/functions" prefix="fn"%>
<%-- 실행 경로(/ 또는 /tt-planner). 모든 주소 앞에 붙인다. 조각 JSP(jsp:include)에서도 보이도록 request 범위 --%>
<c:set var="ctx" value="${pageContext.request.contextPath}" scope="request"/>
<%--
  공통 레이아웃 윗부분 (담당: 윤아연)
  모든 화면은 왼쪽 사이드바(내 여행, 공개 여행, 설정)와 오른쪽 본문으로 구성한다 (화면설계서 1-나).
  사용법: JSP 맨 위에 <%@include file="../includes/header.jsp"%>, 맨 아래에 <%@include file="../includes/footer.jsp"%>
  로그인 회원은 ${sessionScope.loginUser} (UserVO: userId, nickname, email)
--%>
<!DOCTYPE html>
<html lang="ko">

<head>
    <meta charset="utf-8">
    <meta http-equiv="X-UA-Compatible" content="IE=edge">
    <meta name="viewport" content="width=device-width, initial-scale=1">

    <title>TT플래너</title>

    <!-- Bootstrap 3.4.1 -->
    <link href="${ctx}/resources/vendor/bootstrap/css/bootstrap.min.css" rel="stylesheet">
    <!-- MetisMenu (사이드바 접기 · 펼치기) -->
    <link href="${ctx}/resources/vendor/metisMenu/metisMenu.min.css" rel="stylesheet">
    <!-- DataTables (환경 확인용 게시판에서 사용) -->
    <link href="${ctx}/resources/vendor/datatables-plugins/dataTables.bootstrap.css" rel="stylesheet">
    <link href="${ctx}/resources/vendor/datatables-responsive/dataTables.responsive.css" rel="stylesheet">
    <!-- SB Admin 2 -->
    <link href="${ctx}/resources/dist/css/sb-admin-2.css" rel="stylesheet">
    <link href="${ctx}/resources/vendor/font-awesome/css/font-awesome.min.css" rel="stylesheet" type="text/css">

    <style>
        /* TT플래너 공통 스타일 */
        .tt-brand { font-weight: bold; color: #337ab7 !important; }
        .tt-user { padding: 15px; color: #555; }
        .tt-field-error { color: #a94442; font-size: 13px; margin-top: 4px; }
        .tt-field-ok { color: #3c763d; font-size: 13px; margin-top: 4px; }
        .tt-narrow { max-width: 480px; margin: 0 auto; padding-top: 30px; } /* margin을 쓰면 #page-wrapper 위에 빈 줄이 생긴다 */
        .tt-logout-form { display: none; }
    </style>

    <!-- 원톤 블루 테마 (목업 D). 글꼴 Noto Sans KR은 인터넷에서 받고, 못 받으면 맑은 고딕으로 보인다 -->
    <link rel="preconnect" href="https://fonts.googleapis.com">
    <link href="https://fonts.googleapis.com/css2?family=Noto+Sans+KR:wght@400;500;700;800&display=swap" rel="stylesheet">
    <link href="${ctx}/resources/css/tt-theme.css" rel="stylesheet">

    <!-- jQuery 3.1.0 (구성정의서 2장). 본문 JSP의 <script>에서 $를 쓸 수 있도록 head에서 먼저 불러온다 -->
    <script>window.TT_CTX = '${ctx}'; // JS 파일에서 Ajax 주소 앞에 붙이는 실행 경로</script>
    <script src="${ctx}/resources/vendor/jquery/jquery.min.js"></script>
</head>

<body>

    <div id="wrapper">

        <nav class="navbar navbar-default navbar-static-top" role="navigation" style="margin-bottom: 0">
            <div class="navbar-header">
                <button type="button" class="navbar-toggle" data-toggle="collapse" data-target=".navbar-collapse">
                    <span class="sr-only">메뉴 열기</span>
                    <span class="icon-bar"></span>
                    <span class="icon-bar"></span>
                    <span class="icon-bar"></span>
                </button>
                <%-- 사이드바 주소 (구성정의서 v1.4 8장 나.): 내 여행 GET /trips (박준성), 공개 여행 GET /public/trips (윤아연),
                     내 여행 통계 GET /settings/stats (송유림). /trips를 바꾸면 UserController.MY_TRIPS_URL도 함께 바꾼다 --%>
                <a class="navbar-brand tt-brand" href="${ctx}${empty sessionScope.loginUser ? '/public/trips' : '/trips'}"><img src="${ctx}/resources/img/tt-logo.svg" alt="" width="34" height="34"> TT플래너</a>
            </div>

            <ul class="nav navbar-top-links navbar-right">
                <c:choose>
                    <c:when test="${not empty sessionScope.loginUser}">
                        <%-- 이름 메뉴: 동그라미(닉네임 첫 글자) + 닉네임을 누르면 마이페이지 · 통계 · 로그아웃 (Bootstrap dropdown) --%>
                        <li class="tt-user dropdown">
                            <a class="dropdown-toggle" data-toggle="dropdown" href="#" role="button" aria-haspopup="true" aria-expanded="false"><span class="tt-avatar"><c:out value="${fn:substring(sessionScope.loginUser.nickname, 0, 1)}"/></span><c:out value="${sessionScope.loginUser.nickname}"/>님<span class="caret"></span></a>
                            <ul class="dropdown-menu">
                                <li class="dropdown-header"><c:out value="${sessionScope.loginUser.email}"/></li>
                                <li><a href="${ctx}/settings/mypage">마이페이지</a></li>
                                <li><a href="${ctx}/settings/stats">내 여행 통계</a></li>
                                <li role="separator" class="divider"></li>
                                <li><a href="#" class="tt-logout-link">로그아웃</a></li>
                            </ul>
                        </li>
                    </c:when>
                    <c:otherwise>
                        <li><a href="${ctx}/user/login"><i class="fa fa-sign-in fa-fw"></i> 로그인</a></li>
                    </c:otherwise>
                </c:choose>
            </ul>

            <div class="navbar-default sidebar" role="navigation">
                <div class="sidebar-nav navbar-collapse">
                    <ul class="nav" id="side-menu">
                        <li>
                            <%-- UC-007 1A · SFR-001. 비로그인 상태로 내 여행 · 설정 메뉴를 누르면 "로그인이 필요합니다."만 띄우고 화면을 옮기지 않는다 (결함 #269)
                                 tt-login-required 클래스가 붙은 링크는 아래 스크립트가 이동을 막는다. 주소를 직접 입력한 경우는 LoginInterceptor가 로그인 화면으로 보낸다 --%>
                            <a href="${ctx}/trips"${empty sessionScope.loginUser ? ' class="tt-login-required"' : ''}><i class="fa fa-suitcase fa-fw"></i> 내 여행</a>
                        </li>
                        <li>
                            <a href="${ctx}/public/trips"><i class="fa fa-globe fa-fw"></i> 공개 여행</a>
                        </li>
                        <%-- 로그인 상태에서는 설정 메뉴를 펼쳐 둔다 (li.active → metisMenu가 하위 메뉴를 연다) --%>
                        <li${not empty sessionScope.loginUser ? ' class="active"' : ''}>
                            <a href="#"><i class="fa fa-cog fa-fw"></i> 설정<span class="fa arrow"></span></a>
                            <ul class="nav nav-second-level">
                                <li><a href="${ctx}/settings/mypage"${empty sessionScope.loginUser ? ' class="tt-login-required"' : ''}>마이페이지</a></li>
                                <li><a href="${ctx}/settings/stats"${empty sessionScope.loginUser ? ' class="tt-login-required"' : ''}>내 여행 통계</a></li>
                                <c:if test="${not empty sessionScope.loginUser}">
                                    <li><a href="#" id="tt-logout-link">로그아웃</a></li>
                                </c:if>
                                <li><a href="${ctx}/settings/withdraw"${empty sessionScope.loginUser ? ' class="tt-login-required"' : ''}>회원 탈퇴</a></li>
                            </ul>
                        </li>
                        <c:if test="${empty sessionScope.loginUser}">
                            <%-- 비로그인 사이드바: 아래쪽에 로그인 · 회원가입 메뉴 (S-01 6번) --%>
                            <li class="tt-menu-line" role="separator"></li>
                            <li><a href="${ctx}/user/login"><i class="fa fa-sign-in fa-fw"></i> 로그인</a></li>
                            <li><a href="${ctx}/user/join"><i class="fa fa-user-plus fa-fw"></i> 회원가입</a></li>
                        </c:if>
                    </ul>
                </div>
            </div>
        </nav>

        <%-- 로그아웃은 POST로 보낸다 (UC-003). 사이드바의 [로그아웃]을 누르면 이 폼이 제출된다 --%>
        <form id="tt-logout-form" class="tt-logout-form" method="post" action="${ctx}/user/logout"></form>
        <script>
            $(function () {
                // 사이드바 [로그아웃]과 위쪽 이름 메뉴의 [로그아웃]
                $('#tt-logout-link, .tt-logout-link').on('click', function (e) {
                    e.preventDefault();
                    $('#tt-logout-form').submit();
                });

                // UC-007 1A (결함 #269): 비로그인 상태의 내 여행 · 설정 메뉴는 알림만 띄우고 이동하지 않는다
                $('.tt-login-required').on('click', function (e) {
                    e.preventDefault();
                    alert('로그인이 필요합니다.');
                });

                // 지금 보고 있는 메뉴 표시. sb-admin-2.js는 주소가 똑같을 때만 표시하므로
                // 여행 상세(/trips/1 등)는 로그인 상태면 [내 여행], 비로그인(공개 여행만 볼 수 있음)이면 [공개 여행]으로 표시한다
                var path = location.pathname.substring(TT_CTX.length); // 실행 경로(/tt-planner)를 뺀 주소
                if (path.indexOf('/public/') === 0) {
                    $('#side-menu a[href="${ctx}/public/trips"]').addClass('active');
                } else if (path.indexOf('/trips/') === 0) {
                    $('#side-menu a[href="${ctx}${empty sessionScope.loginUser ? '/public/trips' : '/trips'}"]').addClass('active');
                }
            });
        </script>

        <div id="page-wrapper">
