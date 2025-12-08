@file:Suppress("unused")

package com.africapoa.hubi.utils
import android.content.Context
import android.util.Log
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL

fun copy(input: InputStream, out: OutputStream) {
    try {
        val bIn=BufferedInputStream(input)
        val bOut=BufferedOutputStream(out)
        val b = ByteArray(4096)
        var i = bIn.read(b)
        while (i != -1) {
            bOut.write(b, 0, i)
            i = bIn.read(b)
        }
        bOut.flush()
    } catch (e: IOException) { e.printStackTrace() }
}


fun keyFromAsset(context: Context,asset:String,keyName:String,password: String):File{
    decryptAsset(context ,"blob/$asset", password )
    return File(context.filesDir,"enc/assets/blob/$keyName")
}


suspend fun download(url: String, saveToFile: File?, setHeaders: SetHeaders? = null) {
     get(url, setHeaders) { input -> FileOutputStream(saveToFile).use { out -> copy(input, out); }}
}

suspend fun get(url: String, setHeaders: SetHeaders? = null): String {
    return getWithRetry(url, setHeaders, allowRetry = true)
}

private suspend fun getWithRetry(url: String, setHeaders: SetHeaders?, allowRetry: Boolean): String {
    return withContext(Dispatchers.IO) {
        (URL(url).openConnection() as? HttpURLConnection)?.run {
            requestMethod = "GET"
            connectTimeout = 10000
            readTimeout = 30000
            setHeaders?.set(this)
            try {
                Log.d("HTTP GET", "Fetching URL: $url")
                val code = responseCode

                // Auto-refresh on 401 and retry
                if (code == 401 && allowRetry && !url.contains("/auth/")) {
                    Log.d("HTTP GET", "Got 401, attempting token refresh...")
                    disconnect()
                    val refreshed = AuthTokenHolder.tryRefresh()
                    if (refreshed) {
                        Log.d("HTTP GET", "Token refreshed, retrying request...")
                        return@withContext getWithRetry(url, setHeaders, allowRetry = false)
                    }
                }

                val response = if (code in 200..299) {
                    inputStream.bufferedReader().readText()
                } else {
                    errorStream?.bufferedReader()?.readText() ?: ""
                }
                Log.d("HTTP GET", "Response code: $code")
                response
            } catch (e: IOException) {
                Log.e("HTTP GET Error", "Failed to fetch URL: $url", e)
                ""
            } finally {
                disconnect()
            }
        } ?: ""
    }
}

suspend fun<T> get(url: String,setHeaders: SetHeaders? = null,clazz:Class<T> ): T {
    return  Gson().fromJson(get(url,setHeaders), clazz)
}

suspend fun <T> getList(url: String, clazz: Class<T>): List<T> {
    val listType = TypeToken.getParameterized(MutableList::class.java, clazz).type
    return Gson().fromJson(get(url), listType)
}

suspend fun <T> get(
    url: String,
    setHeaders: SetHeaders? = null,
    action: suspend (InputStream) -> T?
): T? = withContext(Dispatchers.IO) {
    (URL(url).openConnection() as? HttpURLConnection)?.run {
        requestMethod = "GET"
        connectTimeout = 10000  // 10 seconds
        readTimeout = 30000
        setHeaders?.set(this)
        try {
            Log.d("HTTP GET", "Fetching URL: $url")
            val response = action.invoke(inputStream)
            Log.d("HTTP GET", "Successfully fetched: $url (Response code: $responseCode)")
            response
        }
        catch (e: IOException) {
            Log.e("HTTP GET Error", "Failed to fetch URL: $url", e)
            Log.e("HTTP GET Error", "Response code: $responseCode, Response message: $responseMessage")
            null
        }
        finally { disconnect()}
    }
}

fun getAssetText(ctx: Context, filePath: String): String {
        ctx.assets.open(filePath).use { input -> return input.bufferedReader().readText()}
}

