package ir.mahdiparastesh.sexbook.ctrl

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import android.os.Build
import android.os.IBinder
import android.widget.Toast
import androidx.annotation.WorkerThread
import androidx.core.net.toUri
import fi.iki.elonen.NanoHTTPD
import ir.mahdiparastesh.sexbook.BuildConfig
import ir.mahdiparastesh.sexbook.R
import ir.mahdiparastesh.sexbook.Sexbook
import java.io.IOException
import java.io.InputStream
import java.net.ServerSocket

/**
 * An Android-served website that provides a Single-Paged Application version of Sexbook
 */
class Server : Service() {
    private val c: Sexbook by lazy { applicationContext as Sexbook }
    private val cncManager by lazy { c.getSystemService(ConnectivityManager::class.java) }
    private val ntfManager by lazy { c.getSystemService(NotificationManager::class.java) }
    private var httpServer: HttpServer? = null

    companion object {
        const val TCP_PORT = 8447
        private const val NTF_CHANNEL_ID = "serve"
        private const val NTF_ID = 847
        const val ACTION_STOP = "stop"
        var active = false
    }

    override fun onBind(intent: Intent?): IBinder? = null
    override fun onStartCommand(intent: Intent, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        if (intent.action == ACTION_STOP) {
            httpServer?.stop()
            httpServer = null
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
        return START_NOT_STICKY
    }

    override fun onCreate() {
        super.onCreate()
        ntfManager.createNotificationChannel(notificationChannel())
        val network = cncManager.getLinkProperties(cncManager.activeNetwork)
        if (network != null) {

            // check if our port is free
            try {
                ServerSocket(TCP_PORT).close()
            } catch (_: IOException) {
                stopSelf()
                return
            }

            // check if a local server can be established
            try {
                httpServer = HttpServer(network)
            } catch (_: NoHostAddressException) {
                stopSelf()
                return
            }

            startForeground(NTF_ID, notification())
            cncManager.registerDefaultNetworkCallback(MyNetworkCallback())

            active = true
            //todo Main.handler?.obtainMessage(Main.HANDLE_SERVER_STATUS_CHANGED)?.sendToTarget()

        } else {
            Toast.makeText(
                c, R.string.ntfServerNoNetwork, Toast.LENGTH_SHORT
            ).show()
            stopSelf()
        }
    }

    private fun notificationChannel() =
        NotificationChannel(
            NTF_CHANNEL_ID, getString(R.string.ntfServerTitle),
            NotificationManager.IMPORTANCE_LOW
        ).apply { description = getString(R.string.ntfServerDesc) }

    private fun notification() =
        Notification.Builder(this, NTF_CHANNEL_ID)
            .setSmallIcon(R.drawable.launcher)
            .setColor(resources.getColor(R.color.CP_LIGHT, theme))
            .setContentTitle(getString(R.string.ntfServer))
            .setAutoCancel(false)
            .setShowWhen(false)
            .addAction(
                Notification.Action.Builder(
                    null, getString(R.string.ntfServerBrowse),
                    PendingIntent.getActivity(
                        this, 0,
                        Intent(Intent.ACTION_VIEW, httpServer!!.address().toUri())
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
                            PendingIntent.FLAG_MUTABLE
                        else PendingIntent.FLAG_UPDATE_CURRENT
                    )
                ).build()
            )
            .addAction(
                Notification.Action.Builder(
                    null, getString(R.string.ntfServerStop),
                    PendingIntent.getService(
                        this, 0,
                        Intent(this, Server::class.java)
                            .apply { action = ACTION_STOP },
                        PendingIntent.FLAG_IMMUTABLE
                    )
                ).build()
            )
            .build()

    override fun onDestroy() {
        active = false
        //todo Main.handler?.obtainMessage(Main.HANDLE_SERVER_STATUS_CHANGED)?.sendToTarget()
        super.onDestroy()
    }


    inner class MyNetworkCallback : ConnectivityManager.NetworkCallback() {
        override fun onLinkPropertiesChanged(network: Network, linkProperties: LinkProperties) {
            httpServer?.stop()
            httpServer = null
            try {
                httpServer = HttpServer(linkProperties)
            } catch (_: NoHostAddressException) {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
    }

    inner class HttpServer(linkProperties: LinkProperties) : NanoHTTPD(
        try {
            linkProperties.linkAddresses.find { it.prefixLength == 24 }!!.address.hostAddress
        } catch (_: NullPointerException) {
            Toast.makeText(
                c, R.string.ntfServerNoHostAddress,
                Toast.LENGTH_LONG
            ).show()
            throw NoHostAddressException()
        },
        TCP_PORT
    ) {

        init {
            start(SOCKET_READ_TIMEOUT, false)
        }

        @WorkerThread
        override fun serve(session: IHTTPSession?): Response? = when (session?.uri) {
            "/" -> {
                val ass = readAsset("index.html")
                newFixedLengthResponse(
                    Response.Status.OK,
                    "text/html",
                    ass, ass.available().toLong()
                )
            }

            "/favicon.svg" -> {
                val ass = readAsset("favicon.svg")
                newFixedLengthResponse(
                    Response.Status.OK,
                    "image/svg+xml",
                    ass, ass.available().toLong()
                )
            }

            "/index.css" -> {
                val ass = readAsset("index.css")
                newFixedLengthResponse(
                    Response.Status.OK,
                    "text/css",
                    ass,
                    ass.available().toLong()
                )
            }

            "/jquery-4.1.0.min.js" -> {
                val ass = readAsset("jquery-4.1.0.min.js")
                newFixedLengthResponse(
                    Response.Status.OK,
                    "text/javascript",
                    ass, ass.available().toLong()
                )
            }

            "/index.js" -> {
                val ass = readAsset("index.js")
                newFixedLengthResponse(
                    Response.Status.OK,
                    "text/javascript",
                    ass, ass.available().toLong()
                )
            }

            "/balsamiq_sans_bold.ttf" -> {
                val ass = readAsset("balsamiq_sans_bold.ttf")
                newFixedLengthResponse(
                    Response.Status.OK,
                    "font/ttf",
                    ass, ass.available().toLong()
                )
            }

            "/balsamiq_sans_regular.ttf" -> {
                val ass = readAsset("balsamiq_sans_regular.ttf")
                newFixedLengthResponse(
                    Response.Status.OK,
                    "font/ttf",
                    ass, ass.available().toLong()
                )
            }
            // fonts are compressed and cannot be called from `c.assets.openNonAssetFd()`,
            // and `c.assets.openNonAsset()` is not exposed by the Android API.


            /* ---------- BEGINNING OF THE API ---------- */

            /*newFixedLengthResponse(
                    Response.Status.OK,
                    "application/json",
                    "{" +
                            "\"monthNames\":[" + monthNames + "]," +
                            "\"numerals\":" + numerals + "," +
                            "\"thisYear\":${c.todayDate[ChronoField.YEAR]}," +
                            "\"thisMonth\":${c.todayDate[ChronoField.MONTH_OF_YEAR]}," +
                            "\"thisDay\":${c.todayDate[ChronoField.DAY_OF_MONTH]}," +
                            "\"emojis\":[${Emojis.list.joinToString { "\"$it\"" }}]" +
                            "}"*/

            /* ---------- END OF THE API ---------- */


            else -> newFixedLengthResponse(
                Response.Status.NOT_FOUND,
                "text/plain",
                "Not Found!"
            )
        }.apply {
            if (BuildConfig.DEBUG) addHeader("Access-Control-Allow-Origin", "*")
        }

        fun address(): String = "http://$hostname:$listeningPort/"

        fun readAsset(path: String): InputStream = c.resources.assets.open(path)
    }

    class NoHostAddressException :
        IllegalArgumentException("Could not find a proper host address")
}
