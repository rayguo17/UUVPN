package com.github.kr328.clash.design.adapter

import android.annotation.SuppressLint
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.github.kr328.clash.core.model.Proxy
import com.github.kr328.clash.design.PreferenceManager
import com.github.kr328.clash.design.R
import com.github.kr328.clash.design.adapter.ProxyAdapter.Holder
import com.github.kr328.clash.design.component.ProxyViewConfig
import com.github.kr328.clash.design.component.ProxyViewState
import com.github.kr328.clash.design.model.ProxyPageState
import com.github.kr328.clash.design.model.ProxyState
import com.github.kr328.clash.design.ui.Surface
import com.github.kr328.clash.design.util.firstVisibleView
import com.github.kr328.clash.design.util.invalidateChildren
import com.github.kr328.clash.design.util.swapDataSet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.withContext
import okhttp3.internal.filterList

//private val stateChanged: (Int) -> Unit,
class ServerListAdapter(private val surface: Surface,
                        private val config: ProxyViewConfig,
                        private val clicked: (String) -> Unit,) :
    RecyclerView.Adapter<ServerListAdapter.ViewHolder>() {


    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val flag: ImageView = view.findViewById(R.id.country_flag)
        val vpnnodemainid:View =  view.findViewById(R.id.vpnnodemainid)
        val serverInfo: TextView = view.findViewById(R.id.server_info)
        val serverLimit: TextView = view.findViewById(R.id.server_limit)
        val signal: ImageView = view.findViewById(R.id.signal_strength)
        val latency: TextView = view.findViewById(R.id.latency)
    }


    companion object {
        private const val HEADER_VIEW_TYPE = 0
        private const val ITEM_VIEW_TYPE = 1
    }

    override fun getItemViewType(position: Int): Int {
        // 判断是否是第一行，如果是，返回 HEADER_VIEW_TYPE，否则返回 ITEM_VIEW_TYPE
        return if (position == 0) HEADER_VIEW_TYPE else ITEM_VIEW_TYPE
    }

    var urlTesting: Boolean = true

    var servers: List<ProxyViewState> = emptyList()

    var selectable: Boolean = false

    suspend fun updateAdapter(
        position: Int,
        proxies: List<Proxy>,
        selectable: Boolean,
        parent: ProxyState,
        links: Map<String, ProxyState>
    ) {

        var newlistProxy =  mutableListOf<Proxy>()
      //  newlistProxy.add(Proxy("智能连接","智能连接","自动切换速度最快的节点",Proxy.Type.Unknown,0))
        newlistProxy.addAll(proxies)

        val states = withContext(Dispatchers.Default) {
            newlistProxy.map {
                val link = if (it.type.group) links[it.name] else null
                ProxyViewState(config, it, parent, link)
            }
        }

       /* states.forEach {
            println(">>>>> ${it.proxy.title}  ${it.proxy.subtitle}    ${it.proxy.type.name}  ${it.proxy.delay}")
        }*/
        val newstates =  states.filterNot {
            it.proxy.title.uppercase() == "DIRECT"
            || it.proxy.title.uppercase() == "REJECT"
            || it.proxy.subtitle  == "Selector"
            || it.proxy.title.contains(com.github.kr328.clash.common.Global.application.getString(R.string.hc_flow))
                    || it.proxy.title.contains(com.github.kr328.clash.common.Global.application.getString(R.string.hc_failover))
                    || it.proxy.title.contains(com.github.kr328.clash.common.Global.application.getString(R.string.hc_package_expires))
                    || it.proxy.title.contains(com.github.kr328.clash.common.Global.application.getString(R.string.hc_node_abnormality))
            || it.proxy.title.contains(com.github.kr328.clash.common.Global.application.getString(R.string.hc_renewal))
            || it.proxy.title.contains(com.github.kr328.clash.common.Global.application.getString(R.string.hc_top_up))
            || it.proxy.title.contains(com.github.kr328.clash.common.Global.application.getString(R.string.hc_official_website))
            || it.proxy.title.contains(com.github.kr328.clash.common.Global.application.getString(R.string.hc_remaining))
        }


        this.swapDataSet(this::servers, newstates, false)

        withContext(Dispatchers.Main) {
            requestRedrawVisible()
        }
    }

    @SuppressLint("NotifyDataSetChanged")
    fun requestRedrawVisible() {
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.server_item_layout, parent, false)
        return ViewHolder(view)
    }

    val countryMap = mapOf(
        com.github.kr328.clash.common.Global.application.getString(R.string.hc_usa) to "us",
        "United States" to "us",
        com.github.kr328.clash.common.Global.application.getString(R.string.hc_china) to "zh",
        "China" to "zh",
        com.github.kr328.clash.common.Global.application.getString(R.string.hc_hongkong) to "hk",
        "Hong" to "hk",
        com.github.kr328.clash.common.Global.application.getString(R.string.hc_japan) to "jp",
        "Japan" to "jp",
        com.github.kr328.clash.common.Global.application.getString(R.string.hc_singapore) to "sg",
        "Singapore" to "sg",
        com.github.kr328.clash.common.Global.application.getString(R.string.hc_vietnam) to "vn",
        "Vietnam" to "vn",
        com.github.kr328.clash.common.Global.application.getString(R.string.hc_malaysia) to "my",
        "Malaysia" to "my",
        com.github.kr328.clash.common.Global.application.getString(R.string.hc_thailand) to "th",
        "Thailand" to "th",
        com.github.kr328.clash.common.Global.application.getString(R.string.hc_south_korea) to "kr",
        "South Korea" to "kr",
        com.github.kr328.clash.common.Global.application.getString(R.string.hc_brazil) to "br",
        "Brazil" to "br",
        com.github.kr328.clash.common.Global.application.getString(R.string.hc_india) to "in",
        "India" to "in",
        com.github.kr328.clash.common.Global.application.getString(R.string.hc_chile) to "cl",
        "Chile" to "cl",
        com.github.kr328.clash.common.Global.application.getString(R.string.hc_dubai) to "ae",
        "United Arab" to "ae",
        com.github.kr328.clash.common.Global.application.getString(R.string.hc_germany) to "de",
        "Germany" to "de",
        com.github.kr328.clash.common.Global.application.getString(R.string.hc_france) to "fr",
        "France" to "fr",
        com.github.kr328.clash.common.Global.application.getString(R.string.hc_u_k) to "gb",
        "Great Britain" to "gb",
        com.github.kr328.clash.common.Global.application.getString(R.string.hc_italy) to "it",
        "Italy" to "it",
        com.github.kr328.clash.common.Global.application.getString(R.string.hc_australia) to "au",
        "Australia" to "au",
        com.github.kr328.clash.common.Global.application.getString(R.string.hc_t_rkiye) to "tr",
        com.github.kr328.clash.common.Global.application.getString(R.string.hc_taiwan) to "tw",
        "Turkey" to "tr"
        // 添加其他国家映射
    )

    fun getCountryCodeFromLog(logLine: String): String? {
        // 遍历 countryMap，找到匹配的国家名称
        for ((countryName, countryCode) in countryMap) {
            if (logLine.contains(countryName)) {
                return countryCode
            }
        }
        return "" // 没有匹配的国家名称
    }

    var state: ProxyViewState? = null

    var selectableView: ViewHolder? = null
    var selectableData: ProxyViewState? = null

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {

            val server = servers[position]
            server.update(true)

            holder.apply {
                state = server

            }

            if (server.selected){
                selectableView = holder
                selectableData = server
            }
            val flog_name = getCountryCodeFromLog(server.title) ?: ""
            val resourceId = holder.itemView.context.resources.getIdentifier("country_flag_"+flog_name, "drawable", holder.itemView.context.packageName)

            // 检查资源 ID 是否有效
            if (resourceId != 0) {
                holder.flag.setImageResource(resourceId)
            }else{
                val aiicon = holder.itemView.context.resources.getIdentifier("icon_ai", "drawable", holder.itemView.context.packageName)
                holder.flag.setImageResource(aiicon)
            }

            holder.serverInfo.text = server.title

            holder.serverInfo.text = server.title

            if (server.title == com.github.kr328.clash.common.Global.application.getString(com.github.kr328.clash.common.R.string.hc_automatic_selection) || PreferenceManager.isAutoNode(server.title)){
                holder.serverLimit.text = com.github.kr328.clash.common.Global.application.getString(R.string.hc_intelligent_matching_of_optimal_ro)
            }else{
                holder.serverLimit.text = server.subtitle
            }

            //holder.signal.setImageResource(server.signalRes)

            if (urlTesting) {
                // v5.1: testing in progress — row spinner text, grey
                val resourcelow = holder.itemView.context.resources.getIdentifier("ic_signal_no", "drawable", holder.itemView.context.packageName)
                holder.signal.setImageResource(resourcelow)
                holder.latency.text = " " + holder.itemView.context.getString(R.string.linkvpn_speedtest_testing)
                holder.latency.setTextColor(androidx.core.content.ContextCompat.getColor(holder.itemView.context, R.color.lv_text_muted))
            } else if ( server.proxy.delay <= 0 || (server.proxy.type.group && server.proxy.delay > Short.MAX_VALUE)) {
                // untested (offline -1 / online group 0 or alive:false 65535): dash, never misleading 0ms/Timeout
                val resourcelow = holder.itemView.context.resources.getIdentifier("ic_signal_no", "drawable", holder.itemView.context.packageName)
                holder.signal.setImageResource(resourcelow)
                holder.latency.text = " —"
                holder.latency.setTextColor(androidx.core.content.ContextCompat.getColor(holder.itemView.context, R.color.lv_text_muted))
            } else if (server.proxy.delay > Short.MAX_VALUE) {
                // v5.1: timeout — red
                val resourcelow = holder.itemView.context.resources.getIdentifier("ic_signal_no", "drawable", holder.itemView.context.packageName)
                holder.signal.setImageResource(resourcelow)
                holder.latency.text = " " + holder.itemView.context.getString(R.string.linkvpn_speedtest_timeout)
                holder.latency.setTextColor(androidx.core.content.ContextCompat.getColor(holder.itemView.context, R.color.lv_danger))
            } else if ( server.proxy.delay > 5000){
                val resourcelow = holder.itemView.context.resources.getIdentifier("ic_signal_no", "drawable", holder.itemView.context.packageName)
                holder.signal.setImageResource(resourcelow)
            }else if (server.proxy.delay >= 1000  && server.proxy.delay < 5000){
                val resourcelow = holder.itemView.context.resources.getIdentifier("ic_signal_low", "drawable", holder.itemView.context.packageName)
                holder.signal.setImageResource(resourcelow)
            }else if (server.proxy.delay > 500 && server.proxy.delay < 1000){
                val resourcelow = holder.itemView.context.resources.getIdentifier("ic_signal_two", "drawable", holder.itemView.context.packageName)
                holder.signal.setImageResource(resourcelow)
            }else if (server.proxy.delay < 500 && server.proxy.delay > 300){
                val resourcelow = holder.itemView.context.resources.getIdentifier("ic_signal_three", "drawable", holder.itemView.context.packageName)
                holder.signal.setImageResource(resourcelow)
            }else{
                val resourcelow = holder.itemView.context.resources.getIdentifier("ic_signal_center", "drawable", holder.itemView.context.packageName)
                holder.signal.setImageResource(resourcelow)
            }

            if (!urlTesting && server.proxy.delay in 1..Short.MAX_VALUE.toInt()) {
                if (server.delayText.length > 0){
                    holder.latency.text =  " ${server.delayText}ms"
                }else{
                    holder.latency.text =  " —"
                }
                holder.latency.setTextColor(
                    androidx.core.content.ContextCompat.getColor(
                        holder.itemView.context,
                        when {
                            server.proxy.delay > 5000 -> R.color.lv_danger
                            server.proxy.delay > 500 -> R.color.lv_warning
                            else -> R.color.lv_connected
                        }
                    )
                )
            }

            if (server.selected)
            {
                holder.serverInfo.setTextColor(androidx.core.content.ContextCompat.getColor(holder.itemView.context, R.color.lv_selected_text))
                holder.serverInfo.setCompoundDrawablesWithIntrinsicBounds(0, 0, R.drawable.ic_lv_check, 0)
                holder.serverInfo.compoundDrawableTintList = android.content.res.ColorStateList.valueOf(
                    androidx.core.content.ContextCompat.getColor(holder.itemView.context, R.color.lv_selected_text)
                )
                holder.vpnnodemainid.setBackgroundColor(androidx.core.content.ContextCompat.getColor(holder.itemView.context, R.color.lv_selected_bg))
            }else{
                holder.serverInfo.setTextColor(androidx.core.content.ContextCompat.getColor(holder.itemView.context, R.color.lv_text_primary))
                holder.serverInfo.setCompoundDrawablesWithIntrinsicBounds(0, 0, 0, 0)
                holder.vpnnodemainid.setBackgroundColor(androidx.core.content.ContextCompat.getColor(holder.itemView.context, R.color.lv_card))
            }
            holder.serverLimit.setTextColor(androidx.core.content.ContextCompat.getColor(holder.itemView.context, R.color.lv_text_secondary))
            holder.signal.setColorFilter(androidx.core.content.ContextCompat.getColor(holder.itemView.context, R.color.lv_text_secondary))

            val current = server
            holder.vpnnodemainid.setOnClickListener {
    //            selectable = true
    //            server.selected = true

                if (selectableView != null) {
                    if(selectableView == holder){
                        //do nothing
                        clicked(current.proxy.name)
                    }else{
                        //之前的设置为未选择
                        selectableData?.selected   = false

                        current.selected = true

                        selectableView = holder
                        selectableData = current
                        clicked(current.proxy.name)
                        current.update(true)

                    }
                }else
                {

                    current.selected = true

                    selectableView = holder
                    selectableData = current
                    clicked(current.proxy.name)
                    current.update(true)

                }
            }

    }

    override fun getItemCount(): Int = servers.size
}