suspend fun <T> post(
    url: String,
    len: Long,
    setHeaders: SetHeaders?,
    action: suspend (OutputStream, InputStream) -> T?
): T? = withContext(Dispatchers.IO) {

    (URL(url).openConnection() as? HttpURLConnection)?.run {
        requestMethod = "POST"
        connectTimeout = 10000  // 10 seconds
        readTimeout = 30000
        setRequestProperty("Content-length", len.toString())
        setHeaders?.set(this)
        doOutput = true
        try { action.invoke(outputStream, inputStream); }
        catch (e: IOException) { Log.e("HTTP POST Error", e.toString(), e);null }
        finally { disconnect() }
    }
}

suspend fun<T> post(url: String, data: String, setHeaders: SetHeaders? = null,clazz:Class<T> ): T {
    return  Gson().fromJson(post(url,data,setHeaders), clazz)
}

suspend fun post(url: String, data: String, setHeaders: SetHeaders? = null): String {
    return postInternal(url, data, setHeaders, allowRetry = true)
}

private suspend fun postInternal(url: String, data: String, setHeaders: SetHeaders?, allowRetry: Boolean): String {
    return withContext(Dispatchers.IO) {
        val dataBytes = data.toByteArray()
        (URL(url).openConnection() as? HttpURLConnection)?.run {
            requestMethod = "POST"
            connectTimeout = 10000  // 10 seconds
            readTimeout = 30000
            setRequestProperty("Content-Length", dataBytes.size.toString())
            setHeaders?.set(this)
            doOutput = true

            try {
                Log.d("HTTP POST", "Posting to URL: $url")
                Log.d("HTTP POST", "Request data: $data")

                // Write request body
                BufferedOutputStream(outputStream).use { out -> out.write(dataBytes) }

                // Check response code
                val code = responseCode
                Log.d("HTTP POST", "Response code: $code")

                // Auto-refresh on 401 and retry
                if (code == 401 && allowRetry && !url.contains("/auth/")) {
                    Log.d("HTTP POST", "Got 401, attempting token refresh...")
                    disconnect()
                    val refreshed = AuthTokenHolder.tryRefresh()
                    if (refreshed) {
                        Log.d("HTTP POST", "Token refreshed, retrying request...")
                        return@withContext postInternal(url, data, setHeaders, allowRetry = false)
                    }
                }

                // Read response - use errorStream if code is not success
                val responseData = if (code in 200..299) {
                    inputStream.readBytes()
                } else {
                    errorStream?.readBytes() ?: ByteArray(0)
                }

                val responseText = String(responseData)
                Log.d("HTTP POST", "Response: $responseText")

                responseText
            } catch (e: IOException) {
                Log.e("HTTP POST Error", "Failed to post to URL: $url", e)
                Log.e("HTTP POST Error", "Response code: $responseCode, Response message: $responseMessage")
                ""
            } finally {
                disconnect()
            }
        } ?: ""
    }
}

suspend fun upload(url: String, fileToUpload: File, setHeaders: SetHeaders?): String =
    withContext(Dispatchers.IO) {
        post(url, fileToUpload.length(), setHeaders) { output, input ->
            output.use { out -> FileInputStream(fileToUpload).use { fin -> copy(fin, out) } }
            input.bufferedReader().readText()
        } ?: ""
    }

suspend fun delete(url: String, setHeaders: SetHeaders? = null): String {
    return withContext(Dispatchers.IO) {
        (URL(url).openConnection() as? HttpURLConnection)?.run {
            requestMethod = "DELETE"
            connectTimeout = 10000  // 10 seconds
            readTimeout = 30000
            setHeaders?.set(this)

            try {
                Log.d("HTTP DELETE", "Deleting at URL: $url")

                // Check response code
                val code = responseCode
                Log.d("HTTP DELETE", "Response code: $code")

                // Read response
                val responseData = if (code in 200..299) {
                    inputStream.readBytes()
                } else {
                    errorStream?.readBytes() ?: ByteArray(0)
                }

                val responseText = String(responseData)
                Log.d("HTTP DELETE", "Response: $responseText")

                responseText
            } catch (e: IOException) {
                Log.e("HTTP DELETE Error", "Failed to delete at URL: $url", e)
                Log.e("HTTP DELETE Error", "Response code: $responseCode, Response message: $responseMessage")
                ""
            } finally {
                disconnect()
            }
        } ?: ""
    }
}

