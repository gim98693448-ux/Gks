package com.example.eggfish

import android.graphics.RectF

/** 모든 좌표는 화면 비율(0~1). 실제 게임 화면에 맞춰 이 값만 조정하면 됩니다. */
object Config {
    // 길게 누를 낚시 버튼 위치
    const val holdX = 0.85f
    const val holdY = 0.75f

    // 차오르는 게이지 영역 (노란색 감지)
    // 스크린샷 기준: 화면 오른쪽에 세로 게이지, 초록색이 아래서 위로 차올라 맨 위 금색 칸에 닿으면 뗌
    val gaugeRoi = RectF(0.87f, 0.39f, 0.94f, 0.44f)   // 금색 칸 바로 아래~안쪽
    const val greenRatioToRelease = 0.25f    // 이 영역에 초록 픽셀이 이 비율 이상이면 손 뗌

    // 하단 가로 탭 게이지 영역 + 연타 위치
    val tapRoi = RectF(0.05f, 0.79f, 0.95f, 0.83f)   // 하단 가로 초록 바 ("Click Fast!")
    const val tapGaugeRatio = 0.30f          // 라임 초록 픽셀 비율이 이 이상이면 탭 게이지 있음
    const val tapX = 0.5f
    const val tapY = 0.60f

    const val forceLandscape = false         // 게임이 가로 화면이면 true

    const val holdTimeoutMs = 7000L
    const val waitTapGaugeMs = 4000L
    const val tapIntervalMs = 70L
    const val tapGaugeLostMs = 1500L
    const val cooldownMs = 1200L
}
