package com.example.data.multiplayer

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.util.Log
import com.example.game.model.CharacterId
import com.example.game.model.GameMode
import com.example.game.model.MapId
import com.example.game.model.WeaponId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class LocalLanMultiplayerManager(context: Context) {
    private val appContext = context.applicationContext
    private val nsdManager = runCatching {
        appContext.getSystemService(Context.NSD_SERVICE) as? NsdManager
    }.getOrNull()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val serviceType = "_strikeops._tcp."
    val localPeerId: String = "lan_${UUID.randomUUID().toString().take(8)}"

    private val _discoveredRooms = MutableStateFlow<List<LanDiscoveredRoom>>(emptyList())
    val discoveredRooms: StateFlow<List<LanDiscoveredRoom>> = _discoveredRooms.asStateFlow()

    private val _connectedPeers = MutableStateFlow<List<RemoteCombatantSnapshot>>(emptyList())
    val connectedPeers: StateFlow<List<RemoteCombatantSnapshot>> = _connectedPeers.asStateFlow()

    private val _session = MutableStateFlow<ActiveMultiplayerSession?>(null)
    val session: StateFlow<ActiveMultiplayerSession?> = _session.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _matchStarted = MutableStateFlow(false)
    val matchStarted: StateFlow<Boolean> = _matchStarted.asStateFlow()

    private val peerMap = ConcurrentHashMap<String, RemoteCombatantSnapshot>()
    private val clientWriters = ConcurrentHashMap<String, BufferedWriter>()

    private var serverSocket: ServerSocket? = null
    private var peerSocket: Socket? = null
    private var peerWriter: BufferedWriter? = null
    private var registrationListener: NsdManager.RegistrationListener? = null
    private var discoveryListener: NsdManager.DiscoveryListener? = null
    private var lastLocalSnapshot: RemoteCombatantSnapshot? = null

    fun localIpAddress(): String {
        return runCatching {
            NetworkInterface.getNetworkInterfaces().toList()
                .flatMap { it.inetAddresses.toList() }
                .firstOrNull { addr ->
                    !addr.isLoopbackAddress && addr is Inet4Address
                }?.hostAddress ?: "192.168.43.1"
        }.getOrDefault("192.168.43.1")
    }

    fun startHostRoom(
        title: String,
        mode: GameMode,
        mapId: MapId,
        teamMode: String,
        playerName: String,
        characterId: CharacterId,
        weaponId: WeaponId
    ) {
        stopAll()
        val roomId = "LAN_${localPeerId.takeLast(4).uppercase()}"
        val teamSide = if (teamMode == "EQUIPO") 1 else 0
        lastLocalSnapshot = RemoteCombatantSnapshot(
            playerId = localPeerId,
            displayName = playerName,
            characterId = characterId,
            weaponId = weaponId,
            teamSide = teamSide,
            posX = 0f, posY = 0f, posZ = 18f, yawRad = 3.14f,
            hp = 100, kills = 0, deaths = 0, alive = true
        )
        peerMap[localPeerId] = lastLocalSnapshot!!
        emitPeers()

        scope.launch {
            runCatching {
                val srv = ServerSocket(0)
                serverSocket = srv
                val port = srv.localPort
                val sessionObj = ActiveMultiplayerSession(
                    transport = NetworkTransport.LOCAL_WIFI_LAN,
                    roomId = roomId,
                    roomTitle = "$title (${localIpAddress()}:$port)",
                    localPlayerId = localPeerId,
                    localTeamSide = teamSide,
                    isHost = true,
                    mode = mode,
                    mapId = mapId
                )
                _session.value = sessionObj
                _statusMessage.value = "Sala Wi-Fi abierta en ${localIpAddress()}:$port"
                registerNsdService(title, port, mode, mapId, teamMode)

                while (!srv.isClosed) {
                    val client = srv.accept()
                    handleClientConnection(client, sessionObj)
                }
            }.onFailure { err ->
                _statusMessage.value = "Error abriendo sala Wi-Fi: ${err.message}"
            }
        }
    }

    fun startDiscovery() {
        stopDiscoveryOnly()
        val mgr = nsdManager ?: run {
            _statusMessage.value = "Descubrimiento NSD no disponible; conecta por IP directa."
            return
        }
        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String) {
                _statusMessage.value = "Buscando partidas en la red Wi-Fi..."
            }

            override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                if (!serviceInfo.serviceType.contains("strikeops")) return
                runCatching {
                    @Suppress("DEPRECATION")
                    mgr.resolveService(serviceInfo, object : NsdManager.ResolveListener {
                        override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) {}
                        override fun onServiceResolved(resolved: NsdServiceInfo) {
                            @Suppress("DEPRECATION")
                            val ip = resolved.host?.hostAddress ?: return
                            val port = resolved.port
                            val parsed = parseRoomServiceName(resolved.serviceName)
                            val room = LanDiscoveredRoom(
                                serviceName = resolved.serviceName,
                                title = parsed.first,
                                hostIp = ip,
                                port = port,
                                mode = parsed.second,
                                mapId = parsed.third,
                                teamMode = if (parsed.second.isTeamBased) "EQUIPO" else "SOLO"
                            )
                            val cur = _discoveredRooms.value.filterNot { it.hostIp == ip && it.port == port }
                            _discoveredRooms.value = cur + room
                        }
                    })
                }
            }

            override fun onServiceLost(serviceInfo: NsdServiceInfo) {
                _discoveredRooms.value = _discoveredRooms.value.filterNot { it.serviceName == serviceInfo.serviceName }
            }

            override fun onDiscoveryStopped(serviceType: String) {}
            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                runCatching { mgr.stopServiceDiscovery(this) }
            }

            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {
                runCatching { mgr.stopServiceDiscovery(this) }
            }
        }
        discoveryListener = listener
        runCatching {
            mgr.discoverServices(serviceType, NsdManager.PROTOCOL_DNS_SD, listener)
        }
    }

    fun connectToHost(
        hostIp: String,
        port: Int,
        mode: GameMode,
        mapId: MapId,
        teamMode: String,
        playerName: String,
        characterId: CharacterId,
        weaponId: WeaponId
    ) {
        stopAll()
        val teamSide = if (teamMode == "EQUIPO") -1 else 0
        lastLocalSnapshot = RemoteCombatantSnapshot(
            playerId = localPeerId,
            displayName = playerName,
            characterId = characterId,
            weaponId = weaponId,
            teamSide = teamSide,
            posX = 0f, posY = 0f, posZ = -18f, yawRad = 0f,
            hp = 100, kills = 0, deaths = 0, alive = true
        )
        scope.launch {
            runCatching {
                val sock = Socket(hostIp.trim(), port)
                peerSocket = sock
                val writer = BufferedWriter(OutputStreamWriter(sock.getOutputStream()))
                peerWriter = writer
                val reader = BufferedReader(InputStreamReader(sock.getInputStream()))
                _session.value = ActiveMultiplayerSession(
                    transport = NetworkTransport.LOCAL_WIFI_LAN,
                    roomId = "$hostIp:$port",
                    roomTitle = "Wi-Fi $hostIp:$port",
                    localPlayerId = localPeerId,
                    localTeamSide = teamSide,
                    isHost = false,
                    mode = mode,
                    mapId = mapId
                )
                _statusMessage.value = "Conectado a sala local $hostIp:$port"
                sendLocalSnapshot(lastLocalSnapshot!!)

                while (!sock.isClosed) {
                    val line = reader.readLine() ?: break
                    processHostPacket(line)
                }
            }.onFailure { err ->
                _statusMessage.value = "No se pudo conectar a $hostIp:$port (${err.message})"
            }
        }
    }

    fun launchMatchForAll() {
        _matchStarted.value = true
        broadcastHostState(started = true)
    }

    fun resetMatchFlag() {
        _matchStarted.value = false
    }

    fun sendLocalSnapshot(snapshot: RemoteCombatantSnapshot) {
        lastLocalSnapshot = snapshot
        val sess = _session.value ?: return
        if (sess.isHost) {
            peerMap[snapshot.playerId] = snapshot
            emitPeers()
            broadcastHostState(started = _matchStarted.value)
        } else {
            scope.launch {
                runCatching {
                    peerWriter?.apply {
                        write(snapshotToJson(snapshot).toString())
                        newLine()
                        flush()
                    }
                }
            }
        }
    }

    private fun handleClientConnection(socket: Socket, session: ActiveMultiplayerSession) {
        scope.launch {
            var remoteId: String? = null
            runCatching {
                val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
                val writer = BufferedWriter(OutputStreamWriter(socket.getOutputStream()))
                val tempKey = UUID.randomUUID().toString()
                clientWriters[tempKey] = writer
                broadcastHostState(started = _matchStarted.value)

                while (!socket.isClosed) {
                    val line = reader.readLine() ?: break
                    val json = JSONObject(line)
                    val snap = jsonToSnapshot(json)
                    remoteId = snap.playerId
                    peerMap[snap.playerId] = snap
                    emitPeers()
                    broadcastHostState(started = _matchStarted.value)
                }
                clientWriters.remove(tempKey)
            }.onFailure {
                Log.d("LocalLan", "Peer disconnected: ${it.message}")
            }
            remoteId?.let { peerMap.remove(it) }
            emitPeers()
            runCatching { socket.close() }
        }
    }

    private fun broadcastHostState(started: Boolean) {
        val sess = _session.value ?: return
        val packet = JSONObject().apply {
            put("started", started)
            put("mode", sess.mode.name)
            put("map", sess.mapId.name)
            val arr = JSONArray()
            peerMap.values.forEach { arr.put(snapshotToJson(it)) }
            put("players", arr)
        }.toString()

        scope.launch {
            clientWriters.entries.forEach { (key, writer) ->
                runCatching {
                    writer.write(packet)
                    writer.newLine()
                    writer.flush()
                }.onFailure {
                    clientWriters.remove(key)
                }
            }
        }
    }

    private fun processHostPacket(line: String) {
        runCatching {
            val packet = JSONObject(line)
            val started = packet.optBoolean("started", false)
            if (started) _matchStarted.value = true
            val modeName = packet.optString("mode", "")
            val mapName = packet.optString("map", "")
            val curSess = _session.value
            if (curSess != null && modeName.isNotBlank() && mapName.isNotBlank()) {
                val m = GameMode.entries.firstOrNull { it.name == modeName } ?: curSess.mode
                val mp = MapId.entries.firstOrNull { it.name == mapName } ?: curSess.mapId
                if (m != curSess.mode || mp != curSess.mapId) {
                    _session.value = curSess.copy(mode = m, mapId = mp)
                }
            }
            val arr = packet.optJSONArray("players") ?: return
            val parsed = ArrayList<RemoteCombatantSnapshot>(arr.length())
            for (i in 0 until arr.length()) {
                parsed += jsonToSnapshot(arr.getJSONObject(i))
            }
            peerMap.clear()
            parsed.forEach { peerMap[it.playerId] = it }
            emitPeers()
        }
    }

    private fun emitPeers() {
        _connectedPeers.value = peerMap.values.toList()
    }

    private fun registerNsdService(
        title: String,
        port: Int,
        mode: GameMode,
        mapId: MapId,
        teamMode: String
    ) {
        val mgr = nsdManager ?: return
        val cleanTitle = title.replace("|", " ").take(20)
        val info = NsdServiceInfo().apply {
            serviceName = "StrikeOps|${mode.name}|${mapId.name}|$cleanTitle"
            serviceType = this@LocalLanMultiplayerManager.serviceType
            setPort(port)
        }
        val listener = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(serviceInfo: NsdServiceInfo) {}
            override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
            override fun onServiceUnregistered(serviceInfo: NsdServiceInfo) {}
            override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
        }
        registrationListener = listener
        runCatching { mgr.registerService(info, NsdManager.PROTOCOL_DNS_SD, listener) }
    }

    private fun parseRoomServiceName(raw: String): Triple<String, GameMode, MapId> {
        val parts = raw.split("|")
        val mode = parts.getOrNull(1)?.let { name -> GameMode.entries.firstOrNull { it.name == name } }
            ?: GameMode.LOCAL_WIFI_MULTIPLAYER
        val map = parts.getOrNull(2)?.let { name -> MapId.entries.firstOrNull { it.name == name } }
            ?: MapId.STRIKE_WAREHOUSE
        val title = parts.getOrNull(3)?.ifBlank { "Sala Wi-Fi" } ?: "Sala Wi-Fi"
        return Triple(title, mode, map)
    }

    private fun snapshotToJson(s: RemoteCombatantSnapshot): JSONObject = JSONObject().apply {
        put("id", s.playerId)
        put("name", s.displayName)
        put("char", s.characterId.name)
        put("wep", s.weaponId.name)
        put("team", s.teamSide)
        put("x", s.posX.toDouble())
        put("y", s.posY.toDouble())
        put("z", s.posZ.toDouble())
        put("yaw", s.yawRad.toDouble())
        put("hp", s.hp)
        put("k", s.kills)
        put("d", s.deaths)
        put("alive", s.alive)
    }

    private fun jsonToSnapshot(j: JSONObject): RemoteCombatantSnapshot = RemoteCombatantSnapshot(
        playerId = j.optString("id", "peer"),
        displayName = j.optString("name", "Amigo Wi-Fi"),
        characterId = CharacterId.entries.firstOrNull { it.name == j.optString("char") } ?: CharacterId.GHOST_OPS,
        weaponId = WeaponId.entries.firstOrNull { it.name == j.optString("wep") } ?: WeaponId.AK47,
        teamSide = j.optInt("team", 0),
        posX = j.optDouble("x", 0.0).toFloat(),
        posY = j.optDouble("y", 0.0).toFloat(),
        posZ = j.optDouble("z", 0.0).toFloat(),
        yawRad = j.optDouble("yaw", 0.0).toFloat(),
        hp = j.optInt("hp", 100),
        kills = j.optInt("k", 0),
        deaths = j.optInt("d", 0),
        alive = j.optBoolean("alive", true)
    )

    private fun stopDiscoveryOnly() {
        val mgr = nsdManager ?: return
        discoveryListener?.let { runCatching { mgr.stopServiceDiscovery(it) } }
        discoveryListener = null
    }

    fun stopAll() {
        stopDiscoveryOnly()
        val mgr = nsdManager
        if (mgr != null) {
            registrationListener?.let { runCatching { mgr.unregisterService(it) } }
        }
        registrationListener = null
        runCatching { serverSocket?.close() }
        serverSocket = null
        runCatching { peerSocket?.close() }
        peerSocket = null
        peerWriter = null
        clientWriters.clear()
        peerMap.clear()
        _connectedPeers.value = emptyList()
        _matchStarted.value = false
        _session.value = null
    }

    fun release() {
        stopAll()
        scope.cancel()
    }
}
