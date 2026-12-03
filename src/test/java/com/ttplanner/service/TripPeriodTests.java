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
 * UC-009 여행 기간 줄이기 시나리오 테스트 (QA: 김민정)
 *
 * @Transactional: 각 테스트가 끝나면 롤백 → DB에 테스트 데이터가 남지 않음
 * 음수 ID(회원 -911, -912 / 일정 -9101 ~) 사용: 기존 데이터와 PK 충돌 없음
 *
 * 커버하는 시나리오 (여행 기간 3일 → 2일):
 *   1A5 일정 없는 DAY만 지워짐
 *   1B  일정 있는 DAY가 지워짐 → 확인 전에는 막고, 확인 후에는 DAY와 일정 함께 삭제
 *   1C  전체 공개 여행에서 남는 일정이 0개 → 막음 / 남는 일정이 있으면 허용
 *   사전 조건: EDITOR는 기간을 바꿀 수 없음
 */
@RunWith(SpringJUnit4ClassRunner.class)
@ContextConfiguration("file:src/main/webapp/WEB-INF/spring/root-context.xml")
@Transactional
@Log4j
public class TripPeriodTests {

	private static final long OWNER  = -911L;
	private static final long EDITOR = -912L;

	@Setter(onMethod_ = @Autowired)
	private TripService tripService;

	@Setter(onMethod_ = @Autowired)
	private DataSource dataSource;

	private JdbcTemplate jdbc;
	private Long tripId;
	private long nextSchId = -9101L;

	@Before
	public void setUp() {
		jdbc = new JdbcTemplate(dataSource);
		jdbc.update("insert into users (user_id, nickname, email, password) values (?, ?, ?, ?)",
				OWNER, "QA기간A", "qa-period-a@test.com", "pw");
		jdbc.update("insert into users (user_id, nickname, email, password) values (?, ?, ?, ?)",
				EDITOR, "QA기간B", "qa-period-b@test.com", "pw");

		// 3일짜리 비공개 여행 (9/1 ~ 9/3, DAY 1 ~ 3), A가 OWNER, B는 EDITOR
		tripId = tripService.create(OWNER, form("2027-09-01", "2027-09-03"));
		jdbc.update("insert into trip_member (trip_id, user_id, role, status) values (?, ?, 'EDITOR', 'JOINED')",
				tripId, EDITOR);
	}

	/** 1A5: 일정 없는 DAY 3만 지워지면 확인 없이 바로 반영 */
	@Test
	public void test빈DAY만축소() {
		String msg = tripService.changePeriod(OWNER, tripId, form("2027-09-01", "2027-09-02"), false);
		log.info("빈 DAY 축소: " + msg);

		assertEquals("DAY 3이 삭제되었습니다.", msg);
		assertEquals(2, dayCount());
	}

	/** 1B: 일정 있는 DAY 3이 지워지면 확인 전에는 막고 아무것도 바꾸지 않는다 */
	@Test
	public void test일정있는DAY축소_확인전() {
		long schId = addSchedule(3, "10:00", "부산역");
		try {
			tripService.changePeriod(OWNER, tripId, form("2027-09-01", "2027-09-02"), false);
			fail("확인 없이 일정이 지워지면 안 된다");
		} catch (TripPeriodConfirmException e) {
			log.info("확인 요청: " + e.getMessage());
			assertEquals("기간이 줄어 DAY 3과 일정 1개가 함께 삭제됩니다.", e.getMessage());
		}
		assertEquals(3, dayCount());
		assertEquals(1, scheduleCount(schId));
	}

	/** 1B: [삭제하고 저장] (confirmDelete=true) → DAY 3과 그 일정이 함께 삭제 */
	@Test
	public void test일정있는DAY축소_확인후() {
		long schId = addSchedule(3, "10:00", "부산역");
		String msg = tripService.changePeriod(OWNER, tripId, form("2027-09-01", "2027-09-02"), true);

		assertEquals("DAY 3이 삭제되었습니다.", msg);
		assertEquals(2, dayCount());
		assertEquals(0, scheduleCount(schId));
	}

	/** 1C: 전체 공개 여행에서 남는 일정이 0개가 되면 확인해도 막는다 */
	@Test
	public void test전체공개_남는일정없음() {
		long schId = addSchedule(3, "10:00", "부산역");
		jdbc.update("update trip set scope = 'PUBLIC' where trip_id = ?", tripId);
		try {
			tripService.changePeriod(OWNER, tripId, form("2027-09-01", "2027-09-02"), true);
			fail("전체 공개 여행의 일정이 0개가 되면 안 된다");
		} catch (TripValidationException e) {
			assertEquals("전체 공개 여행에는 일정이 1개 이상 있어야 합니다. 비공개로 바꾼 뒤 기간을 줄이세요.",
					e.getErrors().get("period"));
		}
		assertEquals(3, dayCount());
		assertEquals(1, scheduleCount(schId));
	}

	/** 1C 반대: 전체 공개 여행이어도 앞쪽 DAY에 일정이 남으면 줄일 수 있다 */
	@Test
	public void test전체공개_남는일정있음() {
		long keep = addSchedule(1, "09:00", "서울역");
		long lost = addSchedule(3, "10:00", "부산역");
		jdbc.update("update trip set scope = 'PUBLIC' where trip_id = ?", tripId);

		String msg = tripService.changePeriod(OWNER, tripId, form("2027-09-01", "2027-09-02"), true);

		assertEquals("DAY 3이 삭제되었습니다.", msg);
		assertEquals(2, dayCount());
		assertEquals(1, scheduleCount(keep));
		assertEquals(0, scheduleCount(lost));
	}

	/** 사전 조건: EDITOR는 기간을 바꿀 수 없고, DAY도 그대로 */
	@Test
	public void testEDITOR는기간변경불가() {
		try {
			tripService.changePeriod(EDITOR, tripId, form("2027-09-01", "2027-09-02"), true);
			fail("EDITOR의 기간 변경은 거부되어야 한다");
		} catch (TripAccessException e) {
			assertEquals("여행 정보 수정과 삭제, 공개 범위 변경은 OWNER만 할 수 있습니다.", e.getMessage());
		}
		assertEquals(3, dayCount());
	}

	// ----- 도우미 -----

	private TripFormVO form(String start, String end) {
		TripFormVO form = new TripFormVO();
		form.setTitle("QA 기간 줄이기 테스트");
		form.setStartDate(start);
		form.setEndDate(end);
		form.setRegions(Arrays.asList("부산"));
		return form;
	}

	private int dayCount() {
		return jdbc.queryForObject("select count(*) from trip_day where trip_id = ?", Integer.class, tripId);
	}

	/** dayNo번째 DAY에 일정 1개를 넣고 일정 번호를 돌려준다 */
	private long addSchedule(int dayNo, String time, String placeName) {
		Long dayId = jdbc.queryForObject("select day_id from trip_day where trip_id = ? and day_no = ?",
				Long.class, tripId, dayNo);
		long schId = nextSchId--;
		jdbc.update("insert into schedule (sch_id, day_id, slot_no, time, place_name) values (?, ?, 1, ?, ?)",
				schId, dayId, time, placeName);
		return schId;
	}

	private int scheduleCount(long schId) {
		return jdbc.queryForObject("select count(*) from schedule where sch_id = ?", Integer.class, schId);
	}
}
