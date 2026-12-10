package com.afuse.tvboxlite.data

import org.json.JSONObject

/**
 * VIP 云端验证。
 * 服务端：bus.fddei.eu.cc/api/vip/*
 *   redeem?key=VK-xxx   -> {ok, token, expire, days}
 *   status?token=xxx    -> {ok, vip, expire, daysLeft}
 */
object Cloud {

    private const val BASE = "https://bus.fddei.eu.cc/api/vip"

    /** 兑换卡密 */
    fun redeem(key: String): Result<VipState> = runCatching {
        val raw = Net.get("$BASE/redeem?key=${Net.enc(key.trim())}")
        val o = JSONObject(raw)
        if (!o.optBoolean("ok")) error(o.optString("error", "兑换失败"))
        VipState(
            vip = true,
            expire = o.optLong("expire"),
            daysLeft = o.optInt("days"),
            token = o.optString("token")
        )
    }

    /** 查询状态 */
    fun status(token: String): Result<VipState> = runCatching {
        if (token.isBlank()) return@runCatching VipState()
        val raw = Net.get("$BASE/status?token=${Net.enc(token)}")
        val o = JSONObject(raw)
        VipState(
            vip = o.optBoolean("vip"),
            expire = o.optLong("expire"),
            daysLeft = o.optInt("daysLeft"),
            token = token
        )
    }

    /** VIP 才能用的功能开关 */
    fun canUseMultiConfig(vip: VipState) = vip.vip
    fun canUseCrossSearch(vip: VipState) = vip.vip
}