suspend fun put(url: String, data: String, setHeaders: SetHeaders? = null): String {
    return withContext(Dispatchers.IO) {
        val dataBytes = data.toByteArray()
        (URL(url).openConnection() as? HttpURLConnection)?.run {
            requestMethod = "PUT"
            connectTimeout = 10000  // 10 seconds
            readTimeout = 30000
            setRequestProperty("Content-Length", dataBytes.size.toString())
            setHeaders?.set(this)
            doOutput = true

            try {
                Log.d("HTTP PUT", "Putting to URL: $url")
                Log.d("HTTP PUT", "Request data: $data")

                // Write request body
                BufferedOutputStream(outputStream).use { out -> out.write(dataBytes) }

                // Check response code
                val code = responseCode
                Log.d("HTTP PUT", "Response code: $code")

                // Read response
                val responseData = if (code in 200..299) {
                    inputStream.readBytes()
                } else {
                    errorStream?.readBytes() ?: ByteArray(0)
                }

                val responseText = String(responseData)
                Log.d("HTTP PUT", "Response: $responseText")

                responseText
            } catch (e: IOException) {
                Log.e("HTTP PUT Error", "Failed to put to URL: $url", e)
                Log.e("HTTP PUT Error", "Response code: $responseCode, Response message: $responseMessage")
                ""
            } finally {
                disconnect()
            }
        } ?: ""
    }
}

suspend fun patch(url: String, data: String, setHeaders: SetHeaders? = null): String {
    return patchInternal(url, data, setHeaders, allowRetry = true)
}

private suspend fun patchInternal(url: String, data: String, setHeaders: SetHeaders?, allowRetry: Boolean): String {
    return withContext(Dispatchers.IO) {
        val dataBytes = data.toByteArray()
        (URL(url).openConnection() as? HttpURLConnection)?.run {
            requestMethod = "PATCH"
            connectTimeout = 10000  // 10 seconds
            readTimeout = 30000
            setRequestProperty("Content-Length", dataBytes.size.toString())
            setHeaders?.set(this)
            doOutput = true

            try {
                Log.d("HTTP PATCH", "Patching to URL: $url")
                Log.d("HTTP PATCH", "Request data: $data")

                // Write request body
                BufferedOutputStream(outputStream).use { out -> out.write(dataBytes) }

                // Check response code
                val code = responseCode
                Log.d("HTTP PATCH", "Response code: $code")

                // Auto-refresh on 401 and retry
                if (code == 401 && allowRetry && !url.contains("/auth/")) {
                    Log.d("HTTP PATCH", "Got 401, attempting token refresh...")
                    disconnect()
                    val refreshed = AuthTokenHolder.tryRefresh()
                    if (refreshed) {
                        Log.d("HTTP PATCH", "Token refreshed, retrying request...")
                        return@withContext patchInternal(url, data, setHeaders, allowRetry = false)
                    }
                }

                // Read response
                val responseData = if (code in 200..299) {
                    inputStream.readBytes()
                } else {
                    errorStream?.readBytes() ?: ByteArray(0)
                }

                val responseText = String(responseData)
                Log.d("HTTP PATCH", "Response: $responseText")

                responseText
            } catch (e: IOException) {
                Log.e("HTTP PATCH Error", "Failed to patch at URL: $url", e)
                Log.e("HTTP PATCH Error", "Response code: $responseCode, Response message: $responseMessage")
                ""
            } finally {
                disconnect()
            }
        } ?: ""
    }
}

// Convenience functions for JSON requests
suspend fun getJson(url: String, headers: Map<String, String> = emptyMap()): String {
    return get(url, hubiHeaders(headers + mapOf("Content-Type" to "application/json")))
}

suspend fun postJson(url: String, data: String, headers: Map<String, String> = emptyMap()): String {
    return post(url, data, hubiHeaders(headers + mapOf("Content-Type" to "application/json")))
}

suspend fun putJson(url: String, data: String, headers: Map<String, String> = emptyMap()): String {
    return put(url, data, hubiHeaders(headers + mapOf("Content-Type" to "application/json")))
}

