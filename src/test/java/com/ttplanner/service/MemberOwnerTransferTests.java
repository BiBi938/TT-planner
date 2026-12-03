package com.ttplanner.service;

import static org.junit.Assert.*;

import java.util.Arrays;

import javax.sql.DataSource;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;
import org.springframework.transaction.annotation.Transactional;

import com.ttplanner.vo.TripFormVO;

import lombok.Setter;
import lombok.extern.log4j.Log4j;

/**
 * UC-018 5B OWNER 넘기기 시나리오 테스트 (QA: 김민정)
 *
 * @Transactional: 각 테스트가 끝나면 롤백 → DB에 테스트 데이터가 남지 않음
 * 음수 ID(-901 ~ -904) 사용: 기존 회원과 PK 충돌 없음
 *
 * 커버하는 시나리오:
 *   기본 흐름(EDITOR에게), VIEWER에게 넘기기, OWNER가 아닌 회원이 넘기기,
 *   초대 중인 회원에게 넘기기, 자기 자신에게 넘기기
 *   + 모든 경우에 OWNER가 여행당 정확히 1명인지 확인
 */
@RunWith(SpringJUnit4ClassRunner.class)
@ContextConfiguration("file:src/main/webapp/WEB-INF/spring/root-context.xml")
@Transactional
@Log4j
public class MemberOwnerTransferTests {

	private static final long OWNER   = -901L; // A: 여행을 만든 OWNER
	private static final long EDITOR  = -902L; // B: 참여 중인 EDITOR
	private static final long VIEWER  = -903L; // C: 참여 중인 VIEWER
	private static final long INVITED = -904L; // D: 초대만 받은 회원 (수락 전)

	@Setter(onMethod_ = @Autowired)
	private MemberService memberService;

	@Setter(onMethod_ = @Autowired)
	private TripService tripService;

	@Setter(onMethod_ = @Autowired)
	private DataSource dataSource;

	private JdbcTemplate jdbc;
	private Long tripId;

	@Before
	public void setUp() {
		jdbc = new JdbcTemplate(dataSource);
		insertUser(OWNER, "QA넘기기A", "qa-owner-a@test.com");
		insertUser(EDITOR, "QA넘기기B", "qa-owner-b@test.com");
		insertUser(VIEWER, "QA넘기기C", "qa-owner-c@test.com");
		insertUser(INVITED, "QA넘기기D", "qa-owner-d@test.com");

		// 실제 화면과 같은 경로로 여행 생성 (A가 OWNER, DAY 3개, 공유 링크 생성)
		TripFormVO form = new TripFormVO();
		form.setTitle("QA OWNER 넘기기 테스트");
		form.setStartDate("2027-09-01");
		form.setEndDate("2027-09-03");
		form.setRegions(Arrays.asList("서울"));
		tripId = tripService.create(OWNER, form);

		insertMember(EDITOR, "EDITOR", "JOINED");
		insertMember(VIEWER, "VIEWER", "JOINED");
		insertMember(INVITED, "EDITOR", "INVITED");
	}

	/** 기본 흐름: A(OWNER)가 B(EDITOR)에게 넘기면 B가 OWNER, A는 EDITOR가 된다 */
	@Test
	public void testEDITOR에게넘기기() {
		String msg = memberService.transferOwner(tripId, EDITOR, OWNER);
		log.info("OWNER 넘기기 결과: " + msg);

		assertEquals("QA넘기기B 님이 새 OWNER가 되었습니다. QA넘기기A 님은 EDITOR입니다.", msg);
		assertEquals("OWNER", memberService.getRole(tripId, EDITOR));
		assertEquals("EDITOR", memberService.getRole(tripId, OWNER));
		assertEquals(1, ownerCount());
	}

	/** VIEWER에게도 넘길 수 있다 (참여 중인 멤버면 권한과 관계없음) */
	@Test
	public void testVIEWER에게넘기기() {
		memberService.transferOwner(tripId, VIEWER, OWNER);

		assertEquals("OWNER", memberService.getRole(tripId, VIEWER));
		assertEquals("EDITOR", memberService.getRole(tripId, OWNER));
		assertEquals(1, ownerCount());
	}

	/** 사전 조건: OWNER가 아닌 회원(B)이 넘기려 하면 거부, 권한은 그대로 */
	@Test
	public void testOWNER아닌회원이넘기기() {
		try {
			memberService.transferOwner(tripId, VIEWER, EDITOR);
			fail("OWNER가 아닌 회원의 요청은 거부되어야 한다");
		} catch (IllegalStateException e) {
			assertEquals("OWNER를 넘길 권한이 없습니다.", e.getMessage());
		}
		assertEquals("OWNER", memberService.getRole(tripId, OWNER));
		assertEquals("EDITOR", memberService.getRole(tripId, EDITOR));
		assertEquals(1, ownerCount());
	}

	/** 초대만 받고 수락하지 않은 회원(D)에게는 넘길 수 없다 */
	@Test
	public void test초대중회원에게넘기기() {
		try {
			memberService.transferOwner(tripId, INVITED, OWNER);
			fail("초대 중인 회원에게는 넘길 수 없어야 한다");
		} catch (IllegalStateException e) {
			assertEquals("멤버를 찾을 수 없습니다.", e.getMessage());
		}
		assertEquals("OWNER", memberService.getRole(tripId, OWNER));
		assertEquals(1, ownerCount());
	}

	/** 자기 자신에게 넘기기는 거부 */
	@Test
	public void test자기자신에게넘기기() {
		try {
			memberService.transferOwner(tripId, OWNER, OWNER);
			fail("자기 자신에게는 넘길 수 없어야 한다");
		} catch (IllegalStateException e) {
			assertEquals("자기 자신에게는 OWNER를 넘길 수 없습니다.", e.getMessage());
		}
		assertEquals("OWNER", memberService.getRole(tripId, OWNER));
		assertEquals(1, ownerCount());
	}

	// ----- 도우미 -----

	private void insertUser(long userId, String nickname, String email) {
		jdbc.update("insert into users (user_id, nickname, email, password) values (?, ?, ?, ?)",
				userId, nickname, email, "pw");
	}

	private void insertMember(long userId, String role, String status) {
		jdbc.update("insert into trip_member (trip_id, user_id, role, status) values (?, ?, ?, ?)",
				tripId, userId, role, status);
	}

	private int ownerCount() {
		return jdbc.queryForObject(
				"select count(*) from trip_member where trip_id = ? and role = 'OWNER'",
				Integer.class, tripId);
	}
}
