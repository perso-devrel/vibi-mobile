package com.vibi.shared.ui.credits

/**
 * 서비스(Perso 계정) quota 소진으로 분리를 막을 때 쓰는 사용자 안내 문구 모음.
 *
 * 개인 잔액 부족(FreeCreditsUsedNote)과 혼동하는 사용자가 많아,
 * "내 크레딧이 없어서"가 아니라 "운영 측 크레딧이 부족해서" 임을 문구에 명시한다.
 * 홈 배너·확인 팝업·분리 시트·실패 카드가 같은 문장을 쓰도록 여기 한 곳에 모아둔다
 * (문구가 흩어져 있어 한쪽만 고쳐지는 drift 가 실제로 있었다).
 */
object ServiceCreditNotice {
    /** 홈 배너 제목. */
    const val TITLE = "Separation is paused on our side"

    /** 배너 본문·팝업·시트 등 가로폭이 넉넉한 자리의 전체 문구. */
    const val BODY =
        "VIBI's own service credits are running low, so separation is paused for everyone. " +
            "This isn't your credit balance — none of your credits were used. Please check back later."

    /** "준비중" 카드처럼 좁은 자리에 쓰는 축약 문구. */
    const val SHORT = "Paused — VIBI's service credits are low, not yours."
}