suspend fun patchJson(url: String, data: String, headers: Map<String, String> = emptyMap()): String {
    return patch(url, data, hubiHeaders(headers + mapOf("Content-Type" to "application/json")))
}

suspend fun deleteJson(url: String, headers: Map<String, String> = emptyMap()): String {
    return delete(url, hubiHeaders(headers + mapOf("Content-Type" to "application/json")))
}

interface SetHeaders {
    fun set(con: HttpURLConnection?)
}

/**
 * Upload a multipart/form-data request with files and form fields
 * @param url The URL to post to
 * @param files Map of field names to file paths/data
 * @param fields Map of text field names to values
 * @param setHeaders Optional headers setter
 * @return Response string
 */
suspend fun uploadMultipart(
    url: String,
    files: Map<String, Pair<String, ByteArray>>, // fieldName -> (filename, bytes)
    fields: Map<String, String> = emptyMap(),
    setHeaders: SetHeaders? = null
): String = withContext(Dispatchers.IO) {
    val boundary = "Boundary-${System.currentTimeMillis()}"
    val lineEnd = "\r\n"
    val twoHyphens = "--"

    (URL(url).openConnection() as? HttpURLConnection)?.run {
        requestMethod = "POST"
        connectTimeout = 30000  // 30 seconds for file uploads
        readTimeout = 60000     // 60 seconds read timeout
        doOutput = true
        doInput = true
        useCaches = false

        setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
        setRequestProperty("Connection", "Keep-Alive")
        setHeaders?.set(this)

        try {
            Log.d("HTTP MULTIPART", "Uploading to URL: $url")

            outputStream.use { output ->
                val writer = output.bufferedWriter()

                // Write text fields
                fields.forEach { (fieldName, value) ->
                    writer.append(twoHyphens).append(boundary).append(lineEnd)
                    writer.append("Content-Disposition: form-data; name=\"$fieldName\"").append(lineEnd)
                    writer.append(lineEnd)
                    writer.append(value).append(lineEnd)
                    writer.flush()
                }

                // Write file fields
                files.forEach { (fieldName, fileData) ->
                    val (filename, bytes) = fileData

                    // Detect MIME type from filename extension
                    val mimeType = when {
                        filename.endsWith(".jpg", true) || filename.endsWith(".jpeg", true) -> "image/jpeg"
                        filename.endsWith(".png", true) -> "image/png"
                        filename.endsWith(".webp", true) -> "image/webp"
                        filename.endsWith(".gif", true) -> "image/gif"
                        else -> "application/octet-stream"
                    }

                    writer.append(twoHyphens).append(boundary).append(lineEnd)
                    writer.append("Content-Disposition: form-data; name=\"$fieldName\"; filename=\"$filename\"").append(lineEnd)
                    writer.append("Content-Type: $mimeType").append(lineEnd)
                    writer.append("Content-Transfer-Encoding: binary").append(lineEnd)
                    writer.append(lineEnd)
                    writer.flush()

                    output.write(bytes)
                    output.flush()

                    writer.append(lineEnd)
                    writer.flush()
                }

                // End of multipart
                writer.append(twoHyphens).append(boundary).append(twoHyphens).append(lineEnd)
                writer.flush()
            }

            val code = responseCode
            Log.d("HTTP MULTIPART", "Response code: $code")

            // Read response - return empty string on error
            if (code in 200..299) {
                val responseData = inputStream.readBytes()
                val responseText = String(responseData)
                Log.d("HTTP MULTIPART", "Response: $responseText")
                responseText
            } else {
                val errorData = errorStream?.readBytes() ?: ByteArray(0)
                val errorText = String(errorData)
                Log.e("HTTP MULTIPART", "Error response ($code): $errorText")
                ""  // Return empty on error so caller knows it failed
            }
        } catch (e: IOException) {
            Log.e("HTTP MULTIPART Error", "Failed to upload to URL: $url", e)
            Log.e("HTTP MULTIPART Error", "Response code: $responseCode, Response message: $responseMessage")
            ""
        } finally {
            disconnect()
        }
    } ?: ""
}

