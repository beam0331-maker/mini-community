package com.community.communitywas.common.util;

import org.jsoup.Jsoup;
import org.jsoup.safety.Safelist;

/**
 * 개발 가이드 v9.0 0장#9, 9.3 - 게시글 제목/본문에 저장된 XSS를 방어하기 위해
 * 저장 전 모든 HTML 태그를 제거한다(게시판은 순수 텍스트만 다루므로 서식 태그를 허용할 필요가 없다).
 */
public final class SanitizeUtils {

    private SanitizeUtils() {
    }

    public static String stripHtml(String input) {
        if (input == null) {
            return null;
        }
        return Jsoup.clean(input, Safelist.none());
    }
}
