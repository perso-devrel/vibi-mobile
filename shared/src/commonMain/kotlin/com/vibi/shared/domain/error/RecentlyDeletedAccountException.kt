package com.vibi.shared.domain.error

/**
 * BFF `/auth/google`·`/auth/apple` 이 403 (Forbidden) + `recently_deleted` 로 응답했을 때
 * [com.vibi.shared.data.repository.AuthRepository] 가 던지는 typed exception.
 *
 * 탈퇴 후 30일(BFF `UserRepository.REJOIN_BLOCK`) 내 같은 identity 의 재가입 시도 —
 * 가입 보너스 크레딧 반복 수령 방지 정책. LoginViewModel 이 일반 "Sign-in failed" 대신
 * 정확한 사유("30일 후 재가입 가능")를 안내하는 데 사용한다.
 */
class RecentlyDeletedAccountException : RuntimeException("recently_deleted")
