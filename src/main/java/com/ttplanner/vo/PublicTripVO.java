package com.ttplanner.vo;

import java.util.Date;

import lombok.Data;

/**
 * 공개 여행 검색 결과 카드 한 장 (담당: 윤아연, UC-004)
 * 카드에는 여행 제목, 여행 기간, 일수, 좋아요 수, 지역(커버)을 표시한다.
 */
@Data
public class PublicTripVO {

	private Long tripId;
	private String title;
	private Date startDate;
	private Date endDate;   // V_TRIP_PERIOD.END_DATE
	private int dayCount;   // V_TRIP_PERIOD.DAY_COUNT (1 = 당일치기, 2 = 1박 2일 ...)
	private int likeCount;  // TRIP_LIKE 수
	private String regionNames; // 지역 이름 "서울, 부산" (TRIP_REGION, 17개 시 · 도 순)

	/** "당일치기", "2박 3일" 같은 표시용 문구 (JSP: ${trip.periodLabel}) */
	public String getPeriodLabel() {
		if (dayCount <= 1) {
			return "당일치기";
		}
		return (dayCount - 1) + "박 " + dayCount + "일";
	}

	/** 카드 커버 지역 표시 "서울 · 부산" (JSP: ${trip.regionLabel}) */
	public String getRegionLabel() {
		return regionNames == null ? "" : regionNames.replace(", ", " · ");
	}

	/**
	 * 카드 커버 색 번호 0~4 (JSP: tt-cover-${trip.coverNo}, 색은 tt-theme.css)
	 * 첫 번째 지역 이름으로 정하므로 같은 지역은 항상 같은 색이다.
	 */
	public int getCoverNo() {
		if (regionNames == null || regionNames.isEmpty()) {
			return 0;
		}
		String first = regionNames.split(", ")[0];
		int h = 0;
		for (int i = 0; i < first.length(); i++) {
			h = (h * 31 + first.charAt(i)) % 997;
		}
		return h % 5;
	}
}
