package id.my.angelbirth.clipsync.data.remote

import id.my.angelbirth.clipsync.data.local.ClipboardItem
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

interface SyncApiService {
    @POST("sync")
    suspend fun syncClipboardItem(@Body item: ClipboardItem): Response<Unit>
}
