package com.example.assignment

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.*
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.SocketTimeoutException
import java.net.URL
import java.util.concurrent.TimeUnit

class imageAdapter(
    private val ids: List<Int>,
    private val scope: CoroutineScope
) : RecyclerView.Adapter<imageAdapter.VH>() {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    // Bitmap cache
    private val bitmapCache = object : LruCache<String, Bitmap>(8 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    // Info cache to avoid multiple calls for same ID
    private val infoCache = mutableMapOf<Int, PicsumPhoto?>()

    inner class VH(val root: ViewGroup) : RecyclerView.ViewHolder(root) {
        val image: ImageView = root.findViewById(R.id.photoImage)
        val title: TextView = root.findViewById(R.id.titleText)
        val desc: TextView = root.findViewById(R.id.descText)
        var job: Job? = null
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.itemimage, parent, false) as ViewGroup
        return VH(view)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.job?.cancel()

        val id = ids[position]
        holder.title.text = "Photo $id"
        holder.desc.text = "Random image from Picsum. Tap to view."
        holder.image.setImageBitmap(null) // clear old image

        holder.job = scope.launch(Dispatchers.IO) {
            val info = getPhotoInfo(id) ?: return@launch

            withContext(Dispatchers.Main) {
                val lp = holder.image.layoutParams as ConstraintLayout.LayoutParams
                lp.dimensionRatio = "${info.width}:${info.height}"
                holder.image.layoutParams = lp
            }

            val imageUrl = "https://picsum.photos/id/$id/${info.width}/${info.height}"
            val bm = getBitmap(imageUrl)

            withContext(Dispatchers.Main) {
                bm?.let { holder.image.setImageBitmap(it) }
            }
        }
    }

    override fun getItemCount(): Int = ids.size

    private suspend fun getPhotoInfo(id: Int): PicsumPhoto? {
        infoCache[id]?.let { return it } // Return cached if available
        return try {
            val req = Request.Builder()
                .url("https://picsum.photos/id/$id/info")
                .build()

            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body?.string() ?: return null
                val o = JSONObject(body)
                PicsumPhoto(
                    id = o.getInt("id"),
                    author = o.getString("author"),
                    width = o.getInt("width"),
                    height = o.getInt("height"),
                    downloadUrl = o.getString("download_url"),
                    title = "Photo by ${o.getString("author")}",
                    description = "Size ${o.getInt("width")}×${o.getInt("height")}"
                ).also { infoCache[id] = it }
            }
        } catch (e: SocketTimeoutException) {
            e.printStackTrace()
            null
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun getBitmap(urlStr: String): Bitmap? {
        bitmapCache.get(urlStr)?.let { return it }
        return try {
            URL(urlStr).openStream().use { input ->
                val bmp = BitmapFactory.decodeStream(input)
                if (bmp != null) bitmapCache.put(urlStr, bmp)
                bmp
            }
        } catch (_: Exception) {
            null
        }
    }
}