// Hubi API Key for authenticating with the backend
private const val HUBI_API_KEY = "0ade1553bb204353ea9bc6ecb9846cec6caa98fb8cb8e1bc0efb69ec46079a80"

/**
 * Global auth token holder with auto-refresh capability.
 * Set tokens from MainActivity when user logs in.
 * On 401 errors, automatically refreshes using the refresh token.
 */
object AuthTokenHolder {
    @Volatile
    var token: String? = null

    @Volatile
    var refreshToken: String? = null

    @Volatile
    private var isRefreshing = false

    /**
     * Callback to notify when tokens are refreshed (so they can be persisted).
     */
    var onTokensRefreshed: ((accessToken: String, refreshToken: String) -> Unit)? = null

    /**
     * Attempts to refresh the access token using the refresh token.
     * Returns true if refresh succeeded.
     */
    suspend fun tryRefresh(): Boolean {
        val currentRefreshToken = refreshToken ?: return false

        // Prevent concurrent refresh attempts
        synchronized(this) {
            if (isRefreshing) return false
            isRefreshing = true
        }

        return try {
            Log.d("AuthTokenHolder", "Attempting token refresh...")
            val baseUrl = com.africapoa.hubi.BuildConfig.API_URL.trimEnd('/')
            val url = "$baseUrl/v1/auth/refresh"
            val requestBody = """{"refresh_token":"$currentRefreshToken"}"""

            val response = withContext(Dispatchers.IO) {
                val dataBytes = requestBody.toByteArray()
                (URL(url).openConnection() as? HttpURLConnection)?.run {
                    requestMethod = "POST"
                    connectTimeout = 10000
                    readTimeout = 30000
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("X-Hubi-API-Key", HUBI_API_KEY)
                    doOutput = true

                    try {
                        BufferedOutputStream(outputStream).use { out -> out.write(dataBytes) }
                        if (responseCode in 200..299) {
                            String(inputStream.readBytes())
                        } else {
                            null
                        }
                    } catch (e: IOException) {
                        Log.e("AuthTokenHolder", "Refresh request failed", e)
                        null
                    } finally {
                        disconnect()
                    }
                }
            }

            if (response != null) {
                // Parse response: {"access_token":"...", "refresh_token":"..."}
                val gson = Gson()
                val tokenResponse = gson.fromJson(response, TokenRefreshResponse::class.java)
                if (tokenResponse?.accessToken != null && tokenResponse.refreshToken != null) {
                    token = tokenResponse.accessToken
                    refreshToken = tokenResponse.refreshToken
                    onTokensRefreshed?.invoke(tokenResponse.accessToken, tokenResponse.refreshToken)
                    Log.d("AuthTokenHolder", "Token refresh successful")
                    true
                } else {
                    Log.e("AuthTokenHolder", "Invalid refresh response: $response")
                    false
                }
            } else {
                Log.e("AuthTokenHolder", "Refresh failed - no response")
                false
            }
        } finally {
            isRefreshing = false
        }
    }

    private data class TokenRefreshResponse(
        @com.google.gson.annotations.SerializedName("access_token")
        val accessToken: String?,
        @com.google.gson.annotations.SerializedName("refresh_token")
        val refreshToken: String?
    )
}

/**
 * Creates a SetHeaders instance that automatically includes the Hubi API key,
 * auth token (if available), and any additional headers provided.
 */
fun hubiHeaders(additionalHeaders: Map<String, String> = emptyMap()): SetHeaders {
    return object : SetHeaders {
        override fun set(con: HttpURLConnection?) {
            con?.setRequestProperty("X-Hubi-API-Key", HUBI_API_KEY)
            // Auto-include auth token if available and not already specified
            val authToken = AuthTokenHolder.token
            if (!authToken.isNullOrBlank() && !additionalHeaders.containsKey("Authorization")) {
                con?.setRequestProperty("Authorization", "Bearer $authToken")
            }
            additionalHeaders.forEach { (key, value) ->
                con?.setRequestProperty(key, value)
            }
        }
    }
}
