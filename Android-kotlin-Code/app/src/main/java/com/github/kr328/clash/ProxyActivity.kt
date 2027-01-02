package com.github.kr328.clash

import android.os.Handler
import android.os.Looper
import android.util.Log
import com.github.kr328.clash.common.util.intent
import com.github.kr328.clash.core.Clash
import com.github.kr328.clash.core.model.Proxy
import com.github.kr328.clash.design.PreferenceManager
import com.github.kr328.clash.design.ProxyDesign
import com.github.kr328.clash.design.model.ProxyState
import com.github.kr328.clash.design.ui.ToastDuration
import com.github.kr328.clash.util.ProfileNodes
import com.github.kr328.clash.util.withClash
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

class ProxyActivity : BaseActivity<ProxyDesign>() {
    override suspend fun main() {
        val mode = withClash { queryOverride(Clash.OverrideSlot.Session).mode }
        val names = withClash { queryProxyGroupNames(uiStore.proxyExcludeNotSelectable) }
        // offline mode: core stopped => mirror online list from imported profile yaml (spec v5)
        val sheet = if (names.isEmpty()) ProfileNodes.readActive(this) else null
        val offline = sheet != null && sheet.nodes.isNotEmpty()
        val displayNames = if (offline) listOf(sheet!!.groupName ?: getString(R.string.linkvpn_nodes)) else names
        if (displayNames.isEmpty()) {
            // no core groups AND no imported profile: nothing to show (fresh install / wiped data)
            android.widget.Toast.makeText(this, R.string.linkvpn_nodes_need_connection, android.widget.Toast.LENGTH_LONG).show()
            finish()
            return
        }
        val states = MutableList(displayNames.size) { ProxyState("?") }
        val unorderedStates = displayNames.indices.map { displayNames[it] to states[it] }.toMap()
        val reloadLock = Semaphore(10)

        setTitle(getString(R.string.hc_select_node))

        val design = ProxyDesign(
            this,
            mode,
            displayNames,
            uiStore
        )

        setContentDesign(design)
        design.setGroupLabel(displayNames[0])

        // v5.1: offline latency results live only in this sheet instance (not persisted)
        var offlineDelays: Map<String, Int>? = null
        var latencySorted = false
        suspend fun applyOffline() {
            val nodes = sheet!!.nodes.map { p -> offlineDelays?.let { d -> p.copy(delay = d[p.name] ?: -1) } ?: p }
            val ordered = if (latencySorted)
                nodes.sortedWith(compareBy({ it.delay < 0 || it.delay > Short.MAX_VALUE }, { it.delay }))
            else nodes
            val saved = PreferenceManager.selectnodeName
            val nowName = if (saved.isNotEmpty() && !PreferenceManager.isAutoNode(saved) && ordered.any { it.name == saved })
                saved else ordered.first().name
            val st = ProxyState(nowName)
            states[0] = st
            design.updateGroup(0, ordered, true, st, mapOf(displayNames[0] to st))
            design.setSortChip(offlineDelays != null, latencySorted)
        }


        //刷新所以Groups
        //design.requests.send(ProxyDesign.Request.ReloadAll)

        // crash fix: service stopped => names empty; Reload(0) would index out of bounds
        if (offline) {
            design.setOfflineMode(true)
            applyOffline()
            design.finishreferesh()
        } else if (names.isNotEmpty()) {
            design.requests.send(ProxyDesign.Request.Reload(0))
        } else {
            design.showToast(R.string.linkvpn_nodes_need_connection, ToastDuration.Long)
        }

        while (isActive) {
            select<Unit> {
                events.onReceive {
                    when (it) {
                        Event.ProfileLoaded -> {
                            val newNames = withClash {
                                queryProxyGroupNames(uiStore.proxyExcludeNotSelectable)
                            }

                            if (newNames != names) {
                                startActivity(ProxyActivity::class.intent)

                                finish()
                            }
                        }
                        else -> Unit
                    }
                }
                design.requests.onReceive {
                    when (it) {
                        ProxyDesign.Request.ReLaunch -> {
                            startActivity(ProxyActivity::class.intent)

                            finish()
                        }
                        ProxyDesign.Request.ReloadAll -> {
                            names.indices.forEach { idx ->
                                design.requests.trySend(ProxyDesign.Request.Reload(idx))
                            }
                        }
                        is ProxyDesign.Request.Reload -> {
                            launch {
                                if (it.index !in names.indices) return@launch
                                design.urlTesting = false
                                val group = reloadLock.withPermit {
                                    withClash {
                                        queryProxyGroup(names[it.index], uiStore.proxySort)
                                    }
                                }
                                var state = states[it.index]


                                println(">>>>>>>>>>>> ${names}")
                                println(">>>>>>>>>>>> ${it.index} group: "+group + "  ${group.type.name}  ${group.proxies.size}")

                                if (group.proxies.firstOrNull()?.name == "GLOBAL"){
                                    println(">>>>>>>>>>>> GLOBAL ")
                                }

                                if (PreferenceManager.selectnodeName.length  > 0){
                                    state.now = PreferenceManager.selectnodeName //group.now
                                }else{
                                    state.now =  group.now
                                }

                                println(">>>>>>>>>>>>unorderedStates : ${unorderedStates}")
                                println(">>>>>>>>>>>> state: "+state)
                                //PreferenceManager.selectnodeName  =  state.now //刷新目前使用的节点名称
//                                >>>>>>>>>>>> state: ProxyState(now=?)
//                                >>>>>>>>>>>> 0 group: 距离下次重置剩余：18 天  Selector
//                                >>>>>>>>>>>>{代理=ProxyState(now=距离下次重置剩余：18 天), 电报=ProxyState(now=?), 油管=ProxyState(now=?), 奈飞=ProxyState(now=?), b站=ProxyState(now=?), 规则外路由选择=ProxyState(now=?)}


                                design.updateGroup(
                                    it.index,
                                    group.proxies,
                                    group.type == Proxy.Type.Selector,
                                    state,
                                    unorderedStates
                                )


                                design.finishreferesh()

                                /*val group = reloadLock.withPermit {
                                    withClash {
                                        queryProxyGroup(names[it.index], uiStore.proxySort)
                                    }
                                }
                                val state = states[it.index]

                                state.now = group.now

                                design.updateGroup(
                                    it.index,
                                    group.proxies,
                                    group.type == Proxy.Type.Selector,
                                    state,
                                    unorderedStates
                                ) */
                            }
                        }
                        is ProxyDesign.Request.Select -> {
                            if (!offline) {
                                withClash {
                                    patchSelector(names[it.index], it.name)
                                    states[it.index].now = it.name
                                }
                            } else {
                                states[it.index].now = it.name
                            }
                            PreferenceManager.selectnodeName = it.name
                            design.requestRedrawVisible()
                            launch {
                                finish()
                            }
                        }
                        is ProxyDesign.Request.UrlTest -> {
                            launch {
                                if (offline) {
                                    // v5.1: core-only latency test, no tun / no VPN consent
                                    design.setTesting(true)
                                    val res = try {
                                        withClash { offlineHealthCheck(displayNames[0]) }
                                    } catch (e: Exception) {
                                        null
                                    }
                                    design.setTesting(false)
                                    if (res != null) {
                                        offlineDelays = res.proxies.associate { it.name to it.delay }
                                        applyOffline()
                                    } else {
                                        design.showToast(R.string.linkvpn_speedtest_timeout, ToastDuration.Long)
                                    }
                                    return@launch
                                }
                                withClash {
                                    healthCheck(names[it.index])
                                }

                                design.requests.send(ProxyDesign.Request.Reload(it.index))
                            }
                        }
                        is ProxyDesign.Request.SortLatency -> {
                            if (offline) {
                                latencySorted = !latencySorted
                                applyOffline()
                            }
                        }
                        is ProxyDesign.Request.PatchMode -> {
                           // design.showModeSwitchTips()

                            withClash {
                                val o = queryOverride(Clash.OverrideSlot.Session)

                                o.mode = it.mode

                                patchOverride(Clash.OverrideSlot.Session, o)
                            }
                        }
                    }
                }
            }
        }


        // 使用协程延迟 500ms 后执行
      /*  GlobalScope.launch(Dispatchers.Main) {
            delay(1500) // 延迟 500ms

            launch {
                withClash {
                    healthCheck(names[0])
                }
                design.requests.send(ProxyDesign.Request.Reload(0))
            }

        }*/


    }
}